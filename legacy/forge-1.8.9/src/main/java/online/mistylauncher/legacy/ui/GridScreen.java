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

import net.minecraft.client.gui.GuiScreen;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.GridView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.achievements.Achievements;
import online.mistylauncher.legacy.compat.Pictures;
import online.mistylauncher.legacy.hud.HudEditor;
import online.mistylauncher.legacy.hud.HudModule;
import online.mistylauncher.legacy.net.MistyNetwork;
import org.lwjgl.input.Keyboard;

/**
 * Everything Mistly adds to the game, on a grid ({@link GridView}): the editor of the HUD
 * ({@link HudEditor}) opens it over the game, the gear over the main menu. What is on it is in
 * {@link Tiles}, the settings behind the gears in {@link Pages}.
 */
public final class GridScreen extends ViewScreen {
	private static final GridView VIEW = new GridView(Pictures::open);
	private static final GridView.Host HOST = (x, y, size) -> SelfSkin.face(x, y, size);

	/** The module whose settings it opens on; null: the tab it was left on. */
	private final String module;
	/** The other menu was just chosen on its page: the same page, not the one of a module the editor asked for. */
	private boolean turned;
	/** The changes of the achievements shown ({@link Achievements#changes}); -1: they were not looked at yet. */
	private int achievements = -1;

	public GridScreen(final GuiScreen parent) {
		this(parent, null);
	}

	public GridScreen(final GuiScreen parent, final String module) {
		super(parent, VIEW);
		this.module = module;
	}

	/** The name of a module on its tile, here as in the tray of the editor. */
	public static String brief(final HudModule module) {
		return Tiles.name(module.id(), module.name());
	}

	/** The game's textures were loaded again: so are the pictures of the tiles. */
	public static void reloaded() {
		VIEW.sprites.forget();
	}

	/**
	 * Draws the grid once under the loading screen, which hides it. The first time takes up to 100 ms (its
	 * classes are read, its actions linked, its letters made): it would be seen in the middle of a game.
	 */
	public static void warm(final Canvas canvas) {
		try {
			Tiles.fill(VIEW, new GridScreen(null));
			VIEW.hud = null;
			VIEW.enter();
			VIEW.draw(canvas, HOST, View.clock(), -1.0F, -1.0F);
		} catch (RuntimeException | LinkageError e) {
			System.err.println("[Mistly Client] the grid was not made ready: " + e);
		}
	}

	@Override
	protected void fill() {
		Tiles.fill(VIEW, this);
		VIEW.enter();
		if (this.module != null) {
			// opened for them by the editor: back to it, not to the grid
			VIEW.open(this.module, !this.turned && this.parent instanceof HudEditor ? this::close : null);
		}
	}

	/** The menu of the modules is the other one now: opened again, on the same page. */
	void turn() {
		GridScreen other = new GridScreen(this.parent, "look");
		other.turned = true;
		this.mc.displayGuiScreen(other);
	}

	/** The panel on the side leaves the game as it is. */
	private boolean clear() {
		return VIEW.side && this.mc.theWorld != null;
	}

	@Override
	protected float veil() {
		return this.clear() ? 0.0F : super.veil();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, HOST, time, mouseX, mouseY);
	}

	@Override
	public void updateScreen() {
		if (!VIEW.onFeats()) {
			return;
		}
		if (this.achievements < 0) {
			// first look at them: what the site knows is asked again
			MistyNetwork.refreshAchievements();
		}
		int changes = Achievements.changes();
		if (this.achievements >= 0 && this.achievements != changes) {
			VIEW.newFeats();
		}
		this.achievements = changes;
		VIEW.kept(AchievementsTab.kept());
	}

	/** Where it was opened from. */
	public GuiScreen parent() {
		return this.parent;
	}

	/** The keys were changed: the one that closes the grid may be another. */
	static void keyChanged() {
		VIEW.key(Tiles.closeKey());
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (!KeyBinds.clicked(button)) {
			super.mouseClicked(mouseX, mouseY, button);
		}
	}

	@Override
	protected void keyTyped(final char typed, final int key) {
		if (KeyBinds.pressed(typed, key)) {
			return;
		}
		// Mistly's key closes it, and the editor it was opened from: not while one writes (Shift makes the capitals), nor while it is still down
		if (key != 0 && key == Keys.EDITOR.getKeyCode() && !this.spots.writing()) {
			if (!Keyboard.isRepeatEvent()) {
				this.mc.displayGuiScreen(this.parent instanceof HudEditor ? ((HudEditor)this.parent).parent : this.parent);
			}
			return;
		}
		super.keyTyped(typed, key);
	}
}
