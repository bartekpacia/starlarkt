import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

group = "tech.pacia.starlarkt"
description = "Starlark implementation as a pure Kotlin library"

kotlin {
    explicitApi()

    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
            // TODO: set -Xjdk-release, see KT-49746
        }
    }

    macosX64()
    macosArm64()

    linuxX64()
    linuxArm64()

    mingwX64()

    sourceSets {
        commonMain {
            dependencies {
                // Used only in the Interpreter class. Should be a different module, probably.
                implementation(libs.kotlinx.io.core)
            }
        }

        jvmTest {
            dependencies {
                implementation(project.dependencies.platform(libs.junit.bom))
                implementation(libs.junit.jupiter) // implementation(project.dependencies.enforcedPlatform(libs.junit.jupiter))
                runtimeOnly(libs.junit.platform.launcher) // runtimeOnly(project.dependencies.enforcedPlatform(libs.junit.platform.launcher))
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}
