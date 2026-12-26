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
import online.mistylauncher.client.draw.Clouds;

/**
 * Behind the game's own menus, out of a world: black, and the clouds of the main menu at the bottom,
 * in the dark, so that the lists and the buttons over them stay easy to read.
 */
public final class BackdropView {
	private static final int NIGHT = 0x000A0F1E;
	private static final int FAR = 0xFF262A36;
	private static final int NEAR = 0xFF474C5E;
	/** Between two banks side by side, in units at full size. */
	private static final float APART = 1010.0F;

	private BackdropView() {
	}

	public static void draw(final Canvas canvas, final float time) {
		float width = canvas.width();
		float height = canvas.height();
		canvas.rect(0.0F, 0.0F, width, height, View.BLACK);
		float size = Math.min(1.0F, height / 1080.0F);
		float night = 430.0F * size;
		canvas.gradient(0.0F, height - night, width, night, NIGHT, 0xFF000000 | NIGHT);
		Clouds clouds = Clouds.get();
		clouds.bank(canvas, Clouds.LEFT, width * 0.14F, height - 26.0F * size, 0.8F * size, time + 1.0F, 0.0F, 0.0F, FAR, -1.0F);
		clouds.bank(canvas, Clouds.RIGHT, width * 0.86F, height - 40.0F * size, 0.88F * size, time + 2.4F, 0.0F, 0.0F, FAR, -1.0F);
		// as many as the window is wide
		int banks = (int)Math.ceil(width / (APART * size));
		for (int i = 0; i < banks; i++) {
			float x = width / 2.0F + (i - (banks - 1) / 2.0F) * APART * size;
			clouds.bank(canvas, Clouds.FRONT, x, height + 96.0F * size, 0.9F * size, time + i * 1.7F, 0.0F, 0.0F, NEAR, -1.0F);
		}
	}
}
