import com.android.build.api.dsl.ApkSigningConfig
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Release signing details live outside git. Without this file release builds are left unsigned.
val secureProperties = Properties().apply {
    val file = rootProject.file("secure.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun ApkSigningConfig.fromSecureProperties(storeFileKey: String) {
    storeFile = file(secureProperties.getProperty(storeFileKey))
    storePassword = secureProperties.getProperty("storePassword")
    keyAlias = secureProperties.getProperty("keyAlias")
    keyPassword = secureProperties.getProperty("keyPassword")
}

android {
    namespace = "com.arupakaman.kohi"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.arupakaman.kohi"
        minSdk = 24
        // Raised to 37 together with the service type, back handling and edge-to-edge changes it requires.
        targetSdk = 31
        versionCode = 9
        versionName = "1.0.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("kohi_debug_android.keystore")
        }
        if (!secureProperties.isEmpty) {
            create("releaseGPlay") { fromSecureProperties("storeFilePathFree") }
            create("releaseProGPlay") { fromSecureProperties("storeFilePathPro") }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["appLabel"] = "Kohi"
            // Signing is set per flavour below.
        }
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            manifestPlaceholders["appLabel"] = "Kohi Dev"
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    flavorDimensions += "variant"
    productFlavors {
        create("withGPlay") {
            dimension = "variant"
            buildConfigField("boolean", "isFDroid", "false")
            buildConfigField("boolean", "isAdsOn", "true")
            signingConfig = signingConfigs.findByName("releaseGPlay")
        }
        create("proGPlay") {
            applicationId = "com.arupakaman.kohi.donate"
            dimension = "variant"
            buildConfigField("boolean", "isFDroid", "false")
            buildConfigField("boolean", "isAdsOn", "false")
            signingConfig = signingConfigs.findByName("releaseProGPlay")
        }
        create("noGPlay") {
            dimension = "variant"
            buildConfigField("boolean", "isFDroid", "true")
            buildConfigField("boolean", "isAdsOn", "false")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.localbroadcastmanager)
    implementation(libs.material)

    // Google Play flavours
    for (flavour in listOf("withGPlay", "proGPlay")) {
        val configuration = "${flavour}Implementation"
        configuration(platform(libs.firebase.bom))
        configuration(libs.firebase.analytics)
        configuration(libs.firebase.crashlytics)
        configuration(libs.firebase.messaging)
        configuration(libs.play.review)
        configuration(libs.play.app.update)
    }
    "withGPlayImplementation"(libs.play.services.ads)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso)
}
