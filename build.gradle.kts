plugins {
    `java-library`
    idea
    id("net.neoforged.moddev") version "2.0.150"
}

fun prop(key: String): String = property(key).toString()

val modId = prop("mod_id")
// The Minecraft version this subproject builds for (versions/<version>), set up by Stonecutter.
val mc = stonecutter.current.parsed

version = "${prop("mod_version")}+${prop("minecraft_version")}"
group = prop("mod_group_id")

base {
    archivesName = modId
}

java.toolchain.languageVersion = JavaLanguageVersion.of(prop("java_version").toInt())

sourceSets.main {
    resources {
        srcDir(rootProject.file("src/generated/resources"))
        exclude("**/*.bbmodel", "**/.cache")
    }
}

// Game tests and their structures run in the development runs but stay out of the published jar.
val gametest: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

neoForge {
    version = prop("neo_version")
    addModdingDependenciesTo(gametest)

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
                "--output", rootProject.file("src/generated/resources/").absolutePath,
                "--existing", rootProject.file("src/main/resources/").absolutePath,
            )
        }
        configureEach {
            // One game folder per Minecraft version, so worlds and configs don't mix.
            gameDirectory = rootProject.file("run/${project.name}")
            sourceSet = gametest
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.DEBUG
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
            sourceSet(gametest)
        }
    }
}

// Mods that run in the development runs but are never a dependency of the published jar.
val localRuntime: Configuration by configurations.creating
configurations.runtimeClasspath { extendsFrom(localRuntime) }
configurations.named(gametest.runtimeClasspathConfigurationName) { extendsFrom(localRuntime) }
configurations.named(gametest.compileClasspathConfigurationName) { extendsFrom(configurations.compileClasspath.get()) }

repositories {
    mavenCentral()
    // JEI, only for the optional recipe viewer plugin.
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com") }
        filter { includeGroup("mezz.jei"); includeGroup("net.mezzdev.config") }
    }
}

dependencies {
    // Optional: compiled against JEI's API, never bundled. The plugin only loads when JEI is installed.
    compileOnly("mezz.jei:jei-${prop("minecraft_version")}-neoforge-api:${prop("jei_version")}")
    // JEI in the development runs only, to check the plugin.
    localRuntime("mezz.jei:jei-${prop("minecraft_version")}-neoforge:${prop("jei_version")}")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

val generateModMetadata by tasks.registering(ProcessResources::class) {
    val replaceProperties = listOf(
        "minecraft_version", "minecraft_version_range", "neo_version", "loader_version_range", "jei_version_range",
        "mod_id", "mod_name", "mod_license", "mod_version", "mod_authors", "mod_credits", "mod_description",
    ).associateWith { prop(it) }
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from(rootProject.file("src/main/templates"))
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main { resources.srcDir(generateModMetadata) }
neoForge.ideSyncTask(generateModMetadata)

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.named<Jar>("jar") {
    val licenseName = "LICENSE_$modId"
    from(rootProject.file("LICENSE")) { rename { licenseName } }
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}
