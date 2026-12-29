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

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.view.ToastView;
import online.mistylauncher.client.view.View;

/** Mistly's notifications ({@link ToastView}), drawn where the game draws its own: over the HUD and the menus. */
public final class Toasts {
	private static final ToastView VIEW = new ToastView();

	private Toasts() {
	}

	/** Game thread only. */
	public static void show(final Component title, final Component line) {
		VIEW.show(title.getString(), line.getString());
	}

	/** Once a frame (ToastMixin). */
	public static void draw(final GuiGraphicsExtractor graphics) {
		if (VIEW.empty()) {
			return;
		}
		VIEW.draw(Painter.begin(graphics), View.clock());
		Painter.end();
	}
}
