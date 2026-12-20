import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.task.RemapJarTask

/*
 * Legacy (Minecraft 1.20.1 / 1.21.1) Fabric + NeoForge aggregate.
 *
 * Every target compiles the same shared source:
 *   ../core/src/main/java        pure core
 *   src/main/java                shared legacy bootstrap
 *   src/fabric|neoforge/java     thin loader entrypoints
 *
 * versions/<target>/ contains only gradle.properties. 1.20.1 Forge stays on its
 * existing ForgeGradle build in the repository root for now.
 */
plugins {
    id("dev.architectury.loom") version "1.13-SNAPSHOT" apply false
}

val modVersion = "0.3.0"

tasks.register("buildAll") {
    group = "build"
    description = "Builds every legacy Fabric/NeoForge target in the legacy matrix"
    dependsOn(subprojects.map { it.tasks.named("build") })
}

subprojects {
    apply(plugin = "dev.architectury.loom")
    apply(plugin = "java")

    val loader = property("loom.platform") as String
    val mcVersion = property("minecraft_version") as String
    val mcRange = property("minecraft_range") as String
    val compat = property("compat") as String
    val javaVersion = (property("java_version") as String).toInt()
    val fabricLoaderMin = (findProperty("fabric_loader_min") as String?) ?: "0.15.6"

    group = "com.ikun.autotranslate"
    version = modVersion
    extensions.configure<BasePluginExtension> { archivesName.set("autotranslate") }

    repositories {
        maven("https://neoforged.forgecdn.net/releases/") { name = "NeoForged Mirror" }
        maven("https://maven.architectury.dev/") { name = "Architectury" }
        mavenCentral()
    }

    val shared = rootProject.file("src")
    val core = rootProject.file("../core/src/main")
    extensions.configure<SourceSetContainer> {
        named("main") {
            java.srcDir(core.resolve("java"))
            resources.srcDir(core.resolve("resources"))
            java.srcDir(shared.resolve("main/java"))
            resources.srcDir(shared.resolve("main/resources"))
            java.srcDir(shared.resolve("$loader/java"))
            resources.srcDir(shared.resolve("$loader/resources"))
            java.srcDir(shared.resolve("client/java"))
            resources.srcDir(shared.resolve("client/resources"))
            java.srcDir(shared.resolve("mc$compat/java"))
            resources.srcDir(shared.resolve("mc$compat/resources"))
        }
    }
    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = JavaVersion.toVersion(javaVersion)
        targetCompatibility = JavaVersion.toVersion(javaVersion)
    }
    tasks.withType<JavaCompile>().configureEach {
        options.release.set(javaVersion)
        options.encoding = "UTF-8"
    }

    val loom = extensions.getByType<LoomGradleExtensionAPI>()
    dependencies {
        "minecraft"("com.mojang:minecraft:$mcVersion")
        "mappings"(loom.officialMojangMappings())
        when (loader) {
            "fabric" -> {
                "modImplementation"("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
                "modImplementation"("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
            }
            "neoforge" -> {
                "neoForge"("net.neoforged:neoforge:${property("neoforge_version")}")
            }
            else -> error("Unknown legacy loader: $loader")
        }
    }

    tasks.named<ProcessResources>("processResources") {
        val props = mapOf(
            "version" to modVersion,
            "minecraft_range" to mcRange,
            "java_version" to javaVersion.toString(),
            "target" to "$mcVersion-$loader",
            "fabric_loader_min" to fabricLoaderMin,
        )
        inputs.properties(props)
        filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
            expand(props)
        }
    }

    tasks.named<RemapJarTask>("remapJar") {
        archiveVersion.set(modVersion)
        archiveClassifier.set("$mcVersion-$loader")
    }

    tasks.withType<JavaExec>().configureEach {
        if (name == "runClient") {
            args("--username", "Dev")
        }
    }
}
