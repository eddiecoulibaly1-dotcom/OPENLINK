plugins {
    kotlin("jvm") version "2.0.21"
}

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(17)
}

tasks.register<JavaExec>("verifyProxyPolicy") {
    group = "verification"
    description = "Runs the standalone fail-closed system proxy policy regression suite."
    dependsOn(tasks.named("testClasses"))
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.openlinkrf.mobile.SystemProxyPolicyTestRunnerKt")
}
