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

import online.mistylauncher.legacy.compat.DefaultVertexFormats;
import online.mistylauncher.legacy.compat.GlStateManager;
import online.mistylauncher.legacy.compat.Tessellator;
import online.mistylauncher.legacy.compat.WorldRenderer;
import org.lwjgl.opengl.GL11;

/** The quads of one texture, sent to the graphics card in one go (see {@link Painter}). */
final class Quads {
	private Quads() {
	}

	// unit: the GUI units in one of the quads', a pixel of the window
	static void draw(final Painter.Texture texture, final float unit, final float[] quads, final int[] colors, final int count) {
		GlStateManager.disableDepth();
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		// what is under stays opaque
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 771);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.pushMatrix();
		GlStateManager.scale(unit, unit, 1.0F);
		// colours blended from top to bottom, and what is almost clear kept
		GlStateManager.enableTexture2D();
		texture.bind();
		GlStateManager.disableAlpha();
		GlStateManager.shadeModel(7425);
		WorldRenderer to = Tessellator.getInstance().getWorldRenderer();
		to.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
		for (int i = 0; i < count; i++) {
			int at = i * 8;
			for (int corner = 0; corner < 4; corner++) {
				int side = corner == 0 || corner == 1 ? at : at + 2;
				int end = corner == 0 || corner == 3 ? at : at + 2;
				int color = colors[i * 2 + (corner == 0 || corner == 3 ? 0 : 1)];
				to.pos(quads[side], quads[end + 1], 0.0).tex(quads[side + 4], quads[end + 5])
					.color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).endVertex();
			}
		}
		Tessellator.getInstance().draw();
		GlStateManager.shadeModel(7424);
		GlStateManager.enableAlpha();
		GlStateManager.popMatrix();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.enableDepth();
	}

	// ── on Forge's loading screen, without the game ──

	/** What draws is put as Mistly needs it, for a window of this size; {@link #aloneEnd} puts it back. */
	static void alone(final int width, final int height) {
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
		GL11.glViewport(0, 0, width, height);
		GL11.glMatrixMode(GL11.GL_PROJECTION);
		GL11.glPushMatrix();
		GL11.glLoadIdentity();
		GL11.glOrtho(0.0, width, height, 0.0, -1.0, 1.0);
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glPushMatrix();
		GL11.glLoadIdentity();
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glShadeModel(GL11.GL_SMOOTH);
	}

	static void aloneEnd() {
		GL11.glMatrixMode(GL11.GL_PROJECTION);
		GL11.glPopMatrix();
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glPopMatrix();
		GL11.glPopAttrib();
	}

	static void drawAlone(final Painter.Texture texture, final float[] quads, final int[] colors, final int count) {
		texture.bind();
		GL11.glBegin(GL11.GL_QUADS);
		for (int i = 0; i < count; i++) {
			int at = i * 8;
			color(colors[i * 2]);
			GL11.glTexCoord2f(quads[at + 4], quads[at + 5]);
			GL11.glVertex2f(quads[at], quads[at + 1]);
			color(colors[i * 2 + 1]);
			GL11.glTexCoord2f(quads[at + 4], quads[at + 7]);
			GL11.glVertex2f(quads[at], quads[at + 3]);
			GL11.glTexCoord2f(quads[at + 6], quads[at + 7]);
			GL11.glVertex2f(quads[at + 2], quads[at + 3]);
			color(colors[i * 2]);
			GL11.glTexCoord2f(quads[at + 6], quads[at + 5]);
			GL11.glVertex2f(quads[at + 2], quads[at + 1]);
		}
		GL11.glEnd();
	}

	/**
	 * The first time the game draws after it. Until then the game was in another context, and what it
	 * remembers is about that one: each switch is turned both ways, so that the last one is not skipped.
	 */
	static void again() {
		GlStateManager.disableTexture2D();
		GlStateManager.enableTexture2D();
		GlStateManager.bindTexture(0);
		GlStateManager.disableAlpha();
		GlStateManager.enableAlpha();
		GlStateManager.disableDepth();
		GlStateManager.enableDepth();
		GlStateManager.enableLighting();
		GlStateManager.disableLighting();
		GlStateManager.disableBlend();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(1, 0, 0, 1);
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.shadeModel(7425);
		GlStateManager.shadeModel(7424);
		GlStateManager.color(0.0F, 0.0F, 0.0F, 0.0F);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private static void color(final int color) {
		GL11.glColor4ub((byte)(color >> 16), (byte)(color >> 8), (byte)color, (byte)(color >>> 24));
	}
}
