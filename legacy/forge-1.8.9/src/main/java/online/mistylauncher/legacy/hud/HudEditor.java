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

package online.mistylauncher.legacy.hud;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.EditorView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.compat.Pictures;
import online.mistylauncher.legacy.menu.MistyBackground;
import online.mistylauncher.legacy.ui.GridScreen;
import online.mistylauncher.legacy.ui.MistyScreen;
import online.mistylauncher.legacy.ui.Spots;
import online.mistylauncher.legacy.ui.Ui;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * The editor of the HUD, which Mistly's key (Right Shift) opens over the game: the modules that are on, each
 * where it sits, and {@link EditorView} over them, which moves and resizes them. Its button goes to the grid
 * that turns them on and off.
 */
public final class HudEditor extends MistyScreen {
	private static final EditorView VIEW = new EditorView(Pictures::open);

	private final Spots spots = new Spots(VIEW);
	private final List<Piece> pieces = new ArrayList<Piece>();
	private final String picked;

	/** A module in the view. Its state is read again each time, never kept: loading a preset replaces it. */
	private final class Piece extends EditorView.Piece {
		private final HudModule module;
		private Hud.Bounds bounds = new Hud.Bounds(0, 0, 0, 0);

		Piece(final HudModule module) {
			super(module.name(), GridScreen.brief(module), module.id(), module.hasGear() ? () -> open(new GridScreen(HudEditor.this, module.id())) : null);
			this.module = module;
		}

		@Override
		protected boolean shown() {
			return this.module.state().enabled;
		}

		@Override
		protected void find() {
			this.bounds = Hud.bounds(this.module, Minecraft.getMinecraft(), HudEditor.this.width, HudEditor.this.height, true);
			this.at(this.bounds.x, this.bounds.y, this.bounds.width, this.bounds.height, Ui.clamp(this.module.state().anchor, 0, 8), Hud.scale(this.module));
		}

		@Override
		protected void put(final int x, final int y, final int anchor) {
			Hud.place(this.module, this.bounds, x, y, anchor, HudEditor.this.width, HudEditor.this.height);
		}

		@Override
		protected EditorView.Place place() {
			return where(this.module.state());
		}

		@Override
		protected void place(final EditorView.Place place) {
			Config.Module state = this.module.state();
			state.enabled = place.shown;
			state.anchor = place.anchor;
			state.x = place.x;
			state.y = place.y;
			state.scale = place.scale;
		}

		@Override
		protected EditorView.Place first() {
			return where(this.module.defaultState());
		}
	}

	private static EditorView.Place where(final Config.Module state) {
		return new EditorView.Place(state.enabled, state.anchor, state.x, state.y, state.scale);
	}

	public HudEditor(final GuiScreen parent) {
		this(parent, null);
	}

	/** {@code picked}: the module it opens on; null: none is chosen. */
	public HudEditor(final GuiScreen parent, final String picked) {
		super(parent);
		this.picked = picked;
	}

	private static void open(final GuiScreen screen) {
		Minecraft.getMinecraft().displayGuiScreen(screen);
	}

	@Override
	protected float veil() {
		return 0.35F;
	}

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		// not again when one comes back from the grid: what was done can still be undone
		if (VIEW.owner != this) {
			VIEW.owner = this;
			for (HudModule module : Hud.modules()) {
				this.pieces.add(new Piece(module));
			}
			this.fill();
			if (this.picked != null) {
				VIEW.pick(this.picked);
			}
		}
	}

	private void fill() {
		// none, or a button of the mouse: not above 0
		int inventory = Minecraft.getMinecraft().gameSettings.keyBindInventory.getKeyCode();
		EditorView.Words words = new EditorView.Words();
		words.modules = I18n.format("misty.editor.modules");
		words.tray = I18n.format("misty.editor.tray") + (inventory > 0 ? " (" + GameSettings.getKeyDisplayString(inventory) + ")" : "");
		words.undo = I18n.format("misty.editor.undo");
		words.redo = I18n.format("misty.editor.redo");
		words.grid = I18n.format("misty.editor.grid");
		words.reset = I18n.format("misty.editor.reset");
		words.done = I18n.format("gui.done");
		words.settings = I18n.format("misty.editor.settings");
		words.back = I18n.format("misty.editor.back");
		words.hide = I18n.format("misty.editor.hide");
		words.hint = I18n.format("misty.editor.hint");
		words.trayHint = I18n.format("misty.editor.tray.hint");
		words.away = I18n.format("misty.editor.away");
		words.hidden = I18n.format("misty.editor.hidden", "%s");
		words.several = I18n.format("misty.editor.several", "%s");
		VIEW.clear(words, this.pieces, () -> Config.get().hudMagnet, () -> Config.get().hudMagnet = !Config.get().hudMagnet, this::modules, this::close);
	}

	/** The menu of the modules; the one it was opened from, if so. */
	private void modules() {
		open(this.parent instanceof GridScreen ? this.parent : new GridScreen(this));
	}

	/** Mistly's key: out, and out of the menu of the modules it was opened from. */
	private void leave() {
		if (this.parent instanceof GridScreen) {
			open(((GridScreen)this.parent).parent());
		} else {
			this.close();
		}
	}

	/** The game's textures were loaded again: so are the pictures of the tray. */
	public static void reloaded() {
		VIEW.forget();
	}

	/** Draws it once under the loading screen, as {@link GridScreen#warm}: the first time, its key opens it at once too. */
	public static void warm(final Canvas canvas) {
		try {
			new HudEditor(null).fill();
			VIEW.start(View.clock(), -1.0F, -1.0F, 1.0F, 1, 1, false);
			VIEW.under(canvas);
			VIEW.draw(canvas);
		} catch (RuntimeException | LinkageError e) {
			System.err.println("[Mistly Client] the editor of the HUD was not made ready: " + e);
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partial) {
		if (this.mc.theWorld == null) {
			// no menu under it: its buttons would show through the grid and the dock
			MistyBackground.draw();
		} else {
			this.drawBehind(partial);
		}
		if (!Mouse.isButtonDown(0)) {
			// at once: the game only says it 20 times a second, a module let go would follow the mouse until then
			VIEW.release(isShiftKeyDown());
		}
		// under the emote wheel, the mouse is not for it
		boolean mouse = mouseX >= 0;
		// the magnet lets go while Alt is held
		boolean alt = Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
		VIEW.start(View.clock(), mouse ? Painter.mouseX() : -1.0F, mouse ? Painter.mouseY() : -1.0F, Painter.unit(), this.width, this.height, alt);
		VIEW.under(Painter.begin());
		Painter.end();
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			if (piece.on()) {
				Hud.draw(piece.module, this.mc, piece.bounds, true);
			}
		}
		VIEW.draw(Painter.begin());
		Painter.end();
		this.spots.follow();
	}

	/** On a module, takes it, or opens its settings with the right button. */
	@Override
	protected void mouseClicked(final int x, final int y, final int button) {
		if (button < 2 && !VIEW.press(Painter.pressX(), Painter.pressY(), button == 1, isShiftKeyDown()) && button == 0) {
			this.spots.click();
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			VIEW.scroll(wheel / 120.0F);
		}
	}

	@Override
	protected void keyTyped(final char typed, final int key) {
		if (key != 0 && key == Keys.EDITOR.getKeyCode()) {
			// the key that opened it closes it: not while it is still down since then
			if (!Keyboard.isRepeatEvent()) {
				this.leave();
			}
		} else if (key == Keyboard.KEY_ESCAPE) {
			// lets go of what one holds, or closes the tray, then leaves
			if (!VIEW.back()) {
				this.close();
			}
		} else if (key != 0 && key == this.mc.gameSettings.keyBindInventory.getKeyCode() && !isCtrlKeyDown()) {
			if (!Keyboard.isRepeatEvent()) {
				VIEW.tray();
			}
		} else if (!change(key)) {
			this.spots.typed(typed, key);
		}
	}

	/** The keys that change something: Control and a letter, the arrows, Delete. False: it is another one. */
	private static boolean change(final int key) {
		boolean shift = isShiftKeyDown();
		if (isCtrlKeyDown()) {
			// named after its Latin letter, whatever the keyboard
			return VIEW.control(Keyboard.getKeyName(key), -1, shift);
		}
		int step = shift ? 10 : 1;
		switch (key) {
			case Keyboard.KEY_LEFT:
				return VIEW.nudge(-step, 0);
			case Keyboard.KEY_RIGHT:
				return VIEW.nudge(step, 0);
			case Keyboard.KEY_UP:
				return VIEW.nudge(0, -step);
			case Keyboard.KEY_DOWN:
				return VIEW.nudge(0, step);
			case Keyboard.KEY_DELETE:
			case Keyboard.KEY_BACK:
				return VIEW.hide();
			default:
				return false;
		}
	}

	@Override
	public void onGuiClosed() {
		VIEW.release(false);
		Config.save();
		Keyboard.enableRepeatEvents(false);
	}
}
