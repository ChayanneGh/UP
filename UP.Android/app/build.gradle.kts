plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.up.android"
    compileSdk {
        version = release(37)
    }

    val productionBaseUrl =
        "https://upapi20261128171959-g3fufbd3fnbuakee.mexicocentral-01.azurewebsites.net/"

    defaultConfig {
        applicationId = "com.up.android"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "PRODUCTION_BASE_URL", "\"$productionBaseUrl\"")
    }

    buildTypes {
        debug {
            val configuredDebugUrl = (project.findProperty("debugApiBaseUrl") as String?)
                ?: (project.findProperty("apiBaseUrl") as String?)
                ?: productionBaseUrl
            val normalizedDebugUrl =
                if (configuredDebugUrl.endsWith("/")) configuredDebugUrl else "$configuredDebugUrl/"
            buildConfigField("String", "BASE_URL", "\"$normalizedDebugUrl\"")
        }
        release {
            val configuredReleaseUrl = (project.findProperty("releaseApiBaseUrl") as String?)
                ?: (project.findProperty("apiBaseUrl") as String?)
                ?: productionBaseUrl
            val normalizedReleaseUrl =
                if (configuredReleaseUrl.endsWith("/")) configuredReleaseUrl else "$configuredReleaseUrl/"
            require(normalizedReleaseUrl.startsWith("https://")) {
                "Release BASE_URL debe usar HTTPS: $normalizedReleaseUrl"
            }
            buildConfigField("String", "BASE_URL", "\"$normalizedReleaseUrl\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}