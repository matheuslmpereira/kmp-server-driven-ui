plugins { id("com.android.application"); kotlin("android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace="dev.poc.sdui.app"; compileSdk=36
    defaultConfig { applicationId="dev.poc.sdui.app"; minSdk=26; targetSdk=36; versionCode=1; versionName="1.0"; testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner" }
    buildFeatures { compose=true }
    compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation(project(":shared")); implementation(project(":android-navigation")); implementation(project(":android-viewbuilder-v1")); implementation(project(":android-viewbuilder-v2"))
    implementation(platform("androidx.compose:compose-bom:2025.10.01")); implementation("androidx.activity:activity-compose:1.11.0"); implementation("androidx.compose.ui:ui"); implementation("androidx.compose.material3:material3"); implementation("androidx.navigation:navigation-compose:2.9.5"); implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    testImplementation(kotlin("test")); testImplementation("junit:junit:4.13.2"); testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}
