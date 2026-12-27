import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.StringReader
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
}

val localPropertiesText = providers
    .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText
    .orNull
val localProperties = Properties().apply {
    if (!localPropertiesText.isNullOrEmpty()) {
        StringReader(localPropertiesText).use(::load)
    }
}

fun localProperty(key: String): String = localProperties.getProperty(key).orEmpty().trim()

// GitHub Actions では、登録していない Secret は空文字で渡る。空も「未設定」として扱う
fun environmentValue(name: String): String = providers.environmentVariable(name).orNull.orEmpty()

fun String.asBuildConfigString(): String = "\"" +
    replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r") +
    "\""

// 手元の開発環境（dev）の既定値。local.properties で上書きできる（Web の .env.local に当たる）
val defaultDevApiBaseUrl = "http://localhost:8085"
val defaultDevWebBaseUrl = "http://localhost:3000"
val defaultDevSupabaseUrl = "https://mxtjfurilkrewjdwslxl.supabase.co"

val devApiBaseUrl = localProperty("dev.apiBaseUrl").ifEmpty { defaultDevApiBaseUrl }
val devWebBaseUrl = localProperty("dev.webBaseUrl").ifEmpty { defaultDevWebBaseUrl }
val devSupabaseUrl = localProperty("dev.supabaseUrl").ifEmpty { defaultDevSupabaseUrl }
val devSupabasePublishableKey = localProperty("supabase.dev.publishableKey")
val stgSupabasePublishableKey = localProperty("supabase.stg.publishableKey")
// 環境変数を優先し、無ければ local.properties から読む（release.yml は環境変数で渡す）
val prodSupabasePublishableKey = environmentValue("SUPABASE_PROD_PUBLISHABLE_KEY").trim()
    .ifEmpty { localProperty("supabase.prod.publishableKey") }

// アップロード鍵。環境変数からだけ読む。3 つともあるときだけ prodRelease に署名する（ADR-0014）。
// PKCS12 のキーストアなので、鍵のパスワードはキーストアのパスワードと同じ
val uploadSigningEnvironment = listOf(
    "ANDROID_KEYSTORE_FILE",
    "ANDROID_KEYSTORE_PASSWORD",
    "ANDROID_KEY_ALIAS",
).associateWith(::environmentValue)
val missingUploadSigningEnvironment = uploadSigningEnvironment.filterValues { it.isBlank() }.keys.toList()
val isUploadSigningConfigured = missingUploadSigningEnvironment.isEmpty()
val isUploadSigningPartial = !isUploadSigningConfigured &&
    missingUploadSigningEnvironment.size < uploadSigningEnvironment.size

android {
    namespace = "org.natuportal.natueve"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "org.natuportal.natueve"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (isUploadSigningConfigured) {
            create("upload") {
                storeFile = rootProject.file(uploadSigningEnvironment.getValue("ANDROID_KEYSTORE_FILE"))
                storeType = "pkcs12"
                storePassword = uploadSigningEnvironment.getValue("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = uploadSigningEnvironment.getValue("ANDROID_KEY_ALIAS")
                keyPassword = storePassword
            }
        }
    }

    flavorDimensions += "environment"
    productFlavors {
        create("dev") {
            dimension = "environment"
            // Android Studio で最初に選ばれるのを devDebug にする
            isDefault = true
            applicationIdSuffix = ".dev"
            buildConfigField("String", "API_BASE_URL", devApiBaseUrl.asBuildConfigString())
            // 申し込みや説明などで開く Web のサイト
            buildConfigField("String", "WEB_BASE_URL", devWebBaseUrl.asBuildConfigString())
            buildConfigField("String", "SUPABASE_URL", devSupabaseUrl.asBuildConfigString())
            buildConfigField(
                "String",
                "SUPABASE_PUBLISHABLE_KEY",
                devSupabasePublishableKey.asBuildConfigString(),
            )
        }
        create("stg") {
            dimension = "environment"
            applicationIdSuffix = ".stg"
            buildConfigField("String", "API_BASE_URL", "\"https://natueve-api-stg.natuportal.org\"")
            // 申し込みや説明などで開く Web のサイト
            buildConfigField("String", "WEB_BASE_URL", "\"https://natueve-web-stg.natuportal.org\"")
            buildConfigField("String", "SUPABASE_URL", "\"https://mxtjfurilkrewjdwslxl.supabase.co\"")
            buildConfigField(
                "String",
                "SUPABASE_PUBLISHABLE_KEY",
                stgSupabasePublishableKey.asBuildConfigString(),
            )
        }
        create("prod") {
            dimension = "environment"
            // 鍵が無いときは null で、prodRelease は未署名になる。prodDebug は debug の鍵が優先される
            signingConfig = signingConfigs.findByName("upload")
            buildConfigField("String", "API_BASE_URL", "\"https://natueve-api.natuportal.org\"")
            // 申し込みや説明などで開く Web のサイト
            buildConfigField("String", "WEB_BASE_URL", "\"https://natueve-web.natuportal.org\"")
            buildConfigField("String", "SUPABASE_URL", "\"https://tpszowxdhvthxyqorvwr.supabase.co\"")
            buildConfigField(
                "String",
                "SUPABASE_PUBLISHABLE_KEY",
                prodSupabasePublishableKey.asBuildConfigString(),
            )
        }
    }

    buildTypes {
        getByName("debug") {
            // Android Studio で最初に選ばれるのを devDebug にする
            isDefault = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
        }
    }

    lint {
        abortOnError = true
        lintConfig = rootProject.file("lint.xml")
    }
}

// 手元の接続先のアプリを配らないため、devRelease は作れないようにする
androidComponents {
    beforeVariants(
        selector()
            .withFlavor("environment" to "dev")
            .withBuildType("release"),
    ) { variantBuilder ->
        variantBuilder.enable = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

val validateProdReleaseSupabaseKey = tasks.register("validateProdReleaseSupabaseKey") {
    val isKeyPresent = prodSupabasePublishableKey.isNotBlank()
    inputs.property("supabaseProdPublishableKeyPresent", isKeyPresent)
    doLast {
        if (!isKeyPresent) {
            throw GradleException(
                "prodRelease build failed: supabase.prod.publishableKey is empty in local.properties. " +
                    "Set it in local.properties (see local.properties.example) or set the " +
                    "SUPABASE_PROD_PUBLISHABLE_KEY environment variable before building prodRelease.",
            )
        }
    }
}

// 一部だけ設定されたまま、気付かずに未署名の prodRelease を作らないようにする
val validateProdReleaseSigning = tasks.register("validateProdReleaseSigning") {
    val isPartial = isUploadSigningPartial
    val missingNames = missingUploadSigningEnvironment
    inputs.property("uploadSigningPartial", isPartial)
    inputs.property("missingUploadSigningEnvironment", missingNames)
    doLast {
        if (isPartial) {
            throw GradleException(
                "prodRelease build failed: upload key signing is only partially configured. " +
                    "Missing environment variables: ${missingNames.joinToString()}. " +
                    "Set all of them to sign prodRelease, or unset all of them to build it unsigned.",
            )
        }
    }
}

tasks.matching { it.name == "preProdReleaseBuild" }.configureEach {
    dependsOn(validateProdReleaseSupabaseKey, validateProdReleaseSigning)
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    // UI 層（ViewModel・UiState・画面ごとの ViewModel の破棄）。理由は ADR-0010
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    implementation(platform(libs.kotlinx.serialization.bom))
    implementation(libs.kotlinx.serialization.core)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    // 画像の読み込み（イベントの写真・主催者のアバター）。ディスクキャッシュは使わない。理由は ADR-0011
    implementation(platform(libs.coil.bom))
    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor3)
    implementation(platform(libs.ktor.bom))

    // ViewModel の単体テスト用
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.kotlin.test)
    testImplementation(platform(libs.kotlinx.coroutines.bom))
    testImplementation(libs.kotlinx.coroutines.test)
}
