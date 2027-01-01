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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Clouds;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * Draws Mistly's interface ({@link Canvas}) with the game: its textures, and its quads, sent in one
 * go for each texture. Since 1.21.6 a go is one element of the game's interface, drawn with the
 * others in their order; before, it is drawn at once.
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
	private @Nullable GuiGraphicsExtractor graphics;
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
	public static Canvas begin(final GuiGraphicsExtractor graphics) {
		Canvas canvas = canvas();
		Window window = Minecraft.getInstance().getWindow();
		PAINTER.graphics = graphics;
		PAINTER.unit = (float)(1.0 / window.getGuiScale());
		PAINTER.close();
		canvas.begin(window.getWidth(), window.getHeight(), View.scale(window.getWidth(), window.getHeight()));
		return canvas;
	}

	/** What the game draws with, for what it draws among a view. */
	public static GuiGraphicsExtractor graphics() {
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
		//? if >=26.4 {
		/*double pixels = Minecraft.getInstance().mouseHandler.getScaledXPos(window) * window.getWidth() / Math.max(1, window.getGuiScaledWidth());
		*///?} else
		double pixels = Minecraft.getInstance().mouseHandler.xpos() * window.getWidth() / Math.max(1, window.getScreenWidth());
		return (float)pixels / View.scale(window.getWidth(), window.getHeight());
	}

	public static float mouseY() {
		Window window = Minecraft.getInstance().getWindow();
		//? if >=26.4 {
		/*double pixels = Minecraft.getInstance().mouseHandler.getScaledYPos(window) * window.getHeight() / Math.max(1, window.getGuiScaledHeight());
		*///?} else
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
		//? if >=26.4 {
		/*private final net.minecraft.client.renderer.texture.TextureResources texture;
		*///?} else {
		private final net.minecraft.client.renderer.texture.DynamicTexture texture;
		//?}
		//? if >=1.21.6
		final net.minecraft.client.gui.render.TextureSetup setup;

		Texture(final String name, final NativeImage image) {
			this.height = image.getHeight();
			//? if >=26.4 {
			/*this.texture = net.minecraft.client.renderer.texture.TextureResources.from2dImage(() -> name, image, smooth());
			this.setup = net.minecraft.client.gui.render.TextureSetup.singleTexture(this.texture.textureView(), smooth());
			*///?} else if >=1.21.11 {
			this.texture = new net.minecraft.client.renderer.texture.DynamicTexture(() -> name, image);
			this.setup = net.minecraft.client.gui.render.TextureSetup.singleTexture(this.texture.getTextureView(), smooth());
			//?} else if >=1.21.6 {
			/*this.texture = new net.minecraft.client.renderer.texture.DynamicTexture(() -> name, image);
			this.texture.setFilter(true, false);
			this.texture.setClamp(true);
			this.setup = net.minecraft.client.gui.render.TextureSetup.singleTexture(this.texture.getTextureView());
			*///?} else {
			/*this.texture = new net.minecraft.client.renderer.texture.DynamicTexture(image);
			// sent again: the way a texture is smoothed goes with its pixels
			this.write(image, 0);
			*///?}
		}

		//? if >=26.3 {
		private static com.mojang.renderpearl.api.textures.GpuSampler smooth() {
			return com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);
		}
		//?} else if >=1.21.11 {
		/*private static com.mojang.blaze3d.textures.GpuSampler smooth() {
			return com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR);
		}
		*///?}

		/** Puts these rows of pixels in it, from this one on. */
		void write(final NativeImage rows, final int from) {
			//? if >=26.4 {
			/*rows.writeToGpuTexture(com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder(), this.texture.texture(), 0, 0, 0, from);
			*///?} else if >=26.2 {
			com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture.getTexture(), rows, 0, 0, 0, from);
			//?} else if >=1.21.6 {
			/*com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture.getTexture(), rows, 0, 0, 0, from,
				rows.getWidth(), rows.getHeight(), 0, 0);
			*///?} else {
			/*this.texture.bind();
			rows.upload(0, 0, from, 0, 0, rows.getWidth(), rows.getHeight(), true, true, false, false);
			*///?}
		}

		//? if <1.21.6 {
		/*int id() {
			return this.texture.getId();
		}

		void bind() {
			this.texture.bind();
		}
		*///?}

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
	public void text(final String text, final float x, final float centerY, final float size, final int color, final float @Nullable [] cut) {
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
		this.graphics.text(Minecraft.getInstance().font, Component.literal(text), 0, 0, color, false);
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
		// they have a depth before 1.21.6: each group starts afresh, and leaves nothing to what comes after
		//? if <1.21.6 {
		/*this.graphics.flush();
		clearDepth();
		*///?}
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
			this.graphics.item(GameItems.find(items[i]), 0, 0);
			Gui2D.pop(this.graphics);
			if (cutIt) {
				this.graphics.disableScissor();
			}
		}
		//? if <1.21.6 {
		/*clearDepth();
		*///?}
	}

	//? if <1.21.6 {
	/*private static void clearDepth() {
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
	}
	*///?}

	@Override
	public float textWidth(final String text, final float size) {
		return Minecraft.getInstance().font.width(text) * pixel(size);
	}
}
