import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.task.RemapJarTask

/*
 * Legacy (Minecraft 1.20.x / 1.21.x) Fabric + NeoForge aggregate.
 *
 * Every target compiles the same shared source:
 *   ../core/src/main/java        pure core
 *   src/client/java              shared screens, runtime and mixins
 *   src/compat/<api>-<version>   version-specific code
 *   src/fabric|neoforge/java     thin loader entrypoints
 *
 * versions/<target>/ contains only gradle.properties. 1.20.1 Forge stays on its
 * existing ForgeGradle build in the repository root for now.
 */
plugins {
    id("dev.architectury.loom") version "1.13-SNAPSHOT" apply false
}

val modVersion = java.util.Properties().apply {
    file("../gradle.properties").inputStream().use { load(it) }
}.getProperty("mod_version")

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
    // Select each API independently. A new patch need only opt into the APIs it changes.
    val mc = mcVersion.split(".").map(String::toInt)
    val patch = mc[1] * 100 + mc.getOrElse(2) { 0 }
    fun since(vararg cutoffs: Int) = cutoffs.last { patch >= it }
    val adapters = listOf(
        "background-" + since(2001, 2002),
        "list-" + since(2001, 2003, 2104),
        "input-" + since(2001, 2109),
        "icon-" + since(2001, 2100, 2102, 2106, 2111),
        "keys-" + since(2001, 2109, 2111),
        "font-" + since(2001, 2102, 2106, 2111),
        "sign-" + since(2001, 2104, 2109),
        "chat-" + since(2001, 2005)
    )
    val javaVersion = (property("java_version") as String).toInt()
    val fabricLoaderMin = findProperty("fabric_loader_min") ?: ""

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
            adapters.forEach { java.srcDir(shared.resolve("compat/$it/java")) }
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
    // 21.3's patched classes collide with Fabric intermediary names.
    // Both development and production NeoForge use Mojang names here.
    if (loader == "neoforge" && mcVersion == "1.21.3") loom.noIntermediateMappings()
    dependencies {
        "minecraft"("com.mojang:minecraft:$mcVersion")
        "mappings"(loom.officialMojangMappings())
        when (loader) {
            "fabric" -> {
                "modImplementation"("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
                // Only remap the API modules used by this adapter. The installed
                // mod still requires Fabric API, including its aggregate mod id.
                components.withModule("net.fabricmc.fabric-api:fabric-api") {
                    allVariants {
                        withDependencies {
                            val modules = setOf("fabric-api-base", "fabric-key-binding-api-v1",
                                "fabric-lifecycle-events-v1", "fabric-message-api-v1")
                            removeAll { it.group == "net.fabricmc.fabric-api" && it.name !in modules }
                        }
                    }
                }
                "modImplementation"("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
            }
            "neoforge" -> {
                if (mcVersion == "1.21") {
                    // 21.0 bundles MixinExtras 0.3, before @WrapMethod was added.
                    val extras = "io.github.llamalad7:mixinextras-neoforge:0.4.1"
                    "implementation"(extras)
                    "include"(extras)
                }
                "neoForge"("net.neoforged:neoforge:${property("neoforge_version")}")
            }
            else -> error("Unknown legacy loader: $loader")
        }
    }

    tasks.named<ProcessResources>("processResources") {
        val props = mapOf(
            "version" to modVersion,
            "neoforge_min" to "21.${mc.getOrElse(2) { 0 }}",
            "minecraft_range" to mcRange,
            "java_version" to javaVersion.toString(),
            "target" to "$mcVersion-$loader",
            "fabric_loader_min" to fabricLoaderMin,
        )
        inputs.properties(props)
        filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml", "*.mixins.json")) {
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

    apply(from = rootProject.file("../gradle/verify-mixins.gradle"))
}
