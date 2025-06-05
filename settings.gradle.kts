rootProject.name = "starlarkt"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://packages.jetbrains.team/maven/p/kt/dev") } // use a dev build of Kotlin until KT-76457 comes to stable
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        maven { url = uri("https://packages.jetbrains.team/maven/p/kt/dev") }  // use a dev build of Kotlin until KT-76457 comes to stable
    }
}


include("app", "interpreter")
