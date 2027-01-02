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

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.features.Piggyback;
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

	/** With a button, pressed by the mouse in a menu, and by the key that accepts while one plays. Game thread only. */
	public static void show(final Component title, final Component line, final Component button, final Runnable action) {
		VIEW.show(title.getString(), line.getString(), button.getString(), action);
	}

	/** A button of the mouse, before the screen gets it; true: it was for the notification. */
	public static boolean click(final int button, final boolean down) {
		return down && button == InputConstants.MOUSE_BUTTON_LEFT && Versions.screen() != null && !VIEW.empty() && VIEW.click(Painter.mouseX(), Painter.mouseY());
	}

	/** The key that accepts, or the one that declines. */
	public static void answer(final boolean yes) {
		if (yes) {
			VIEW.press();
		} else {
			VIEW.refuse();
		}
	}

	/** Once a frame (ToastMixin). */
	public static void draw(final GuiGraphicsExtractor graphics) {
		if (VIEW.empty()) {
			return;
		}
		boolean menu = Versions.screen() != null;
		VIEW.draw(Painter.begin(graphics), View.clock(), menu ? null : Piggyback.acceptKeyName(), menu ? Painter.mouseX() : -1.0F, menu ? Painter.mouseY() : -1.0F);
		Painter.end();
	}
}
