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

package online.mistylauncher.legacy.menu;

import java.util.Iterator;
import net.minecraftforge.fml.common.ProgressManager;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.LoadingView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.hud.HudEditor;
import online.mistylauncher.legacy.ui.GridScreen;

/**
 * Mistly's loading screen ({@link LoadingView}) while Forge loads the game and its mods, in place of
 * Forge's (see the {@code SplashProgressMixin}): drawn by Forge's own thread, before the game can draw
 * anything. The main menu then ends it.
 */
public final class MistyLoading {
	/** The main menu takes its logo from here, when it opens. */
	static final LoadingView VIEW = new LoadingView();
	/** The whole logo stays this long. */
	private static final float HOLD = 0.8F;

	private static boolean started;
	/** It was shown, and the menu has not taken over yet. */
	private static volatile boolean shown;
	/** The grid and the editor were made ready ({@link GridScreen#warm}). */
	private static boolean warm;

	private MistyLoading() {
	}

	/** On Forge's thread: a frame of a window of this size, over Forge's. */
	public static void draw(final int width, final int height) {
		if (!started) {
			started = true;
			// Forge has not started any mod yet: the settings are not read
			Config.load();
			shown = Config.get().customMenu;
			VIEW.start(View.clock(), HOLD);
		}
		if (!shown) {
			return;
		}
		try {
			VIEW.draw(Painter.beginAlone(width, height), View.clock(), progress(), false, 1.0F);
		} catch (RuntimeException | LinkageError e) {
			// Forge's stays
			shown = false;
			System.err.println("[Mistly Client] loading screen: " + e);
		} finally {
			Painter.end();
		}
	}

	/** How far Forge is, from 0 to 1: its bars are one in the other, each inside a step of the one before. */
	private static float progress() {
		float done = 0.0F;
		float size = 1.0F;
		Iterator<ProgressManager.ProgressBar> bars = ProgressManager.barIterator();
		while (bars.hasNext()) {
			ProgressManager.ProgressBar bar = bars.next();
			int steps = Math.max(1, bar.getSteps());
			done += size * Math.max(0, bar.getStep() - 1) / steps;
			size /= steps;
		}
		return Math.min(1.0F, done);
	}

	/** The game is loaded: its last frames, in place of the main menu. False: the menu may take over. */
	static boolean end() {
		if (!shown) {
			return false;
		}
		Canvas canvas = Painter.begin();
		MistyTitle.prepare(canvas);
		// the last brick has landed, nothing moves: a longer frame is not seen
		if (!warm && VIEW.open(View.clock()) > -0.2F) {
			warm = true;
			GridScreen.warm(canvas);
			HudEditor.warm(canvas);
		}
		VIEW.draw(canvas, View.clock(), 1.0F, true, 1.0F);
		Painter.end();
		shown = VIEW.open(View.clock()) < 0.0F;
		return true;
	}

	/** It is still there, in place of the main menu. */
	static boolean shown() {
		return shown;
	}

	/** Another screen comes first (a server joined from the launcher, a mod's message): it does not end. */
	public static void skip() {
		shown = false;
	}
}
