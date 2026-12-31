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

package online.mistylauncher.client.wear;

/**
 * The dark shades (art/dark_shades.bbmodel): one black bar across the face with a notch for the
 * nose, a glint on each lens, and temples that turn down behind the ears.
 *
 * <p>They are made on the pixels of the head itself, to be drawn a little bigger ({@link #SCALE}):
 * they then stand out from the face, and from the skin's second layer. A part is {parent (-1:
 * none), pivot x, y, z, rotation x, y, z}, a box {part, texture u, v, mirrored, corner x, y, z, size
 * x, y, z}: y down, the neck at 0, the front towards -z.
 */
public final class DarkShades {
	public static final float SCALE = 1.17F;

	/** The middle of the head, 4 over the neck, once made bigger. */
	public static final float[][] PARTS = {{-1.0F, 0.0F, -4.0F / SCALE, 0.0F, 0.0F, 0.0F, 0.0F}};
	/** The bar over the eyes, the bottom of the lenses, then the temple and its hook on each side. */
	public static final float[][] BOXES = {
		{0.0F, 0.0F, 0.0F, 0.0F, -4.0F, 0.0F, -4.0F, 8.0F, 1.0F, 1.0F},
		{0.0F, 0.0F, 3.0F, 0.0F, -4.0F, 1.0F, -4.0F, 3.0F, 1.0F, 1.0F},
		{0.0F, 9.0F, 3.0F, 0.0F, 1.0F, 1.0F, -4.0F, 3.0F, 1.0F, 1.0F},
		{0.0F, 0.0F, 6.0F, 0.0F, -4.0F, 0.0F, -3.0F, 1.0F, 1.0F, 7.0F},
		{0.0F, 0.0F, 6.0F, 1.0F, 3.0F, 0.0F, -3.0F, 1.0F, 1.0F, 7.0F},
		{0.0F, 18.0F, 6.0F, 0.0F, -4.0F, 1.0F, 3.0F, 1.0F, 1.0F, 1.0F},
		{0.0F, 18.0F, 6.0F, 1.0F, 3.0F, 1.0F, 3.0F, 1.0F, 1.0F, 1.0F}};

	private DarkShades() {
	}
}
