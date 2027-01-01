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

package online.mistylauncher.client.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Clouds;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * Draws Mistly's interface ({@link Canvas}) with the game: its textures, and its quads, sent at once
 * and in one go for each texture.
 *
 * <p>Between {@link #begin} and {@link #end}, one canvas for the whole mod, in pixels of the window
 * whatever the "GUI Scale" option says.
 */
public final class Painter implements Target {
	private static final Painter PAINTER = new Painter();
	private static @Nullable Canvas canvas;

	private final @Nullable Texture[] textures = new Texture[TEXTURES];
	/** Replaced textures: what was drawn before in this frame may still use them, and several views can be in a frame. */
	private final List<Texture> retired = new ArrayList<>();
	private int closing;
	private long retiredAt;
	private @Nullable GuiGraphics graphics;
	/** The game's GUI units in one pixel of the window. */
	private float unit;

	private Painter() {
	}

	/** Makes the canvas ahead and on another thread: the loading screen is the first thing the game shows. */
	public static void prepare() {
		Canvas.ahead(() -> {
			canvas();
			Clouds.get();
		});
	}

	private static synchronized Canvas canvas() {
		if (canvas == null) {
			canvas = new Canvas(PAINTER);
		}
		return canvas;
	}

	/** The canvas, over the whole window, for this frame. */
	public static Canvas begin(final GuiGraphics graphics) {
		Canvas canvas = canvas();
		Window window = Minecraft.getInstance().getWindow();
		PAINTER.graphics = graphics;
		PAINTER.unit = (float)(1.0 / window.getGuiScale());
		PAINTER.close();
		canvas.begin(window.getWidth(), window.getHeight(), View.scale(window.getWidth(), window.getHeight()));
		return canvas;
	}

	/** What the game draws with, for what it draws among a view. */
	public static GuiGraphics graphics() {
		return PAINTER.graphics;
	}

	/** The canvas being drawn on, for what may be drawn alone or among a view; null: {@link #begin} one. */
	public static @Nullable Canvas now() {
		return PAINTER.graphics == null ? null : canvas();
	}

	public static void end() {
		canvas().end();
		PAINTER.graphics = null;
	}

	/** The game's GUI units in one of the canvas'. */
	public static float unit() {
		Window window = Minecraft.getInstance().getWindow();
		return (float)(View.scale(window.getWidth(), window.getHeight()) / window.getGuiScale());
	}

	/** The mouse, in the canvas' units. */
	public static float mouseX() {
		Window window = Minecraft.getInstance().getWindow();
		double pixels = Minecraft.getInstance().mouseHandler.xpos() * window.getWidth() / Math.max(1, window.getScreenWidth());
		return (float)pixels / View.scale(window.getWidth(), window.getHeight());
	}

	public static float mouseY() {
		Window window = Minecraft.getInstance().getWindow();
		double pixels = Minecraft.getInstance().mouseHandler.ypos() * window.getHeight() / Math.max(1, window.getScreenHeight());
		return (float)pixels / View.scale(window.getWidth(), window.getHeight());
	}

	// ── textures ──

	@Override
	public void sheet(final byte[] alpha, final int width, final int height, final int from, final int to) {
		Texture sheet = this.textures[SHEET];
		boolean whole = sheet == null || sheet.height != height;
		int first = whole ? 0 : from;
		int last = whole ? height : to;
		NativeImage rows = new NativeImage(width, last - first, false);
		for (int y = first; y < last; y++) {
			for (int x = 0; x < width; x++) {
				Versions.setPixel(rows, x, y - first, alpha[y * width + x] << 24 | 0xFFFFFF);
			}
		}
		if (whole) {
			this.keep(SHEET, rows);
		} else {
			sheet.write(rows, first);
			rows.close();
		}
	}

	@Override
	public Object prepare(final int[] argb, final int width, final int height) {
		NativeImage image = new NativeImage(width, height, false);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				Versions.setPixel(image, x, y, argb[y * width + x]);
			}
		}
		return image;
	}

	@Override
	public void keep(final int texture, final Object prepared) {
		NativeImage image = (NativeImage)prepared;
		Texture old = this.textures[texture];
		if (old != null) {
			this.retired.add(old);
			this.closing = 8;
			this.retiredAt = System.nanoTime();
		}
		this.textures[texture] = new Texture("mistly_" + texture, image);
		// it is on the graphics card: no need for a copy in memory
		image.close();
	}

	private void close() {
		if (this.closing > 1) {
			this.closing--;
		} else if (this.closing == 1 && System.nanoTime() - this.retiredAt > 500_000_000L) {
			this.closing = 0;
			for (Texture old : this.retired) {
				old.close();
			}
			this.retired.clear();
		}
	}

	/** A picture on the graphics card, drawn smooth. */
	static final class Texture {
		final int height;
		private final net.minecraft.client.renderer.texture.DynamicTexture texture;

		Texture(final String name, final NativeImage image) {
			this.height = image.getHeight();
			this.texture = new net.minecraft.client.renderer.texture.DynamicTexture(image);
			// sent again: the way a texture is smoothed goes with its pixels
			this.write(image, 0);
		}

		/** Puts these rows of pixels in it, from this one on. */
		void write(final NativeImage rows, final int from) {
			this.texture.bind();
			//? if >=1.15 {
			rows.upload(0, 0, from, 0, 0, rows.getWidth(), rows.getHeight(), true, true, false, false);
			//?} else {
			/*rows.upload(0, 0, from, 0, 0, rows.getWidth(), rows.getHeight(), true, true, false);
			*///?}
		}

		void bind() {
			this.texture.bind();
		}

		void close() {
			this.texture.close();
		}
	}

	// ── quads ──

	@Override
	public void draw(final int texture, final float[] quads, final int[] colors, final int count) {
		Texture from = this.textures[texture];
		if (from == null || this.graphics == null) {
			return;
		}
		Quads.draw(this.graphics, from, this.unit, quads, colors, count);
	}

	// ── the game's font ──

	/** Pixels of the game's font for one of the size: its capitals are as high as Geist's. */
	private static float pixel(final float size) {
		return Math.max(1, Math.round(size * 0.101F));
	}

	@Override
	public void text(final String text, final float x, final float centerY, final float size, final int color, final float[] cut) {
		if (this.graphics == null) {
			return;
		}
		if (cut != null) {
			this.graphics.enableScissor(Math.round(cut[0] * this.unit), Math.round(cut[1] * this.unit), Math.round(cut[2] * this.unit), Math.round(cut[3] * this.unit));
		}
		Gui2D.push(this.graphics);
		Gui2D.scale(this.graphics, this.unit, this.unit);
		Gui2D.translate(this.graphics, Math.round(x), Math.round(centerY - pixel(size) * 3.5F));
		Gui2D.scale(this.graphics, pixel(size), pixel(size));
		this.graphics.drawString(Minecraft.getInstance().font, text, 0, 0, color, false);
		Gui2D.pop(this.graphics);
		if (cut != null) {
			this.graphics.disableScissor();
		}
	}

	@Override
	public void items(final String[] items, final float[] at, final int count, final float[] cut) {
		if (this.graphics == null) {
			return;
		}
		// they have a depth: each group starts afresh, and leaves nothing to what comes after
		this.graphics.flush();
		clearDepth();
		for (int i = 0; i < count; i++) {
			boolean cutIt = at[i * 4 + 3] != 0.0F;
			if (cutIt) {
				this.graphics.enableScissor(Math.round(cut[0] * this.unit), Math.round(cut[1] * this.unit), Math.round(cut[2] * this.unit), Math.round(cut[3] * this.unit));
			}
			float size = at[i * 4 + 2] / 16.0F;
			Gui2D.push(this.graphics);
			Gui2D.scale(this.graphics, this.unit, this.unit);
			Gui2D.translate(this.graphics, at[i * 4], at[i * 4 + 1]);
			Gui2D.scale(this.graphics, size, size);
			this.graphics.renderItem(GameItems.find(items[i]), 0, 0);
			Gui2D.pop(this.graphics);
			if (cutIt) {
				this.graphics.disableScissor();
			}
		}
		clearDepth();
	}

	private static void clearDepth() {
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
	}

	@Override
	public float textWidth(final String text, final float size) {
		return online.mistylauncher.client.compat.Texts.width(Minecraft.getInstance().font, text) * pixel(size);
	}
}
