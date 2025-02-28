import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

description = "Starlark interpreter"

@OptIn(ExperimentalKotlinGradlePluginApi::class)
kotlin {
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
            // TODO: set -Xjdk-release
        }

        binaries {
            executable {
                mainClass = "org.example.app.MainKt"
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

                implementation(libs.kotlinx.io)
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
                entryPoint = "org.example.app.main"
            }
        }
    }
}
