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

package online.mistylauncher.client.view;

import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Picture;

/** What the player chose for all the screens of Mistly: their size, their colour, their corners, their animations. */
public final class Look {
	/** The colours, by the name of their text (misty.color.*); the first one is Mistly's. */
	public static final String[] NAMES = { "blue", "purple", "pink", "red", "orange", "green" };
	/** Behind what is on: at the top, at the bottom, and the light over it. */
	private static final int[][] COLORS = {
		{ 0xFF1B3064, 0xFF3B5AA3, 0xFF82AAFF },
		{ 0xFF37205F, 0xFF6A47A6, 0xFFC0A0FF },
		{ 0xFF5A2044, 0xFF9C4577, 0xFFFFA3D2 },
		{ 0xFF591F25, 0xFF9E444C, 0xFFFFA0A0 },
		{ 0xFF543012, 0xFF9A6230, 0xFFFFC890 },
		{ 0xFF14432F, 0xFF317A57, 0xFF90ECC0 },
	};
	private static final float[] SIZES = { 0.85F, 1.0F, 1.15F };
	/** How many sizes there are; the middle one is the usual. */
	public static final int SIZE_COUNT = SIZES.length;

	// the pictures are painted on another thread
	private static volatile int[] color = COLORS[0];
	private static float size = 1.0F;
	private static int panel = 0xE6000000;

	private Look() {
	}

	/** Puts the player's choices in use. {@code size} and {@code chosen} count from 0; {@code opacity} is the one of the panel, in hundredths; {@code square}: no round corner. */
	public static void set(final boolean animations, final int size, final int chosen, final int opacity, final boolean square) {
		Ease.still = !animations;
		Look.size = SIZES[Math.max(0, Math.min(SIZES.length - 1, size))];
		panel = Math.round(255.0F * Ease.clamp(opacity / 100.0F, 0.4F, 1.0F)) << 24;
		int[] next = COLORS[Math.max(0, Math.min(COLORS.length - 1, chosen))];
		if (next != color || square != Canvas.square) {
			color = next;
			Canvas.square = square;
			Picture.changed();
		}
	}

	static float size() {
		return size;
	}

	static int top() {
		return color[0];
	}

	static int bottom() {
		return color[1];
	}

	static int glow() {
		return color[2];
	}

	/** The panel over a game that is blurred. */
	static int panel() {
		return panel;
	}

	/** The panel over a game that is not: less of it shows through, or the texts are hard to read. */
	static int clear() {
		return 255 - Math.round((255 - (panel >>> 24)) * 0.4F) << 24;
	}

	/** What to show for this colour among the others. */
	public static int swatch(final int i) {
		return COLORS[i][1];
	}
}
