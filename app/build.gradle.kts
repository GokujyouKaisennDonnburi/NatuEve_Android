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

fun String.asBuildConfigString(): String = "\"" +
    replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r") +
    "\""

val stgSupabasePublishableKey = localProperty("supabase.stg.publishableKey")
val prodSupabasePublishableKey = localProperty("supabase.prod.publishableKey")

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

    flavorDimensions += "environment"
    productFlavors {
        create("stg") {
            dimension = "environment"
            applicationIdSuffix = ".stg"
            buildConfigField("String", "API_BASE_URL", "\"https://natueve-api-stg.natuportal.org\"")
            // 申し込みで開く Web のサイト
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
            buildConfigField("String", "API_BASE_URL", "\"https://natueve-api.natuportal.org\"")
            // 申し込みで開く Web のサイト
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
                    "Set it in local.properties (see local.properties.example) before building prodRelease.",
            )
        }
    }
}

tasks.matching { it.name == "preProdReleaseBuild" }.configureEach {
    dependsOn(validateProdReleaseSupabaseKey)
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
