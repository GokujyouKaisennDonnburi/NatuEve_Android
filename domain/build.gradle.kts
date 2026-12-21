import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.time.LocalDate
import java.time.ZoneId

plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.ktlint)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

lint {
    abortOnError = true
    lintConfig = rootProject.file("lint.xml")
}

tasks.test {
    useJUnitPlatform()
}

dependencies {
    api(platform(libs.kotlinx.coroutines.bom))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.datetime)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// ---------------------------------------------------------------------------
// 地域（地方・都道府県・市区町村）のデータ。
// NatuEve_Web_Frontend の src/constants/regions.ts を、コミット SHA を固定して
// リポジトリの regions/regions.ts に取り込み、ビルド時に Kotlin のコードへ変換する。
// 手で書き写さない。ビルド時にネットからは取らない。
// ---------------------------------------------------------------------------

val regionSourceRepository = "GokujyouKaisennDonnburi/NatuEve_Web_Frontend"
val regionSourcePathInRepository = "src/constants/regions.ts"
val regionSourceFile = rootProject.layout.projectDirectory.file("regions/regions.ts")
val regionSourceInfoFile = rootProject.layout.projectDirectory.file("regions/SOURCE.md")
val regionGeneratedDir = layout.buildDirectory.dir("generated/regions/src/main/kotlin")

// regions.ts を読み、地域データの Kotlin のソースを build/ に作る
abstract class GenerateRegionData : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    private class CityEntry(val name: String, val hiragana: String)

    private class PrefectureEntry(val name: String, val hiragana: List<String>) {
        val cities = mutableListOf<CityEntry>()
    }

    private class RegionEntry(val name: String, val hiragana: List<String>) {
        val prefectures = mutableListOf<PrefectureEntry>()
    }

    @TaskAction
    fun generate() {
        val regions = parse(sourceFile.get().asFile.readText(Charsets.UTF_8))
        val prefectureCount = regions.sumOf { it.prefectures.size }
        // 地方は 8、都道府県は 47。形が変わったら気づけるように確かめる
        if (regions.size != 8 || prefectureCount != 47) {
            throw GradleException(
                "regions.ts の読み取り結果が想定と違います（地方 ${regions.size}、都道府県 $prefectureCount）",
            )
        }
        val output = outputDir.get().asFile
        output.deleteRecursively()
        val file = output.resolve("org/natuportal/natueve/domain/region/RegionData.kt")
        file.parentFile.mkdirs()
        file.writeText(render(regions), Charsets.UTF_8)
    }

    // regions.ts の REGIONS の配列を 1 行ずつ読む。想定外の行があれば止める
    private fun parse(text: String): List<RegionEntry> {
        val lines = text.lines()
        val start = lines.indexOfFirst { it.startsWith("export const REGIONS") }
        if (start < 0) throw GradleException("regions.ts に REGIONS が見つかりません")
        val end = (start + 1 until lines.size).firstOrNull { lines[it] == "];" }
            ?: throw GradleException("regions.ts の REGIONS の終わりが見つかりません")

        val cityPattern = Regex("""^\{ name: "([^"]+)", hiragana: "([^"]+)" \},?$""")
        val namePattern = Regex("""^name: "([^"]+)",$""")
        val hiraganaPattern = Regex("""^hiragana: \[(.*)\],$""")
        val structurePattern = Regex("""^[{}\[\],]*$""")
        val quotedPattern = Regex(""""([^"]+)"""")

        val regions = mutableListOf<RegionEntry>()
        var pendingName: String? = null
        var pendingHiragana: List<String>? = null
        var currentPrefecture: PrefectureEntry? = null

        for (index in start + 1 until end) {
            val line = lines[index].trim()
            val lineNumber = index + 1
            val city = cityPattern.matchEntire(line)
            val name = namePattern.matchEntire(line)
            val hiragana = hiraganaPattern.matchEntire(line)
            when {
                line.isEmpty() || line.startsWith("//") || structurePattern.matches(line) -> Unit

                city != null -> {
                    val prefecture = currentPrefecture
                        ?: throw GradleException("regions.ts $lineNumber 行目: 都道府県の外に市区町村があります")
                    prefecture.cities += CityEntry(city.groupValues[1], city.groupValues[2])
                }

                name != null -> pendingName = name.groupValues[1]

                hiragana != null ->
                    pendingHiragana = quotedPattern
                        .findAll(hiragana.groupValues[1])
                        .map { it.groupValues[1] }
                        .toList()

                line == "prefectures: [" -> {
                    regions += RegionEntry(
                        pendingName ?: throw GradleException("regions.ts $lineNumber 行目: 地方の名前がありません"),
                        pendingHiragana.orEmpty(),
                    )
                    currentPrefecture = null
                    pendingName = null
                    pendingHiragana = null
                }

                line == "cities: [" -> {
                    val region = regions.lastOrNull()
                        ?: throw GradleException("regions.ts $lineNumber 行目: 地方の外に都道府県があります")
                    val prefecture = PrefectureEntry(
                        pendingName ?: throw GradleException("regions.ts $lineNumber 行目: 都道府県の名前がありません"),
                        pendingHiragana.orEmpty(),
                    )
                    region.prefectures += prefecture
                    currentPrefecture = prefecture
                    pendingName = null
                    pendingHiragana = null
                }

                else -> throw GradleException("regions.ts $lineNumber 行目を読めません: $line")
            }
        }
        return regions
    }

    private fun String.quoted(): String = "\"" + replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""

    private fun List<String>.asListOf(): String = joinToString(prefix = "listOf(", postfix = ")") { it.quoted() }

    // JVM のメソッドの大きさの上限に掛からないよう、都道府県ごとに関数を分ける
    private fun render(regions: List<RegionEntry>): String = buildString {
        appendLine("// このファイルは regions/regions.ts から自動生成したもの。手で編集しない。")
        appendLine("package org.natuportal.natueve.domain.region")
        appendLine()
        appendLine("internal object RegionData {")
        appendLine("    val regions: List<Region> = listOf(")
        regions.indices.forEach { appendLine("        region$it(),") }
        appendLine("    )")
        var prefectureIndex = 0
        regions.forEachIndexed { regionIndex, region ->
            appendLine()
            appendLine("    private fun region$regionIndex(): Region = Region(")
            appendLine("        name = ${region.name.quoted()},")
            appendLine("        hiragana = ${region.hiragana.asListOf()},")
            appendLine("        prefectures = listOf(")
            repeat(region.prefectures.size) {
                appendLine("            prefecture$prefectureIndex(),")
                prefectureIndex++
            }
            appendLine("        ),")
            appendLine("    )")
        }
        regions.flatMap { it.prefectures }.forEachIndexed { index, prefecture ->
            appendLine()
            appendLine("    private fun prefecture$index(): Prefecture = Prefecture(")
            appendLine("        name = ${prefecture.name.quoted()},")
            appendLine("        hiragana = ${prefecture.hiragana.asListOf()},")
            appendLine("        cities = listOf(")
            prefecture.cities.forEach { city ->
                appendLine("            City(name = ${city.name.quoted()}, hiragana = ${city.hiragana.quoted()}),")
            }
            appendLine("        ),")
            appendLine("    )")
        }
        appendLine("}")
    }
}

val generateRegionData = tasks.register<GenerateRegionData>("generateRegionData") {
    group = "region data"
    description = "regions/regions.ts から地域データの Kotlin のソースを build/ に作る"
    sourceFile.set(regionSourceFile)
    outputDir.set(regionGeneratedDir)
}

kotlin {
    sourceSets.named("main") {
        kotlin.srcDir(generateRegionData.map { it.outputDir })
    }
}

// regions.ts を NatuEve_Web_Frontend から取り直す。
// 例: ./gradlew :domain:updateRegionData -Pref=<40 桁のコミット SHA かブランチ名>
// ブランチ名を渡したときは、その時点のコミット SHA に解決してから取得する。
// SHA を渡したときのブランチ名は -Pbranch=<名前> で指定する（省略時は main）。
tasks.register("updateRegionData") {
    group = "region data"
    description = "NatuEve_Web_Frontend の regions.ts を取り直し、regions/SOURCE.md を書き換える（-Pref=<SHA かブランチ>）"
    val ref = providers.gradleProperty("ref")
    val branchProperty = providers.gradleProperty("branch")
    val targetFile = regionSourceFile
    val infoFile = regionSourceInfoFile
    val repository = regionSourceRepository
    val pathInRepository = regionSourcePathInRepository
    doLast {
        val requestedRef = ref.orNull?.trim().orEmpty()
        if (requestedRef.isEmpty()) {
            throw GradleException("-Pref=<コミット SHA かブランチ名> を指定してください")
        }
        // 40 桁の 16 進数は SHA、7〜39 桁の 16 進数（短い SHA）はエラー、それ以外はブランチ名として扱う
        val shaPattern = Regex("^[0-9a-fA-F]{40}$")
        if (Regex("^[0-9a-fA-F]{7,39}$").matches(requestedRef)) {
            throw GradleException("短い SHA は使えません。40 桁の SHA を指定してください: -Pref=$requestedRef")
        }

        fun fetch(url: String, accept: String? = null): ByteArray {
            val connection = URI(url).toURL().openConnection() as HttpURLConnection
            connection.connectTimeout = 30_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "NatuEve-Android-updateRegionData")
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
        val content = fetch(rawUrl)
        val target = targetFile.asFile
        target.parentFile.mkdirs()
        target.writeBytes(content)
        val today = LocalDate.now(ZoneId.of("Asia/Tokyo"))
        infoFile.asFile.writeText(
            """
            |# regions/regions.ts の取得元
            |
            |このディレクトリの `regions.ts` は NatuEve_Web_Frontend から取り込んだもの。手で編集しない。
            |`:domain` のビルドで Kotlin のコード（`domain/build/generated/regions/`）に変換される。
            |更新は `./gradlew :domain:updateRegionData -Pref=<コミット SHA かブランチ名>` で行う（このファイルも書き換わる）。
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
        logger.lifecycle("regions/regions.ts を $sha（$branch）の内容に更新しました。")
    }
}
