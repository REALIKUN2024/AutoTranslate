import org.gradle.api.artifacts.repositories.MavenArtifactRepository

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.architectury.dev/") { name = "Architectury" }
        maven("https://maven.minecraftforge.net/") { name = "Forge" }
        maven("https://neoforged.forgecdn.net/releases/") { name = "NeoForged Mirror" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "autotranslate-legacy"

// Same network workaround as modern26: rewrite NeoForged Maven requests that
// time out from this machine to the reachable NeoForged CDN mirror.
gradle.afterProject {
    repositories.withType(MavenArtifactRepository::class.java).configureEach {
        val current = url.toString()
        if (current.startsWith("https://maven.neoforged.net/")) {
            setUrl(current.replace("https://maven.neoforged.net/", "https://neoforged.forgecdn.net/"))
        }
    }
}

val targets = listOf(
    "1.20.1-fabric",
    "1.21.1-fabric",
    "1.21.1-neoforge",
)
targets.forEach {
    include(it)
    project(":$it").projectDir = file("versions/$it")
}
