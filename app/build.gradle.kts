plugins {
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.google.firebase.firebase.perf)
}

android {
    namespace = "in.nishantapps.zentithllmai"
    compileSdk = 36

    defaultConfig {
        applicationId = "in.nishantapps.zentithllmai"
        minSdk = 29
        targetSdk = 36
        versionCode = 21
        versionName = "3.0.0.0.300"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables.useSupportLibrary = true
        multiDexEnabled = true

        manifestPlaceholders["enableColdStartup"] = true

        // ProGuard/R8 configuration disabled to prevent code minification.
        // proguardFiles(
        //     getDefaultProguardFile("proguard-android-optimize.txt"),
        //     "proguard-obf-a1b2c3.pro",
        //     "proguard-keep-x9y8z7.pro",
        //     "proguard-libs-q7w6e5.pro",
        //     "proguard-models-m3n4b5.pro",
        //     "proguard-adv-u8v7t6.pro"
        // )

        ndk {
            abiFilters += setOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }

        externalNativeBuild {
            cmake {
                arguments += "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,-z,max-page-size=16384"
                arguments += "-DCMAKE_EXE_LINKER_FLAGS=-Wl,-z,max-page-size=16384"
                arguments += "-DCMAKE_MODULE_LINKER_FLAGS=-Wl,-z,max-page-size=16384"
            }
        }
    }

    /* ---------------- SIGNING (CI SAFE) ---------------- */

//    signingConfigs {
//        create("release") {
//            storeFile = file(
//                System.getenv("KEYSTORE_FILE")
//                    ?: throw GradleException("KEYSTORE_FILE not set")
//            )
//            storePassword = System.getenv("KEYSTORE_PASSWORD")
//                ?: throw GradleException("KEYSTORE_PASSWORD not set")
//            keyAlias = System.getenv("KEY_ALIAS")
//                ?: throw GradleException("KEY_ALIAS not set")
//            keyPassword = System.getenv("KEY_PASSWORD")
//                ?: throw GradleException("KEY_PASSWORD not set")
//        }
//    }

    sourceSets {
        getByName("main") {
            java.srcDirs("src/main/java")
            resources.srcDirs("src/main/resources")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = true
            versionNameSuffix = "-debug"
            manifestPlaceholders["enableStartupTracing"] = true
            matchingFallbacks += listOf("release")
        }

        release {
            isDebuggable = false
            isProfileable = true
            // Explicitly disable code minification and resource shrinking for release builds
            isMinifyEnabled = false
            isShrinkResources = false

//            signingConfig = signingConfigs.getByName("release")

            // ProGuard/R8 files intentionally commented out to keep minification off.
//            proguardFiles(
//                getDefaultProguardFile("proguard-android-optimize.txt"),
//                "proguard-rules.pro"
//            )

            packaging {
                resources {
                    excludes += listOf(
                        "/META-INF/{AL2.0,LGPL2.1}",
                        "/META-INF/DEPENDENCIES",
                        "/META-INF/LICENSE",
                        "/META-INF/LICENSE.txt",
                        "/META-INF/license.txt",
                        "/META-INF/NOTICE",
                        "/META-INF/NOTICE.txt",
                        "/META-INF/notice.txt",
                        "/META-INF/ASL2.0",
                        "/META-INF/*.kotlin_module"
                    )
                    pickFirsts += listOf(
                        "META-INF/androidx.datastore_datastore-preferences.version",
                        "META-INF/androidx.datastore_datastore.version",
                        "META-INF/{AL2.0,LGPL2.1}"
                    )
                }
                jniLibs {
                    useLegacyPackaging = false
                    pickFirsts += listOf(
                        "**/lib/**/*.so",
                        "**/libllama*.so",
                        "**/libc++_shared.so"
                    )
                }
            }
        }
    }

    /* ---------------- FLAVORS ---------------- */

//    flavorDimensions += "env"
//
//    productFlavors {
//        create("beta") {
//            dimension = "env"
//            applicationIdSuffix = ".beta"
//            versionNameSuffix = "-beta"
//        }
//
//        create("prod") {
//            dimension = "env"
//        }
//    }

    compileOptions {
    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeCompiler.get()
    }
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = false
    }

    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation")
        checkReleaseBuilds = false
        abortOnError = false
        baseline = file("lint-baseline.xml")
        checkDependencies = false
    }

    buildFeatures {
        compose = true
        buildConfig = true
        viewBinding = false
        dataBinding = false
        renderScript = false
        aidl = false
        shaders = false
        mlModelBinding = false
    }

// dexOptions block removed as it is obsolete
    dynamicFeatures += setOf(":NexusLLM")
}

dependencies {
    implementation(platform(libs.compose.bom))

    implementation(libs.compose.ui)

    implementation(libs.compose.ui.graphics)

    implementation(libs.compose.ui.tooling.preview)

    implementation(libs.compose.material3)

    implementation(libs.activity.compose)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(platform(libs.firebase.bom))
    implementation("com.google.firebase:firebase-config")
    implementation(libs.cardview)
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-perf")
    implementation(libs.firebase.firestore) {
        exclude(group = "com.google.protobuf", module = "protobuf-javalite")
    }
    implementation(libs.recyclerview)
    implementation(libs.play.services.tflite.java)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    implementation("com.google.android.play:feature-delivery:2.1.0")
    implementation("com.google.guava:guava:32.1.3-android")
    implementation(libs.tracing)
    implementation(libs.j2objc.annotations)
    implementation(libs.okio)
}
