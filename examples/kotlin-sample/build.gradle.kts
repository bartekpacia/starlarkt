plugins {
    application
    alias(libs.plugins.kotlinJvm)
}

dependencies {
    implementation(project(":interpreter"))
}

application {
    mainClass = "MainKt"
}
