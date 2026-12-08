plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val trenchrProxyUrl = (project.findProperty("TRENCHR_PROXY_URL") as String?)
    ?: "https://trenchr-gamma.vercel.app"

android {
    namespace = "sh.kakarot.trenchr"
    compileSdk = 37

    defaultConfig {
        applicationId = "sh.kakarot.trenchr"
        minSdk = 26
        targetSdk = 37
        versionCode = 8
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "PROXY_BASE_URL", "\"$trenchrProxyUrl\"")
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    signingConfigs {
        create("release") {
            val ksPath = (project.findProperty("TRENCHR_KEYSTORE_PATH") as String?)
                ?: System.getenv("TRENCHR_KEYSTORE_PATH")
            val ksPass = (project.findProperty("TRENCHR_KEYSTORE_PASSWORD") as String?)
                ?: System.getenv("TRENCHR_KEYSTORE_PASSWORD")
            val keyAliasVal = (project.findProperty("TRENCHR_KEY_ALIAS") as String?)
                ?: System.getenv("TRENCHR_KEY_ALIAS")
            val keyPassVal = (project.findProperty("TRENCHR_KEY_PASSWORD") as String?)
                ?: System.getenv("TRENCHR_KEY_PASSWORD")
            if (ksPath != null && file(ksPath).exists()) {
                storeFile = file(ksPath)
                storePassword = ksPass ?: ""
                keyAlias = keyAliasVal ?: "trenchr"
                keyPassword = keyPassVal ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            val relSigning = signingConfigs.getByName("release")
            if (relSigning.storeFile != null) {
                signingConfig = relSigning
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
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
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.coil.compose)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mwa.clientlib)
    implementation(libs.mwa.common)
    implementation(libs.multimult)
    implementation(libs.okhttp)
    implementation(libs.seeker.connect)
    implementation(libs.seeker.connect.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
