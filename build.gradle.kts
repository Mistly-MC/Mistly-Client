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

import java.util.zip.ZipFile

plugins {
	// The right Loom for this Minecraft version (obfuscated or not)
	id("dev.kikugie.loom-back-compat")
}

// misty-client-<mod version>+mc<Minecraft version>.jar: the launcher reads the version from the name
version = "${sc.properties["mod.version"]}+mc${sc.current.version}"
base.archivesName = "misty-client"

val requiredJava: JavaVersion = when {
	sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
	sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
	// 1.16.5 too: Mojang gives it Java 8, but its Fabric runs on 17 (the launcher must start it so)
	else -> JavaVersion.VERSION_17
}

dependencies {
	minecraft("com.mojang:minecraft:${sc.current.version}")
	// Mojang's names on the obfuscated versions, like the unobfuscated ones
	loomx.applyMojangMappings()
	// @Nullable everywhere (Minecraft only ships it since 1.21.11)
	compileOnly("org.jspecify:jspecify:1.0.0")
	modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")

	// Only the Fabric API modules the mod uses, shipped inside the jar: nothing else to install
	// the key binding module was renamed in 26.1
	val keys = if (sc.current.parsed >= "26.1") "fabric-key-mapping-api-v1" else "fabric-key-binding-api-v1"
	// the mod's own textures and translations are loaded by resource-loader-v0 up to 1.21.10
	val resources = if (sc.current.parsed >= "1.21.11") "fabric-resource-loader-v1" else "fabric-resource-loader-v0"
	// since 26.4 the key mapping module needs the screen one
	val screens = if (sc.current.parsed >= "26.4") listOf("fabric-screen-api-v1") else listOf()
	for (it in listOf("fabric-api-base", resources, keys, "fabric-lifecycle-events-v1") + screens) {
		val module = fabricApi.module(it, sc.properties["deps.fabric_api"])
		modImplementation(module)
		include(module)
	}
}

// the interface's drawing and screens, the same for every version of the game (legacy/ uses them too):
// plain Java 8 without Minecraft, left alone by Stonecutter
sourceSets.main {
	java.srcDir(rootProject.file("shared/src/main/java"))
	resources.srcDir(rootProject.file("shared/src/main/resources"))
}

loom {
	runConfigs.all {
		// one game folder for every version
		runDirectory = rootProject.file("run")
		// check every Misty hook at startup (see MistyClient)
		vmArg("-Dmisty.audit=true")
		vmArg("-Dmixin.debug.countInjections=true")
	}
}

java {
	targetCompatibility = requiredJava
	sourceCompatibility = requiredJava
}

tasks {
	processResources {
		val props = mapOf(
			"version" to version.toString(),
			"minecraft" to sc.properties["mod.mc_compat"],
			// the oldest Fabric Loader the jar runs on (the bundled Fabric API modules need it), not the
			// one it is built with: modpacks often ship an older loader
			"loader" to sc.properties["mod.loader_min"],
			"java" to requiredJava.majorVersion,
		)
		val mixinProps = mapOf("java" to "JAVA_${requiredJava.majorVersion}")
		inputs.properties(props)
		filesMatching("fabric.mod.json") { expand(props) }
		// the Forge jar's description (build.forge.gradle.kts)
		exclude("META-INF/mods.toml")
		filesMatching("*.mixins.json") { expand(mixinProps) }
		// GLSL of the post effects: since 26.3 the shaders' inputs and outputs need a location
		val located = sc.current.parsed >= "26.3"
		val shaderProps = mapOf(
			"glsl_extension" to if (located) "#extension GL_ARB_separate_shader_objects : require" else "",
			"glsl_in" to if (located) "layout(location = 0) in" else "in",
			"glsl_out" to if (located) "layout(location = 0) out" else "out",
			// the game's shader that covers the whole screen, renamed twice
			"fullscreen" to when {
				sc.current.parsed >= "26.4" -> "minecraft:core/screentriangle"
				sc.current.parsed >= "1.21.11" -> "minecraft:core/screenquad"
				else -> "minecraft:post/screenquad"
			},
		)
		inputs.properties(shaderProps)
		filesMatching(listOf("assets/*/shaders/**/*.fsh", "assets/*/post_effect/*.json")) { expand(shaderProps) }
		// the clips' sound on Windows (rust/audio/, built by cargo before Gradle): in the jar when built.
		// Without it the clips are recorded without sound
		val audioHelper = listOf(
			"rust/audio/target/x86_64-pc-windows-gnu/release/mistly-audio.exe",
			"rust/audio/target/release/mistly-audio.exe",
		).map { rootProject.file(it) }.firstOrNull { it.isFile }
		if (audioHelper != null) {
			from(audioHelper) { into("mistly") }
		} else {
			logger.warn("mistly-audio.exe not built (cargo build --release in rust/audio/): the clips will have no sound")
		}
	}

	// A shader that a post effect names but that this Minecraft does not have only shows in a world
	// (26.4 renamed one): it is looked for here, in the mod and in the game
	val checkPostEffects by registering {
		val mod = processResources.map { it.destinationDir }
		val game = loom.namedMinecraftJars
		val used = sc.current.parsed >= "1.21.2"
		inputs.files(mod, game)
		doLast {
			val jars = game.files.map { ZipFile(it) }
			val missing = mod.get().resolve("assets/misty/post_effect").walk().filter { used && it.isFile }.flatMap { effect ->
				Regex("\"(vertex|fragment)_shader\": \"(.+?):(.+?)\"").findAll(effect.readText()).map { found ->
					val (kind, namespace, path) = found.destructured
					"assets/$namespace/shaders/$path." + if (kind == "vertex") "vsh" else "fsh"
				}
			}.toSet().filter { path -> !mod.get().resolve(path).isFile && jars.none { it.getEntry(path) != null } }
			jars.forEach { it.close() }
			if (missing.isNotEmpty()) {
				throw GradleException("Post effects name shaders that this Minecraft does not have: $missing")
			}
		}
	}
	check { dependsOn(checkPostEffects) }

	val release = requiredJava.majorVersion.toInt()
	withType<JavaCompile>().configureEach {
		options.release = release
		options.encoding = "UTF-8"
	}

	val licence = rootProject.file("LICENSE.txt")
	withType<Jar>().configureEach {
		from(licence) { rename { "LICENSE_misty-client.txt" } }
	}
}
