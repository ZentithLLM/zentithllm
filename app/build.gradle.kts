plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.google.firebase.firebase.perf)
}

android {
    namespace = "in.nishantapps.zentithllmai"
    compileSdk = 36

<<<<<<< HEAD

=======
>>>>>>> origin/master
    defaultConfig {
        applicationId = "in.nishantapps.zentithllmai"
        minSdk = 29
        targetSdk = 36
        versionCode = 13
        versionName = "2.0.3-stable-release"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
<<<<<<< HEAD

        vectorDrawables.useSupportLibrary = true
        multiDexEnabled = true

        manifestPlaceholders["enableColdStartup"] = true

=======
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Optimize for better performance
        vectorDrawables.useSupportLibrary = true
        multiDexEnabled = true // Since minSdk is 26, native multidex is supported

        // Startup optimization
        manifestPlaceholders["enableColdStartup"] = true

        // ProGuard optimization for release builds
>>>>>>> origin/master
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
<<<<<<< HEAD

        ndk {
            abiFilters += setOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
        
        // 16KB page size alignment for native libraries
        externalNativeBuild {
            cmake {
                arguments += "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,-z,max-page-size=16384"
                arguments += "-DCMAKE_EXE_LINKER_FLAGS=-Wl,-z,max-page-size=16384"
                arguments += "-DCMAKE_MODULE_LINKER_FLAGS=-Wl,-z,max-page-size=16384"
            }
        }
    }


=======
    }

>>>>>>> origin/master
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
<<<<<<< HEAD
=======
            // Enable startup tracing in debug
>>>>>>> origin/master
            manifestPlaceholders["enableStartupTracing"] = true
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
<<<<<<< HEAD
=======

            // Startup optimizations for release
>>>>>>> origin/master
            isProfileable = true

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

<<<<<<< HEAD
=======
            // Additional optimizations for release
>>>>>>> origin/master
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
<<<<<<< HEAD
                jniLibs {
                    useLegacyPackaging = false
                    // Ensure 16KB alignment for all native libraries
                    pickFirsts += listOf(
                        "**/lib/**/*.so",
                        "**/libllama*.so",
                        "**/libc++_shared.so"
                    )
=======

                // Optimize native libraries
                jniLibs {
                    useLegacyPackaging = false
>>>>>>> origin/master
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
<<<<<<< HEAD
        isCoreLibraryDesugaringEnabled = true
    }

=======

        // Enable incremental compilation
        isCoreLibraryDesugaringEnabled = true
    }

    // Bundle optimization
    bundle {
        language {
            enableSplit = true
        }
        density {
            enableSplit = true
        }
        abi {
            enableSplit = true
        }

        // Enable code transparency
        codeTransparency {
            signing {
                // Add your signing config here if available
            }
        }
    }

    // Lint optimizations
>>>>>>> origin/master
    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation")
        checkReleaseBuilds = false
        abortOnError = false
<<<<<<< HEAD
=======
        // Optimize lint performance
>>>>>>> origin/master
        baseline = file("lint-baseline.xml")
        checkDependencies = false
    }

<<<<<<< HEAD
=======
    // Build features optimization
>>>>>>> origin/master
    buildFeatures {
        buildConfig = true
        viewBinding = false
        dataBinding = false
        renderScript = false
        aidl = false
        shaders = false
<<<<<<< HEAD
        mlModelBinding = false
    }

=======
        // Disable unused ML model binding
        mlModelBinding = false
    }

    // Optimize compilation

    // Dex optimization
>>>>>>> origin/master
    dexOptions {
        preDexLibraries = true
        maxProcessCount = 8
        javaMaxHeapSize = "4g"
    }
}

dependencies {
<<<<<<< HEAD
    // Llama module
    implementation(project(":llama"))
    
    // Core libraries
=======
    // Core libraries with explicit versions for better optimization
>>>>>>> origin/master
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.config)
    implementation(libs.cardview)
    implementation(libs.firebase.messaging)
    implementation(libs.recyclerview)
<<<<<<< HEAD
    implementation(libs.play.services.tflite.java)

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // Firebase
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
=======

    // Core library desugaring for better performance
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // Firebase - only include what you need
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.database)
>>>>>>> origin/master

    // Navigation
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // MediaPipe for LLM inference
<<<<<<< HEAD
    implementation("com.google.mediapipe:tasks-genai:0.10.29")

    // Force protobuf-java (no javalite)

    // Image loading
=======
    implementation("com.google.mediapipe:tasks-genai:0.10.27")
    implementation("com.google.mediapipe:tasks-vision-image-generator:0.10.26")
    // Image loading - Picasso for efficient image handling
>>>>>>> origin/master
    implementation("com.squareup.picasso:picasso:2.71828")

    // GIF support
    implementation("pl.droidsonroids.gif:android-gif-drawable:1.2.29")

    // JSON parsing
    implementation("com.google.code.gson:gson:2.13.1")

<<<<<<< HEAD
    // Networking
=======
    // Networking - OkHttp for efficient HTTP requests
>>>>>>> origin/master
    implementation("com.squareup.okhttp3:okhttp:5.0.0")

    // Markdown rendering
    implementation("io.noties.markwon:core:4.6.2")

    // App updates
    implementation("com.google.android.play:app-update:2.1.0")

<<<<<<< HEAD
    // Material Design
    implementation("com.google.android.material:material:1.14.0-alpha02")

    // Startup optimization
=======
    // Material Design components
    implementation("com.google.android.material:material:1.14.0-alpha02")

    // Startup optimization - Enhanced
>>>>>>> origin/master
    implementation("androidx.startup:startup-runtime:1.1.1")
    implementation("androidx.tracing:tracing:1.2.0")
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")

<<<<<<< HEAD
    // Futures
    implementation("androidx.concurrent:concurrent-futures:1.1.0")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.7")

    // Local jars
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    implementation("com.google.android.gms:play-services-tflite-java:16.4.0")
    implementation("com.google.android.gms:play-services-tflite-support:16.4.0")
}

// ---- resolutionStrategy to kill protobuf conflicts ----
=======
    // Concurrent futures
    implementation("androidx.concurrent:concurrent-futures:1.1.0")

    // Lifecycle optimizations
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.7")

    // Local JAR files
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    implementation("com.google.android.gms:play-services-tflite-java:16.1.0")
    implementation("com.google.android.gms:play-services-tflite-support:16.1.0")
}
>>>>>>> origin/master
