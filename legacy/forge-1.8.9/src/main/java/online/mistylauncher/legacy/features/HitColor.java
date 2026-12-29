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

package online.mistylauncher.legacy.features;

import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.ui.Palette;

/** The colour of the players and mobs that are hit, and the shake of the view when you are. */
public final class HitColor {
	private HitColor() {
	}

	/** Part {@code i} (red, green, blue, strength) of the colour of what is hit, {@code game}: the game's own. */
	public static float part(final int i, final float game) {
		Config config = Config.get();
		if (!config.hitColor) {
			return game;
		}
		if (i == 3) {
			return Math.max(0, Math.min(100, config.hitColorStrength)) / 100.0F;
		}
		int rgb = config.hitColorPick >= Palette.COLORS.length ? config.hitColorCustom : Palette.color(config.hitColorPick);
		return (rgb >> 16 - 8 * i & 0xFF) / 255.0F;
	}

	/** The degrees of the shake when you are hit. */
	public static float shake(final float degrees) {
		Config config = Config.get();
		return config.damageShake ? degrees * Math.max(0, Math.min(100, config.damageShakeStrength)) / 100.0F : degrees;
	}
}
