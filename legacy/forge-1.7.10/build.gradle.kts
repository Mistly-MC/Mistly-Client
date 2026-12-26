//  ███╗   ███╗██╗███████╗████████╗██╗     ██╗   ██╗
//  ████╗ ████║██║██╔════╝╚══██╔══╝██║     ╚██╗ ██╔╝
//  ██╔████╔██║██║███████╗   ██║   ██║      ╚████╔╝
//  ██║╚██╔╝██║██║╚════██║   ██║   ██║       ╚██╔╝
//  ██║ ╚═╝ ██║██║███████║   ██║   ███████╗   ██║
//  ╚═╝     ╚═╝╚═╝╚══════╝   ╚═╝   ╚══════╝   ╚═╝
//
//  Mistly Client · https://mistly.cc
//  Code : https://github.com/Mistly-MC/Mistly-Client
//  Discord : https://discord.mistly.cc
//  Contact : hi@mistly.cc
//  Misty License 1.0 : free to use, modify and share, not to sell (LICENSE.txt)
//
// Mistly Client for Forge 1.7.10: built with RetroFuturaGradle (the GT New Horizons tool), as
// ForgeGradle 1.2 needs a Gradle of 2014. The code is Java 8. It hooks into the game with mixins
// (src/main/resources/mixins.mistlyclient.json): Mixin is shipped inside the jar, so the players
// need nothing more.

import com.gtnewhorizons.retrofuturagradle.mcp.GenSrgMappingsTask

plugins {
    id("com.gtnewhorizons.retrofuturagradle") version "1.4.9"
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

val mcVersion: String by project
val modid: String by project

// the version of the releases, the same as the Fabric versions' (mod.version of stonecutter.properties.toml)
version = file("../../stonecutter.properties.toml").readLines()
    .first { it.trim().startsWith("mod.version") }
    .substringAfter("\"").substringBefore("\"")

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
        vendor.set(JvmVendorSpec.AZUL)
    }
}

minecraft {
    mcVersion.set("1.7.10")
    username.set("Developer")
    // Mixin started by the mod's coremod, as from the jar's manifest; the refmap (SRG names)
    // turned back into the names of the development game
    extraRunJvmArguments.addAll(
        "-Dfml.coreMods.load=online.mistylauncher.legacy.MistlyCoremod",
        "-Dmixin.env.remapRefMap=true",
        "-Dmixin.env.refMapRemappingEnv=searge",
    )
}

// the resources next to the classes: Forge 1.7.10 looks for a mod's resources where its classes are
sourceSets.main {
    // the interface, the same in every version: its engine, its screens, its font and its pictures
    java.srcDir(file("../../shared/src/main/java"))
    resources.srcDir(file("../../shared/src/main/resources"))
    output.setResourcesDir(sourceSets.main.flatMap { it.java.classesDirectory })
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/")
}

// what goes inside the jar: Mixin
val shadowImpl: Configuration by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}

dependencies {
    // Mixin 0.7, the one the mods of this version ship (Java 8, LaunchWrapper); the 0.8 processor
    // writes the refmap (the game's SRG names of what the mixins target)
    shadowImpl("org.spongepowered:mixin:0.7.11-SNAPSHOT") {
        isTransitive = false
    }
    annotationProcessor("org.spongepowered:mixin:0.8.5-SNAPSHOT")
    annotationProcessor("org.ow2.asm:asm-tree:9.2")
    annotationProcessor("org.ow2.asm:asm-commons:9.2")
    annotationProcessor("org.ow2.asm:asm-util:9.2")
    annotationProcessor("com.google.guava:guava:31.1-jre")
    annotationProcessor("com.google.code.gson:gson:2.8.9")
}

val srgMappings = tasks.named<GenSrgMappingsTask>("generateForgeSrgMappings")
val refmap = layout.buildDirectory.file("mixin/mixins.$modid.refmap.json")

tasks.withType(JavaCompile::class) {
    options.encoding = "UTF-8"
}

tasks.compileJava {
    dependsOn(srgMappings)
    doFirst {
        refmap.get().asFile.parentFile.mkdirs()
    }
    options.compilerArgs.addAll(
        listOf(
            "-AreobfSrgFile=${srgMappings.get().mcpToSrg.get().asFile}",
            "-AoutSrgFile=${layout.buildDirectory.file("mixin/mixins.srg").get().asFile}",
            "-AoutRefMapFile=${refmap.get().asFile}",
            "-AdefaultObfuscationEnv=searge",
        )
    )
}

// in development the refmap is read as SRG names, turned into the game's development names
tasks.named<JavaExec>("runClient") {
    dependsOn(srgMappings)
    doFirst {
        systemProperty("mixin.env.refMapRemappingFile", srgMappings.get().srgToMcp.get().asFile.absolutePath)
    }
}

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("mcversion", mcVersion)
    inputs.property("modid", modid)
    filesMatching("mcmod.info") {
        expand(inputs.properties)
    }
    // the refmap next to the mixins' configuration
    dependsOn(tasks.compileJava)
    from(refmap)
}

// Forge loads the mod's coremod (it starts Mixin), and still loads the jar as a mod
tasks.withType(Jar::class) {
    manifest.attributes(
        mapOf(
            "FMLCorePlugin" to "online.mistylauncher.legacy.MistlyCoremod",
            "FMLCorePluginContainsFMLMod" to "true",
        )
    )
}

// the mod with Mixin inside, then reobfuscated to the game's names:
// misty-client-<version>+mc1.7.10.jar, named like the jars of the Fabric versions
tasks.shadowJar {
    archiveClassifier.set("dev-all")
    configurations = listOf(shadowImpl)
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    // the Misty License in every jar, as in the Fabric versions
    from(file("../../LICENSE.txt")) {
        rename { "LICENSE_misty-client.txt" }
    }
}

tasks.named<com.gtnewhorizons.retrofuturagradle.mcp.ReobfuscatedJar>("reobfJar") {
    inputJar.set(tasks.shadowJar.flatMap { it.archiveFile })
    // the mixins' own @Shadow names too (written by the Mixin processor): Mixin 0.7 looks for them
    // as they are in the mixin classes, so they must be the game's SRG names, as in the game
    extraSrgFiles.from(layout.buildDirectory.file("mixin/mixins.srg"))
    archiveBaseName.set("misty-client")
    archiveVersion.set("${project.version}+mc${project.property("mcVersion")}")
    archiveClassifier.set("")
}
