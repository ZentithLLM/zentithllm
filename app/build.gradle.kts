plugins {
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
        versionCode = 19
        versionName = "3.0.0.0.100"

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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }

    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation")
        checkReleaseBuilds = false
        abortOnError = false
        baseline = file("lint-baseline.xml")
        checkDependencies = false
    }

    buildFeatures {
        buildConfig = true
        viewBinding = false
        dataBinding = false
        renderScript = false
        aidl = false
        shaders = false
        mlModelBinding = false
    }

    dexOptions {
        preDexLibraries = true
        maxProcessCount = 8
        javaMaxHeapSize = "4g"
    }

    dynamicFeatures += setOf(":llama_feature")
}

dependencies {


    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.config)
    implementation(libs.cardview)
    implementation(libs.firebase.messaging)
    implementation(libs.recyclerview)
    implementation(libs.play.services.tflite.java)

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("com.google.j2objc:j2objc-annotations:3.1")

    implementation(libs.firebase.analytics) {
        exclude(group = "com.google.protobuf", module = "protobuf-javalite")
    }
    implementation(libs.firebase.firestore) {
        exclude(group = "com.google.protobuf", module = "protobuf-javalite")
    }
    implementation(libs.firebase.perf) {
        exclude(group = "com.google.protobuf", module = "protobuf-javalite")
    }
    implementation(libs.firebase.database) {
        exclude(group = "com.google.protobuf", module = "protobuf-javalite")
    }

    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    implementation("com.google.mediapipe:tasks-genai:0.10.29")
    implementation("com.squareup.picasso:picasso:2.71828")
    implementation("pl.droidsonroids.gif:android-gif-drawable:1.2.29")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("com.squareup.okhttp3:okhttp:5.2.0")

    implementation("io.noties.markwon:core:4.6.2")
    implementation("io.noties.markwon:ext-tables:4.6.2")
    implementation("io.noties.markwon:syntax-highlight:4.6.2")
    implementation("io.noties.markwon:html:4.6.2")
    implementation("io.noties.markwon:linkify:4.6.2")
    implementation("io.noties:prism4j:2.0.0")
    annotationProcessor("io.noties:prism4j-bundler:2.0.0")

    implementation("com.google.android.play:app-update:2.1.0")
    implementation("com.google.android.material:material:1.13.0")
    implementation("androidx.startup:startup-runtime:1.2.0")
    implementation("androidx.tracing:tracing:1.3.0")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.concurrent:concurrent-futures:1.3.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.9.4")
    implementation("androidx.lifecycle:lifecycle-livedata:2.9.4")

    implementation(files("libs/glyph_sdk.jar"))

    implementation("com.google.android.gms:play-services-tflite-java:16.4.0")
    implementation("com.google.android.gms:play-services-tflite-support:16.4.0")
    implementation("com.github.pemistahl:lingua:1.2.2")
    implementation("com.google.android.play:feature-delivery:2.1.0")
    implementation("com.android.billingclient:billing:8.0.0")
    implementation("org.jsoup:jsoup:1.16.1")
}

configurations.all {
    exclude(group = "org.jetbrains", module = "annotations-java5")

    resolutionStrategy {
        force("org.jetbrains:annotations:23.0.0")
    }
}
