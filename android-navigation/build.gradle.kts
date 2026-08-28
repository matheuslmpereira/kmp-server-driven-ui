plugins { id("com.android.library"); kotlin("android") }
android { namespace="dev.poc.sdui.navigation"; compileSdk=36; defaultConfig { minSdk=26 }; compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 } }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies { implementation(project(":shared")); testImplementation(kotlin("test")); testImplementation("junit:junit:4.13.2") }
