plugins {
    id("net.fabricmc.fabric-loom") version "1.20.1"
}

repositories {
    maven("https://api.modrinth.com/maven") // MidnightLib
}

fun prop(name: String) = property(name) as String

val modId = prop("mod.id")
val modVersion = prop("mod.version")
val mcVersion = prop("mod.minecraft_version")

group = prop("mod.group")
version = "$modVersion+$mcVersion"
base.archivesName.set("$modId-fabric")

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    implementation("net.fabricmc:fabric-loader:${prop("deps.fabric_loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api_version")}")
    implementation("maven.modrinth:midnightlib:${prop("deps.midnightlib_version")}")
}

tasks.processResources {
    val props = mapOf(
        "id" to modId,
        "name" to prop("mod.name"),
        "version" to version.toString(),
        "description" to prop("mod.description"),
        "source" to prop("mod.source"),
        "issues" to prop("mod.issues"),
        "license" to prop("mod.license"),
        "modrinth" to prop("mod.modrinth"),
        "curseforge" to prop("mod.curseforge"),
        "discord" to prop("mod.discord"),
        "minecraft_version_range" to prop("mod.minecraft_version_range"),
        "fabric_loader_version" to prop("deps.fabric_loader_version"),
    )
    inputs.properties(props)
    filesMatching(listOf("fabric.mod.json", "**/lang/en_us.json")) { expand(props) }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
}
