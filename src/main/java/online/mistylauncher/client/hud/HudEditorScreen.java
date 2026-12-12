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

import online.mistylauncher.client.compat.Versions;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.ui.MistyButton;
import online.mistylauncher.client.ui.MistyScreen;
import online.mistylauncher.client.ui.MistySettingsScreen;
import online.mistylauncher.client.ui.Ui;
import org.jspecify.annotations.Nullable;

/**
 * HUD editor (Right Shift in game): every module is shown where it sits. Drag to move, click
 * to turn off (a module turned off is not shown), scroll to resize, right-click to put back.
 */
public final class HudEditorScreen extends MistyScreen {
	private static final int PANEL_WIDTH = 188;
	private static final int PANEL_HEIGHT = 70;
	/** A module sticks to the screen edges (with this margin) and to the centre lines. */
	private static final int MARGIN = 4;
	private static final int SNAP = 5;
	/** A press that moved less than this is a click, not a drag. */
	private static final int CLICK_SLOP = 2;
	/** The resize handle at the bottom-right corner of a module, and how far around it a press catches it. */
	private static final int HANDLE = 4;
	private static final int HANDLE_REACH = 3;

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
		return 0.35F;
	}

	@Override
	protected boolean blur() {
		return false;
	}

	@Override
	protected void init() {
		int x = (this.width - PANEL_WIDTH) / 2;
		int y = (this.height - PANEL_HEIGHT) / 2 + PANEL_HEIGHT - 26;
		int buttonWidth = (PANEL_WIDTH - 16 - 8) / 3;
		this.addRenderableWidget(new MistyButton(x + 8, y, buttonWidth, 18, Component.translatable("misty.editor.settings"), () -> {
			MistyClient.config().save();
			Versions.setScreen(new MistySettingsScreen(this));
		}));
		this.addRenderableWidget(new MistyButton(x + 12 + buttonWidth, y, buttonWidth, 18, Component.translatable("misty.editor.reset"), () -> {
			HudManager.resetAll(MistyClient.config());
			MistyClient.config().save();
		}));
		this.addRenderableWidget(new MistyButton(x + 16 + 2 * buttonWidth, y, buttonWidth, 18, CommonComponents.GUI_DONE, this::onClose).primary());
	}

	private HudManager.Bounds bounds(final HudModule module) {
		return HudManager.bounds(module, this.minecraft, this.width, this.height, true);
	}

	/** The modules turned on: a module turned off is not on the screen, not even here (turned back on in the settings). */
	private static List<HudModule> shown() {
		List<HudModule> shown = new java.util.ArrayList<HudModule>();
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
		if (this.dragged != null && this.moved) {
			if (this.centeredX) {
				graphics.fill(this.width / 2, 0, this.width / 2 + 1, this.height, Ui.alpha(Ui.ACCENT, 0.5F));
			}
			if (this.centeredY) {
				graphics.fill(0, this.height / 2, this.width, this.height / 2 + 1, Ui.alpha(Ui.ACCENT, 0.5F));
			}
		}

		// the panel first: a module dragged over it stays visible
		int x = (this.width - PANEL_WIDTH) / 2;
		int y = (this.height - PANEL_HEIGHT) / 2;
		Ui.card(graphics, x, y, PANEL_WIDTH, PANEL_HEIGHT, Ui.SURFACE, Ui.BORDER);
		Ui.logo(graphics, x + 10, y + 7, 22);
		graphics.text(this.font, Component.literal("MISTLY"), x + 38, y + 9, Ui.TEXT, false);
		graphics.text(this.font, Component.translatable("misty.editor.title"), x + 38, y + 20, Ui.ACCENT, false);
		super.extractRenderState(graphics, mouseX, mouseY, a);
		Ui.centered(graphics, this.font, Component.translatable("misty.editor.hint1"), this.width / 2, y + PANEL_HEIGHT + 8, Ui.TEXT);
		Ui.centered(graphics, this.font, Component.translatable("misty.editor.hint2"), this.width / 2, y + PANEL_HEIGHT + 20, Ui.MUTED);

		HudModule onHandle = this.resized != null ? this.resized : this.dragged == null ? this.handleAt(mouseX, mouseY) : null;
		HudModule hovered = this.resized != null ? this.resized : this.dragged != null ? this.dragged : onHandle != null ? onHandle : this.moduleAt(mouseX, mouseY);
		for (HudModule module : shown()) {
			HudManager.Bounds bounds = this.bounds(module);
			HudManager.draw(graphics, this.minecraft, module, bounds, true);
			int outline = module == hovered ? 0xFFFFFFFF : Ui.ACCENT;
			graphics.outline(bounds.x() - 1, bounds.y() - 1, bounds.width() + 2, bounds.height() + 2, outline);
			// the resize handle, on the module under the pointer: a square over its bottom-right corner
			if (module == hovered && this.dragged == null) {
				int cx = bounds.x() + bounds.width() + 1;
				int cy = bounds.y() + bounds.height() + 1;
				graphics.fill(cx - HANDLE - 1, cy - HANDLE - 1, cx + 1, cy + 1, Ui.INK);
				graphics.fill(cx - HANDLE, cy - HANDLE, cx, cy, module == onHandle ? Ui.ACCENT : 0xFFFFFFFF);
			}
		}
		if (hovered != null) {
			this.label(graphics, hovered);
		}
	}

	/** Name of the module under the pointer, above it (below when it touches the top). */
	private void label(final GuiGraphicsExtractor graphics, final HudModule module) {
		HudManager.Bounds bounds = this.bounds(module);
		Component text = Component.empty().append(module.name());
		if (module == this.resized) {
			// while it is resized: its size, in % of its normal size
			text = Component.empty().append(module.name()).append(" · " + Math.round(module.state().scale * 100.0F) + " %");
		}
		int width = this.font.width(text) + 8;
		int x = Math.clamp(bounds.x() + (bounds.width() - width) / 2, 2, Math.max(2, this.width - width - 2));
		int y = bounds.y() - 15 >= 2 ? bounds.y() - 15 : bounds.y() + bounds.height() + 3;
		Ui.panel(graphics, x, y, width, 12, Ui.SURFACE);
		graphics.text(this.font, text, x + 4, y + 2, Ui.TEXT, false);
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
		HudModule module = this.moduleAt(x, y);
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
