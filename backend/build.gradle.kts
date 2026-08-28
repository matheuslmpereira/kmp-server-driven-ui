plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    application
}

group = "dev.poc.sdui"
version = "1.0.0"

kotlin { jvmToolchain(21) }

dependencies {
    val ktor = "3.3.3"
    implementation("io.ktor:ktor-server-core:$ktor")
    implementation("io.ktor:ktor-server-netty:$ktor")
    implementation("io.ktor:ktor-server-content-negotiation:$ktor")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktor")
    implementation("ch.qos.logback:logback-classic:1.5.18")
    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-server-test-host:$ktor")
    testImplementation("io.ktor:ktor-client-content-negotiation:$ktor")
}

application { mainClass.set("dev.poc.sdui.backend.ApplicationKt") }
tasks.test { useJUnitPlatform() }
