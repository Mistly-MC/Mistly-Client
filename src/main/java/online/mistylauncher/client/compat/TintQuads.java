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

import online.mistylauncher.client.map.Tint;
//? if <1.21.2 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
*///?}
//? if <1.21.11
//import com.mojang.blaze3d.vertex.VertexConsumer;

/** The coloured blocks of the waypoints ({@link Tint}), drawn in the world: behind what hides them. */
public final class TintQuads {
	private TintQuads() {
	}

	//? if >=1.21.11 {
	/** Seen from there, with what the game draws over its world itself. */
	public static void draw(final Tint tint, final double x, final double y, final double z) {
		int count = tint.draw(x, y, z);
		if (count == 0) {
			return;
		}
		// it draws them later
		int[] colors = java.util.Arrays.copyOf(tint.colors, count);
		net.minecraft.world.phys.Vec3[] corners = new net.minecraft.world.phys.Vec3[count * 4];
		for (int i = 0; i < corners.length; i++) {
			corners[i] = new net.minecraft.world.phys.Vec3(x + tint.corners[i * 3], y + tint.corners[i * 3 + 1], z + tint.corners[i * 3 + 2]);
		}
		net.minecraft.gizmos.Gizmos.addGizmo((to, alpha) -> {
			for (int i = 0; i < colors.length; i++) {
				to.addQuad(corners[i * 4], corners[i * 4 + 1], corners[i * 4 + 2], corners[i * 4 + 3], colors[i]);
			}
		});
	}
	//?} else if >=1.21.2 {
	/*// seen from there
	public static void draw(final Tint tint, final double x, final double y, final double z) {
		int count = tint.draw(x, y, z);
		if (count == 0) {
			return;
		}
		net.minecraft.client.renderer.RenderType type = net.minecraft.client.renderer.RenderType.debugQuads();
		// not by the buffers of the game: they sort the sides by their distance, in each frame, which is slow and changes nothing here
		com.mojang.blaze3d.vertex.BufferBuilder to = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(type.mode(), type.format());
		quads(tint, count, to);
		type.draw(to.buildOrThrow());
	}
	*///?} else {
	/*// seen from there
	public static void draw(final Tint tint, final double x, final double y, final double z) {
		int count = tint.draw(x, y, z);
		if (count == 0) {
			return;
		}
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		//? if >=1.17 {
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
		//?} else {
		/^RenderSystem.disableTexture();
		RenderSystem.disableLighting();
		RenderSystem.disableFog();
		^///?}
		//? if >=1.21 {
		BufferBuilder to = Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		//?} else if >=1.17 {
		/^BufferBuilder to = Tesselator.getInstance().getBuilder();
		to.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		^///?} else {
		/^BufferBuilder to = Tesselator.getInstance().getBuilder();
		to.begin(7, DefaultVertexFormat.POSITION_COLOR);
		^///?}
		quads(tint, count, to);
		//? if >=1.21 {
		BufferUploader.drawWithShader(to.buildOrThrow());
		//?} else if >=1.19 {
		/^BufferUploader.drawWithShader(to.end());
		^///?} else {
		/^to.end();
		BufferUploader.end(to);
		^///?}
		//? if <1.17
		/^RenderSystem.enableTexture();^/
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
	}
	*///?}

	//? if <1.21.11 {
	/*private static void quads(final Tint tint, final int count, final VertexConsumer to) {
		float[] at = tint.corners;
		for (int i = 0; i < count; i++) {
			int color = tint.colors[i];
			for (int corner = i * 12; corner < i * 12 + 12; corner += 3) {
				//? if >=1.21 {
				to.addVertex(at[corner], at[corner + 1], at[corner + 2]).setColor(color);
				//?} else
				//to.vertex(at[corner], at[corner + 1], at[corner + 2]).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).endVertex();
			}
		}
	}
	*///?}
}
