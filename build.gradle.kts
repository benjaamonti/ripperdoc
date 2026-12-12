plugins {
    `java-library`
    idea
    id("net.neoforged.moddev") version "2.0.150"
}

fun prop(key: String): String = property(key).toString()

val modId = prop("mod_id")

version = "${prop("mod_version")}+${prop("minecraft_version")}"
group = prop("mod_group_id")

base {
    archivesName = modId
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

sourceSets.main {
    resources {
        srcDir("src/generated/resources")
        exclude("**/*.bbmodel", "**/.cache")
    }
}

neoForge {
    version = prop("neo_version")

    runs {
        register("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("server") {
            server()
            programArgument("--nogui")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("gameTestServer") {
            type = "gameTestServer"
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("data") {
            data()
            programArguments.addAll(
                "--mod", modId, "--all",
                "--output", file("src/generated/resources/").absolutePath,
                "--existing", file("src/main/resources/").absolutePath,
            )
        }
        configureEach {
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.DEBUG
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
        }
    }
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

val generateModMetadata by tasks.registering(ProcessResources::class) {
    val replaceProperties = listOf(
        "minecraft_version", "minecraft_version_range", "neo_version", "loader_version_range",
        "mod_id", "mod_name", "mod_license", "mod_version", "mod_authors", "mod_credits", "mod_description",
    ).associateWith { prop(it) }
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from("src/main/templates")
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main { resources.srcDir(generateModMetadata) }
neoForge.ideSyncTask(generateModMetadata)

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.named<Jar>("jar") {
    val licenseName = "LICENSE_$modId"
    from("LICENSE") { rename { licenseName } }
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}
