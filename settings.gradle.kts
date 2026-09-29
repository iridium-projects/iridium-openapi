pluginManagement {
    repositories {
        maven {
            url = uri("https://maven.iridium4j.io/releases")
        }
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

rootProject.name = "iridium-openapi"
