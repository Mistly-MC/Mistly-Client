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
 * Puts the Mistly menu in place of every main menu while it is on, whatever the other mods do.
 *
 * <p>The game's title screen, and a mod's main menu (a subclass of it, or a mod screen named like one:
 * {@code …TitleScreen}, {@code …MainMenu…}: PackCore, SkyBlock Enhanced…), give way to
 * {@link MistyMenuScreen}, the Mistly menu as a screen of its own. Being no title screen, the mods
 * that change the title screen (buttons, FancyMenu layouts) or put their screen in place of each one
 * (ForceCloseLoadingScreen) leave it alone: no endless swapping. The game's screens, Mistly's and the
 * other mod screens (mod list, welcome wizard, settings…) open as usual. Turned off in the Mistly
 * settings, the game's title screen and the modpacks' menus show as before.
 *
 * <p>While the game loads (loading overlay), its first title screen is kept under the overlay, where
 * some mods wait for it; {@link #tick} swaps it for the Mistly menu once the game is loaded.
 */
public final class TitleGuard {
	/** Swaps in a row: past {@link #LOOP}, something keeps replacing the Mistly menu, and it gives way. */
	private static int swaps;
	private static long lastSwap;
	private static final int LOOP = 20;
	private static final long WINDOW_MS = 2000L;
	/** A screen given by {@link #instead} is being opened: it is not guarded again. */
	private static boolean opening;

	private TitleGuard() {
	}

	/**
	 * The screen to open instead of {@code next}: {@code next} itself when nothing changes, the
	 * Mistly menu in place of a main menu, {@code null} to stay on the Mistly menu already shown.
	 */
	public static @Nullable Screen instead(final @Nullable Screen current, final @Nullable Screen next) {
		if (next == null || opening || !MistyClient.config().customMenu || !mainMenu(next)
			|| online.mistylauncher.client.compat.Versions.overlay() != null || looping()) {
			return next;
		}
		MistyClient.LOG.info("Mistly menu in place of {}", next.getClass().getName());
		return current instanceof MistyMenuScreen ? null : new MistyMenuScreen();
	}

	/** Once the game is loaded: a main menu on screen (the first one, or one opened another way) becomes the Mistly menu. */
	public static void tick() {
		Screen screen = online.mistylauncher.client.compat.Versions.screen();
		if (screen == null || !MistyClient.config().customMenu || !mainMenu(screen)
			|| online.mistylauncher.client.compat.Versions.overlay() != null || looping()) {
			return;
		}
		open(new MistyMenuScreen());
	}

	/** Counts a swap; true when the Mistly menu keeps being replaced (a mod fighting it): it gives way, once logged. */
	private static boolean looping() {
		long now = System.currentTimeMillis();
		swaps = now - lastSwap > WINDOW_MS ? 1 : swaps + 1;
		lastSwap = now;
		if (swaps == LOOP + 1) {
			MistyClient.LOG.warn("Mistly menu gives way: another mod keeps replacing it");
		}
		return swaps > LOOP;
	}

	/** Opens {@code screen}, given by this guard, without guarding it again. */
	public static void open(final Screen screen) {
		opening = true;
		try {
			online.mistylauncher.client.compat.Versions.setScreen(screen);
		} finally {
			opening = false;
		}
	}

	/** A main menu: the game's title screen, or a mod's. */
	public static boolean mainMenu(final Screen screen) {
		return screen instanceof TitleScreen || modMainMenu(screen);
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
