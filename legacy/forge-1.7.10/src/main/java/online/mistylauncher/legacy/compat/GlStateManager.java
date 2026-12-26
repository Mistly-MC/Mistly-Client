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

import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * The GL calls of 1.8's GlStateManager, for 1.7.10 where the game calls OpenGL directly: the code
 * shared with the 1.8.9 client draws through these.
 */
public final class GlStateManager {
	private GlStateManager() {
	}

	public static void pushMatrix() {
		GL11.glPushMatrix();
	}

	public static void popMatrix() {
		GL11.glPopMatrix();
	}

	public static void translate(final float x, final float y, final float z) {
		GL11.glTranslatef(x, y, z);
	}

	public static void translate(final double x, final double y, final double z) {
		GL11.glTranslated(x, y, z);
	}

	public static void rotate(final float angle, final float x, final float y, final float z) {
		GL11.glRotatef(angle, x, y, z);
	}

	public static void scale(final float x, final float y, final float z) {
		GL11.glScalef(x, y, z);
	}

	public static void scale(final double x, final double y, final double z) {
		GL11.glScaled(x, y, z);
	}

	public static void color(final float r, final float g, final float b, final float a) {
		GL11.glColor4f(r, g, b, a);
	}

	public static void color(final float r, final float g, final float b) {
		GL11.glColor4f(r, g, b, 1.0F);
	}

	public static void enableBlend() {
		GL11.glEnable(GL11.GL_BLEND);
	}

	public static void disableBlend() {
		GL11.glDisable(GL11.GL_BLEND);
	}

	public static void blendFunc(final int src, final int dst) {
		GL11.glBlendFunc(src, dst);
	}

	public static void tryBlendFuncSeparate(final int srcColor, final int dstColor, final int srcAlpha, final int dstAlpha) {
		OpenGlHelper.glBlendFunc(srcColor, dstColor, srcAlpha, dstAlpha);
	}

	public static void depthMask(final boolean write) {
		GL11.glDepthMask(write);
	}

	public static void depthFunc(final int func) {
		GL11.glDepthFunc(func);
	}

	public static void enableDepth() {
		GL11.glEnable(GL11.GL_DEPTH_TEST);
	}

	public static void disableDepth() {
		GL11.glDisable(GL11.GL_DEPTH_TEST);
	}

	public static void enableTexture2D() {
		GL11.glEnable(GL11.GL_TEXTURE_2D);
	}

	public static void disableTexture2D() {
		GL11.glDisable(GL11.GL_TEXTURE_2D);
	}

	public static void enableLighting() {
		GL11.glEnable(GL11.GL_LIGHTING);
	}

	public static void disableLighting() {
		GL11.glDisable(GL11.GL_LIGHTING);
	}

	public static void enableAlpha() {
		GL11.glEnable(GL11.GL_ALPHA_TEST);
	}

	public static void disableAlpha() {
		GL11.glDisable(GL11.GL_ALPHA_TEST);
	}

	public static void alphaFunc(final int func, final float ref) {
		GL11.glAlphaFunc(func, ref);
	}

	public static void enableCull() {
		GL11.glEnable(GL11.GL_CULL_FACE);
	}

	public static void disableCull() {
		GL11.glDisable(GL11.GL_CULL_FACE);
	}

	public static void enableRescaleNormal() {
		GL11.glEnable(GL12.GL_RESCALE_NORMAL);
	}

	public static void disableRescaleNormal() {
		GL11.glDisable(GL12.GL_RESCALE_NORMAL);
	}

	public static void enableColorMaterial() {
		GL11.glEnable(GL11.GL_COLOR_MATERIAL);
	}

	public static void disableColorMaterial() {
		GL11.glDisable(GL11.GL_COLOR_MATERIAL);
	}

	public static void shadeModel(final int mode) {
		GL11.glShadeModel(mode);
	}

	public static void bindTexture(final int texture) {
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
	}

	public static void deleteTexture(final int texture) {
		GL11.glDeleteTextures(texture);
	}
}
