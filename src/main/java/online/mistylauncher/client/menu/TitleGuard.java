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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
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
 *
 * <p>Some mods put their own screen in place of every title screen that opens (ForceCloseLoadingScreen
 * and its {@code TitleBridgeScreen}): refusing it opened a new title screen, which the mod replaced
 * again, without end, and the game never left its loading screen. So nothing is refused while the
 * game loads, nor from inside a title screen opened here, and a menu refused three times is let
 * through for good: it shows with the Mistly buttons (see {@link MistyTitle#modMenuButtons}).
 */
public final class TitleGuard {
	/**
	 * How many times in a row each mod's menu was refused: past {@link #TRIES}, it is let through.
	 * A refusal more than {@link #WINDOW_MS} after the last one starts again from one: going back to
	 * the title screen later in the game is not a loop, and the Mistly menu stays.
	 */
	private static final Map<Class<?>, long[]> REFUSED = new HashMap<>();
	private static final int TRIES = 3;
	private static final long WINDOW_MS = 2000L;
	/** A title screen opened here, instead of a mod's menu, is being opened. */
	private static boolean opening;

	private TitleGuard() {
	}

	/**
	 * The screen to open instead of {@code next} while {@code current} is shown: {@code next} itself
	 * when nothing changes; {@code null} to stay on the game's title screen; a new game's title
	 * screen when a mod's menu would come from somewhere else (after its welcome wizard).
	 */
	public static @Nullable Screen instead(final @Nullable Screen current, final @Nullable Screen next) {
		if (next == null || opening || !MistyClient.config().customMenu || !modMainMenu(next)
			|| online.mistylauncher.client.compat.Versions.overlay() != null) {
			return next;
		}
		long now = System.currentTimeMillis();
		long[] last = REFUSED.computeIfAbsent(next.getClass(), type -> new long[2]);
		last[0] = now - last[1] > WINDOW_MS ? 1 : last[0] + 1;
		last[1] = now;
		long refused = last[0];
		if (refused > TRIES) {
			if (refused == TRIES + 1) {
				MistyClient.LOG.info("Mistly menu gives way to {}: it keeps coming back", next.getClass().getName());
			}
			return next;
		}
		MistyClient.LOG.info("Mistly menu kept: {} would replace it", next.getClass().getName());
		return current instanceof TitleScreen && current.getClass() == TitleScreen.class ? null : new TitleScreen();
	}

	/** Opens {@code screen}, a title screen given by {@link #instead}, without guarding it again. */
	public static void open(final Screen screen) {
		opening = true;
		try {
			online.mistylauncher.client.compat.Versions.setScreen(screen);
		} finally {
			opening = false;
		}
	}

	/** A main menu of a mod, rather than of the game. */
	public static boolean modMainMenu(final Screen screen) {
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
