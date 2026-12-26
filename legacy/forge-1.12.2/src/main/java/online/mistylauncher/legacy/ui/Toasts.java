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
import online.mistylauncher.client.view.ToastView;
import online.mistylauncher.legacy.compat.Painter;
import org.lwjgl.opengl.GL11;

/**
 * Small notifications in the top right corner ({@link ToastView}), over the game and its menus, as
 * the game's toasts in the newer versions (a Mistly friend online, a message…): one at a time,
 * sliding in and out.
 */
public final class Toasts {
	private static final ToastView VIEW = new ToastView();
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

	private static final Deque<Toast> QUEUE = new ArrayDeque<>();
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
		if (current == null && QUEUE.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		if (current == null) {
			current = QUEUE.poll();
			startedAt = now;
		}
		long age = now - startedAt;
		if (age > SHOW_MS) {
			current = null;
			return;
		}
		Minecraft.getMinecraft().entityRenderer.setupOverlayRendering();
		// over everything drawn before
		GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		VIEW.draw(Painter.begin(), current.title, current.text, Math.min(1.0F, Math.min(age, SHOW_MS - age) / (float)SLIDE_MS));
		Painter.end();
	}
}
