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

pluginManagement {
	repositories {
		mavenCentral()
		gradlePluginPortal()
		maven("https://maven.fabricmc.net/") { name = "Fabric" }
		maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
		maven("https://maven.neoforged.net/releases") { name = "NeoForged" }
	}
	plugins {
		// Forge 1.20.1 (build.forge.gradle.kts): Mojang's names in the sources, Forge's in the jar
		id("net.neoforged.moddev.legacyforge") version "2.0.151"
	}
}

plugins {
	// One source, one jar per Minecraft version (https://stonecutter.kikugie.dev)
	id("dev.kikugie.stonecutter") version "0.10"
	// The right Loom for each version: obfuscated (up to 1.21.11) or not (26.1 and later)
	id("dev.kikugie.loom-back-compat") version "0.4.3"
	// the Java 17 that Forge 1.20.1's tools run on (build.forge.gradle.kts), downloaded when missing
	id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
	create(rootProject) {
		// Minecraft versions Misty Client is built for (settings in stonecutter.properties.toml)
		versions("1.16.5", "1.18.2", "1.19.4", "1.20.1", "1.20.4", "1.20.6", "1.21.1", "1.21.8", "1.21.11", "26.1.2", "26.2", "26.3", "26.4.1")
		// the same sources on Forge 1.20.1 (//? if forge in the sources), built by its own script
		version("1.20.1-forge", "1.20.1").buildscript("build.forge.gradle.kts")
		// the version the sources are written for (the others are made from it)
		vcsVersion = "26.3"
	}
}

rootProject.name = "misty-client"
