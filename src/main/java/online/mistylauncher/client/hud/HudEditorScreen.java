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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Painter;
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
 * HUD editor (from the grid of the modules): every module is shown where it sits, with the frames and
 * the bar of {@link EditorView} over them. Drag to move, click to turn off (a module turned off is not
 * shown), scroll to resize, right-click to put back.
 */
public final class HudEditorScreen extends MistyScreen {
	private static final EditorView VIEW = new EditorView();
	/** A module sticks to the screen edges (with this margin) and to the centre lines. */
	private static final int MARGIN = 4;
	private static final int SNAP = 5;
	/** A press that moved less than this is a click, not a drag. */
	private static final int CLICK_SLOP = 2;
	/** The resize handle at the bottom-right corner of a module, and how far around it a press catches it. */
	private static final int HANDLE = 4;
	private static final int HANDLE_REACH = 3;

	private final Spots spots = new Spots();
	private @Nullable HudModule dragged;
	private double grabX;
	private double grabY;
	private double pressX;
	private double pressY;
	private boolean moved;
	private boolean centeredX;
	private boolean centeredY;
	/** Resizing by the handle: the module, its top-left corner, and its size at scale 1. */
	private @Nullable HudModule resized;
	private int resizeX;
	private int resizeY;
	private float baseW;
	private float baseH;

	public HudEditorScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.editor.title"), parent);
	}

	@Override
	protected float veil() {
		return 0.3F;
	}

	@Override
	protected boolean blur() {
		return false;
	}

	@Override
	protected void init() {
		VIEW.clear(text("misty.editor.title"), text("misty.editor.hint1"), text("misty.editor.hint2"));
		VIEW.options.label = text("misty.editor.settings");
		VIEW.options.action = () -> {
			MistyClient.config().save();
			Versions.setScreen(new GridScreen(this));
		};
		VIEW.reset.label = text("misty.editor.reset");
		VIEW.reset.action = () -> {
			HudManager.resetAll(MistyClient.config());
			MistyClient.config().save();
		};
		VIEW.done.label = text("gui.done");
		VIEW.done.action = this::onClose;
		this.spots.put(VIEW, this::addRenderableWidget);
	}

	private static String text(final String key) {
		return Component.translatable(key).getString();
	}

	private HudManager.Bounds bounds(final HudModule module) {
		return HudManager.bounds(module, this.minecraft, this.width, this.height, true);
	}

	/** The modules turned on: a module turned off is not on the screen, not even here (turned back on in the settings). */
	private static List<HudModule> shown() {
		List<HudModule> shown = new ArrayList<HudModule>();
		for (HudModule module : HudManager.modules()) {
			if (module.state().enabled) {
				shown.add(module);
			}
		}
		return shown;
	}

	/** Topmost module under the pointer (the last drawn is on top). */
	private @Nullable HudModule moduleAt(final double x, final double y) {
		List<HudModule> modules = shown();
		for (int i = modules.size() - 1; i >= 0; i--) {
			if (this.bounds(modules.get(i)).contains(x, y)) {
				return modules.get(i);
			}
		}
		return null;
	}

	/** Whether (x, y) is on the resize handle of {@code bounds} (its bottom-right corner). */
	private static boolean onHandle(final HudManager.Bounds bounds, final double x, final double y) {
		int cx = bounds.x() + bounds.width();
		int cy = bounds.y() + bounds.height();
		return x >= cx - HANDLE - HANDLE_REACH + 1 && x <= cx + HANDLE_REACH && y >= cy - HANDLE - HANDLE_REACH + 1 && y <= cy + HANDLE_REACH;
	}

	/** Topmost module whose resize handle is under the pointer. */
	private @Nullable HudModule handleAt(final double x, final double y) {
		List<HudModule> modules = shown();
		for (int i = modules.size() - 1; i >= 0; i--) {
			if (onHandle(this.bounds(modules.get(i)), x, y)) {
				return modules.get(i);
			}
		}
		return null;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		List<HudModule> modules = shown();
		for (HudModule module : modules) {
			HudManager.draw(graphics, this.minecraft, module, this.bounds(module), true);
		}
		float x = Painter.mouseX();
		float y = Painter.mouseY();
		boolean bar = VIEW.onBar(x, y);
		HudModule onHandle = this.resized != null ? this.resized : this.dragged == null && !bar ? this.handleAt(mouseX, mouseY) : null;
		HudModule hovered = this.resized != null ? this.resized : this.dragged != null ? this.dragged : onHandle != null ? onHandle : bar ? null : this.moduleAt(mouseX, mouseY);
		boolean moving = this.dragged != null && this.moved;
		Canvas canvas = Painter.begin(graphics);
		VIEW.start(canvas, View.clock(), x, y, moving || this.resized != null);
		if (moving) {
			VIEW.middle(canvas, this.centeredX, this.centeredY);
		}
		float unit = Painter.unit();
		for (HudModule module : modules) {
			HudManager.Bounds bounds = this.bounds(module);
			VIEW.module(canvas, bounds.x() / unit, bounds.y() / unit, bounds.width() / unit, bounds.height() / unit, module == hovered,
				module == hovered && this.dragged == null, module == onHandle);
		}
		if (hovered != null) {
			HudManager.Bounds bounds = this.bounds(hovered);
			// while it is resized: its size, in % of its normal size
			String size = hovered == this.resized ? "  " + Math.round(hovered.state().scale * 100.0F) + " %" : "";
			VIEW.label(canvas, hovered.name().getString() + size, bounds.x() / unit, bounds.y() / unit, bounds.width() / unit, bounds.height() / unit);
		}
		VIEW.bar(canvas);
		Painter.end();
		this.spots.follow();
	}

	// The mouse events: one object since 1.21.9, the position and the button before
	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		return this.press(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(final net.minecraft.client.input.MouseButtonEvent event, final double dx, final double dy) {
		return this.drag(event.x(), event.y()) || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(final net.minecraft.client.input.MouseButtonEvent event) {
		return this.release() || super.mouseReleased(event);
	}
	//?} else {
	/*@Override
	public boolean mouseClicked(final double x, final double y, final int button) {
		return this.press(x, y, button) || super.mouseClicked(x, y, button);
	}

	@Override
	public boolean mouseDragged(final double x, final double y, final int button, final double dx, final double dy) {
		return this.drag(x, y) || super.mouseDragged(x, y, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(final double x, final double y, final int button) {
		return this.release() || super.mouseReleased(x, y, button);
	}
	*///?}

	/** A click on a module: right resets it, left grabs it. False: not on a module. */
	private boolean press(final double x, final double y, final int button) {
		if (VIEW.onBar(Painter.mouseX(), Painter.mouseY())) {
			return false;
		}
		// the resize handle first: it sits over the corner, partly outside the module
		HudModule handled = this.handleAt(x, y);
		if (handled != null && button == InputConstants.MOUSE_BUTTON_LEFT) {
			HudManager.Bounds bounds = this.bounds(handled);
			float scale = Math.clamp(handled.state().scale, HudManager.MIN_SCALE, HudManager.MAX_SCALE);
			this.resized = handled;
			this.resizeX = bounds.x();
			this.resizeY = bounds.y();
			this.baseW = Math.max(1.0F, bounds.width() / scale);
			this.baseH = Math.max(1.0F, bounds.height() / scale);
			return true;
		}
		HudModule module = this.moduleAt(x, y);
		if (module == null) {
			return false;
		}
		// the game's button numbers changed with SDL (26.3): the constants follow
		if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
			module.reset(MistyClient.config());
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_LEFT) {
			HudManager.Bounds bounds = this.bounds(module);
			this.dragged = module;
			this.grabX = x - bounds.x();
			this.grabY = y - bounds.y();
			this.pressX = x;
			this.pressY = y;
			this.moved = false;
			return true;
		}
		return true;
	}

	private boolean drag(final double x, final double y) {
		if (this.resized != null) {
			this.resizeTo(x, y);
			return true;
		}
		if (this.dragged == null) {
			return false;
		}
		this.dragTo(x, y);
		return true;
	}

	/**
	 * The pointer also moves the grabbed module without a drag event: the game does not always
	 * send one, and the module must follow the mouse until the button is released.
	 */
	@Override
	public void mouseMoved(final double x, final double y) {
		if (this.resized != null) {
			this.resizeTo(x, y);
		} else if (this.dragged != null) {
			this.dragTo(x, y);
		}
		super.mouseMoved(x, y);
	}

	/**
	 * Resizes the grabbed module live, its top-left corner fixed, so its bottom-right corner follows
	 * the pointer (the larger of the two directions wins: the module keeps its proportions).
	 */
	private void resizeTo(final double pointerX, final double pointerY) {
		if (this.resized == null) {
			return;
		}
		float byWidth = (float)(pointerX - this.resizeX) / this.baseW;
		float byHeight = (float)(pointerY - this.resizeY) / this.baseH;
		// by steps of 5 %, 100 % sticks a little
		float scale = Math.round(Math.max(byWidth, byHeight) * 20.0F) / 20.0F;
		if (Math.abs(scale - 1.0F) <= 0.05F) {
			scale = 1.0F;
		}
		MistyConfig.Module state = this.resized.state();
		state.scale = Math.clamp(scale, HudManager.MIN_SCALE, HudManager.MAX_SCALE);
		HudManager.place(this.resized, this.bounds(this.resized), this.resizeX, this.resizeY, this.width, this.height);
	}

	/** Moves the grabbed module so the point it was grabbed by is under (x, y). */
	private void dragTo(final double pointerX, final double pointerY) {
		if (this.dragged == null) {
			return;
		}
		if (!this.moved && Math.abs(pointerX - this.pressX) < CLICK_SLOP && Math.abs(pointerY - this.pressY) < CLICK_SLOP) {
			return;
		}
		this.moved = true;
		HudManager.Bounds bounds = this.bounds(this.dragged);
		int centerX = (this.width - bounds.width()) / 2;
		int centerY = (this.height - bounds.height()) / 2;
		int x = snap((int)Math.round(pointerX - this.grabX), MARGIN, centerX, this.width - bounds.width() - MARGIN);
		int y = snap((int)Math.round(pointerY - this.grabY), MARGIN, centerY, this.height - bounds.height() - MARGIN);
		this.centeredX = x == centerX;
		this.centeredY = y == centerY;
		x = Math.clamp(x, 0, Math.max(0, this.width - bounds.width()));
		y = Math.clamp(y, 0, Math.max(0, this.height - bounds.height()));
		HudManager.place(this.dragged, bounds, x, y, this.width, this.height);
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
	private boolean release() {
		if (this.resized != null) {
			this.resized = null;
			MistyClient.config().save();
			return true;
		}
		if (this.dragged == null) {
			return false;
		}
		if (!this.moved) {
			MistyConfig.Module state = this.dragged.state();
			state.enabled = !state.enabled;
		}
		this.dragged = null;
		MistyClient.config().save();
		return true;
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		HudModule module = VIEW.onBar(Painter.mouseX(), Painter.mouseY()) ? null : this.moduleAt(x, y);
		if (module == null || scrollY == 0.0) {
			return super.mouseScrolled(x, y, scrollX, scrollY);
		}
		// resized around its top-left corner, by steps of 10 %
		HudManager.Bounds before = this.bounds(module);
		MistyConfig.Module state = module.state();
		float scale = Math.round((state.scale + (scrollY > 0 ? 0.1F : -0.1F)) * 10.0F) / 10.0F;
		state.scale = Math.clamp(scale, HudManager.MIN_SCALE, HudManager.MAX_SCALE);
		HudManager.place(module, this.bounds(module), before.x(), before.y(), this.width, this.height);
		return true;
	}

	@Override
	public void removed() {
		MistyClient.config().save();
	}
}
