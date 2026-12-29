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

package online.mistylauncher.client.features;

import net.minecraft.client.Minecraft;
//? if >=1.15
import net.minecraft.client.renderer.texture.DynamicTexture;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
//? if >=1.15
import online.mistylauncher.client.mixin.OverlayTextureAccessor;
import online.mistylauncher.client.ui.Palette;

/**
 * The colour of the players and mobs that are hit. The game keeps it in a small texture laid over every entity, whose
 * top half is that red: painted again when the setting changes, so it costs nothing while playing.
 * On 1.14 there is none: the colour is given as each entity is drawn (see LivingEntityTintMixin).
 */
public final class HitColor {
	/** The game's own, ARGB; its alpha is how much of the entity's own colour stays. */
	private static final int GAME = 0xB2FF0000;
	private static final int SIZE = 16;
	private static final int HIT_ROWS = 8;
	private static int painted = GAME;

	private HitColor() {
	}

	/** The colour asked for (ARGB, its alpha as the game's). */
	public static int color() {
		MistyConfig config = MistyClient.config();
		if (!config.hitColor) {
			return GAME;
		}
		int rgb = config.hitColorPick >= Palette.COLORS.length ? config.hitColorCustom : Palette.color(config.hitColorPick);
		int strength = Math.max(0, Math.min(100, config.hitColorStrength));
		return Math.round((100 - strength) * 2.55F) << 24 | rgb & 0xFFFFFF;
	}

	//? if >=1.15 {
	/** Each tick of the game. */
	public static void tick(final Minecraft minecraft) {
		int wanted = color();
		if (wanted == painted) {
			return;
		}
		painted = wanted;
		DynamicTexture texture = ((OverlayTextureAccessor)minecraft.gameRenderer.overlayTexture()).misty$texture();
		if (texture.getPixels() == null) {
			return;
		}
		for (int y = 0; y < HIT_ROWS; y++) {
			for (int x = 0; x < SIZE; x++) {
				// this game writes its colours the other way round
				texture.getPixels().setPixelRGBA(x, y, wanted & 0xFF00FF00 | (wanted & 0xFF) << 16 | wanted >> 16 & 0xFF);
			}
		}
		texture.upload();
	}
	//?}
	//? if <1.15 {
	/*// Part i (red, green, blue, strength) of the colour of what is hit, game: the game's own
	public static float part(final int i, final float game) {
		MistyConfig config = MistyClient.config();
		if (!config.hitColor) {
			return game;
		}
		if (i == 3) {
			return Math.max(0, Math.min(100, config.hitColorStrength)) / 100.0F;
		}
		int rgb = config.hitColorPick >= Palette.COLORS.length ? config.hitColorCustom : Palette.color(config.hitColorPick);
		return (rgb >> 16 - 8 * i & 0xFF) / 255.0F;
	}
	*///?}
}
