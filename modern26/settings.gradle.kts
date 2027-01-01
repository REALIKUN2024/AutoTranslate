import org.gradle.api.artifacts.repositories.MavenArtifactRepository

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://neoforged.forgecdn.net/releases/") { name = "NeoForged Mirror" }
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
    }
}

rootProject.name = "autotranslate-modern26"

// maven.neoforged.net times out from this machine. ModDevGradle adds its own
// repositories for NeoForm metadata during plugin application; rewrite those
// repositories to the reachable NeoForged CDN mirror as soon as they appear.
gradle.afterProject {
    repositories.withType(MavenArtifactRepository::class.java).configureEach {
        val current = url.toString()
        if (current.startsWith("https://maven.neoforged.net/")) {
            setUrl(current.replace("https://maven.neoforged.net/", "https://neoforged.forgecdn.net/"))
        }
    }
}

val targets = file("versions").listFiles()!!.filter { it.resolve("gradle.properties").isFile }.map { it.name }.sorted()
val selected = providers.gradleProperty("targets").orNull?.split(",") ?: targets
selected.forEach {
    require(it in targets) { "Unknown target $it. Available: $targets" }
    include(it)
    project(":$it").projectDir = file("versions/$it")
}
