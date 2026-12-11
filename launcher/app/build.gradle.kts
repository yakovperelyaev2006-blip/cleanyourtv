import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.gathin.tvhome"
    compileSdk = 34

    defaultConfig {
        // Opt-in identity for firmware with a package-name HOME allowlist.
        // Xiaomi: docs/devices/xiaomi-mitv-aetp0-dofus.md (com.ts.launcher).
        // ColorOS TV: docs/devices/oppo-k9-55-oppocnm632.md (com.oneplus.tv.launcher2).
        applicationId = "com.gathin.tvhome"
        minSdk = 26
        targetSdk = 34
        versionCode = 400  // 4.0.0
        versionName = "4.0.0"
        // BOOT_LISTING=1 (build-and-install): builds BootListing enabled, for Hisense's Launch Management (#3304).
        manifestPlaceholders["bootListing"] = providers.gradleProperty("bootListing").getOrElse("false")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "keystore/release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS") ?: "release"
            keyPassword = System.getenv("KEY_PASSWORD")
            // Only configure if keystore exists
            val keystoreFile = file(System.getenv("KEYSTORE_PATH") ?: "keystore/release.jks")
            if (!keystoreFile.exists()) {
                println("WARNING: Keystore not found at $keystoreFile, release signing will be skipped")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            isShrinkResources = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Sideloaded over ADB, never published: sign with the debug key so it installs over a debug build.
            // For store builds, the release signing config is used.
            signingConfig = signingConfigs.getByName("release")
        }
    }

    flavorDimensions += "store"
    productFlavors {
        create("rustore") {
            dimension = "store"
            applicationId = "com.gathin.tvhome.rustore"
            versionNameSuffix = "-rustore"
        }
        create("googleplay") {
            dimension = "store"
            applicationId = "com.gathin.tvhome"
        }
        create("github") {
            dimension = "store"
            applicationId = "com.gathin.tvhome.github"
            versionNameSuffix = "-github"
        }
    }

    packagingOptions {
        resources {
            excludes += listOf(
                "kotlin/**",
                "META-INF/*.version",
                "META-INF/*.kotlin_module",
                "DebugProbesKt.bin"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-Xopt-in=kotlin.RequiresOptIn")
    }

    buildFeatures {
        viewBinding = true
    }

    // local.properties is a Java properties file, where a backslash is an escape.
    // Forward slashes work everywhere.
    val localProperties = java.util.Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localProperties.load(java.io.FileInputStream(localPropertiesFile))
    }
    val sdkDir = localProperties.getProperty("sdk.dir") ?: System.getenv("ANDROID_HOME")
    if (sdkDir != null) {
        println("Android SDK: $sdkDir")
    }
}

dependencies {
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.dynamicanimation:dynamicanimation:1.0.0")
    implementation("androidx.preference:preference:1.2.1")
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("androidx.leanback:leanback:1.2.0-alpha03")
    implementation("androidx.leanback:leanback-preference:1.2.0-alpha03")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("com.google.code.gson:gson:2.10.1")

    // Test only (never in the APK): plain JVM tests for the module card validators, src/test.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito:mockito-core:5.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}

tasks.withType<KotlinCompile> {
    kotlinOptions {
        freeCompilerArgs += "-Xopt-in=kotlin.RequiresOptIn"
    }
}

tasks.named("check") {
    dependsOn("lintDebug")
}