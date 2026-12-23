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

package online.mistylauncher.client.features;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Gui2D;
import org.jspecify.annotations.Nullable;

/**
 * The custom crosshair, built like Valorant's: a colour, outlines, a centre dot, inner and outer
 * lines (each with its opacity, length, thickness and offset, spread by moving and attacking).
 * Drawn in the window's own pixels, so a 1-pixel line stays 1 pixel at any GUI scale. Its settings
 * read and write Valorant's crosshair codes ({@code 0;P;c;5;h;0;0l;4;...}).
 */
public final class Crosshair {
	/** Valorant's colours, by their index in a code; the last one (8) is the custom colour. */
	public static final int[] COLORS = { 0xFFFFFF, 0x00FF00, 0x7FFF00, 0xDFFF00, 0xFFFF00, 0x00FFFF, 0xFF00FF, 0xFF0000 };
	public static final String[] COLOR_NAMES = { "white", "green", "yellowGreen", "greenYellow", "yellow", "cyan", "pink", "red" };
	public static final int CUSTOM = COLORS.length;
	/** A white picture, drawn with the game's crosshair pipeline for the inverted colours. */
	private static final net.minecraft.resources.Identifier WHITE = MistyClient.id("textures/gui/white.png");

	private Crosshair() {
	}

	/** One set of lines: the four inner ones or the four outer ones. */
	public static final class Lines {
		public boolean show;
		public float opacity;
		public int length;
		/** A different length for the vertical lines, when {@link #separate}. */
		public boolean separate;
		public int verticalLength;
		public int thickness;
		public int offset;
		/** The lines move apart while the player moves (or jumps), and while the attack recharges. */
		public boolean movementError;
		public boolean firingError;
		public float movementScale = 1.0F;
		public float firingScale = 1.0F;

		public Lines() {
		}

		Lines(final boolean show, final float opacity, final int length, final int thickness, final int offset, final boolean movementError, final boolean firingError) {
			this.show = show;
			this.opacity = opacity;
			this.length = length;
			this.verticalLength = length;
			this.thickness = thickness;
			this.offset = offset;
			this.movementError = movementError;
			this.firingError = firingError;
		}

		Lines copy() {
			Lines copy = new Lines(this.show, this.opacity, this.length, this.thickness, this.offset, this.movementError, this.firingError);
			copy.separate = this.separate;
			copy.verticalLength = this.verticalLength;
			copy.movementScale = this.movementScale;
			copy.firingScale = this.firingScale;
			return copy;
		}
	}

	/** A whole crosshair, kept in the settings. */
	public static final class Style {
		/** An index in {@link #COLORS}, or {@link #CUSTOM} for {@link #custom}. */
		public int color;
		/** The custom colour (RGB). */
		public int custom = 0x9CC0FF;
		public boolean outlines;
		public float outlineOpacity;
		public int outlineThickness;
		public boolean dot;
		public float dotOpacity;
		public int dotThickness;
		public Lines inner = new Lines();
		public Lines outer = new Lines();
		/** Mistly's own, not in Valorant: drawn in inverted colours like the game's crosshair (the colour is then left out). */
		public boolean invert;
		/** How big a pixel of the crosshair is: 0 follows the GUI scale (like the game's), else that many pixels at 1080 lines. */
		public int scale = 1;

		public Style() {
		}

		/** Valorant's own default crosshair: what a code leaves out. */
		public static Style valorant() {
			Style style = new Style();
			style.color = 0;
			style.outlines = true;
			style.outlineOpacity = 0.5F;
			style.outlineThickness = 1;
			style.dot = false;
			style.dotOpacity = 1.0F;
			style.dotThickness = 2;
			style.inner = new Lines(true, 0.8F, 6, 2, 3, false, true);
			style.outer = new Lines(true, 0.35F, 2, 2, 10, true, true);
			return style;
		}

		/**
		 * Mistly's default: the game's own crosshair, a cross 9 pixels wide in inverted colours that
		 * grows with the GUI scale (a centre dot of 1 and four lines of 4).
		 */
		public static Style mistly() {
			Style style = valorant();
			style.color = 0;
			style.invert = true;
			style.scale = 0;
			style.outlines = false;
			style.dot = true;
			style.dotThickness = 1;
			style.dotOpacity = 1.0F;
			style.inner = new Lines(true, 1.0F, 4, 1, 0, false, false);
			style.outer.show = false;
			return style;
		}

		public Style copy() {
			Style copy = new Style();
			copy.color = this.color;
			copy.custom = this.custom;
			copy.outlines = this.outlines;
			copy.outlineOpacity = this.outlineOpacity;
			copy.outlineThickness = this.outlineThickness;
			copy.dot = this.dot;
			copy.dotOpacity = this.dotOpacity;
			copy.dotThickness = this.dotThickness;
			copy.inner = (this.inner != null ? this.inner : new Lines()).copy();
			copy.outer = (this.outer != null ? this.outer : new Lines()).copy();
			copy.invert = this.invert;
			copy.scale = this.scale;
			return copy;
		}

		public int rgb() {
			return this.color >= 0 && this.color < COLORS.length ? COLORS[this.color] : this.custom & 0xFFFFFF;
		}

		// ── Valorant's codes ──

		/** The code of this crosshair: only what differs from Valorant's default, the colour always. */
		public String code() {
			Style base = valorant();
			StringBuilder code = new StringBuilder("0;P");
			put(code, "c", Integer.toString(Math.clamp(this.color, 0, CUSTOM)));
			if (this.color == CUSTOM) {
				put(code, "u", String.format(Locale.ROOT, "%06XFF", this.custom & 0xFFFFFF));
			}
			if (this.outlines != base.outlines) {
				put(code, "h", bit(this.outlines));
			}
			if (this.outlineThickness != base.outlineThickness) {
				put(code, "t", Integer.toString(this.outlineThickness));
			}
			if (this.outlineOpacity != base.outlineOpacity) {
				put(code, "o", number(this.outlineOpacity));
			}
			if (this.dot != base.dot) {
				put(code, "d", bit(this.dot));
			}
			if (this.dotThickness != base.dotThickness) {
				put(code, "z", Integer.toString(this.dotThickness));
			}
			if (this.dotOpacity != base.dotOpacity) {
				put(code, "a", number(this.dotOpacity));
			}
			lines(code, "0", this.inner, base.inner);
			lines(code, "1", this.outer, base.outer);
			// Mistly's own settings, in a section of their own after Valorant's
			if (this.invert || this.scale != 1) {
				code.append(";X");
				if (this.invert) {
					put(code, "i", "1");
				}
				if (this.scale != 1) {
					put(code, "s", Integer.toString(this.scale));
				}
			}
			return code.toString();
		}

		private static void lines(final StringBuilder code, final String n, final Lines lines, final Lines base) {
			if (lines.show != base.show) {
				put(code, n + "b", bit(lines.show));
			}
			if (lines.thickness != base.thickness) {
				put(code, n + "t", Integer.toString(lines.thickness));
			}
			if (lines.length != base.length) {
				put(code, n + "l", Integer.toString(lines.length));
			}
			if (lines.separate) {
				put(code, n + "g", "1");
				put(code, n + "v", Integer.toString(lines.verticalLength));
			}
			if (lines.offset != base.offset) {
				put(code, n + "o", Integer.toString(lines.offset));
			}
			if (lines.opacity != base.opacity) {
				put(code, n + "a", number(lines.opacity));
			}
			if (lines.movementError != base.movementError) {
				put(code, n + "m", bit(lines.movementError));
			}
			if (lines.firingError != base.firingError) {
				put(code, n + "f", bit(lines.firingError));
			}
			if (lines.movementScale != 1.0F) {
				put(code, n + "s", number(lines.movementScale));
			}
			if (lines.firingScale != 1.0F) {
				put(code, n + "e", number(lines.firingScale));
			}
		}

		private static void put(final StringBuilder code, final String key, final String value) {
			code.append(';').append(key).append(';').append(value);
		}

		private static String bit(final boolean value) {
			return value ? "1" : "0";
		}

		/** A number of the code, as short as Valorant writes it: 0.5, 1, 0.35. */
		private static String number(final float value) {
			int thousandths = Math.round(value * 1000.0F);
			if (thousandths % 1000 == 0) {
				return Integer.toString(thousandths / 1000);
			}
			StringBuilder text = new StringBuilder(Integer.toString(Math.abs(thousandths) + 1000));
			// "1350" → "0.35": the whole part, the point, the thousandths without their last zeros
			int end = text.length();
			while (text.charAt(end - 1) == '0') {
				end--;
			}
			return (thousandths < 0 ? "-" : "") + Math.abs(thousandths) / 1000 + "." + text.substring(text.length() - 3, end);
		}


		/**
		 * The crosshair of a Valorant code (its primary crosshair; the scoped ones are left out),
		 * null when {@code text} is not one.
		 */
		public static @Nullable Style parse(final String text) {
			String[] tokens = text.trim().split(";");
			if (tokens.length < 2 || !tokens[0].trim().matches("\\d+")) {
				return null;
			}
			Style style = valorant();
			// P: Valorant's primary crosshair; X: Mistly's own settings
			String section = "";
			boolean any = false;
			int i = 1;
			try {
				while (i < tokens.length) {
					String key = tokens[i].trim();
					// the sections: P the primary crosshair, A when aiming, S with a sniper's scope
					if (key.equals("P") || key.equals("A") || key.equals("S") || key.equals("X")) {
						section = key;
						any |= key.equals("P");
						i++;
						continue;
					}
					if (i + 1 >= tokens.length) {
						break;
					}
					String value = tokens[i + 1].trim();
					i += 2;
					if (section.equals("P")) {
						style.set(key, value);
					} else if (section.equals("X")) {
						switch (key) {
							case "i" -> style.invert = on(value);
							case "s" -> style.scale = Math.clamp(size(value), 0, 4);
							default -> {
							}
						}
					}
				}
			} catch (NumberFormatException e) {
				return null;
			}
			return any ? style : null;
		}

		private void set(final String key, final String value) {
			switch (key) {
				case "c" -> this.color = Math.clamp(Integer.parseInt(value), 0, CUSTOM);
				case "u" -> this.custom = Integer.parseInt(value.length() >= 6 ? value.substring(0, 6) : value, 16);
				case "h" -> this.outlines = on(value);
				case "t" -> this.outlineThickness = Math.clamp(size(value), 1, 6);
				case "o" -> this.outlineOpacity = opacity(value);
				case "d" -> this.dot = on(value);
				case "z" -> this.dotThickness = Math.clamp(size(value), 1, 6);
				case "a" -> this.dotOpacity = opacity(value);
				default -> {
					if (key.length() == 2 && (key.charAt(0) == '0' || key.charAt(0) == '1')) {
						Lines lines = key.charAt(0) == '0' ? this.inner : this.outer;
						switch (key.charAt(1)) {
							case 'b' -> lines.show = on(value);
							case 't' -> lines.thickness = Math.clamp(size(value), 0, 10);
							case 'l' -> {
								lines.length = Math.clamp(size(value), 0, 20);
								if (!lines.separate) {
									lines.verticalLength = lines.length;
								}
							}
							case 'v' -> lines.verticalLength = Math.clamp(size(value), 0, 20);
							case 'g' -> lines.separate = on(value);
							case 'o' -> lines.offset = Math.clamp(size(value), 0, 40);
							case 'a' -> lines.opacity = opacity(value);
							case 'm' -> lines.movementError = on(value);
							case 'f' -> lines.firingError = on(value);
							case 's' -> lines.movementScale = Math.clamp(Float.parseFloat(value), 0.0F, 3.0F);
							case 'e' -> lines.firingScale = Math.clamp(Float.parseFloat(value), 0.0F, 3.0F);
							default -> {
							}
						}
					}
				}
			}
		}

		private static boolean on(final String value) {
			return !value.equals("0");
		}

		private static int size(final String value) {
			return Math.round(Float.parseFloat(value));
		}

		private static float opacity(final String value) {
			return Math.clamp(Float.parseFloat(value), 0.0F, 1.0F);
		}
	}

	// ── drawing ──

	/** Whether the custom crosshair replaces the game's. */
	public static boolean enabled() {
		return MistyClient.config().crosshair;
	}

	public static Style style() {
		Style style = MistyClient.config().crosshairStyle;
		if (style == null || style.inner == null || style.outer == null) {
			style = Style.mistly();
			MistyClient.config().crosshairStyle = style;
		}
		return style;
	}

	/** How big a pixel of {@code style} is on the window: the GUI scale, or Valorant's sizes at 1080 lines times its scale. */
	public static int pixel(final Style style, final int windowHeight, final int guiScale) {
		return style.scale <= 0 ? Math.max(1, guiScale) : style.scale * Math.max(1, Math.round(windowHeight / 1080.0F));
	}

	/** The game is about to draw its crosshair this frame: true when ours replaces it (then drawn by {@link #renderPending}). */
	private static boolean pending;

	public static boolean replaces() {
		boolean replaces = enabled();
		pending = replaces;
		return replaces;
	}

	/** Draws the crosshair the game left out this frame, if it did. */
	public static void renderPending(final GuiGraphicsExtractor graphics, final Minecraft minecraft) {
		if (pending) {
			pending = false;
			render(graphics, minecraft);
		}
	}

	/** Draws the crosshair in game, centred on the screen, instead of the game's. */
	public static void render(final GuiGraphicsExtractor graphics, final Minecraft minecraft) {
		Player player = minecraft.player;
		float moving = 0.0F;
		float firing = 0.0F;
		if (player != null) {
			Vec3 motion = player.getDeltaMovement();
			moving = Math.clamp((float)Math.sqrt(motion.x * motion.x + motion.z * motion.z) / 0.22F, 0.0F, 1.0F);
			//? if >=1.20 {
			boolean ground = player.onGround();
			//?} else {
			/*boolean ground = player.isOnGround();
			*///?}
			if (!ground) {
				moving = 1.0F;
			}
			firing = 1.0F - player.getAttackStrengthScale(0.0F);
		}
		com.mojang.blaze3d.platform.Window window = minecraft.getWindow();
		int scale = (int)window.getGuiScale();
		Style style = style();
		Gui2D.push(graphics);
		Gui2D.scale(graphics, 1.0F / scale, 1.0F / scale);
		// centred like the game's: the middle pixel of its 15 × 15 crosshair
		draw(graphics, style, ((window.getGuiScaledWidth() - 15) / 2 + 7) * scale, ((window.getGuiScaledHeight() - 15) / 2 + 7) * scale,
			pixel(style, window.getHeight(), scale), moving, firing);
		Gui2D.pop(graphics);
	}

	// how a pass draws each piece: its dark outline, filled in its colour, or in inverted colours
	private static final int OUTLINE = 0;
	private static final int COLOUR = 1;
	private static final int INVERT = 2;

	/**
	 * Draws {@code style} centred on ({@code cx}, {@code cy}), in pixels of {@code pixel} units;
	 * {@code moving} and {@code firing} (0..1) spread the lines that have those errors. Drawn
	 * every frame: nothing is made on the heap, at most 18 rectangles (9 pieces and their outlines).
	 */
	public static void draw(final GuiGraphicsExtractor graphics, final Style style, final int cx, final int cy, final int pixel, final float moving, final float firing) {
		// the outlines first, under everything, so they never cover a line
		if (style.outlines && style.outlineOpacity > 0.0F) {
			pass(graphics, style, cx, cy, pixel, moving, firing, OUTLINE, alpha(style.outlineOpacity), style.outlineThickness * pixel);
		}
		pass(graphics, style, cx, cy, pixel, moving, firing, style.invert ? INVERT : COLOUR, style.rgb(), 0);
	}

	/**
	 * One pass over the pieces of the crosshair: the dot, then the inner and the outer lines, all
	 * centred on the crosshair's middle pixel at ({@code cx}, {@code cy}); the lines start
	 * {@code offset} from the edges of a centre as thick as them. {@code colour}: the outline's
	 * ARGB, or the fill's RGB; {@code grow}: how far the outline goes past each piece.
	 */
	private static void pass(final GuiGraphicsExtractor graphics, final Style style, final int cx, final int cy, final int pixel, final float moving, final float firing,
		final int mode, final int colour, final int grow) {
		if (style.dot && style.dotOpacity > 0.0F) {
			int t = style.dotThickness * pixel;
			int x0 = low(cx, pixel, t);
			int y0 = low(cy, pixel, t);
			piece(graphics, mode, colour, grow, x0, y0, x0 + t, y0 + t, style.dotOpacity);
		}
		lines(graphics, style.inner, cx, cy, pixel, moving, firing, mode, colour, grow);
		lines(graphics, style.outer, cx, cy, pixel, moving, firing, mode, colour, grow);
	}

	private static void lines(final GuiGraphicsExtractor graphics, final Lines lines, final int cx, final int cy, final int pixel, final float moving, final float firing,
		final int mode, final int colour, final int grow) {
		if (!lines.show || lines.opacity <= 0.0F || lines.thickness <= 0) {
			return;
		}
		float spread = (lines.movementError ? moving * 4.0F * lines.movementScale : 0.0F) + (lines.firingError ? firing * 6.0F * lines.firingScale : 0.0F);
		int offset = Math.round((lines.offset + spread) * pixel);
		int t = lines.thickness * pixel;
		int h = lines.length * pixel;
		int v = (lines.separate ? lines.verticalLength : lines.length) * pixel;
		// the centre's edges: [low, high) on both axes
		int lowX = low(cx, pixel, t);
		int highX = lowX + t;
		int lowY = low(cy, pixel, t);
		int highY = lowY + t;
		if (h > 0) {
			piece(graphics, mode, colour, grow, highX + offset, lowY, highX + offset + h, highY, lines.opacity);
			piece(graphics, mode, colour, grow, lowX - offset - h, lowY, lowX - offset, highY, lines.opacity);
		}
		if (v > 0) {
			piece(graphics, mode, colour, grow, lowX, highY + offset, highX, highY + offset + v, lines.opacity);
			piece(graphics, mode, colour, grow, lowX, lowY - offset - v, highX, lowY - offset, lines.opacity);
		}
	}

	private static void piece(final GuiGraphicsExtractor graphics, final int mode, final int colour, final int grow, final int x0, final int y0, final int x1, final int y1,
		final float opacity) {
		switch (mode) {
			case OUTLINE -> graphics.fill(x0 - grow, y0 - grow, x1 + grow, y1 + grow, colour);
			// the game's crosshair pipeline (it takes a texture): white inverts what is behind
			case INVERT -> {
				//? if >=1.21.6 {
				graphics.blit(net.minecraft.client.renderer.RenderPipelines.CROSSHAIR, WHITE, x0, y0, 0.0F, 0.0F, x1 - x0, y1 - y0, 4, 4, 4, 4, alpha(opacity) | 0xFFFFFF);
				//?} else {
				/*// the game's blending of its crosshair, drawn at once (the fills before it first)
				//? if >=1.20 {
				graphics.flush();
				//?}
				com.mojang.blaze3d.systems.RenderSystem.enableBlend();
				com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
					com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
					com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
				Gui2D.blit(graphics, WHITE, x0, y0, 0.0F, 0.0F, x1 - x0, y1 - y0, 4, 4, 4, 4, alpha(opacity) | 0xFFFFFF);
				com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
				*///?}
			}
			default -> graphics.fill(x0, y0, x1, y1, alpha(opacity) | colour);
		}
	}

	/**
	 * Where a piece {@code size} pixels thick starts, centred on the middle of the centre pixel
	 * [{@code c}, {@code c + pixel}): every piece shares that middle, whether its thickness is odd
	 * or even (to the window's pixel: half of one is the most it can be off).
	 */
	private static int low(final int c, final int pixel, final int size) {
		return Math.floorDiv(2 * c + pixel - size, 2);
	}

	private static int alpha(final float opacity) {
		return Math.round(Math.clamp(opacity, 0.0F, 1.0F) * 255.0F) << 24;
	}
}
