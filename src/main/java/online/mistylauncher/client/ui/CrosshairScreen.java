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

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.features.Crosshair;
import online.mistylauncher.client.menu.MistyBackground;
import org.jspecify.annotations.Nullable;

/**
 * The crosshair's editor, like Valorant's: the crosshair at its real size over a scene of the game
 * on the left, its settings by tab on the right, and its code to copy or to import (Valorant's
 * codes work too).
 */
public final class CrosshairScreen extends MistyScreen {
	private static final int HEADER = 22;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int PAD = 10;
	private static final Identifier SCENE = MistyClient.id("textures/gui/pvp/scene.png");
	private static final int SCENE_W = 960;
	private static final int SCENE_H = 276;

	private enum Tab {
		GENERAL, INNER, OUTER, DOT;

		Component title() {
			return Component.translatable("misty.crosshair.tab." + this.name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	/** Kept while the editor is closed and opened again. */
	private static Tab tab = Tab.GENERAL;
	/** What is behind the preview: the game's scene, the Mistly landscape, dark, light. */
	private static int background;
	/** The preview magnified: ×1 (real size), ×2, ×4. */
	private static int zoom = 1;

	private int previewX;
	private int previewY;
	private int previewW;
	private int previewH;
	/** A short message under the preview (code copied, imported, not a code) and until when. */
	private @Nullable Component status;
	private long statusUntil;

	public CrosshairScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.option.crosshair"), parent);
	}

	@Override
	protected float veil() {
		return 0.55F;
	}

	private int frameW() {
		return Math.min(this.width - 20, 600);
	}

	private int frameH() {
		return Math.min(this.height - 20, 340);
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return (this.height - this.frameH()) / 2;
	}

	private static Crosshair.Style style() {
		return Crosshair.style();
	}

	@Override
	protected void init() {
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		int fh = this.frameH();
		// the preview: a bit less than half of the frame, square when it can
		this.previewX = fx + PAD;
		this.previewY = fy + HEADER + PAD;
		this.previewW = Math.min(fw * 9 / 20, fh - HEADER - 2 * PAD);
		this.previewH = fh - HEADER - 2 * PAD - 18 - GAP;
		int x = this.previewX + this.previewW + PAD;
		int inner = fx + fw - PAD - x;
		int footerY = fy + fh - PAD - 18;

		// under the preview: what is behind it, and its zoom
		int half = (this.previewW - GAP) / 2;
		this.addRenderableWidget(new MistyButton(this.previewX, footerY, half, 18, this.backgroundName(), () -> {
			background = (background + 1) % 4;
			this.rebuildWidgets();
		}));
		this.addRenderableWidget(new MistyButton(this.previewX + half + GAP, footerY, this.previewW - half - GAP, 18,
			Component.translatable("misty.crosshair.zoom", "×" + zoom), () -> {
				zoom = zoom >= 4 ? 1 : zoom * 2;
				this.rebuildWidgets();
			}));

		// the tabs
		Tab[] tabs = Tab.values();
		int tabW = (inner - (tabs.length - 1) * 2) / tabs.length;
		for (int i = 0; i < tabs.length; i++) {
			Tab t = tabs[i];
			MistyButton button = new MistyButton(x + i * (tabW + 2), this.previewY, i == tabs.length - 1 ? inner - i * (tabW + 2) : tabW, 18, t.title(), () -> {
				tab = t;
				this.rebuildWidgets();
			});
			this.addRenderableWidget(t == tab ? button.primary() : button);
		}

		// the settings of the tab, one per line
		int y = this.previewY + 18 + PAD;
		int step = ROW + GAP;
		Crosshair.Style style = style();
		switch (tab) {
			case GENERAL -> {
				this.toggle(x, y, inner, "misty.crosshair.enabled", () -> MistyClient.config().crosshair, value -> MistyClient.config().crosshair = value);
				int halfInner = (inner - GAP) / 2;
				y += step;
				this.toggle(x, y, inner, "misty.crosshair.invert", () -> style().invert, this.then(value -> style().invert = value));
				y += step;
				this.tip(this.addRenderableWidget(new Number(x, y, inner, ROW, "misty.crosshair.scale", 0, 4, () -> style().scale,
					value -> style().scale = value, n -> n == 0 ? Component.translatable("misty.crosshair.scale.auto").getString() : "×" + n)), "misty.crosshair.scale");
				// the colour does nothing while the colours are inverted
				boolean coloured = !style.invert;
				this.only(coloured, this.tip(this.addRenderableWidget(new ColorSlider(x, y += step, inner, ROW)), "misty.crosshair.color"));
				int third = (inner - 2 * GAP) / 3;
				y += step;
				this.only(coloured, this.tip(this.addRenderableWidget(new Channel(x, y, third, ROW, 16, "misty.option.red")), "misty.crosshair.color"));
				this.only(coloured, this.tip(this.addRenderableWidget(new Channel(x + third + GAP, y, third, ROW, 8, "misty.option.green")), "misty.crosshair.color"));
				this.only(coloured, this.tip(this.addRenderableWidget(new Channel(x + 2 * (third + GAP), y, inner - 2 * (third + GAP), ROW, 0, "misty.option.blue")), "misty.crosshair.color"));
				y += step;
				this.toggle(x, y, halfInner, "misty.crosshair.outlines", () -> style().outlines, this.then(value -> style().outlines = value));
				this.only(style.outlines, this.number(x + halfInner + GAP, y, inner - halfInner - GAP, "misty.crosshair.outlineThickness", 1, 6, () -> style().outlineThickness,
					value -> style().outlineThickness = value));
				this.only(style.outlines, this.percent(x, y += step, inner, "misty.crosshair.outlineOpacity", () -> style().outlineOpacity, value -> style().outlineOpacity = (float)value));
			}
			case INNER, OUTER -> {
				boolean outer = tab == Tab.OUTER;
				java.util.function.Supplier<Crosshair.Lines> lines = () -> outer ? style().outer : style().inner;
				this.toggle(x, y, inner, "misty.crosshair.lines", () -> lines.get().show, this.then(value -> lines.get().show = value));
				// the rest does nothing while the lines are hidden
				boolean shown = lines.get().show;
				this.only(shown, this.percent(x, y += step, inner, "misty.crosshair.opacity", () -> lines.get().opacity, value -> lines.get().opacity = (float)value));
				this.only(shown, this.number(x, y += step, inner, "misty.crosshair.length", 0, 20, () -> lines.get().length, value -> {
					lines.get().length = value;
					if (!lines.get().separate) {
						lines.get().verticalLength = value;
					}
				}));
				this.only(shown, this.number(x, y += step, inner, "misty.crosshair.thickness", 0, 10, () -> lines.get().thickness, value -> lines.get().thickness = value));
				this.only(shown, this.number(x, y += step, inner, "misty.crosshair.offset", 0, outer ? 40 : 20, () -> lines.get().offset, value -> lines.get().offset = value));
				int halfInner = (inner - GAP) / 2;
				y += step;
				this.only(shown, this.toggle(x, y, halfInner, "misty.crosshair.movementError", () -> lines.get().movementError, value -> lines.get().movementError = value));
				this.only(shown, this.toggle(x + halfInner + GAP, y, inner - halfInner - GAP, "misty.crosshair.firingError", () -> lines.get().firingError,
					value -> lines.get().firingError = value));
			}
			case DOT -> {
				this.toggle(x, y, inner, "misty.crosshair.dot", () -> style().dot, this.then(value -> style().dot = value));
				this.only(style.dot, this.percent(x, y += step, inner, "misty.crosshair.dotOpacity", () -> style().dotOpacity, value -> style().dotOpacity = (float)value));
				this.only(style.dot, this.number(x, y += step, inner, "misty.crosshair.dotThickness", 1, 6, () -> style().dotThickness, value -> style().dotThickness = value));
			}
		}

		// the code: copied, imported (Valorant's too), or back to Mistly's crosshair; then done
		int third = (inner - 2 * GAP) / 3;
		int codeY = footerY - 18 - GAP;
		this.addRenderableWidget(new MistyButton(x, codeY, third, 18, Component.translatable("misty.crosshair.copy"), () -> {
			this.minecraft.keyboardHandler.setClipboard(style().code());
			this.say(Component.translatable("misty.crosshair.copied"));
		}));
		MistyButton paste = new MistyButton(x + third + GAP, codeY, third, 18, Component.translatable("misty.crosshair.paste"), () -> {
			Crosshair.Style imported = Crosshair.Style.parse(this.minecraft.keyboardHandler.getClipboard());
			if (imported == null) {
				this.say(Component.translatable("misty.crosshair.invalid"));
				return;
			}
			MistyClient.config().crosshairStyle = imported;
			this.rebuildWidgets();
			this.say(Component.translatable("misty.crosshair.imported"));
		});
		online.mistylauncher.client.compat.Versions.tooltip(paste, Component.translatable("misty.crosshair.paste.tip"));
		this.addRenderableWidget(paste);
		this.addRenderableWidget(new MistyButton(x + 2 * (third + GAP), codeY, inner - 2 * (third + GAP), 18, Component.translatable("misty.crosshair.reset"), () -> {
			MistyClient.config().crosshairStyle = Crosshair.Style.mistly();
			this.rebuildWidgets();
		}));
		this.addRenderableWidget(new MistyButton(x, footerY, inner, 18, CommonComponents.GUI_DONE, this::onClose).primary());
	}

	private Component backgroundName() {
		String[] names = { "scene", "landscape", "dark", "light" };
		return Component.translatable("misty.crosshair.background", Component.translatable("misty.crosshair.background." + names[background]));
	}

	private void say(final Component message) {
		this.status = message;
		this.statusUntil = Util.getMillis() + 2500L;
	}

	private AbstractWidget toggle(final int x, final int y, final int width, final String key, final BooleanSupplier value, final Consumer<Boolean> change) {
		return this.tip(this.addRenderableWidget(new MistyToggle(x, y, width, ROW, Component.translatable(key), value, change)), key);
	}

	private AbstractWidget number(final int x, final int y, final int width, final String key, final int min, final int max, final IntSupplier value, final IntConsumer change) {
		return this.tip(this.addRenderableWidget(new Number(x, y, width, ROW, key, min, max, value, change, Integer::toString)), key);
	}

	/** An opacity, 0 to 100 %, by fives. */
	private AbstractWidget percent(final int x, final int y, final int width, final String key, final java.util.function.DoubleSupplier value,
		final java.util.function.DoubleConsumer change) {
		return this.tip(this.addRenderableWidget(new Number(x, y, width, ROW, key, 0, 20, () -> (int)Math.round(value.getAsDouble() * 20.0), n -> change.accept(n / 20.0),
			n -> n * 5 + " %")), key);
	}

	/** What the setting does, shown when the mouse is over it ({@code key}.tip). */
	private <T extends AbstractWidget> T tip(final T widget, final String key) {
		online.mistylauncher.client.compat.Versions.tooltip(widget, Component.translatable(key + ".tip"));
		return widget;
	}

	/** A setting that does nothing now (its lines hidden, the colours inverted…): greyed, it cannot be changed. */
	private void only(final boolean useful, final AbstractWidget widget) {
		widget.active = useful;
	}

	/** A switch that greys or wakes up other settings: the screen is built again after it. */
	private Consumer<Boolean> then(final Consumer<Boolean> change) {
		return value -> {
			change.accept(value);
			this.rebuildWidgets();
		};
	}

	// ── drawing ──

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(graphics, fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		graphics.fill(fx + 1, fy + 1, fx + fw - 1, fy + HEADER, 0xFF111A30);
		graphics.fill(fx + 1, fy + HEADER, fx + fw - 1, fy + HEADER + 1, Ui.LINE);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		Ui.logo(graphics, fx + 8, fy + 4, 14);
		graphics.text(this.font, this.title, fx + 26, fy + (HEADER - 8) / 2, Ui.TEXT, false);
		// the settings that do nothing now, greyed
		for (var child : this.children()) {
			if (child instanceof AbstractWidget widget && !widget.active) {
				Ui.panel(graphics, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(), 0xB00B1120);
			}
		}
		this.preview(graphics);
		// the code, small, at the right of the title (made again 20 times a second at most, not each frame)
		Gui2D.push(graphics);
		Gui2D.translate(graphics, fx + this.frameW() - 8, fy + (HEADER - 6) / 2.0F);
		Gui2D.scale(graphics, 0.75F, 0.75F);
		graphics.text(this.font, this.code(), -this.font.width(this.code), 0, Ui.DIM, false);
		Gui2D.pop(graphics);
	}

	/** The crosshair at its real size (or magnified) in the middle of the scene, its lines spread as in game. */
	private void preview(final GuiGraphicsExtractor graphics) {
		int x = this.previewX;
		int y = this.previewY;
		int w = this.previewW;
		int h = this.previewH;
		switch (background) {
			case 0 -> {
				// the middle of the scene, as wide as the preview's shape lets
				int regionW = Math.min(SCENE_W, Math.round(SCENE_H * (float)w / h));
				graphics.enableScissor(x, y, x + w, y + h);
				Gui2D.blit(graphics, SCENE, x, y, (SCENE_W - regionW) / 2.0F, 0.0F, w, h, regionW, SCENE_H, SCENE_W, SCENE_H);
				graphics.disableScissor();
			}
			case 1 -> MistyBackground.drawIn(graphics, x, y, w, h, 1.2F);
			case 2 -> graphics.fill(x, y, x + w, y + h, 0xFF15171C);
			default -> graphics.fill(x, y, x + w, y + h, 0xFFE9EDF2);
		}
		Ui.border(graphics, x - 1, y - 1, w + 2, h + 2, 0x33FFFFFF);
		// the lines that spread do it here every two seconds, as when attacking
		float seconds = (Util.getMillis() % 2000L) / 1000.0F;
		float firing = seconds < 0.15F ? seconds / 0.15F : Math.max(0.0F, 1.0F - (seconds - 0.15F) / 0.6F);
		int scale = (int)this.minecraft.getWindow().getGuiScale();
		graphics.enableScissor(x, y, x + w, y + h);
		Gui2D.push(graphics);
		Gui2D.scale(graphics, 1.0F / scale, 1.0F / scale);
		int pixel = Crosshair.pixel(style(), this.minecraft.getWindow().getHeight(), scale) * zoom;
		Crosshair.draw(graphics, style(), (x + w / 2) * scale, (y + h / 2) * scale, pixel, 0.0F, firing);
		Gui2D.pop(graphics);
		graphics.disableScissor();
		if (this.status != null && Util.getMillis() < this.statusUntil) {
			int tw = this.font.width(this.status);
			Ui.panel(graphics, x + (w - tw) / 2 - 5, y + h - 18, tw + 10, 14, 0xD00B1120);
			graphics.text(this.font, this.status, x + (w - tw) / 2, y + h - 15, Ui.TEXT, false);
		}
	}

	/** The code shown in the header, cut to fit: made again on the next tick after a change. */
	private String code = "";
	private boolean codeStale = true;

	private String code() {
		if (this.codeStale) {
			this.codeStale = false;
			String code = style().code();
			int max = (int)((this.frameW() - 40 - this.font.width(this.title)) / 0.75F);
			this.code = this.font.width(code) > max ? this.font.plainSubstrByWidth(code, max - 6) + "…" : code;
		}
		return this.code;
	}

	@Override
	public void tick() {
		super.tick();
		this.codeStale = true;
	}

	@Override
	public void removed() {
		MistyClient.config().save();
	}

	// ── the sliders ──

	/** A whole number between {@code min} and {@code max}: "{label}: 4". */
	private static final class Number extends AbstractSliderButton {
		private final String label;
		private final int min;
		private final int max;
		private final IntConsumer change;
		private final IntFunction<String> format;

		Number(final int x, final int y, final int width, final int height, final String label, final int min, final int max, final IntSupplier value, final IntConsumer change,
			final IntFunction<String> format) {
			super(x, y, width, height, Component.empty(), (Math.clamp(value.getAsInt(), min, max) - min) / (double)(max - min));
			this.label = label;
			this.min = min;
			this.max = max;
			this.change = change;
			this.format = format;
			this.updateMessage();
		}

		private int number() {
			return this.min + (int)Math.round(this.value * (this.max - this.min));
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.translatable(this.label, Component.literal(this.format.apply(this.number())).withColor(Ui.ACCENT & 0xFFFFFF)));
		}

		@Override
		protected void applyValue() {
			this.change.accept(this.number());
		}
	}

	/** Valorant's colours, then "Custom": "Colour: Cyan". */
	private static final class ColorSlider extends AbstractSliderButton {
		ColorSlider(final int x, final int y, final int width, final int height) {
			super(x, y, width, height, Component.empty(), Math.clamp(style().color, 0, Crosshair.CUSTOM) / (double)Crosshair.CUSTOM);
			this.updateMessage();
		}

		private int index() {
			return (int)Math.round(this.value * Crosshair.CUSTOM);
		}

		@Override
		protected void updateMessage() {
			int index = this.index();
			Component name = index == Crosshair.CUSTOM
				? Component.translatable("misty.color.custom").withColor(style().custom & 0xFFFFFF)
				: Component.translatable("misty.color." + Crosshair.COLOR_NAMES[index]).withColor(Crosshair.COLORS[index]);
			this.setMessage(Component.translatable("misty.option.color", name));
		}

		@Override
		protected void applyValue() {
			style().color = this.index();
		}
	}

	/** One channel of the custom colour, 0 to 255 (moving it picks the custom colour). */
	private static final class Channel extends AbstractSliderButton {
		private final int shift;
		private final String label;

		Channel(final int x, final int y, final int width, final int height, final int shift, final String label) {
			super(x, y, width, height, Component.empty(), (style().custom >> shift & 0xFF) / 255.0);
			this.shift = shift;
			this.label = label;
			this.updateMessage();
		}

		private int channel() {
			return (int)Math.round(this.value * 255.0);
		}

		@Override
		protected void updateMessage() {
			int colour = 0xFF << this.shift & 0xFFFFFF;
			this.setMessage(Component.translatable(this.label, Component.literal(Integer.toString(this.channel())).withColor(colour == 0x0000FF ? 0x6F9CFF : colour)));
		}

		@Override
		protected void applyValue() {
			Crosshair.Style style = style();
			style.custom = style.custom & ~(0xFF << this.shift) | this.channel() << this.shift;
			style.color = Crosshair.CUSTOM;
		}
	}
}
