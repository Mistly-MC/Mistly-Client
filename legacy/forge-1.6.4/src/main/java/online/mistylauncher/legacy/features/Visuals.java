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

package online.mistylauncher.legacy.features;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import online.mistylauncher.legacy.compat.GlStateManager;
import online.mistylauncher.legacy.compat.Tessellator;
import online.mistylauncher.legacy.compat.WorldRenderer;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import online.mistylauncher.legacy.compat.DefaultVertexFormats;
import net.minecraft.client.resources.ResourceManager;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.ui.Palette;

/**
 * Visual settings, as in the Fabric versions: motion blur, the enchantment glint's colour, low fire
 * and short swords. Done without changing what the resource packs give (the glint is recoloured as
 * it loads, the swords are scaled in hand), so they work with every pack.
 */
public final class Visuals {
	public static final int BLUR_MIN = 1;
	public static final int BLUR_MAX = 9;
	/** How far the flames go down (the screen is about 2 high). */
	private static final float FIRE_DROP = 0.3F;
	/** Size of a sword in hand. */
	private static final float SWORD_SCALE = 0.75F;

	private static final ResourceLocation GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");
	/** The glint is drawn tinted purple by the game: its texture is recoloured through that tint. */
	private static final float[] GLINT_TINT = {0.5F, 0.25F, 0.8F};
	private static final int VANILLA = -1;
	private static int glintApplied = VANILLA;

	private static int blurTexture = -1;
	private static int blurWidth;
	private static int blurHeight;

	private Visuals() {
	}

	/** Each tick: the motion blur and the glint follow the settings. */
	public static void tick(final Minecraft minecraft) {
		glint(minecraft);
	}

	// ── motion blur ──

	public static int blurStrength() {
		return Math.max(BLUR_MIN, Math.min(BLUR_MAX, Config.get().motionBlurStrength));
	}

	/** Turned on again in the settings: tried again, even if it failed before. */
	public static void retryBlur() {
	}

	/**
	 * Motion blur on 1.6.4, which has no post effects: the frame before is drawn over the new one,
	 * see-through (more with a stronger blur), and the result kept for the next frame. Drawn before
	 * the HUD, which stays sharp (see EntityRendererMixin).
	 */
	public static void drawBlur(final Minecraft minecraft) {
		if (!Config.get().motionBlur || minecraft.theWorld == null) {
			if (blurTexture != -1) {
				org.lwjgl.opengl.GL11.glDeleteTextures(blurTexture);
				blurTexture = -1;
			}
			return;
		}
		int width = minecraft.displayWidth;
		int height = minecraft.displayHeight;
		boolean fresh = false;
		if (blurTexture == -1 || width != blurWidth || height != blurHeight) {
			if (blurTexture != -1) {
				org.lwjgl.opengl.GL11.glDeleteTextures(blurTexture);
			}
			blurTexture = org.lwjgl.opengl.GL11.glGenTextures();
			org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, blurTexture);
			org.lwjgl.opengl.GL11.glTexParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER, org.lwjgl.opengl.GL11.GL_NEAREST);
			org.lwjgl.opengl.GL11.glTexParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER, org.lwjgl.opengl.GL11.GL_NEAREST);
			org.lwjgl.opengl.GL11.glTexImage2D(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_RGB8, width, height, 0, org.lwjgl.opengl.GL11.GL_RGB, org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer)null);
			blurWidth = width;
			blurHeight = height;
			fresh = true;
		}
		org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, blurTexture);
		if (!fresh) {
			// the frame before, over the whole screen, see-through
			float alpha = blurStrength() / (BLUR_MAX + 2.0F);
			org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION);
			org.lwjgl.opengl.GL11.glPushMatrix();
			org.lwjgl.opengl.GL11.glLoadIdentity();
			org.lwjgl.opengl.GL11.glOrtho(0.0, 1.0, 0.0, 1.0, -1.0, 1.0);
			org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
			org.lwjgl.opengl.GL11.glPushMatrix();
			org.lwjgl.opengl.GL11.glLoadIdentity();
			org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
			org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_ALPHA_TEST);
			org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_LIGHTING);
			org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_FOG);
			org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D);
			org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_BLEND);
			org.lwjgl.opengl.GL11.glBlendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA, org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA);
			org.lwjgl.opengl.GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha);
			org.lwjgl.opengl.GL11.glBegin(org.lwjgl.opengl.GL11.GL_QUADS);
			org.lwjgl.opengl.GL11.glTexCoord2f(0.0F, 0.0F);
			org.lwjgl.opengl.GL11.glVertex2f(0.0F, 0.0F);
			org.lwjgl.opengl.GL11.glTexCoord2f(1.0F, 0.0F);
			org.lwjgl.opengl.GL11.glVertex2f(1.0F, 0.0F);
			org.lwjgl.opengl.GL11.glTexCoord2f(1.0F, 1.0F);
			org.lwjgl.opengl.GL11.glVertex2f(1.0F, 1.0F);
			org.lwjgl.opengl.GL11.glTexCoord2f(0.0F, 1.0F);
			org.lwjgl.opengl.GL11.glVertex2f(0.0F, 1.0F);
			org.lwjgl.opengl.GL11.glEnd();
			org.lwjgl.opengl.GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
			org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_ALPHA_TEST);
			org.lwjgl.opengl.GL11.glPopMatrix();
			org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_PROJECTION);
			org.lwjgl.opengl.GL11.glPopMatrix();
			org.lwjgl.opengl.GL11.glMatrixMode(org.lwjgl.opengl.GL11.GL_MODELVIEW);
		}
		// what is on screen now, kept for the next frame
		org.lwjgl.opengl.GL11.glCopyTexSubImage2D(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
		org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0);
	}

	// ── glint colour ──

	/** The colour picked (RGB): the palette's, or the custom one after it. */
	public static int glintColor() {
		Config config = Config.get();
		if (config.glintColor >= Palette.COLORS.length) {
			return config.glintCustom & 0xFFFFFF;
		}
		return Palette.color(config.glintColor) & 0xFFFFFF;
	}

	private static void glint(final Minecraft minecraft) {
		int wanted = Config.get().glint ? glintColor() : VANILLA;
		if (wanted == glintApplied) {
			return;
		}
		online.mistylauncher.legacy.compat.Textures.delete(GLINT);
		if (wanted != VANILLA) {
			minecraft.getTextureManager().loadTexture(GLINT, new Tinted(wanted));
		}
		glintApplied = wanted;
	}

	/** The glint texture as the packs give it, each pixel as bright as it was, in the colour picked. */
	private static final class Tinted extends SimpleTexture {
		private final int rgb;

		Tinted(final int rgb) {
			super(GLINT);
			this.rgb = rgb;
		}

		@Override
		public void loadTexture(final ResourceManager resources) {
			try {
				this.load(resources);
			} catch (IOException e) {
				System.err.println("[Mistly Client] glint colour: " + e);
			}
		}

		private void load(final ResourceManager resources) throws IOException {
			if (this.glTextureId != -1) {
				org.lwjgl.opengl.GL11.glDeleteTextures(this.glTextureId);
				this.glTextureId = -1;
			}
			InputStream in = resources.getResource(GLINT).getInputStream();
			BufferedImage image;
			try {
				image = javax.imageio.ImageIO.read(in);
			} finally {
				in.close();
			}
			// the game tints the glint purple: the colour divided by that tint gives the wanted one
			float[] wanted = {(this.rgb >> 16 & 255) / 255.0F, (this.rgb >> 8 & 255) / 255.0F, (this.rgb & 255) / 255.0F};
			float scale = 1.0F;
			for (int c = 0; c < 3; c++) {
				if (wanted[c] / GLINT_TINT[c] > scale) {
					scale = wanted[c] / GLINT_TINT[c];
				}
			}
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					int argb = image.getRGB(x, y);
					int bright = Math.max(argb >> 16 & 0xFF, Math.max(argb >> 8 & 0xFF, argb & 0xFF));
					int pixel = argb & 0xFF000000;
					for (int c = 0; c < 3; c++) {
						int value = Math.round(bright * wanted[c] / GLINT_TINT[c] / scale);
						pixel |= Math.min(255, value) << (16 - 8 * c);
					}
					image.setRGB(x, y, pixel);
				}
			}
			TextureUtil.uploadTextureImageAllocate(this.getGlTextureId(), image, true, false);
		}
	}

	// ── low fire ──

	/** The flames over the screen while burning, lower (RenderBlockOverlayEvent, FIRE). False: the game's. */
	public static boolean fire(final Minecraft minecraft) {
		if (!Config.get().lowFire) {
			return false;
		}
		// as the game draws them (ItemRenderer.renderFireInFirstPerson), moved down
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 0.9F);
		GlStateManager.depthFunc(519);
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		for (int i = 0; i < 2; i++) {
			GlStateManager.pushMatrix();
			net.minecraft.util.Icon sprite = net.minecraft.block.Block.fire.getFireIcon(1);
			minecraft.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
			float u0 = sprite.getMinU();
			float u1 = sprite.getMaxU();
			float v0 = sprite.getMinV();
			float v1 = sprite.getMaxV();
			GlStateManager.translate(-(i * 2 - 1) * 0.24F, -0.3F - FIRE_DROP, 0.0F);
			GlStateManager.rotate((i * 2 - 1) * 10.0F, 0.0F, 1.0F, 0.0F);
			buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
			buffer.pos(-0.5, -0.5, -0.5).tex(u1, v1).endVertex();
			buffer.pos(0.5, -0.5, -0.5).tex(u0, v1).endVertex();
			buffer.pos(0.5, 0.5, -0.5).tex(u0, v0).endVertex();
			buffer.pos(-0.5, 0.5, -0.5).tex(u1, v0).endVertex();
			tessellator.draw();
			GlStateManager.popMatrix();
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableBlend();
		GlStateManager.depthMask(true);
		GlStateManager.depthFunc(515);
		return true;
	}

	// ── short swords ──

	/** Short swords: a sword held in first person drawn smaller (no item models to change on 1.7.10). */
	public static boolean shortSword(final net.minecraft.item.ItemStack stack) {
		return Config.get().shortSword && stack != null && stack.getItem() instanceof net.minecraft.item.ItemSword;
	}

	/** Around the item's middle (the game draws a held item from 0 to 1). */
	public static void shrinkSword() {
		GlStateManager.pushMatrix();
		GlStateManager.translate(0.5F, 0.5F, 0.0F);
		GlStateManager.scale(SWORD_SCALE, SWORD_SCALE, SWORD_SCALE);
		GlStateManager.translate(-0.5F, -0.5F, 0.0F);
	}
}
