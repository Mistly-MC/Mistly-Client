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

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.EditorView;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.ui.GridScreen;
import online.mistylauncher.legacy.ui.MistyScreen;
import online.mistylauncher.legacy.ui.Spots;
import online.mistylauncher.legacy.ui.Ui;
import org.lwjgl.input.Mouse;

/**
 * HUD editor (from the grid of the modules): every module is shown where it sits, with the frames and
 * the bar of {@link EditorView} over them. Drag to move, click to turn off (a module turned off is not
 * shown), drag the corner or scroll to resize, right-click to put back.
 */
public final class HudEditor extends MistyScreen {
	private static final EditorView VIEW = new EditorView();
	/** A module sticks to the screen edges (with this margin) and to the centre lines. */
	private static final int MARGIN = 4;
	private static final int SNAP = 5;
	/** A press that moved less than this is a click, not a drag. */
	private static final int CLICK_SLOP = 2;
	/** The resize handle at the bottom-right corner of a module, and how far around it a press catches it. */
	private static final int HANDLE = 4;
	private static final int HANDLE_REACH = 3;

	private final Spots spots = new Spots(VIEW);
	private HudModule dragged;
	private int grabX;
	private int grabY;
	private int pressX;
	private int pressY;
	private boolean moved;
	private boolean centeredX;
	private boolean centeredY;
	/** Resizing by the handle: the module, its top-left corner, and its size at scale 1. */
	private HudModule resized;
	private int resizeX;
	private int resizeY;
	private float baseW;
	private float baseH;

	public HudEditor(final GuiScreen parent) {
		super(parent);
	}

	@Override
	protected float veil() {
		return 0.3F;
	}

	@Override
	public void initGui() {
		VIEW.clear(I18n.format("misty.editor.title"), I18n.format("misty.editor.hint1"), I18n.format("misty.editor.hint2"));
		VIEW.options.label = I18n.format("misty.editor.settings");
		VIEW.options.action = () -> {
			Config.save();
			this.mc.displayGuiScreen(new GridScreen(this));
		};
		VIEW.reset.label = I18n.format("misty.editor.reset");
		VIEW.reset.action = () -> {
			Hud.resetAll();
			Config.save();
		};
		VIEW.done.label = I18n.format("gui.done");
		VIEW.done.action = this::close;
	}

	private Hud.Bounds bounds(final HudModule module) {
		return Hud.bounds(module, this.mc, this.width, this.height, true);
	}

	/** The modules turned on: a module turned off is not on the screen, not even here (turned back on in the settings). */
	private static List<HudModule> shown() {
		List<HudModule> shown = new ArrayList<>();
		for (HudModule module : Hud.modules()) {
			if (module.state().enabled) {
				shown.add(module);
			}
		}
		return shown;
	}

	/** Topmost module under the pointer (the last drawn is on top). */
	private HudModule moduleAt(final int x, final int y) {
		List<HudModule> modules = shown();
		for (int i = modules.size() - 1; i >= 0; i--) {
			if (this.bounds(modules.get(i)).contains(x, y)) {
				return modules.get(i);
			}
		}
		return null;
	}

	/** Whether (x, y) is on the resize handle of {@code bounds} (its bottom-right corner). */
	private static boolean onHandle(final Hud.Bounds bounds, final int x, final int y) {
		int cx = bounds.x + bounds.width;
		int cy = bounds.y + bounds.height;
		return x >= cx - HANDLE - HANDLE_REACH + 1 && x <= cx + HANDLE_REACH && y >= cy - HANDLE - HANDLE_REACH + 1 && y <= cy + HANDLE_REACH;
	}

	/** Topmost module whose resize handle is under the pointer. */
	private HudModule handleAt(final int x, final int y) {
		List<HudModule> modules = shown();
		for (int i = modules.size() - 1; i >= 0; i--) {
			if (onHandle(this.bounds(modules.get(i)), x, y)) {
				return modules.get(i);
			}
		}
		return null;
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partial) {
		this.drawBehind(partial);
		List<HudModule> modules = shown();
		for (HudModule module : modules) {
			Hud.draw(module, this.mc, this.bounds(module), true);
		}
		float x = Painter.mouseX();
		float y = Painter.mouseY();
		boolean bar = VIEW.onBar(x, y);
		HudModule onHandle = this.resized != null ? this.resized : this.dragged == null && !bar ? this.handleAt(mouseX, mouseY) : null;
		HudModule hovered = this.resized != null ? this.resized : this.dragged != null ? this.dragged : onHandle != null ? onHandle : bar ? null : this.moduleAt(mouseX, mouseY);
		boolean moving = this.dragged != null && this.moved;
		Canvas canvas = Painter.begin();
		VIEW.start(canvas, View.clock(), x, y, moving || this.resized != null);
		if (moving) {
			VIEW.middle(canvas, this.centeredX, this.centeredY);
		}
		float unit = Painter.unit();
		for (HudModule module : modules) {
			Hud.Bounds b = this.bounds(module);
			VIEW.module(canvas, b.x / unit, b.y / unit, b.width / unit, b.height / unit, module == hovered, module == hovered && this.dragged == null, module == onHandle);
		}
		if (hovered != null) {
			Hud.Bounds b = this.bounds(hovered);
			// while it is resized: its size, in % of its normal size
			String size = hovered == this.resized ? "  " + Math.round(hovered.state().scale * 100.0F) + " %" : "";
			VIEW.label(canvas, hovered.name() + size, b.x / unit, b.y / unit, b.width / unit, b.height / unit);
		}
		VIEW.bar(canvas);
		Painter.end();
		this.spots.follow();
	}

	@Override
	protected void mouseClicked(final int x, final int y, final int button) {
		if (VIEW.onBar(Painter.mouseX(), Painter.mouseY())) {
			if (button == 0) {
				this.spots.click();
			}
			return;
		}
		// the resize handle first: it sits over the corner, partly outside the module
		HudModule handled = this.handleAt(x, y);
		if (handled != null && button == 0) {
			Hud.Bounds b = this.bounds(handled);
			float scale = Math.max(Hud.MIN_SCALE, Math.min(Hud.MAX_SCALE, handled.state().scale));
			this.resized = handled;
			this.resizeX = b.x;
			this.resizeY = b.y;
			this.baseW = Math.max(1.0F, b.width / scale);
			this.baseH = Math.max(1.0F, b.height / scale);
			return;
		}
		HudModule module = this.moduleAt(x, y);
		if (module == null) {
			return;
		}
		if (button == 1) {
			module.reset();
			return;
		}
		if (button == 0) {
			Hud.Bounds b = this.bounds(module);
			this.dragged = module;
			this.grabX = x - b.x;
			this.grabY = y - b.y;
			this.pressX = x;
			this.pressY = y;
			this.moved = false;
		}
	}

	@Override
	protected void mouseClickMove(final int x, final int y, final int button, final long held) {
		if (this.resized != null) {
			this.resizeTo(x, y);
		} else if (this.dragged != null) {
			this.dragTo(x, y);
		}
	}

	/** Resizes the grabbed module live, its top-left corner fixed, its bottom-right corner following the pointer. */
	private void resizeTo(final int pointerX, final int pointerY) {
		float byWidth = (pointerX - this.resizeX) / this.baseW;
		float byHeight = (pointerY - this.resizeY) / this.baseH;
		// by steps of 5 %, 100 % sticks a little
		float scale = Math.round(Math.max(byWidth, byHeight) * 20.0F) / 20.0F;
		if (Math.abs(scale - 1.0F) <= 0.05F) {
			scale = 1.0F;
		}
		Config.Module state = this.resized.state();
		state.scale = Math.max(Hud.MIN_SCALE, Math.min(Hud.MAX_SCALE, scale));
		Hud.place(this.resized, this.bounds(this.resized), this.resizeX, this.resizeY, this.width, this.height);
	}

	/** Moves the grabbed module so the point it was grabbed by is under the pointer. */
	private void dragTo(final int pointerX, final int pointerY) {
		if (!this.moved && Math.abs(pointerX - this.pressX) < CLICK_SLOP && Math.abs(pointerY - this.pressY) < CLICK_SLOP) {
			return;
		}
		this.moved = true;
		Hud.Bounds b = this.bounds(this.dragged);
		int centerX = (this.width - b.width) / 2;
		int centerY = (this.height - b.height) / 2;
		int x = snap(pointerX - this.grabX, MARGIN, centerX, this.width - b.width - MARGIN);
		int y = snap(pointerY - this.grabY, MARGIN, centerY, this.height - b.height - MARGIN);
		this.centeredX = x == centerX;
		this.centeredY = y == centerY;
		x = Ui.clamp(x, 0, Math.max(0, this.width - b.width));
		y = Ui.clamp(y, 0, Math.max(0, this.height - b.height));
		Hud.place(this.dragged, b, x, y, this.width, this.height);
	}

	private static int snap(final int value, final int... targets) {
		for (int target : targets) {
			if (Math.abs(value - target) <= SNAP) {
				return target;
			}
		}
		return value;
	}

	/** The grabbed module let go: a click without moving turns it off (it goes from the screen). */
	@Override
	protected void mouseMovedOrUp(final int x, final int y, final int state) {
		// it also comes with each move of the mouse, with -1
		if (state < 0) {
			return;
		}
		if (this.resized != null) {
			this.resized = null;
			Config.save();
			return;
		}
		if (this.dragged != null) {
			if (!this.moved) {
				this.dragged.state().enabled = !this.dragged.state().enabled;
			}
			this.dragged = null;
			Config.save();
		}
	}

	/** The wheel over a module resizes it around its top-left corner, by steps of 10 %. */
	@Override
	public void handleMouseInput() {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		HudModule module = wheel == 0 || VIEW.onBar(Painter.mouseX(), Painter.mouseY()) ? null
			: this.moduleAt(Mouse.getEventX() * this.width / this.mc.displayWidth, this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1);
		if (module == null) {
			return;
		}
		Hud.Bounds before = this.bounds(module);
		Config.Module state = module.state();
		float scale = Math.round((state.scale + (wheel > 0 ? 0.1F : -0.1F)) * 10.0F) / 10.0F;
		state.scale = Math.max(Hud.MIN_SCALE, Math.min(Hud.MAX_SCALE, scale));
		Hud.place(module, this.bounds(module), before.x, before.y, this.width, this.height);
	}

	@Override
	protected void keyTyped(final char typed, final int key) {
		if (!this.spots.typed(typed, key)) {
			super.keyTyped(typed, key);
		}
	}

	@Override
	public void onGuiClosed() {
		Config.save();
	}
}
