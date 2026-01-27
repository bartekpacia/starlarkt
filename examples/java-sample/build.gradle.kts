plugins {
    application
}

dependencies {
    implementation(project(":interpreter"))
}

application {
    mainClass = "Main"
}

tasks {
    withType<JavaCompile>().configureEach {
        options.release = 25
    }
}
