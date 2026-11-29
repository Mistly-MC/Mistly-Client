pluginManagement {
    repositories {
        maven("https://nexus.gtnewhorizons.com/repository/public/")
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    // downloads the JDK 8 the mod is compiled with when it isn't installed
    id("org.gradle.toolchains.foojay-resolver-convention") version ("0.8.0")
}

rootProject.name = "misty-client-forge-1.7.10"
