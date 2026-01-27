rootProject.name = "starlarkt"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage") // See https://github.com/gradle/gradle/issues/32443
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    @Suppress("UnstableApiUsage") // See https://github.com/gradle/gradle/issues/32443
    repositories {
        mavenCentral()
    }
}

include("app")
include("interpreter")
include(":examples:java-sample")
include(":examples:kotlin-sample")
