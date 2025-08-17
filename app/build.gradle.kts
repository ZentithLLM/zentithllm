plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.google.firebase.firebase.perf)
    alias(libs.plugins.google.firebase.crashlytics)
}

android {
    namespace = "in.nishantapps.zentithllmai"
    compileSdk = 36

    defaultConfig {
        applicationId = "in.nishantapps.zentithllmai"
        minSdk = 29
        targetSdk = 36
        versionCode = 11
        versionName = "2.0.1-stable-release"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Optimize for better performance
        vectorDrawables.useSupportLibrary = true
        multiDexEnabled = true // Since minSdk is 26, native multidex is supported
        
        // Startup optimization
        manifestPlaceholders["enableColdStartup"] = true
        
        // ProGuard optimization for release builds
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }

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
            // Enable startup tracing in debug
            manifestPlaceholders["enableStartupTracing"] = true
        }
        
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            isProfileable = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            
            // Additional optimizations for release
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
                
                // Optimize native libraries
                jniLibs {
                    useLegacyPackaging = false
                }
            }
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        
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
    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation")
        checkReleaseBuilds = false
        abortOnError = false
        // Optimize lint performance
        baseline = file("lint-baseline.xml")
        checkDependencies = false
    }
    
    // Build features optimization
    buildFeatures {
        buildConfig = true
        viewBinding = false
        dataBinding = false
        renderScript = false
        aidl = false
        shaders = false
        // Disable unused ML model binding
        mlModelBinding = false
    }
    
    // Optimize compilation
    
    // Dex optimization
    dexOptions {
        preDexLibraries = true
        maxProcessCount = 8
        javaMaxHeapSize = "4g"
    }
}

dependencies {
    // Core libraries with explicit versions for better optimization
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.config)
    implementation(libs.cardview)
    implementation(libs.recyclerview)
    implementation(libs.firebase.crashlytics)

    // Core library desugaring for better performance
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")
    
    // Firebase - only include what you need
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.database)
    
    // Navigation
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    
    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    
    // MediaPipe for LLM inference
    implementation("com.google.mediapipe:tasks-genai:0.10.25")
    
    // Image loading - Picasso for efficient image handling
    implementation("com.squareup.picasso:picasso:2.71828")
    
    // GIF support
    implementation("pl.droidsonroids.gif:android-gif-drawable:1.2.29")
    
    // JSON parsing
    implementation("com.google.code.gson:gson:2.13.1")
    
    // Networking - OkHttp for efficient HTTP requests
    implementation("com.squareup.okhttp3:okhttp:5.0.0")
    
    // Markdown rendering
    implementation("io.noties.markwon:core:4.6.2")
    
    // App updates
    implementation("com.google.android.play:app-update:2.1.0")
    
    // Material Design components
    implementation("com.google.android.material:material:1.14.0-alpha02")
    
    // Startup optimization - Enhanced
    implementation("androidx.startup:startup-runtime:1.1.1")
    implementation("androidx.tracing:tracing:1.2.0")
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    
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