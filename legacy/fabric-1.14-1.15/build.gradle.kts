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

plugins {
	id("dev.kikugie.loom-back-compat")
}

// the version of the releases, the same as the main project's (mod.version of its stonecutter.properties.toml)
val modVersion = rootProject.file("../../stonecutter.properties.toml").readLines()
	.first { it.trim().startsWith("mod.version") }
	.substringAfter("\"").substringBefore("\"")
version = "$modVersion+mc${sc.current.version}"
base.archivesName = "misty-client"

// Mojang starts these versions with Java 8; the mod needs 17 (the launcher starts them so, like 1.16.5)
val requiredJava = JavaVersion.VERSION_17

// the interface (its drawing and its screens), the same in every version of the mod: plain Java, without the game
sourceSets.main {
	java.srcDir(rootProject.file("../../shared/src/main/java"))
	resources.srcDir(rootProject.file("../../shared/src/main/resources"))
}

dependencies {
	minecraft("com.mojang:minecraft:${sc.current.version}")
	loomx.applyMojangMappings()
	compileOnly("org.jspecify:jspecify:1.0.0")
	modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
	for (it in listOf("fabric-api-base", "fabric-resource-loader-v0", "fabric-key-binding-api-v1", "fabric-lifecycle-events-v1")) {
		val module = fabricApi.module(it, sc.properties["deps.fabric_api"])
		modImplementation(module)
		include(module)
	}
}

loom {
	runConfigs.all {
		runDirectory = rootProject.file("run")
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
			"loader" to sc.properties["mod.loader_min"],
			"java" to requiredJava.majorVersion,
		)
		val mixinProps = mapOf("java" to "JAVA_${requiredJava.majorVersion}")
		inputs.properties(props)
		filesMatching("fabric.mod.json") { expand(props) }
		filesMatching("*.mixins.json") { expand(mixinProps) }
	}
	withType<JavaCompile>().configureEach {
		options.release = requiredJava.majorVersion.toInt()
		options.encoding = "UTF-8"
		options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000"))
	}
	withType<Jar>().configureEach {
		from(rootProject.file("../../LICENSE.txt")) { rename { "LICENSE_misty-client.txt" } }
	}
}
