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

import net.minecraft.client.gui.GuiGraphicsExtractor;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.hud.HudEditorScreen;
import online.mistylauncher.client.ui.GridScreen;
import online.mistylauncher.client.ui.WardrobeScreen;
import online.mistylauncher.client.view.LoadingView;
import online.mistylauncher.client.view.View;

/**
 * Mistly's loading screen ({@link LoadingView}). While the game loads, neither its fonts nor the
 * mod's textures can be used yet: the view brings its own.
 */
public final class MistyLoading {
	/** The main menu takes its logo from here, when it opens. */
	static final LoadingView VIEW = new LoadingView();
	/** The whole logo stays this long when the game starts, and for the later loadings (a resource pack, a language…). */
	private static final float HOLD = 0.8F;
	private static final float HOLD_LATER = 0.15F;
	/** How long it takes to leave, when the menu does not take over. */
	private static final float LEAVE = 0.3F;
	/** The grid was made ready ({@link GridScreen#warm}). */
	private static boolean warm;

	private MistyLoading() {
	}

	/** The game loads its pictures again (a resource pack, a language…), even when a mod hides it: so do the screens that show some. */
	public static void reloaded() {
		GridScreen.reloaded();
		WardrobeScreen.reloaded();
		MistyTitle.reloaded();
	}

	/** A loading starts; {@code first}: the game's own, before anything else is shown. */
	public static void start(final boolean first) {
		VIEW.start(View.clock(), first ? HOLD : HOLD_LATER);
	}

	/**
	 * Draws a frame. {@code progress} is the game's (0 to 1), {@code done} says that it has really
	 * finished, {@code alpha} is its opacity over the screen under it.
	 */
	public static void draw(final GuiGraphicsExtractor graphics, final float progress, final boolean done, final float alpha) {
		Canvas canvas = Painter.begin(graphics);
		if (done) {
			MistyTitle.prepare(canvas);
		}
		// the last brick has landed, nothing moves: a longer frame is not seen
		if (!warm && VIEW.open(View.clock()) > -0.2F) {
			warm = true;
			GridScreen.warm(canvas);
			HudEditorScreen.warm(canvas);
		}
		VIEW.draw(canvas, View.clock(), progress, done, alpha);
		Painter.end();
	}

	/** Everything is loaded and the whole logo was seen: the menu may take over. */
	public static boolean ready() {
		return VIEW.open(View.clock()) >= 0.0F;
	}

	/** Its opacity: 1, then down to 0 once it is {@link #ready}. */
	public static float opacity() {
		return Math.max(0.0F, 1.0F - Math.max(0.0F, VIEW.open(View.clock())) / LEAVE);
	}
}
