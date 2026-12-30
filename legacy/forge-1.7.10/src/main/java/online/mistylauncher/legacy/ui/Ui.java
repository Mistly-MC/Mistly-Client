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

package online.mistylauncher.legacy.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.compat.DefaultVertexFormats;
import online.mistylauncher.legacy.compat.GlStateManager;
import online.mistylauncher.legacy.compat.Tessellator;
import online.mistylauncher.legacy.compat.WorldRenderer;
import org.lwjgl.opengl.GL11;

/** Colours and drawing helpers of the HUD modules, drawn with the game's own font. The screens are drawn by the views ({@code shared/}). */
public final class Ui {
	/** What the HUD draws items with (1.7.10 has no shared one). */
	public static final net.minecraft.client.renderer.entity.RenderItem ITEMS = new net.minecraft.client.renderer.entity.RenderItem();
	public static final int INK = 0xFF0A0F1D;
	public static final int ACCENT = 0xFF9CC0FF;
	public static final int FILL = 0xFF6F9CFF;
	public static final int TEXT = 0xFFEEF3FF;
	public static final int MUTED = 0xFFA3B0CB;
	public static final int DIM = 0xFF6F7C99;
	public static final int TRACK = 0x26FFFFFF;

	private Ui() {
	}

	/** The sound of the game's buttons. */
	public static void click() {
		Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
	}

	/** Whether the mouse is there, in the units of the screen that is open. */
	public static boolean mouseIn(final int x, final int y, final int width, final int height) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.currentScreen == null) {
			return false;
		}
		int mouseX = org.lwjgl.input.Mouse.getX() * minecraft.currentScreen.width / minecraft.displayWidth;
		int mouseY = minecraft.currentScreen.height - 1 - org.lwjgl.input.Mouse.getY() * minecraft.currentScreen.height / minecraft.displayHeight;
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	public static FontRenderer font() {
		return Minecraft.getMinecraft().fontRenderer;
	}

	/** Same colour with another opacity (0..1). */
	public static int alpha(final int color, final float alpha) {
		int a = Math.round((color >>> 24) * Math.max(0.0F, Math.min(1.0F, alpha)));
		return a << 24 | color & 0xFFFFFF;
	}

	/** A plain rectangle (nothing drawn when it is fully transparent). */
	public static void fill(final int x0, final int y0, final int x1, final int y1, final int color) {
		if ((color >>> 24) == 0 || x1 <= x0 || y1 <= y0) {
			return;
		}
		Gui.drawRect(x0, y0, x1, y1, color);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** Rectangle with its four corner pixels cut: the pixel-art rounding of the launcher. */
	public static void panel(final int x, final int y, final int width, final int height, final int color) {
		if (width < 3 || height < 3) {
			fill(x, y, x + width, y + height, color);
			return;
		}
		fill(x + 1, y, x + width - 1, y + 1, color);
		fill(x, y + 1, x + width, y + height - 1, color);
		fill(x + 1, y + height - 1, x + width - 1, y + height, color);
	}

	/** Vertical gradient, {@code top} colour at the top, {@code bottom} at the bottom. */
	public static void gradient(final float x0, final float y0, final float x1, final float y1, final int top, final int bottom) {
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.disableAlpha();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.shadeModel(GL11.GL_SMOOTH);
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(7, DefaultVertexFormats.POSITION_COLOR);
		buffer.pos(x1, y0, 0.0).color(top >> 16 & 255, top >> 8 & 255, top & 255, top >>> 24).endVertex();
		buffer.pos(x0, y0, 0.0).color(top >> 16 & 255, top >> 8 & 255, top & 255, top >>> 24).endVertex();
		buffer.pos(x0, y1, 0.0).color(bottom >> 16 & 255, bottom >> 8 & 255, bottom & 255, bottom >>> 24).endVertex();
		buffer.pos(x1, y1, 0.0).color(bottom >> 16 & 255, bottom >> 8 & 255, bottom & 255, bottom >>> 24).endVertex();
		tessellator.draw();
		GlStateManager.shadeModel(GL11.GL_FLAT);
		GlStateManager.disableBlend();
		GlStateManager.enableAlpha();
		GlStateManager.enableTexture2D();
	}

	/**
	 * Part of a texture drawn at (x, y), {@code width} × {@code height} on the screen, from the
	 * region (u, v, regionW, regionH) of a {@code texW} × {@code texH} texture, tinted by {@code color}.
	 */
	public static void blit(final ResourceLocation texture, final float x, final float y, final float u, final float v, final float width, final float height,
		final int regionW, final int regionH, final int texW, final int texH, final int color) {
		Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.color((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, (color >>> 24) / 255.0F);
		float fu = 1.0F / texW;
		float fv = 1.0F / texH;
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
		buffer.pos(x, y + height, 0.0).tex(u * fu, (v + regionH) * fv).endVertex();
		buffer.pos(x + width, y + height, 0.0).tex((u + regionW) * fu, (v + regionH) * fv).endVertex();
		buffer.pos(x + width, y, 0.0).tex((u + regionW) * fu, v * fv).endVertex();
		buffer.pos(x, y, 0.0).tex(u * fu, v * fv).endVertex();
		tessellator.draw();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** A whole square texture (the 16 × 16 Mistly icons…) drawn {@code size} × {@code size}. */
	public static void blit(final ResourceLocation texture, final float x, final float y, final float size, final int texSize, final int color) {
		blit(texture, x, y, 0.0F, 0.0F, size, size, texSize, texSize, texSize, texSize, color);
	}

	public static void text(final String text, final float x, final float y, final int color) {
		font().drawString(text, (int)x, (int)y, color, false);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	public static int width(final String text) {
		return font().getStringWidth(text);
	}

	public static void centered(final String text, final int centerX, final int y, final int color) {
		text(text, centerX - width(text) / 2, y, color);
	}

	/** Text drawn bigger or smaller than the font, its left edge at {@code x}. */
	public static void scaled(final String text, final float x, final float y, final float scale, final int color) {
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0.0F);
		GlStateManager.scale(scale, scale, 1.0F);
		text(text, 0, 0, color);
		GlStateManager.popMatrix();
	}

	/** Cuts what is drawn to a rectangle (GUI pixels) until {@link #endScissor()}. */
	public static void scissor(final int x, final int y, final int width, final int height) {
		Minecraft minecraft = Minecraft.getMinecraft();
		int scale = new ScaledResolution(minecraft, minecraft.displayWidth, minecraft.displayHeight).getScaleFactor();
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(x * scale, minecraft.displayHeight - (y + height) * scale, Math.max(0, width * scale), Math.max(0, height * scale));
	}

	public static void endScissor() {
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	public static float clamp(final float value, final float min, final float max) {
		return Math.max(min, Math.min(max, value));
	}

	public static int clamp(final int value, final int min, final int max) {
		return Math.max(min, Math.min(max, value));
	}

	public static float lerp(final float t, final float a, final float b) {
		return a + (b - a) * t;
	}
}
