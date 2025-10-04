plugins {
    alias(libs.plugins.android.dynamic.feature)
}

android {
    namespace = "in.nishantapps.nothinggylph"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // Remove deepLinks block completely if you don't use it
    // or comment it out to avoid the __applicationId__ issue
    // deepLinks { }
}

dependencies {
    implementation(files("libs/gylph_sdk.jar"))
    // DON'T add: implementation(project(":app"))

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
