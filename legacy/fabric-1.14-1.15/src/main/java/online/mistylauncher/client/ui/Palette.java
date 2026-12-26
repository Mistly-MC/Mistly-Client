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

package online.mistylauncher.client.ui;

import net.minecraft.util.Mth;

/** The colours a setting can pick (hitboxes, saturation, chunk viewer). */
public final class Palette {
	/** ARGB colours, with their name key ({@code misty.color.<name>}). */
	public static final int[] COLORS = { 0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55, 0xFF55FFFF, 0xFF6F9CFF, 0xFFAA55FF, 0xFFFF77DD, 0xFF000000 };
	public static final String[] NAMES = { "white", "red", "orange", "yellow", "green", "cyan", "blue", "purple", "pink", "black" };

	private Palette() {
	}

	/** {@code index} kept inside the palette. */
	public static int index(final int index) {
		return Mth.clamp(index, 0, COLORS.length - 1);
	}

	public static int color(final int index) {
		return COLORS[index(index)];
	}
}
