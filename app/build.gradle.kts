import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

group = "tech.pacia.starlarkt"
description = "Starlark interpreter as an executable"

kotlin {
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
            // TODO: set -Xjdk-release. See KT-49746
        }

        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        binaries {
            executable {
                mainClass = "tech.pacia.starlarkt.app.MainKt"
            }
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
                implementation(projects.interpreter)

                implementation(libs.kotlinx.io.core)
                implementation(libs.kotlinx.datetime)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
    }

    targets.withType<KotlinNativeTarget> {
        binaries {
            executable {
                baseName = "starlarkt"
                entryPoint = "tech.pacia.starlarkt.app.main"
            }
        }
    }
}
