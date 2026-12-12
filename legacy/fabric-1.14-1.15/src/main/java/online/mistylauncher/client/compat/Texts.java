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

package online.mistylauncher.client.compat;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * Text before 1.16: the font draws and measures strings (with § codes), widgets hold strings, and
 * a style's colour is one of the 16 chat colours (no RGB).
 */
public final class Texts {
	private static final ChatFormatting[] COLORS = {
		ChatFormatting.BLACK, ChatFormatting.DARK_BLUE, ChatFormatting.DARK_GREEN, ChatFormatting.DARK_AQUA, ChatFormatting.DARK_RED,
		ChatFormatting.DARK_PURPLE, ChatFormatting.GOLD, ChatFormatting.GRAY, ChatFormatting.DARK_GRAY, ChatFormatting.BLUE, ChatFormatting.GREEN,
		ChatFormatting.AQUA, ChatFormatting.RED, ChatFormatting.LIGHT_PURPLE, ChatFormatting.YELLOW, ChatFormatting.WHITE,
	};
	private static final int[] RGB = {
		0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF,
		0xFFFF55, 0xFFFFFF,
	};

	private Texts() {
	}

	/** The text as the font draws it (its colours as § codes). */
	public static String str(final Component text) {
		return text.getColoredString();
	}

	public static int width(final Font font, final Component text) {
		return font.width(str(text));
	}

	public static int width(final Font font, final String text) {
		return font.width(text);
	}

	public static List<String> split(final Font font, final Component text, final int width) {
		return font.split(str(text), width);
	}

	/** The chat colour nearest to an RGB colour. */
	public static ChatFormatting nearest(final int rgb) {
		int r = rgb >> 16 & 0xFF;
		int g = rgb >> 8 & 0xFF;
		int b = rgb & 0xFF;
		int best = 15;
		int bestDistance = Integer.MAX_VALUE;
		for (int i = 0; i < RGB.length; i++) {
			int dr = r - (RGB[i] >> 16 & 0xFF);
			int dg = g - (RGB[i] >> 8 & 0xFF);
			int db = b - (RGB[i] & 0xFF);
			int distance = dr * dr + dg * dg + db * db;
			if (distance < bestDistance) {
				bestDistance = distance;
				best = i;
			}
		}
		return COLORS[best];
	}
}
