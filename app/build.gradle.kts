import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Optional release signing: create keystore.properties (storeFile, storePassword, keyAlias, keyPassword)
// in the project root. Without it, release builds are signed with the debug key for device testing only.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.ngstudio.lanternleap"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ngstudio.lanternleap"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Debug: tapping a locked level offers a simulated rewarded ad that unlocks it.
            buildConfigField("boolean", "ADS_UNLOCK_ENABLED", "true")
            buildConfigField("boolean", "DEBUG_TOOLS", "true")
            // Godot ships native engine libraries; debug installs only need the test phone's ABI
            ndk { abiFilters += listOf("arm64-v8a") }
        }
        release {
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            // Release: flip ADS_UNLOCK_ENABLED to true once a real RewardedAds provider (AdMob) is wired in.
            buildConfigField("boolean", "ADS_UNLOCK_ENABLED", "false")
            buildConfigField("boolean", "DEBUG_TOOLS", "false")
            signingConfig = if (keystoreProps.isNotEmpty()) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    buildTypes {
        // QA: release-optimised (R8, not debuggable) but with debug tools, for on-device performance testing.
        create("qa") {
            initWith(getByName("release"))
            buildConfigField("boolean", "ADS_UNLOCK_ENABLED", "true")
            buildConfigField("boolean", "DEBUG_TOOLS", "true")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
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
    androidResources {
        noCompress += listOf("webp", "bin", "pck")
        // Godot's exported project keeps its caches under ".godot/", so dot-folders must be packaged
        ignoreAssetsPattern = "!.svn:!.git:!.gitignore:!.ds_store:!*.scc:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~"
    }
    // Godot rendering layer, exported by tools/godot/build_pck.sh (res:// = APK assets root)
    sourceSets.getByName("main").assets.directories += "godot-assets"
    testOptions {
        unitTests.all { test ->
            test.maxHeapSize = "2g"
            test.testLogging.showStandardStreams = true
            for (key in listOf("dump.level", "dump.attempt", "dump.from", "levels.from", "levels.to", "preview.levels", "preview.fur", "preview.hat", "preview.frames", "preview.every", "preview.pet", "preview.weapon", "preview.fire", "preview.bonus")) {
                providers.systemProperty(key).orNull?.let { test.systemProperty(key, it) }
            }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.fragment)
    implementation(libs.godot)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.messaging)
    implementation(libs.play.app.update)
    implementation(libs.play.app.update.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
