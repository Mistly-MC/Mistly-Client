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

// Forge 1.20.1: the same sources as the Fabric versions (//? if forge in them), built with
// ModDevGradle. The sources use Mojang's names, the jar Forge's (reobfJar), mixins included
plugins {
	id("net.neoforged.moddev.legacyforge")
}

val minecraft = sc.current.version
// misty-client-forge-<mod version>+mc1.20.1.jar: the launcher reads the version from the name, and the
// Fabric jar of the same Minecraft version keeps its own name
version = "${sc.properties["mod.version"]}+mc$minecraft"
base.archivesName = "misty-client-forge"

val mixinExtras = "0.5.0"

// the interface's drawing and screens, the same for every version of the game (legacy/ uses them too):
// plain Java 8 without Minecraft, left alone by Stonecutter
sourceSets.main {
	java.srcDir(rootProject.file("shared/src/main/java"))
	resources.srcDir(rootProject.file("shared/src/main/resources"))
}

legacyForge {
	version = sc.properties["deps.forge"].toString()
	runs {
		register("client") {
			client()
			// one game folder for every version
			gameDirectory = rootProject.file("run")
			systemProperty("misty.audit", "true")
			systemProperty("mixin.debug.countInjections", "true")
		}
	}
	mods {
		register("mistlyclient") {
			sourceSet(sourceSets.main.get())
		}
	}
}

mixin {
	add(sourceSets.main.get(), "misty-client.refmap.json")
	config("misty-client.mixins.json")
}

dependencies {
	// @Nullable everywhere
	compileOnly("org.jspecify:jspecify:1.0.0")
	annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
	// Forge 1.20.1 has no MixinExtras: shipped inside the jar (it starts itself)
	compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:$mixinExtras")!!)
	implementation(jarJar("io.github.llamalad7:mixinextras-forge:$mixinExtras")!!)
}

// built by the JDK that runs Gradle, for Java 17 (Minecraft 1.20.1's)
java {
	sourceCompatibility = JavaVersion.VERSION_17
	targetCompatibility = JavaVersion.VERSION_17
}

// Forge reads its resources from pack.mcmeta (format 15: 1.20.1)
val packMeta = layout.buildDirectory.dir("generated/forge-resources")
val writePackMeta = tasks.register("writePackMeta") {
	val out = packMeta
	outputs.dir(out)
	doLast {
		val file = out.get().file("pack.mcmeta").asFile
		file.parentFile.mkdirs()
		file.writeText("{\"pack\": {\"description\": \"Mistly Client\", \"pack_format\": 15}}\n")
	}
}

tasks {
	processResources {
		dependsOn(writePackMeta)
		from(packMeta)
		// the Fabric jar's description, not Forge's
		exclude("fabric.mod.json")
		val props = mapOf(
			"version" to version.toString(),
			"minecraft" to sc.properties["mod.mc_compat"],
			"forge" to sc.properties["mod.forge_min"],
		)
		inputs.properties(props)
		filesMatching("META-INF/mods.toml") { expand(props) }
		// the mixins' names in Forge's, from the refmap the annotation processor writes (and the
		// oldest Mixin, which Forge's asks for)
		filesMatching("*.mixins.json") {
			expand(mapOf("java" to "JAVA_17"))
			filter { line -> line.replace("\"required\": true,", "\"required\": true,\n\t\"minVersion\": \"0.8\",\n\t\"refmap\": \"misty-client.refmap.json\",") }
		}
		val shaderProps = mapOf("glsl_extension" to "", "glsl_in" to "in", "glsl_out" to "out", "fullscreen" to "minecraft:post/screenquad")
		inputs.properties(shaderProps)
		filesMatching(listOf("assets/*/shaders/**/*.fsh", "assets/*/post_effect/*.json")) { expand(shaderProps) }
		// the clips' sound on Windows, as in the Fabric jars
		val audioHelper = listOf(
			"rust/audio/target/x86_64-pc-windows-gnu/release/mistly-audio.exe",
			"rust/audio/target/release/mistly-audio.exe",
		).map { rootProject.file(it) }.firstOrNull { it.isFile }
		if (audioHelper != null) {
			from(audioHelper) { into("mistly") }
		}
	}

	withType<JavaCompile>().configureEach {
		options.release = 17
		options.encoding = "UTF-8"
	}

	val licence = rootProject.file("LICENSE.txt")
	withType<Jar>().configureEach {
		from(licence) { rename { "LICENSE_misty-client.txt" } }
		// Forge 1.20.1 finds the mod's mixins in its manifest
		manifest.attributes("MixinConfigs" to "misty-client.mixins.json")
	}
}
