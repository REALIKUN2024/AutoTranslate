import net.neoforged.moddevgradle.dsl.NeoForgeExtension

/*
 * Modern (Minecraft 26.x) multi-loader framework.
 *
 * One shared source tree is compiled by every target:
 *   ../core/src/main/java        loader/version agnostic core
 *   src/main/java                shared modern client bridge
 *   src/<loader>/java            thin Fabric/NeoForge entrypoints
 *
 * Per-version projects under versions/ contain only gradle.properties.
 * settings.gradle.kts discovers every folder containing gradle.properties.
 */
plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2" apply false
    id("net.neoforged.moddev") version "2.0.148" apply false
}

val modVersion = java.util.Properties().apply {
    file("../gradle.properties").inputStream().use { load(it) }
}.getProperty("mod_version")

tasks.register("buildAll") {
    group = "build"
    description = "Builds every 26.x Fabric/NeoForge target in the modern26 matrix"
    dependsOn(subprojects.map { it.tasks.named("build") })
}

subprojects {
    val loader = property("loader") as String
    val mcVersion = property("minecraft_version") as String
    val mcRange = property("minecraft_range") as String
    val loaderVersion = property("loader_version") as String
    val compat = property("compat") as String
    val javaVersion = (property("java_version") as String).toInt()
    val fabricLoaderMin = (findProperty("fabric_loader_min") as String?) ?: "0.18.4"

    // Register the mirror before applying the loader plugin: ModDevGradle adds
    // its own maven.neoforged.net repository first otherwise, and that host is
    // unreachable from this machine (connection timeout).
    repositories {
        maven("https://neoforged.forgecdn.net/releases/") { name = "NeoForged Mirror" }
        maven("https://neoforged.forgecdn.net/mojang-meta/") { name = "NeoForged Mirror (mojang-meta)" }
        mavenCentral()
    }

    when (loader) {
        "fabric" -> apply(plugin = "net.fabricmc.fabric-loom")
        "neoforge" -> apply(plugin = "net.neoforged.moddev")
        else -> error("Unknown loader: $loader")
    }
    apply(plugin = "java")

    group = "com.ikun.autotranslate"
    version = modVersion
    extensions.configure<BasePluginExtension> { archivesName.set("autotranslate") }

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
            if (compat == "26.1.2" || compat == "26.2") {
                java.srcDir(shared.resolve("client-pre263/java"))
            }
            if (compat != "26.4") {
                java.srcDir(shared.resolve("client-pre264/java"))
            }
            if (compat != "26.1.2") {
                java.srcDir(shared.resolve("client-font-new/java"))
            }
            java.srcDir(shared.resolve("mc$compat/java"))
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

    if (loader == "fabric") {
        dependencies {
            "minecraft"("com.mojang:minecraft:$mcVersion")
            "implementation"("net.fabricmc:fabric-loader:$loaderVersion")
            "implementation"("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
        }
    } else {
        val gameRunDir = layout.projectDirectory.dir("run")
        val mainSourceSet = extensions.getByType<SourceSetContainer>().getByName("main")
        extensions.configure<NeoForgeExtension> {
            version = loaderVersion
            runs {
                create("client") {
                    client()
                    gameDirectory.set(gameRunDir)
                }
            }
            mods {
                create("autotranslate") {
                    sourceSet(mainSourceSet)
                }
            }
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

    // No remap step for 26.x: Minecraft is de-obfuscated, the plain jar is final.
    tasks.named<Jar>("jar") {
        archiveClassifier.set("$mcVersion-$loader")
    }

    tasks.withType<JavaExec>().configureEach {
        if (name == "runClient") {
            args("--username", "Dev")
        }
    }

    apply(from = rootProject.file("../gradle/verify-mixins.gradle"))
}
