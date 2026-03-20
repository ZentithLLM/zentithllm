plugins {
    alias(libs.plugins.android.dynamic.feature)
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "in.nishantapps.nexusllm"
    compileSdk {
        version = release(36)
    }
    defaultConfig {
        minSdk = 30
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            packaging {
                resources {
                    excludes += "META-INF/androidx.datastore_datastore-preferences.version"
                    excludes += "META-INF/androidx.datastore_datastore.version"
                }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = false
    }
    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14" // use latest stable
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(libs.core.ktx)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(project(":app"))
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.config)
    implementation(libs.cardview)
    implementation(libs.firebase.messaging)
    implementation(libs.recyclerview)
    implementation(libs.play.services.tflite.java)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.j2objc.annotations)
    implementation("com.google.ai.edge.litertlm:litertlm-android:latest.release")
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar"))))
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
    implementation(libs.tasks.genai)
    implementation(libs.android.gif.drawable)
    implementation(libs.gson)
    implementation(libs.okhttp)
    implementation(libs.okio)
    implementation(libs.core)
    implementation(libs.markwon.ext.tables)
    implementation(libs.markwon.syntax.highlight)
    implementation(libs.markwon.html)
    implementation(libs.markwon.linkify)
    implementation("androidx.activity:activity-compose:1.9.0")

    // Compose BOM (recommended)
    implementation(platform("androidx.compose:compose-bom:2024.04.01"))

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material-icons-extended")

    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation(libs.prism4j) {
        exclude(group = "org.jetbrains", module = "annotations-java5")
    }
    annotationProcessor(libs.noties.prism4j.bundler)
    implementation(libs.play.app.update)
    implementation("com.google.android.material:material:1.13.0")
    implementation(libs.startup.runtime)
    implementation(libs.profileinstaller)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation("com.google.android.gms:play-services-tflite-java:16.4.0")
    implementation(libs.gms.play.services.tflite.support)
    implementation(libs.lingua)
    implementation("com.google.android.play:feature-delivery:2.1.0")
    implementation(libs.billing)
    implementation(libs.jsoup)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
}