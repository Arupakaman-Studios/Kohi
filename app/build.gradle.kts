import com.android.build.api.dsl.ApkSigningConfig
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Release signing details live outside git. Without this file release builds are left unsigned.
val secureProperties = Properties().apply {
    val file = rootProject.file("secure.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun ApkSigningConfig.fromSecureProperties(storeFileKey: String) {
    fun required(key: String) =
        secureProperties.getProperty(key) ?: error("secure.properties has no \"$key\"")

    storeFile = file(required(storeFileKey))
    storePassword = required("storePassword")
    keyAlias = required("keyAlias")
    keyPassword = required("keyPassword")
}

android {
    namespace = "com.arupakaman.kohi"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.arupakaman.kohi"
        minSdk = 24
        targetSdk = 37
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
            manifestPlaceholders["appLabel"] = "Kohi"
            signingConfig = signingConfigs.findByName("releaseGPlay")
        }
        create("proGPlay") {
            applicationId = "com.arupakaman.kohi.donate"
            dimension = "variant"
            buildConfigField("boolean", "isFDroid", "false")
            buildConfigField("boolean", "isAdsOn", "false")
            manifestPlaceholders["appLabel"] = "Kohi Pro"
            signingConfig = signingConfigs.findByName("releaseProGPlay")
        }
        create("noGPlay") {
            dimension = "variant"
            buildConfigField("boolean", "isFDroid", "true")
            buildConfigField("boolean", "isAdsOn", "false")
            manifestPlaceholders["appLabel"] = "Kohi"
        }
    }

    // Code shared by several flavours: gplay = Firebase and Play services, ads / noAds = with and without AdMob.
    sourceSets {
        getByName("withGPlay") { kotlin.directories += listOf("src/gplay/java", "src/ads/java") }
        getByName("proGPlay") { kotlin.directories += listOf("src/gplay/java", "src/noAds/java") }
        getByName("noGPlay") { kotlin.directories += "src/noAds/java" }
    }

    // F-Droid rejects APKs that carry Google's encrypted dependency list.
    dependenciesInfo {
        includeInApk = false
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

androidComponents {
    onVariants(selector().withFlavor("variant" to "withGPlay")) {
        it.sources.manifests.addStaticManifestFile("src/gplay/AndroidManifest.xml")
    }
    onVariants(selector().withFlavor("variant" to "proGPlay")) {
        it.sources.manifests.addStaticManifestFile("src/gplay/AndroidManifest.xml")
    }
}

// The F-Droid flavour must build without google-services.json and without Google plugins touching it.
tasks.configureEach {
    if (name.contains("NoGPlay") && (name.contains("GoogleServices") || name.contains("Crashlytics"))) {
        enabled = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.core)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    // Google Play flavours
    for (flavour in listOf("withGPlay", "proGPlay")) {
        val configuration = "${flavour}Implementation"
        configuration(platform(libs.firebase.bom))
        configuration(libs.firebase.crashlytics)
        configuration(libs.firebase.messaging)
        configuration(libs.play.review)
        configuration(libs.play.app.update)
    }
    "withGPlayImplementation"(libs.firebase.analytics)
    "withGPlayImplementation"(libs.play.services.ads)
    constraints {
        "withGPlayImplementation"(libs.androidx.work.runtime) {
            because("the ads SDK asks for 2.7.0, which crashes on launch once shrunk by R8")
        }
    }
    "withGPlayImplementation"(libs.user.messaging.platform)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso)
}
