pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://maven.neoforged.net/releases")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    // One source tree for several Minecraft versions, with version comments in the code.
    id("dev.kikugie.stonecutter") version "0.10.1"
}

stonecutter {
    create(rootProject) {
        // Each version gets a subproject in versions/<version>, built with build.gradle.kts.
        versions("1.21.1", "26.3")
        // The code in git is the 1.21.1 one; the 26.3 variants live in version comments.
        vcsVersion = "1.21.1"
    }
}

rootProject.name = "ripperdoc"
