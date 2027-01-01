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

package online.mistylauncher.client.draw;

/**
 * What the game must do for a {@link Canvas}: send its quads to the graphics card. One small class
 * per way the game draws (in each version's {@code compat}); everything above it is common.
 */
public interface Target {
	/** The canvas' own texture: white, with the alpha of the letters, icons and rounded corners. */
	int SHEET = 0;
	/** The bricks of the clouds, and the same at half its size for small windows. */
	int CLOUDS = 1;
	int CLOUDS_HALF = 2;
	/** Mistly's icon, at the sizes the interface shows it. */
	int BRAND = 3;
	/** From here on, the pictures of the views ({@link Picture}), up to {@link #TEXTURES}. */
	int PICTURES = 4;
	int TEXTURES = 24;

	/** The rows {@code from} to {@code to} (excluded) of the sheet changed; it may also have grown. */
	void sheet(byte[] alpha, int width, int height, int from, int to);

	/** On another thread: turns pixels (ARGB) into what {@link #keep} sends to the graphics card. */
	Object prepare(int[] argb, int width, int height);

	/** Keeps a prepared picture under this number, until the next one. */
	void keep(int texture, Object prepared);

	/**
	 * Draws {@code count} quads of this texture, in one go. Each has 8 numbers in {@code quads}: its
	 * left, top, right and bottom in pixels of the window, then the same in the texture (0 to 1);
	 * and 2 colours in {@code colors}: at its top and at its bottom. They are read before this returns.
	 */
	void draw(int texture, float[] quads, int[] colors, int count);

	/**
	 * Text in the game's own font, for the writings Geist does not have; {@code size} is its height in pixels.
	 * {@code cut}: nothing of it is drawn out of this area, left, top, right and bottom in pixels of the
	 * window; null when all of it is inside. It is read before this returns.
	 */
	void text(String text, float x, float centerY, float size, int color, float[] cut);

	float textWidth(String text, float size);

	/**
	 * Items of the game, over what was drawn so far: {@code count} of them, each with 4 numbers in {@code at}, its left,
	 * its top and its size in pixels of the window, then 1 when {@code cut} is for it: nothing of it is drawn
	 * out of this area, left, top, right and bottom. They are read before this returns.
	 */
	void items(String[] items, float[] at, int count, float[] cut);
}
