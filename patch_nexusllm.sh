#!/bin/bash
FILE="NexusLLM/build.gradle.kts"
sed -i 's/alias(libs.plugins.android.dynamic.feature)/alias(libs.plugins.android.dynamic.feature)\n    alias(libs.plugins.compose.compiler)/g' "$FILE"

sed -i '/android {/a \    buildFeatures {\n        compose = true\n    }\n    composeOptions {\n        kotlinCompilerExtensionVersion = "1.5.14"\n    }' "$FILE"

cat << 'INNER_EOF' >> "$FILE"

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
INNER_EOF
