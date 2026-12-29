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

package online.mistylauncher.client.hud;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Pictures;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.ui.GridScreen;
import online.mistylauncher.client.ui.MistyScreen;
import online.mistylauncher.client.ui.Spots;
import online.mistylauncher.client.view.EditorView;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The editor of the HUD, which Mistly's key (Right Shift) opens over the game: the modules that are on, each
 * where it sits, and {@link EditorView} over them, which moves and resizes them. Its button goes to the grid
 * that turns them on and off.
 */
public final class HudEditorScreen extends MistyScreen {
	private static final EditorView VIEW = new EditorView(Pictures::open);

	/** Its key is still down since it opened or closed the editor: held, it repeats itself, and would do the opposite at once. */
	private static boolean held;
	/** So is the inventory's, since it opened or closed the tray. */
	private boolean trayHeld;

	private final Spots spots = new Spots();
	private final List<Piece> pieces = new ArrayList<>();
	private final @Nullable String picked;

	/** A module in the view. Its state is read again each time, never kept: loading a preset replaces it. */
	private final class Piece extends EditorView.Piece {
		private final HudModule module;
		private HudManager.Bounds bounds = new HudManager.Bounds(0, 0, 0, 0);

		Piece(final HudModule module) {
			super(module.name().getString(), GridScreen.brief(module), module.id(), module.hasGear() ? () -> Versions.setScreen(new GridScreen(HudEditorScreen.this, module.id())) : null);
			this.module = module;
		}

		@Override
		protected boolean shown() {
			return this.module.state().enabled;
		}

		@Override
		protected void find() {
			this.bounds = HudManager.bounds(this.module, Minecraft.getInstance(), HudEditorScreen.this.width, HudEditorScreen.this.height, true);
			this.at(this.bounds.x(), this.bounds.y(), this.bounds.width(), this.bounds.height(), Math.clamp(this.module.state().anchor, 0, 8), HudManager.scale(this.module));
		}

		@Override
		protected void put(final int x, final int y, final int anchor) {
			HudManager.place(this.module, this.bounds, x, y, anchor, HudEditorScreen.this.width, HudEditorScreen.this.height);
		}

		@Override
		protected EditorView.Place place() {
			return place(this.module.state());
		}

		@Override
		protected void place(final EditorView.Place place) {
			MistyConfig.Module state = this.module.state();
			state.enabled = place.shown;
			state.anchor = place.anchor;
			state.x = place.x;
			state.y = place.y;
			state.scale = place.scale;
		}

		@Override
		protected EditorView.Place first() {
			return place(this.module.defaultState());
		}

		private static EditorView.Place place(final MistyConfig.Module state) {
			return new EditorView.Place(state.enabled, state.anchor, state.x, state.y, state.scale);
		}
	}

	public HudEditorScreen(final @Nullable Screen parent) {
		this(parent, null);
	}

	/** {@code picked}: the module it opens on; null: none is chosen. */
	public HudEditorScreen(final @Nullable Screen parent, final @Nullable String picked) {
		super(Component.translatable("misty.editor.title"), parent);
		this.picked = picked;
	}

	private static String text(final String key, final Object... with) {
		return Component.translatable(key, with).getString();
	}

	@Override
	protected float veil() {
		return 0.35F;
	}

	/** One sees the game as it is: the modules are placed on it. */
	@Override
	protected boolean blur() {
		return false;
	}

	@Override
	protected void init() {
		// not again when one comes back from the grid: what was done can still be undone
		if (VIEW.owner != this) {
			VIEW.owner = this;
			for (HudModule module : HudManager.modules()) {
				this.pieces.add(new Piece(module));
			}
			this.fill();
			if (this.picked != null) {
				VIEW.pick(this.picked);
			}
		}
		// it may have been let go in another screen
		this.trayHeld = false;
		this.spots.put(VIEW, this::addRenderableWidget);
	}

	private void fill() {
		KeyMapping inventory = Minecraft.getInstance().options.keyInventory;
		// a button of the mouse is for what is under it
		boolean opens = !inventory.isUnbound() && !inventory.saveString().startsWith("key.mouse");
		EditorView.Words words = new EditorView.Words();
		words.modules = text("misty.editor.modules");
		words.tray = text("misty.editor.tray") + (opens ? " (" + Versions.keyName(inventory) + ")" : "");
		words.undo = text("misty.editor.undo");
		words.redo = text("misty.editor.redo");
		words.grid = text("misty.editor.grid");
		words.reset = text("misty.editor.reset");
		words.done = text("gui.done");
		words.settings = text("misty.editor.settings");
		words.back = text("misty.editor.back");
		words.hide = text("misty.editor.hide");
		words.hint = text("misty.editor.hint");
		words.trayHint = text("misty.editor.tray.hint");
		words.away = text("misty.editor.away");
		words.hidden = text("misty.editor.hidden", "%s");
		words.several = text("misty.editor.several", "%s");
		VIEW.clear(words, this.pieces, () -> MistyClient.config().hudMagnet, () -> MistyClient.config().hudMagnet = !MistyClient.config().hudMagnet,
			this::modules, this::close);
	}

	/** In the game, its key opens it, or the panel of the modules when the player prefers it. */
	public static void tick(final KeyMapping key) {
		boolean game = Versions.screen() == null;
		if (game) {
			held &= key.isDown();
		}
		while (key.consumeClick()) {
			if (game && !held) {
				game = false;
				held = key.isDown();
				Versions.setScreen(MistyClient.config().sideMenu ? new GridScreen(null) : new HudEditorScreen(null));
			}
		}
	}

	/** Its key was pressed in a screen that it closes: {@code close}, unless one still holds the press that opened it. */
	public static void pressed(final Runnable close) {
		if (!held) {
			close.run();
			held = Versions.screen() == null;
		}
	}

	/** The menu of the modules; the one it was opened from, if so. */
	private void modules() {
		Versions.setScreen(this.parent instanceof GridScreen ? this.parent : new GridScreen(this));
	}

	/** Mistly's key: out, and out of the menu of the modules it was opened from. */
	private void leave() {
		if (this.parent instanceof GridScreen grid) {
			Versions.setScreen(grid.parent());
		} else {
			this.close();
		}
	}

	/** The game's textures were loaded again: so are the pictures of the tray. */
	public static void reloaded() {
		VIEW.forget();
	}

	/** Its key was let go in a screen: the game does not say so to {@link #tick}. */
	public static void released() {
		held = false;
	}

	/** Draws it once under the loading screen, as {@link GridScreen#warm}: the first time, its key opens it at once too. */
	public static void warm(final Canvas canvas) {
		try {
			new HudEditorScreen(null).fill();
			VIEW.start(View.clock(), -1.0F, -1.0F, 1.0F, 1, 1, false);
			VIEW.under(canvas);
			VIEW.draw(canvas);
		} catch (RuntimeException | LinkageError e) {
			MistyClient.LOG.warn("Misty: the editor of the HUD was not made ready", e);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		// under the emote wheel, the mouse is not for it
		boolean mouse = mouseX >= 0;
		VIEW.start(View.clock(), mouse ? Painter.mouseX() : -1.0F, mouse ? Painter.mouseY() : -1.0F, Painter.unit(), this.width, this.height, this.alt());
		VIEW.under(Painter.begin(graphics));
		Painter.end();
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			if (piece.on()) {
				HudManager.draw(graphics, this.minecraft, piece.module, piece.bounds, true);
			}
		}
		VIEW.draw(Painter.begin(graphics));
		Painter.end();
		this.spots.follow();
	}

	/** The magnet lets go while Alt is held. */
	private boolean alt() {
		//? if >=1.21.9 {
		return this.minecraft.hasAltDown();
		//?} else {
		/*return hasAltDown();
		*///?}
	}

	// ── the mouse and the keys: one object for an event since 1.21.9, its numbers before ──

	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		return press(event.button(), event.hasShiftDown()) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(final net.minecraft.client.input.MouseButtonEvent event) {
		return release(event.button(), event.hasShiftDown()) || super.mouseReleased(event);
	}
	//?} else {
	/*@Override
	public boolean mouseClicked(final double x, final double y, final int button) {
		return press(button, hasShiftDown()) || super.mouseClicked(x, y, button);
	}

	@Override
	public boolean mouseReleased(final double x, final double y, final int button) {
		return release(button, hasShiftDown()) || super.mouseReleased(x, y, button);
	}
	*///?}

	/** Takes a module, or opens its settings with the right button; false: the mouse is on a button. */
	private static boolean press(final int button, final boolean shift) {
		// the game's button numbers changed with SDL (26.3): the constants follow
		boolean right = button == InputConstants.MOUSE_BUTTON_RIGHT;
		return (right || button == InputConstants.MOUSE_BUTTON_LEFT) && VIEW.press(Painter.mouseX(), Painter.mouseY(), right, shift);
	}

	private static boolean release(final int button, final boolean shift) {
		return button == InputConstants.MOUSE_BUTTON_LEFT && VIEW.release(shift);
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		return VIEW.scroll((float)scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
	}

	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		return this.key(MistyClient.editorKey().matches(event), this.minecraft.options.keyInventory.matches(event), event.key(), InputConstants.getKey(event), event.hasShiftDown(), event.hasControlDown())
			|| super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(final net.minecraft.client.input.KeyEvent event) {
		this.trayHeld &= !this.minecraft.options.keyInventory.matches(event);
		return super.keyReleased(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		return this.key(MistyClient.editorKey().matches(keyCode, scanCode), this.minecraft.options.keyInventory.matches(keyCode, scanCode), keyCode, InputConstants.getKey(keyCode, scanCode), hasShiftDown(), hasControlDown())
			|| super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean keyReleased(final int keyCode, final int scanCode, final int modifiers) {
		this.trayHeld &= !this.minecraft.options.keyInventory.matches(keyCode, scanCode);
		return super.keyReleased(keyCode, scanCode, modifiers);
	}
	*///?}

	/** {@code closes}: it is Mistly's key, the one that opened it; {@code tray}: the inventory's. False: the key is not for the editor. */
	private boolean key(final boolean closes, final boolean tray, final int key, final InputConstants.Key named, final boolean shift, final boolean control) {
		if (closes) {
			pressed(this::leave);
			return true;
		}
		if (control) {
			return VIEW.control(named.getDisplayName().getString(), key - InputConstants.KEY_A, shift);
		}
		if (tray) {
			if (!this.trayHeld) {
				this.trayHeld = true;
				VIEW.tray();
			}
			return true;
		}
		int step = shift ? 10 : 1;
		return switch (key) {
			case InputConstants.KEY_LEFT -> VIEW.nudge(-step, 0);
			case InputConstants.KEY_RIGHT -> VIEW.nudge(step, 0);
			case InputConstants.KEY_UP -> VIEW.nudge(0, -step);
			case InputConstants.KEY_DOWN -> VIEW.nudge(0, step);
			case InputConstants.KEY_DELETE, InputConstants.KEY_BACKSPACE -> VIEW.hide();
			default -> false;
		};
	}

	/** Escape: lets go of what one holds, or closes the tray, then leaves. */
	@Override
	public void onClose() {
		if (!VIEW.back()) {
			this.close();
		}
	}

	private void close() {
		super.onClose();
	}

	@Override
	public void removed() {
		VIEW.release(false);
		MistyClient.config().save();
	}
}
