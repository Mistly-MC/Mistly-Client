stonecutter active "1.15.2"

// Conditions in the sources: //? if <1.15 { ... //?}
stonecutter parameters {
	// Same as the main project's: text replaced for the versions older than `depuis`
	fun remplace(nouveau: String, ancien: String, depuis: String) {
		replacements.regex(current.parsed < depuis) {
			replace(java.util.regex.Pattern.compile(nouveau), ancien, java.util.regex.Pattern.compile("(?!)"), "")
		}
	}

	// Before 1.15: no pose stack nor RenderSystem (the GL state manager), the window a field
	remplace("com\\.mojang\\.blaze3d\\.vertex\\.PoseStack", "online.mistylauncher.client.compat.PoseStack", "1.15")
	remplace("com\\.mojang\\.blaze3d\\.systems\\.RenderSystem", "online.mistylauncher.client.compat.RenderSystem", "1.15")
	remplace("\\.getWindow\\(\\)", ".window", "1.15")
	// the client's level was MultiPlayerLevel, an entity's position its x, y and z fields
	remplace("\\bClientLevel\\b", "MultiPlayerLevel", "1.15")
	remplace("player\\.getX\\(\\)", "player.x", "1.15")
	remplace("player\\.getY\\(\\)", "player.y", "1.15")
	remplace("player\\.getZ\\(\\)", "player.z", "1.15")
	// the client's chunks only got the server's MOTION_BLOCKING height map before 1.15
	remplace("Heightmap\\.Types\\.WORLD_SURFACE", "Heightmap.Types.MOTION_BLOCKING", "1.15")
}
