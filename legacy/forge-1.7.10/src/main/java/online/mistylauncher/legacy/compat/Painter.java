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

package online.mistylauncher.legacy.compat;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Clouds;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.compat.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Draws Mistly's interface ({@link Canvas}) with the game: its textures, and its quads, sent at once
 * and in one go for each texture.
 *
 * <p>Between {@link #begin} and {@link #end}, one canvas for the whole mod, in pixels of the window
 * whatever the "GUI Scale" option says.
 */
public final class Painter implements Target {
	private static final Painter PAINTER = new Painter();
	private static Canvas canvas;

	private final Texture[] textures = new Texture[TEXTURES];
	/** Replaced textures: what was drawn before in this frame may still use them, and several views can be in a frame. */
	private final List<Texture> retired = new ArrayList<Texture>();
	private int closing;
	private long retiredAt;
	private boolean drawing;
	/** Forge's loading screen has a thread and a context of its own: what the game remembers of OpenGL is not about it. */
	private static boolean alone;
	/** It was there, and the game has drawn nothing since. */
	private static boolean after;
	/** The game's GUI units in one pixel of the window. */
	private float unit;

	private Painter() {
	}

	/** Makes the canvas ahead and on another thread: the main menu is the first thing the game shows. */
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

	/** The pixels of the window in one of the game's GUI units. */
	public static int pixels() {
		return new ScaledResolution(Minecraft.getMinecraft(), Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight).getScaleFactor();
	}

	private static float scale() {
		Minecraft minecraft = Minecraft.getMinecraft();
		return View.scale(minecraft.displayWidth, minecraft.displayHeight);
	}

	/** The canvas, over the whole window, for this frame. */
	public static Canvas begin() {
		Canvas canvas = canvas();
		Minecraft minecraft = Minecraft.getMinecraft();
		if (after) {
			after = false;
			Quads.again();
		}
		PAINTER.drawing = true;
		PAINTER.unit = 1.0F / pixels();
		PAINTER.close();
		canvas.begin(minecraft.displayWidth, minecraft.displayHeight, scale());
		return canvas;
	}

	/** The same on Forge's loading screen, for a window of this size: nothing of the game can be used yet. */
	public static Canvas beginAlone(final int width, final int height) {
		Canvas canvas = canvas();
		alone = true;
		after = true;
		PAINTER.drawing = true;
		Quads.alone(width, height);
		canvas.begin(width, height, View.scale(width, height));
		return canvas;
	}

	/** The canvas being drawn on, for what may be drawn alone or among a view; null: {@link #begin} one. */
	public static Canvas now() {
		return PAINTER.drawing ? canvas() : null;
	}

	public static void end() {
		canvas().end();
		PAINTER.drawing = false;
		if (alone) {
			Quads.aloneEnd();
			alone = false;
		}
	}

	/** The game's GUI units in one of the canvas'. */
	public static float unit() {
		return scale() / pixels();
	}

	/** The mouse, in the canvas' units. */
	public static float mouseX() {
		return Mouse.getX() / scale();
	}

	public static float mouseY() {
		return (Minecraft.getMinecraft().displayHeight - Mouse.getY() - 1) / scale();
	}

	/** Where it was when its button went down: the game only says it 20 times a second, the mouse has moved since. */
	public static float pressX() {
		return Mouse.getEventX() / scale();
	}

	public static float pressY() {
		return (Minecraft.getMinecraft().displayHeight - Mouse.getEventY() - 1) / scale();
	}

	// ── textures ──

	/** Pixels on their way to the graphics card. */
	private static final class Prepared {
		final IntBuffer argb;
		final int width;
		final int height;

		Prepared(final IntBuffer argb, final int width, final int height) {
			this.argb = argb;
			this.width = width;
			this.height = height;
		}
	}

	@Override
	public void sheet(final byte[] alpha, final int width, final int height, final int from, final int to) {
		Texture sheet = this.textures[SHEET];
		boolean whole = sheet == null || sheet.height != height;
		int first = whole ? 0 : from;
		int last = whole ? height : to;
		IntBuffer rows = BufferUtils.createIntBuffer(width * (last - first));
		for (int i = first * width; i < last * width; i++) {
			rows.put(alpha[i] << 24 | 0xFFFFFF);
		}
		rows.flip();
		if (whole) {
			this.keep(SHEET, new Prepared(rows, width, height));
		} else {
			sheet.write(rows, width, first, last - first);
		}
	}

	@Override
	public Object prepare(final int[] argb, final int width, final int height) {
		IntBuffer pixels = BufferUtils.createIntBuffer(width * height);
		pixels.put(argb, 0, width * height);
		pixels.flip();
		return new Prepared(pixels, width, height);
	}

	@Override
	public void keep(final int texture, final Object prepared) {
		Prepared pixels = (Prepared)prepared;
		Texture old = this.textures[texture];
		if (old != null) {
			this.retired.add(old);
			this.closing = 8;
			this.retiredAt = System.nanoTime();
		}
		this.textures[texture] = new Texture(pixels.argb, pixels.width, pixels.height);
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
		private final int id;

		Texture(final IntBuffer argb, final int width, final int height) {
			this.height = height;
			this.id = GL11.glGenTextures();
			this.bind();
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
			whole();
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, argb);
		}

		/** Puts these rows of pixels in it, from this one on. */
		void write(final IntBuffer argb, final int width, final int from, final int rows) {
			this.bind();
			whole();
			GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, from, width, rows, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, argb);
		}

		/** The pixels are read one after the other, whatever another mod left. */
		private static void whole() {
			GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
			GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
			GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
			GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
		}

		void bind() {
			if (alone) {
				GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.id);
			} else {
				GlStateManager.bindTexture(this.id);
			}
		}

		void close() {
			GlStateManager.deleteTexture(this.id);
		}
	}

	// ── quads ──

	@Override
	public void draw(final int texture, final float[] quads, final int[] colors, final int count) {
		Texture from = this.textures[texture];
		if (from == null || !this.drawing) {
			return;
		}
		if (alone) {
			Quads.drawAlone(from, quads, colors, count);
		} else {
			Quads.draw(from, this.unit, quads, colors, count);
		}
	}

	// ── the game's font ──

	/** Pixels of the game's font for one of the size: its capitals are as high as Geist's. */
	private static float pixel(final float size) {
		return Math.max(1, Math.round(size * 0.101F));
	}

	@Override
	public void text(final String text, final float x, final float centerY, final float size, final int color, final float[] cut) {
		// under that, the game's font takes the colour for one without its opacity
		if (!this.drawing || alone || color >>> 24 < 4) {
			return;
		}
		if (cut != null) {
			int left = Math.round(cut[0]);
			int bottom = Math.round(cut[3]);
			GL11.glEnable(GL11.GL_SCISSOR_TEST);
			GL11.glScissor(left, Minecraft.getMinecraft().displayHeight - bottom, Math.max(0, Math.round(cut[2]) - left), Math.max(0, bottom - Math.round(cut[1])));
		}
		GlStateManager.pushMatrix();
		GlStateManager.scale(this.unit, this.unit, 1.0F);
		GlStateManager.translate(Math.round(x), Math.round(centerY - pixel(size) * 3.5F), 0.0F);
		GlStateManager.scale(pixel(size), pixel(size), 1.0F);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 771);
		Minecraft.getMinecraft().fontRenderer.drawString(text, 0, 0, color, false);
		GlStateManager.popMatrix();
		if (cut != null) {
			GL11.glDisable(GL11.GL_SCISSOR_TEST);
		}
	}

	@Override
	public void items(final String[] items, final float[] at, final int count, final float[] cut) {
		if (!this.drawing || alone) {
			return;
		}
		Minecraft minecraft = Minecraft.getMinecraft();
		// they have a depth: each group starts afresh, and leaves nothing to what comes after
		GlStateManager.depthMask(true);
		GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		GlStateManager.enableDepth();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		RenderHelper.enableGUIStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		for (int i = 0; i < count; i++) {
			boolean cutIt = at[i * 4 + 3] != 0.0F;
			if (cutIt) {
				int left = Math.round(cut[0]);
				int bottom = Math.round(cut[3]);
				GL11.glEnable(GL11.GL_SCISSOR_TEST);
				GL11.glScissor(left, minecraft.displayHeight - bottom, Math.max(0, Math.round(cut[2]) - left), Math.max(0, bottom - Math.round(cut[1])));
			}
			ItemStack stack = GameItems.find(items[i]);
			float size = at[i * 4 + 2] / 16.0F * this.unit;
			GlStateManager.pushMatrix();
			GlStateManager.translate(at[i * 4] * this.unit, at[i * 4 + 1] * this.unit, 0.0F);
			GlStateManager.scale(size, size, size);
			online.mistylauncher.legacy.ui.Ui.ITEMS.renderItemAndEffectIntoGUI(minecraft.fontRenderer, minecraft.getTextureManager(), stack, 0, 0);
			GlStateManager.popMatrix();
			if (cutIt) {
				GL11.glDisable(GL11.GL_SCISSOR_TEST);
			}
		}
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		GlStateManager.enableAlpha();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	@Override
	public float textWidth(final String text, final float size) {
		return alone ? 0.0F : Minecraft.getMinecraft().fontRenderer.getStringWidth(text) * pixel(size);
	}
}
