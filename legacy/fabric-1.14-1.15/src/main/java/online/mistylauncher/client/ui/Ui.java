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

import net.minecraft.client.gui.Font;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Colours and drawing helpers of the HUD modules, drawn with the game's own font. The screens are drawn by the views ({@code shared/}). */
public final class Ui {
	public static final int INK = 0xFF0A0F1D;
	public static final int ACCENT = 0xFF9CC0FF;
	public static final int FILL = 0xFF6F9CFF;
	public static final int TEXT = 0xFFEEF3FF;
	public static final int MUTED = 0xFFA3B0CB;
	public static final int DIM = 0xFF6F7C99;
	public static final int TRACK = 0x26FFFFFF;

	private Ui() {
	}

	/** Same colour with another opacity (0..1). */
	public static int alpha(final int color, final float alpha) {
		int a = Math.round((color >>> 24) * net.minecraft.util.Mth.clamp(alpha, 0.0F, 1.0F));
		return a << 24 | color & 0xFFFFFF;
	}

	/** Rectangle with its four corner pixels cut: the pixel-art rounding of the launcher. */
	public static void panel(final GuiGraphics graphics, final int x, final int y, final int width, final int height, final int color) {
		if (width < 3 || height < 3) {
			graphics.fill(x, y, x + width, y + height, color);
			return;
		}
		graphics.fill(x + 1, y, x + width - 1, y + 1, color);
		graphics.fill(x, y + 1, x + width, y + height - 1, color);
		graphics.fill(x + 1, y + height - 1, x + width - 1, y + height, color);
	}

	public static void centered(final GuiGraphics graphics, final Font font, final Component text, final int centerX, final int y, final int color) {
		graphics.drawString(font, text, centerX - online.mistylauncher.client.compat.Texts.width(font, text) / 2, y, color, false);
	}

	/** The same for a text the game holds as a string. */
	public static void centered(final GuiGraphics graphics, final Font font, final String text, final int centerX, final int y, final int color) {
		graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
	}
}
