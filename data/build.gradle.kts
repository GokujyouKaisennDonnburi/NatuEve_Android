import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.openapi.generator)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "org.natuportal.natueve.data"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        lintConfig = rootProject.file("lint.xml")
    }

    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":domain"))

    implementation(platform(libs.ktor.bom))
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.client.okhttp)

    implementation(platform(libs.kotlinx.serialization.bom))
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth.kt)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.kotlin.test)
}

// ---------------------------------------------------------------------------
// NatuEve_API の swagger.yaml（Swagger 2.0）から API のモデルを生成する。
// 入力はリポジトリに取り込んだ api/swagger.yaml。ビルド時にネットからは取らない。
// ---------------------------------------------------------------------------

val apiSpecRepository = "GokujyouKaisennDonnburi/NatuEve_API"
val apiSpecPathInRepository = "api/swagger.yaml"
val apiModelNamePrefix = "github_com_GokujyouKaisennDonnburi_NatuEve_API_internal_model."

val apiSpecFile = rootProject.layout.projectDirectory.file("api/swagger.yaml")
val apiSourceFile = rootProject.layout.projectDirectory.file("api/SOURCE.md")
val preparedApiSpecFile = layout.buildDirectory.file("intermediates/openapi/swagger.yaml")
val openApiOutputDir = layout.buildDirectory.dir("generated/openapi")

// モデル名の長い接頭辞を取り除いたコピーを build/ に作る。api/swagger.yaml 自体は変えない。
val prepareApiSpec = tasks.register("prepareApiSpec") {
    group = "openapi tools"
    description = "api/swagger.yaml からモデル名の接頭辞を取り除いたコピーを build/ に作る"
    val source = apiSpecFile
    val target = preparedApiSpecFile
    val prefix = apiModelNamePrefix
    inputs.file(source).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.property("prefix", prefix)
    outputs.file(target)
    doLast {
        val output = target.get().asFile
        output.parentFile.mkdirs()
        output.writeText(source.asFile.readText(Charsets.UTF_8).replace(prefix, ""), Charsets.UTF_8)
    }
}

openApiGenerate {
    generatorName.set("kotlin")
    inputSpec.set(preparedApiSpecFile)
    outputDir.set(openApiOutputDir)
    packageName.set("org.natuportal.natueve.data.api")
    modelPackage.set("org.natuportal.natueve.data.api.model")
    // モデルだけを生成する（API 呼び出し・ドキュメント・テストは作らない）
    globalProperties.set(
        mapOf(
            "models" to "",
            "modelDocs" to "false",
            "modelTests" to "false",
        ),
    )
    generateModelDocumentation.set(false)
    generateModelTests.set(false)
    cleanupOutput.set(true)
    // number は BigDecimal + @Contextual で生成され、kotlinx.serialization で変換できないため Double にする
    // （API 側は Go の float64）
    typeMappings.set(mapOf("number" to "kotlin.Double"))
    configOptions.set(
        mapOf(
            "serializationLibrary" to "kotlinx_serialization",
            "sourceFolder" to "src/main/kotlin",
        ),
    )
}

tasks.named("openApiGenerate") {
    dependsOn(prepareApiSpec)
}

// 生成したソースを AGP の「生成ソース」として variant に登録する。
// こうすると :data のコンパイル前に生成が走り、Android Lint の対象からも外れる。
abstract class SyncGeneratedApiModels : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations

    @TaskAction
    fun sync() {
        fileSystemOperations.sync {
            from(sourceDir)
            into(outputDir)
        }
    }
}

androidComponents {
    onVariants { variant ->
        val syncTask = tasks.register<SyncGeneratedApiModels>(
            "sync${variant.name.replaceFirstChar { it.uppercase() }}ApiModels",
        ) {
            dependsOn("openApiGenerate")
            sourceDir.set(openApiOutputDir.map { it.dir("src/main/kotlin") })
        }
        variant.sources.kotlin?.addGeneratedSourceDirectory(syncTask, SyncGeneratedApiModels::outputDir)
    }
}

// swagger を NatuEve_API から取り直す。
// 例: ./gradlew updateApiSpec -Pref=<コミット SHA かブランチ名>
// ブランチ名を渡したときは、その時点のコミット SHA に解決してから取得する。
// SHA を渡したときのブランチ名は -Pbranch=<名前> で指定する（省略時は main）。
tasks.register("updateApiSpec") {
    group = "openapi tools"
    description = "NatuEve_API の swagger.yaml を取り直し、api/SOURCE.md を書き換える（-Pref=<SHA かブランチ>）"
    val ref = providers.gradleProperty("ref")
    val branchProperty = providers.gradleProperty("branch")
    val specFile = apiSpecFile
    val sourceFile = apiSourceFile
    val repository = apiSpecRepository
    val pathInRepository = apiSpecPathInRepository
    doLast {
        val requestedRef = ref.orNull?.trim().orEmpty()
        if (requestedRef.isEmpty()) {
            throw GradleException("-Pref=<コミット SHA かブランチ名> を指定してください")
        }
        // 40 桁の 16 進数は SHA、7〜39 桁の 16 進数（短い SHA）はエラー、それ以外はブランチ名として扱う
        val shaPattern = Regex("^[0-9a-fA-F]{40}$")
        val shortShaPattern = Regex("^[0-9a-fA-F]{7,39}$")
        if (shortShaPattern.matches(requestedRef)) {
            throw GradleException(
                "短い SHA は使えません。40 桁の SHA を指定してください: -Pref=$requestedRef",
            )
        }

        fun fetch(url: String, accept: String? = null): ByteArray {
            val connection = URI(url).toURL().openConnection() as HttpURLConnection
            connection.connectTimeout = 30_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "NatuEve-Android-updateApiSpec")
            if (accept != null) connection.setRequestProperty("Accept", accept)
            try {
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    throw GradleException("取得に失敗しました（HTTP $code）: $url")
                }
                return connection.inputStream.use { it.readBytes() }
            } finally {
                connection.disconnect()
            }
        }

        val isSha = shaPattern.matches(requestedRef)
        val sha = if (isSha) {
            requestedRef.lowercase()
        } else {
            val encodedRef = URLEncoder.encode(requestedRef, Charsets.UTF_8).replace("+", "%20")
            fetch(
                "https://api.github.com/repos/$repository/commits/$encodedRef",
                accept = "application/vnd.github.sha",
            ).toString(Charsets.UTF_8).trim()
        }
        if (!shaPattern.matches(sha)) {
            throw GradleException("コミット SHA を解決できませんでした: $requestedRef -> $sha")
        }
        val branch = if (isSha) {
            branchProperty.orNull?.trim()?.takeIf { it.isNotEmpty() } ?: "main"
        } else {
            requestedRef
        }

        val rawUrl = "https://raw.githubusercontent.com/$repository/$sha/$pathInRepository"
        val newSpec = fetch(rawUrl)

        val spec = specFile.asFile
        val source = sourceFile.asFile
        val specUnchanged = spec.exists() && spec.readBytes().contentEquals(newSpec)
        val sourceHasSameSha = source.exists() && source.readText(Charsets.UTF_8).contains("`$sha`")
        if (specUnchanged && sourceHasSameSha) {
            logger.lifecycle("api/swagger.yaml は $sha と同じ内容のため、変更しません。")
            return@doLast
        }

        spec.parentFile.mkdirs()
        spec.writeBytes(newSpec)
        val today = LocalDate.now(ZoneId.of("Asia/Tokyo"))
        source.writeText(
            """
            |# api/swagger.yaml の取得元
            |
            |このディレクトリの `swagger.yaml` は NatuEve_API から取り込んだもの。手で編集しない。
            |更新は `./gradlew updateApiSpec -Pref=<コミット SHA かブランチ名>` で行う（このファイルも書き換わる）。
            |
            || 項目 | 値 |
            ||---|---|
            || リポジトリ | [$repository](https://github.com/$repository) |
            || ブランチ | `$branch` |
            || コミット SHA | `$sha` |
            || ファイル | `$pathInRepository` |
            || 取得元 URL | $rawUrl |
            || 取得日 | $today |
            |
            """.trimMargin(),
            Charsets.UTF_8,
        )
        logger.lifecycle("api/swagger.yaml を $sha（$branch）の内容に更新しました。")
    }
}
