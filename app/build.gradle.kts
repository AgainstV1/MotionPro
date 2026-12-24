plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.motionpro"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.motionpro"
        minSdk = 26
        targetSdk = 34
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // One fixed personal key so every CI build installs straight over the previous APK.
    signingConfigs {
        create("motionpro") {
            storeFile = rootProject.file("signing/motionpro-release.p12")
            storePassword = "motionpro-release-key"
            keyAlias = "motionpro"
            keyPassword = "motionpro-release-key"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("motionpro")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Non-debuggable build for real-world smooth 90/120Hz Compose performance.
        create("fast") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("motionpro")
            applicationIdSuffix = ".fast"
            matchingFallbacks += "release"
        }
    }

    applicationVariants.all {
        val variantName = name
        outputs.all {
            val out = this as? com.android.build.gradle.internal.api.BaseVariantOutputImpl
            out?.outputFileName = if (variantName == "debug") "MotionPro.apk" else "MotionPro-$variantName.apk"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
