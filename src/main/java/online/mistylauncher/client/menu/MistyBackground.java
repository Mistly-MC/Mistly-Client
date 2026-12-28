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

package online.mistylauncher.client.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.BackdropView;
import online.mistylauncher.client.view.View;

/**
 * What is behind the game's own menus out of a world (worlds, servers, options, loading a world…):
 * the clouds of the Mistly menu in the dark ({@link BackdropView}) instead of the panorama, or the
 * landscape of the classic one. Their buttons, sliders and lists take the same look from the mod's
 * textures (assets/minecraft/…, made by art/widgets.mjs).
 */
public final class MistyBackground {
	/** Over the clouds, under the rows of a list; then the line at its top and bottom (as art/widgets.mjs makes them). */
	public static final int LIST = 0x73000000;
	public static final int LINE = 0xFF1C1C20;
	/** Over the landscape: one reads on it. */
	private static final int VEIL = 0x73000000;

	private MistyBackground() {
	}

	public static void draw(final GuiGraphicsExtractor graphics) {
		behind(Painter.begin(graphics));
		Painter.end();
	}

	private static void behind(final Canvas canvas) {
		if (MistyClient.config().classicMenu) {
			MistyTitle.landscape(canvas);
			canvas.rect(0.0F, 0.0F, canvas.width(), canvas.height(), VEIL);
		} else {
			BackdropView.draw(canvas, View.clock());
		}
	}

	//? if <1.20.2 {
	/*/^*
	 * Behind a list of the game, which had dirt of its own there (some screens draw nothing else
	 * behind it): the same clouds between two heights, darker under its rows. In GUI pixels.
	 ^/
	public static void list(final GuiGraphicsExtractor graphics, final int left, final int right, final int top, final int bottom, final int from, final int to) {
		Canvas canvas = Painter.begin(graphics);
		float unit = 1.0F / Painter.unit();
		canvas.push();
		canvas.clip(left * unit, from * unit, (right - left) * unit, (to - from) * unit);
		behind(canvas);
		canvas.rect(left * unit, top * unit, (right - left) * unit, (bottom - top) * unit, LIST);
		canvas.rect(left * unit, (top - 1) * unit, (right - left) * unit, unit, LINE);
		canvas.rect(left * unit, bottom * unit, (right - left) * unit, unit, LINE);
		canvas.pop();
		Painter.end();
	}
	*///?}
}
