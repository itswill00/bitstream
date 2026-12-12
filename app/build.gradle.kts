import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val jvmTarget = JvmTarget.fromTarget(libs.versions.jvmTarget.get())

android {
    namespace = "com.bitstream.app"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.bitstream.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = (findProperty("bitstreamVersionCode") as String?)?.toInt()
            ?: libs.versions.versionCode.get().toInt()
        versionName = (findProperty("bitstreamVersion") as String?)
            ?: libs.versions.versionName.get()
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(jvmTarget.target)
        targetCompatibility = JavaVersion.toVersion(jvmTarget.target)
    }

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(libs.versions.jdkToolchain.get()))
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Drop the META-INF/version-control-info.textproto entry AGP embeds by
    // default. It leaks the git revision to anyone who unzips the APK and gives
    // Play Protect's heuristics an extra "instrumented build" signal.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // Test builds pass -PbitstreamUniversalOnly=true to produce a single universal
    // APK (one file, faster to upload); release builds keep the per-ABI variants.
    val universalOnly = (findProperty("bitstreamUniversalOnly") as String?)?.toBoolean() == true

    // One APK per ABI plus a universal APK, so 32-bit and 64-bit devices download
    // only what they need. build.sh renames/signs each output; the in-app updater
    // picks the asset matching Build.SUPPORTED_ABIS (falling back to universal).
    splits {
        abi {
            isEnable = !universalOnly
            reset()
            include("armeabi-v7a", "arm64-v8a")
            isUniversalApk = true
        }
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Background checks (new-episode notifications)
    implementation(libs.work.runtime.ktx)

    // Engine: CloudStream extension API (providers, extractors, http)
    implementation(project(":library"))
    implementation(libs.nicehttp)
    implementation(libs.okhttp.dnsoverhttps)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)

    // Player
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.common)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.exoplayer.dash)
    implementation(libs.media3.datasource.okhttp)
}