val runNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
val releaseVersion = System.getenv("APP_RELEASE_VERSION")
    ?.takeIf { it.matches(Regex("v\\d+\\.\\d+\\.\\d+")) }
    ?.removePrefix("v")
    ?: System.getenv("GITHUB_REF_NAME")
        ?.takeIf { System.getenv("GITHUB_REF_TYPE") == "tag" && it.matches(Regex("v\\d+\\.\\d+\\.\\d+")) }
        ?.removePrefix("v")
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.keyshbt.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.keyshbt.app"
        minSdk = 26
        targetSdk = 35
        versionCode = runNumber
        versionName = releaseVersion ?: "1.0.0-b$runNumber"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17", "-O3", "-ffast-math")
                arguments += listOf("-DANDROID_STL=c++_shared", "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON")
            }
        }
    }

    signingConfigs {
        create("stageKey") {
            val ksPath = System.getenv("KEYSTORE_PATH")
            val resolvedFile = when {
                !ksPath.isNullOrBlank() -> file(ksPath)
                file("stage-keystore.jks").exists() -> file("stage-keystore.jks")
                else -> null
            }
            if (resolvedFile != null) {
                storeFile = resolvedFile
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("KEY_ALIAS") ?: ""
                keyPassword = System.getenv("KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("stageKey")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            val stageCfg = signingConfigs.findByName("stageKey")
            if (stageCfg?.storeFile != null) {
                signingConfig = stageCfg
            }
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        prefab = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.google.android.material:material:1.12.0")
    implementation("com.google.oboe:oboe:1.9.0")
    testImplementation("junit:junit:4.13.2")
}
