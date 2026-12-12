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

import java.util.Locale;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the Mistly menu when a mod swaps its own main menu in for the game's.
 *
 * <p>The Mistly menu is the game's own title screen, redrawn. Some modpacks replace that screen as
 * soon as it opens with a menu of theirs (PackCore, the menu of SkyBlock Enhanced: its
 * {@code SBETitleScreen}), and the Mistly menu was gone. While the Mistly menu is on, such a swap is
 * refused: the game's title screen, so the Mistly menu, stays. Turned off, the modpack's menu shows
 * as before.
 *
 * <p>A mod's main menu is a subclass of the game's title screen, or a screen of a mod whose class is
 * named like one ({@code …TitleScreen}, {@code …MainMenu…}). The game's screens, Mistly's and every
 * other mod screen (mod list, welcome wizard, settings…) open as usual.
 */
public final class TitleGuard {
	private TitleGuard() {
	}

	/**
	 * The screen to open instead of {@code next} while {@code current} is shown: {@code next} itself
	 * when nothing changes; {@code null} to stay on the game's title screen; a new game's title
	 * screen when a mod's menu would come from somewhere else (after its welcome wizard).
	 */
	public static @Nullable Screen instead(final @Nullable Screen current, final @Nullable Screen next) {
		if (next == null || !MistyClient.config().customMenu || !modMainMenu(next)) {
			return next;
		}
		MistyClient.LOG.info("Mistly menu kept: {} would replace it", next.getClass().getName());
		return current instanceof TitleScreen && current.getClass() == TitleScreen.class ? null : new TitleScreen();
	}

	/** A main menu of a mod, rather than of the game. */
	static boolean modMainMenu(final Screen screen) {
		Class<?> type = screen.getClass();
		String name = type.getName();
		if (type == TitleScreen.class || name.startsWith("net.minecraft.") || name.startsWith("com.mojang.")
			|| name.startsWith("online.mistylauncher.")) {
			return false;
		}
		if (screen instanceof TitleScreen) {
			return true;
		}
		String simple = type.getSimpleName().toLowerCase(Locale.ROOT);
		return simple.endsWith("titlescreen") || simple.contains("mainmenu");
	}
}
