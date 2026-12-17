pluginManagement {
    repositories {
        gradlePluginPortal()
        // The portal answers for some plugins, KSP's among them, with a redirect to Maven Central, and a lookup it
        // fumbles reads as "not found". Gradle then tries the next repository, so this one keeps that from failing
        // the build, as it did in two CI runs on 2026-12-16.
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "jev4k"
