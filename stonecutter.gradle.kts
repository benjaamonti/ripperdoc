plugins {
    id("dev.kikugie.stonecutter")
}

// The version the sources in src/ are written for right now.
// Switch with the "Set active project to ..." tasks; commit with 1.21.1 active.
stonecutter active "1.21.1"

// Builds the mod jar for every Minecraft version.
tasks.register("buildAll") {
    group = "build"
    description = "Builds the mod for every supported Minecraft version"
    dependsOn(stonecutter.versions.map { ":${it.project}:build" })
}

// Runs the game tests for every Minecraft version, one after the other.
tasks.register("gameTestAll") {
    group = "verification"
    description = "Runs the game tests for every supported Minecraft version"
    val runs = stonecutter.versions.map { ":${it.project}:runGameTestServer" }
    dependsOn(runs)
}
