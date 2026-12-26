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

import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.1 {
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
//?} else if >=1.21.6 {
/*import net.minecraft.client.gui.render.state.GuiElementRenderState;
*///?}
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?} else if >=26.3 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//?} else if >=1.21.6 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
*///?}
//? if >=1.21.6 {
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import online.mistylauncher.client.mixin.GuiGraphicsAccessor;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;
//?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
*///?}

/** The quads of one texture, sent to the graphics card in one go (see {@link Painter}). */
//? if >=1.21.6 {
record Quads(TextureSetup textureSetup, Matrix3x2f pose, float[] quads, int[] colors, @Nullable ScreenRectangle bounds) implements GuiElementRenderState {
	/** {@code unit}: the GUI units in one of the quads', a pixel of the window. */
	static void draw(final GuiGraphicsExtractor graphics, final Painter.Texture texture, final float unit, final float[] quads, final int[] colors, final int count) {
		float left = Float.MAX_VALUE;
		float top = Float.MAX_VALUE;
		float right = -Float.MAX_VALUE;
		float bottom = -Float.MAX_VALUE;
		for (int at = 0; at < count * 8; at += 8) {
			left = Math.min(left, quads[at]);
			top = Math.min(top, quads[at + 1]);
			right = Math.max(right, quads[at + 2]);
			bottom = Math.max(bottom, quads[at + 3]);
		}
		Matrix3x2f pose = new Matrix3x2f(graphics.pose()).scale(unit);
		// where they are: the game puts what overlaps them over or under them, in the order it was drawn
		int x = (int)Math.floor(left);
		int y = (int)Math.floor(top);
		ScreenRectangle bounds = new ScreenRectangle(x, y, (int)Math.ceil(right) - x, (int)Math.ceil(bottom) - y).transformMaxBounds(pose);
		Quads element = new Quads(texture.setup, pose, Arrays.copyOf(quads, count * 8), Arrays.copyOf(colors, count * 2), bounds);
		//? if >=26.1 {
		((GuiGraphicsAccessor)graphics).misty$state().addGuiElement(element);
		//?} else {
		/*((GuiGraphicsAccessor)graphics).misty$state().submitGuiElement(element);
		*///?}
	}

	@Override
	//? if >=26.4 {
	/*public GuiPipeline pipeline() {
		return GuiPipeline.TEXTURED;
	}
	*///?} else {
	public RenderPipeline pipeline() {
		return RenderPipelines.GUI_TEXTURED;
	}
	//?}

	@Override
	public @Nullable ScreenRectangle scissorArea() {
		return null;
	}

	@Override
	//? if >=1.21.9 {
	public void buildVertices(final VertexConsumer to) {
	//?} else {
	/*public void buildVertices(final VertexConsumer to, final float z) {
	*///?}
		float[] q = this.quads;
		for (int i = 0, at = 0; at < q.length; i += 2, at += 8) {
			int top = this.colors[i];
			int bottom = this.colors[i + 1];
			//? if >=1.21.9 {
			to.addVertexWith2DPose(this.pose, q[at], q[at + 1]).setUv(q[at + 4], q[at + 5]).setColor(top);
			to.addVertexWith2DPose(this.pose, q[at], q[at + 3]).setUv(q[at + 4], q[at + 7]).setColor(bottom);
			to.addVertexWith2DPose(this.pose, q[at + 2], q[at + 3]).setUv(q[at + 6], q[at + 7]).setColor(bottom);
			to.addVertexWith2DPose(this.pose, q[at + 2], q[at + 1]).setUv(q[at + 6], q[at + 5]).setColor(top);
			//?} else {
			/*to.addVertexWith2DPose(this.pose, q[at], q[at + 1], z).setUv(q[at + 4], q[at + 5]).setColor(top);
			to.addVertexWith2DPose(this.pose, q[at], q[at + 3], z).setUv(q[at + 4], q[at + 7]).setColor(bottom);
			to.addVertexWith2DPose(this.pose, q[at + 2], q[at + 3], z).setUv(q[at + 6], q[at + 7]).setColor(bottom);
			to.addVertexWith2DPose(this.pose, q[at + 2], q[at + 1], z).setUv(q[at + 6], q[at + 5]).setColor(top);
			*///?}
		}
	}
}
//?} else {
/*final class Quads {
	private Quads() {
	}

	// unit: the GUI units in one of the quads', a pixel of the window
	static void draw(final GuiGraphicsExtractor graphics, final Painter.Texture texture, final float unit, final float[] quads, final int[] colors, final int count) {
		// what the game drew before is still waiting
		graphics.flush();
		RenderSystem.disableDepthTest();
		RenderSystem.enableBlend();
		// what is under stays opaque: the game's blur is wrong where it is not
		RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
			com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		PoseStack stack = graphics.pose();
		stack.pushPose();
		stack.scale(unit, unit, 1.0F);
		var pose = stack.last().pose();
		//? if >=1.17 {
		RenderSystem.setShaderTexture(0, texture.id());
		//?} else {
		/^// no shaders before 1.17: colours blended from top to bottom, and what is almost clear kept
		texture.bind();
		RenderSystem.enableTexture();
		RenderSystem.disableAlphaTest();
		RenderSystem.shadeModel(7425);
		^///?}
		//? if >=1.21 {
		RenderSystem.setShader(CanvasShader::get);
		BufferBuilder to = Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		//?} else if >=1.17 {
		/^RenderSystem.setShader(CanvasShader::get);
		BufferBuilder to = Tesselator.getInstance().getBuilder();
		to.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
		^///?} else {
		/^BufferBuilder to = Tesselator.getInstance().getBuilder();
		to.begin(7, DefaultVertexFormat.POSITION_COLOR_TEX);
		^///?}
		for (int i = 0; i < count; i++) {
			int at = i * 8;
			for (int corner = 0; corner < 4; corner++) {
				int side = corner == 0 || corner == 1 ? at : at + 2;
				int end = corner == 0 || corner == 3 ? at : at + 2;
				int color = colors[i * 2 + (corner == 0 || corner == 3 ? 0 : 1)];
				//? if >=1.21 {
				to.addVertex(pose, quads[side], quads[end + 1], 0.0F).setUv(quads[side + 4], quads[end + 5]).setColor(color);
				//?} else {
				/^to.vertex(pose, quads[side], quads[end + 1], 0.0F).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24)
					.uv(quads[side + 4], quads[end + 5]).endVertex();
				^///?}
			}
		}
		//? if >=1.21 {
		BufferUploader.drawWithShader(to.buildOrThrow());
		//?} else if >=1.19 {
		/^BufferUploader.drawWithShader(to.end());
		^///?} else {
		/^to.end();
		BufferUploader.end(to);
		^///?}
		//? if <1.17 {
		/^RenderSystem.shadeModel(7424);
		RenderSystem.enableAlphaTest();
		^///?}
		stack.popPose();
		RenderSystem.defaultBlendFunc();
		RenderSystem.enableDepthTest();
	}
}
*///?}
