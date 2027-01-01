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

//? if <1.15 {
/*import com.mojang.blaze3d.platform.GlStateManager;

/^* The game's RenderSystem (1.15) for 1.14: its GL state manager. ^/
public final class RenderSystem {
	private RenderSystem() {
	}

	public static void color4f(final float r, final float g, final float b, final float a) {
		GlStateManager.color4f(r, g, b, a);
	}

	public static void enableBlend() {
		GlStateManager.enableBlend();
		GlStateManager.blendFuncSeparate(770, 771, 1, 0);
	}

	public static void blendFuncSeparate(final int source, final int destination, final int sourceAlpha, final int destinationAlpha) {
		GlStateManager.blendFuncSeparate(source, destination, sourceAlpha, destinationAlpha);
	}

	public static void defaultBlendFunc() {
		GlStateManager.blendFuncSeparate(770, 771, 1, 0);
	}

	public static void shadeModel(final int mode) {
		GlStateManager.shadeModel(mode);
	}

	public static void clear(final int buffers, final boolean osx) {
		GlStateManager.clear(buffers, osx);
	}

	public static void disableBlend() {
		GlStateManager.disableBlend();
	}

	public static void enableDepthTest() {
		GlStateManager.enableDepthTest();
	}

	public static void disableDepthTest() {
		GlStateManager.disableDepthTest();
	}

	public static void enableAlphaTest() {
		GlStateManager.enableAlphaTest();
	}

	public static void disableAlphaTest() {
		GlStateManager.disableAlphaTest();
	}

	public static void disableTexture() {
		GlStateManager.disableTexture();
	}

	public static void enableCull() {
		GlStateManager.enableCull();
	}

	public static void disableCull() {
		GlStateManager.disableCull();
	}

	public static void enableLighting() {
		GlStateManager.enableLighting();
	}

	public static void disableLighting() {
		GlStateManager.disableLighting();
	}

	public static void enableFog() {
		GlStateManager.enableFog();
	}

	public static void disableFog() {
		GlStateManager.disableFog();
	}

	public static void depthMask(final boolean write) {
		GlStateManager.depthMask(write);
	}

	public static void enableTexture() {
		GlStateManager.enableTexture();
	}

	public static void pushMatrix() {
		GlStateManager.pushMatrix();
	}

	public static void popMatrix() {
		GlStateManager.popMatrix();
	}

	public static void translatef(final float x, final float y, final float z) {
		GlStateManager.translatef(x, y, z);
	}

	public static void scalef(final float x, final float y, final float z) {
		GlStateManager.scalef(x, y, z);
	}

	public static void matrixMode(final int mode) {
		GlStateManager.matrixMode(mode);
	}

	public static void loadIdentity() {
		GlStateManager.loadIdentity();
	}
}
*///?}
