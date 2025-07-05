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
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        // Optimize for better performance
        vectorDrawables.useSupportLibrary = true
        multiDexEnabled = false // Since minSdk is 26, native multidex is supported
        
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
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            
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
            }
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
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
    }
    
    // Lint optimizations
    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation")
        checkReleaseBuilds = false
        abortOnError = false
    }
    
    // Build features optimization
    buildFeatures {
        buildConfig = true
        viewBinding = false
        dataBinding = false
        renderScript = false
        aidl = false
        shaders = false
    }
}

dependencies {
    // Core libraries with explicit versions for better optimization
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    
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
    
    // Startup optimization
    implementation("androidx.startup:startup-runtime:1.1.1")
    
    // Concurrent futures
    implementation("androidx.concurrent:concurrent-futures:1.1.0")
    
    // Local JAR files
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
}