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

import online.mistylauncher.client.compat.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;

/** The quads of one texture, sent to the graphics card in one go (see {@link Painter}). */
final class Quads {
	private Quads() {
	}

	// unit: the GUI units in one of the quads', a pixel of the window
	static void draw(final GuiGraphics graphics, final Painter.Texture texture, final float unit, final float[] quads, final int[] colors, final int count) {
		// what the game drew before is still waiting
		graphics.flush();
		RenderSystem.disableDepthTest();
		RenderSystem.enableBlend();
		// what is under stays opaque
		RenderSystem.blendFuncSeparate(770, 771, 1, 771);
		RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
		PoseStack stack = graphics.pose();
		stack.pushPose();
		stack.scale(unit, unit, 1.0F);
		// colours blended from top to bottom, and what is almost clear kept
		texture.bind();
		RenderSystem.enableTexture();
		RenderSystem.disableAlphaTest();
		RenderSystem.shadeModel(7425);
		BufferBuilder to = Tesselator.getInstance().getBuilder();
		//? if >=1.15 {
		var pose = stack.last().pose();
		to.begin(7, DefaultVertexFormat.POSITION_COLOR_TEX);
		//?} else {
		/*to.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR);
		*///?}
		for (int i = 0; i < count; i++) {
			int at = i * 8;
			for (int corner = 0; corner < 4; corner++) {
				int side = corner == 0 || corner == 1 ? at : at + 2;
				int end = corner == 0 || corner == 3 ? at : at + 2;
				int color = colors[i * 2 + (corner == 0 || corner == 3 ? 0 : 1)];
				//? if >=1.15 {
				to.vertex(pose, quads[side], quads[end + 1], 0.0F).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24)
					.uv(quads[side + 4], quads[end + 5]).endVertex();
				//?} else {
				/*to.vertex(quads[side], quads[end + 1], 0.0).uv(quads[side + 4], quads[end + 5])
					.color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).endVertex();
				*///?}
			}
		}
		Tesselator.getInstance().end();
		RenderSystem.shadeModel(7424);
		RenderSystem.enableAlphaTest();
		stack.popPose();
		RenderSystem.defaultBlendFunc();
		RenderSystem.enableDepthTest();
	}
}
