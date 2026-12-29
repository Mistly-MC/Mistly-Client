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

import net.minecraft.client.Minecraft;
import online.mistylauncher.client.view.ToastView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.compat.Painter;
import org.lwjgl.opengl.GL11;

/** Mistly's notifications ({@link ToastView}), over the game and its menus. */
public final class Toasts {
	private static final ToastView VIEW = new ToastView();

	private Toasts() {
	}

	/** Game thread only. */
	public static void show(final String title, final String text) {
		VIEW.show(title, text);
	}

	/** Game thread, once the frame (the world, the HUD and the menu) is drawn. */
	public static void draw() {
		if (VIEW.empty()) {
			return;
		}
		Minecraft.getMinecraft().entityRenderer.setupOverlayRendering();
		// over everything drawn before
		GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		VIEW.draw(Painter.begin(), View.clock());
		Painter.end();
	}
}
