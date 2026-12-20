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

package online.mistylauncher.legacy.ui;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.opengl.GL11;

/**
 * Small notifications in the top right corner, over the game and its menus, as the game's toasts
 * in the newer versions (a Mistly friend online, a message…): one at a time, sliding in and out.
 */
public final class Toasts {
	private static final int W = 160;
	private static final int H = 32;
	private static final long SHOW_MS = 5_000;
	private static final long SLIDE_MS = 250;
	private static final int WAITING = 5;

	private static final class Toast {
		final String title;
		final String text;

		Toast(final String title, final String text) {
			this.title = title;
			this.text = text;
		}
	}

	private static final Deque<Toast> QUEUE = new ArrayDeque<Toast>();
	private static Toast current;
	private static long startedAt;

	private Toasts() {
	}

	/** Game thread: shows {@code title} and {@code text} once those before it are gone. */
	public static void show(final String title, final String text) {
		if (QUEUE.size() < WAITING) {
			QUEUE.add(new Toast(title, text));
		}
	}

	/** Game thread, once the frame (the world, the HUD and the menu) is drawn. */
	public static void draw() {
		long now = System.currentTimeMillis();
		if (current == null) {
			current = QUEUE.poll();
			startedAt = now;
			if (current == null) {
				return;
			}
		}
		long age = now - startedAt;
		if (age > SHOW_MS) {
			current = null;
			return;
		}
		float slide = age < SLIDE_MS ? (float)age / SLIDE_MS : age > SHOW_MS - SLIDE_MS ? (float)(SHOW_MS - age) / SLIDE_MS : 1.0F;
		Minecraft minecraft = Minecraft.getMinecraft();
		ScaledResolution resolution = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight);
		minecraft.entityRenderer.setupOverlayRendering();
		// over everything drawn before
		GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		int x = resolution.getScaledWidth() - (int)((W + 4) * slide);
		int y = 4;
		Ui.card(x, y, W, H, 0xFF0B1120, Ui.alpha(Ui.ACCENT, 0.5F));
		Ui.logo(x + 6, y + (H - 16) / 2, 16);
		Ui.text(Ui.font().trimStringToWidth(current.title, W - 34), x + 28, y + 6, Ui.ACCENT);
		Ui.text(Ui.font().trimStringToWidth(current.text, W - 34), x + 28, y + 18, Ui.TEXT);
	}
}
