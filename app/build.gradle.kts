plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("cc.star0.wear.lib.cnwearoverlay") version "1.3.0"
}

android {
    namespace = "cc.star0.wear.dirtyfrag"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "cc.star0.wear.dirtyfrag"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        create("keystore") {
            storeFile = file(System.getenv("KEYSTORE_FILE")
                    ?: "keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "dirtyfrag"
            keyAlias = System.getenv("KEY_ALIAS") ?: "dirtyfrag"
            keyPassword = System.getenv("KEY_PASSWORD") ?: "dirtyfrag"
        }
    }

    buildTypes {
        debug {
            if (signingConfigs.getByName("keystore").storeFile?.exists() == true)
                signingConfig = signingConfigs.getByName("keystore")
        }
        release {
            signingConfig = signingConfigs.getByName("keystore")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    androidComponents {
        onVariants { variant ->
            variant.outputs.forEach { output ->
                output.outputFileName.set("WearDirtyFrag.apk")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    lint {
        checkReleaseBuilds = false
    }

    buildFeatures {
        viewBinding = false
        buildConfig = true
        compose = true
    }

    sourceSets {
        getByName("main") {
            jniLibs.setSrcDirs(emptyList<String>())
        }
    }

    externalNativeBuild {
        cmake {
            path("src/main/jniLibs/CMakeLists.txt")
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)

    implementation(libs.material.color.utilities)
    implementation(libs.zxing.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.navigation3)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.wear.compose.ui.tooling)
}
