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

package online.mistylauncher.client.compat;

import java.lang.reflect.Field;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/**
 * In-Game Account Switcher (IAS): it puts its button and its "Current Account" line next to the
 * vanilla menu buttons, which the Mistly menu doesn't have, so they float in the middle. On the
 * Mistly menu, the button goes to the top right row of icons and the line is not shown.
 */
public final class AccountSwitcher {
	/** The button's message (IAS names it so, untranslated). */
	private static final String BUTTON = "In-Game Account Switcher";
	/** Where the line goes to be out of sight. */
	private static final int AWAY = -100_000;
	private static @Nullable Field textX;
	private static boolean looked;

	private AccountSwitcher() {
	}

	/** Moves IAS's button to (x, y) and hides its line. Called on each frame (IAS adds its button after the menu's init). */
	public static void place(final Screen screen, final int x, final int y) {
		for (GuiEventListener child : screen.children()) {
			if (child instanceof AbstractWidget widget && BUTTON.equals(widget.getMessage().getString())) {
				//? if >=1.19.3 {
				widget.setX(x);
				widget.setY(y);
				//?} else {
				/*widget.x = x;
				widget.y = y;
				*///?}
				hideText();
				return;
			}
		}
	}

	/** IAS 9 keeps the line's position in a static field of IASMinecraft, set again on each init. */
	private static void hideText() {
		if (!looked) {
			looked = true;
			try {
				Field field = Class.forName("ru.vidtu.ias.IASMinecraft").getDeclaredField("textX");
				field.setAccessible(true);
				textX = field;
			} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
				textX = null;
			}
		}
		if (textX != null) {
			try {
				textX.setInt(null, AWAY);
			} catch (ReflectiveOperationException | RuntimeException e) {
				textX = null;
			}
		}
	}
}
