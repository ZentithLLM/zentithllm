plugins {
    alias(libs.plugins.android.dynamic.feature)
    alias(libs.plugins.compose.compiler)
}
android {
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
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
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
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
    implementation(libs.security.crypto)
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.11.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
