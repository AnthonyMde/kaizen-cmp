import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    // No `org.jetbrains.kotlin.android`: Kotlin is built into AGP 9.
}

// The release key, from the git-ignored `keystore.properties` at the repository root (`storeFile`
// relative to that root). Read lazily so a debug build configures without the file, and through
// `providers` so the configuration cache follows it.
val keystoreProperties: Provider<Map<String, String>> =
    providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties")).asText
        .map { text ->
            val properties = Properties().apply { load(text.reader()) }

            properties
                .stringPropertyNames()
                .associateWith(properties::getProperty)
        }
        .orElse(emptyMap())

fun getKeystoreProperty(name: String): String? = keystoreProperties.get()[name]?.takeIf(String::isNotBlank)

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

android {
    namespace = "com.makapp.kaizen"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.makapp.kaizen"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 7
        versionName = "1.4.1"
    }
    buildFeatures {
        buildConfig = true
    }
    lint {
        disable.add("NullSafeMutableLiveData")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        create("release") {
            keyAlias = getKeystoreProperty("keyAlias")
            keyPassword = getKeystoreProperty("keyPassword")
            storeFile = getKeystoreProperty("storeFile")?.let(rootProject::file)
            storePassword = getKeystoreProperty("storePassword")
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            manifestPlaceholders["usesClearTextTraffic"] = "false"
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "FULL" // Generates full native debug symbols
            }
        }

        getByName("debug") {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
            manifestPlaceholders["usesClearTextTraffic"] = "true"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// AGP packages an UNSIGNED bundle, without a word, when the signing config is left empty: fail
// before compiling instead.
tasks.named { it == "preReleaseBuild" }.configureEach {
    val missing = listOf("keyAlias", "keyPassword", "storeFile", "storePassword")
        .filter { getKeystoreProperty(it) == null }

    doFirst {
        check(missing.isEmpty()) { "Release signing needs ${missing.joinToString()} in keystore.properties." }
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.compose.runtime)
    implementation(libs.activity.compose)
    implementation(libs.core.splashscreen)
    implementation(libs.koin.android)
    debugImplementation(libs.compose.uiTooling)
}
