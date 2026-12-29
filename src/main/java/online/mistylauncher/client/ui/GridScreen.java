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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.achievements.Achievements;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Pictures;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.hud.HudEditorScreen;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.view.GridView;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * Everything Mistly adds to the game, on a grid ({@link GridView}): the editor of the HUD
 * ({@link HudEditorScreen}) opens it over the game, the gear over the main menu. What is on it is in
 * {@link Tiles}, the settings behind the gears in {@link Pages}.
 */
public final class GridScreen extends ViewScreen {
	private static final GridView VIEW = new GridView(Pictures::open);
	private static final GridView.Host HOST = (x, y, size) -> PlayerPreview.face(Painter.graphics(), x, y, size);

	/** The module whose settings it opens on; null: the tab it was left on. */
	private final @Nullable String module;
	/** The other menu was just chosen on its page: the same page, not the one of a module the editor asked for. */
	private boolean turned;
	/** The changes of the achievements shown ({@link Achievements#changes}); -1: they were not looked at yet. */
	private int achievements = -1;

	public GridScreen(final @Nullable Screen parent) {
		this(parent, null);
	}

	public GridScreen(final @Nullable Screen parent, final @Nullable String module) {
		super(Component.translatable("misty.settings.title"), parent, VIEW);
		this.module = module;
	}

	/** The name of a module on its tile, here as in the tray of the editor. */
	public static String brief(final HudModule module) {
		return Tiles.name(module.id(), module.name().getString());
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
			MistyClient.LOG.warn("Misty: the grid was not made ready", e);
		}
	}

	@Override
	protected void fill() {
		Tiles.fill(VIEW, this);
		//? if >=1.20.5
		VIEW.blurred = this.minecraft.options.menuBackgroundBlurriness().get() > 0 && !this.clear();
		VIEW.enter();
		if (this.module != null) {
			// opened for them by the editor: back to it, not to the grid
			VIEW.open(this.module, !this.turned && this.parent instanceof HudEditorScreen ? this::close : null);
		}
	}

	/** The menu of the modules is the other one now: opened again, on the same page. */
	void turn() {
		GridScreen other = new GridScreen(this.parent, "look");
		other.turned = true;
		Versions.setScreen(other);
	}

	/** The panel on the side leaves the game as it is. */
	private boolean clear() {
		return VIEW.side && this.minecraft.level != null;
	}

	@Override
	protected float veil() {
		return this.clear() ? 0.0F : super.veil();
	}

	@Override
	protected boolean blur() {
		return !this.clear();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, HOST, time, mouseX, mouseY);
	}

	@Override
	public void tick() {
		super.tick();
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

	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		return KeyBinds.pressed(InputConstants.getKey(event), event.key() == InputConstants.KEY_ESCAPE) || this.closes(MistyClient.editorKey().matches(event)) || super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		return KeyBinds.clicked(event.button(), event.button() == InputConstants.MOUSE_BUTTON_LEFT) || super.mouseClicked(event, doubleClick);
	}
	//?} else {
	/*	@Override
	public boolean mouseClicked(final double x, final double y, final int button) {
		return KeyBinds.clicked(button, button == 0) || super.mouseClicked(x, y, button);
	}

	@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		return KeyBinds.pressed(InputConstants.getKey(keyCode, scanCode), keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) || this.closes(MistyClient.editorKey().matches(keyCode, scanCode)) || super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

	/** The keys were changed: the one that closes the grid may be another. */
	static void keyChanged() {
		VIEW.key(Tiles.closeKey());
	}

	/** Mistly's key closes it, and the editor it was opened from; not while one writes: Shift makes the capitals. */
	private boolean closes(final boolean key) {
		if (!key || this.spots.writing()) {
			return false;
		}
		HudEditorScreen.pressed(() -> Versions.setScreen(this.parent instanceof HudEditorScreen editor ? editor.parent() : this.parent));
		return true;
	}
}
