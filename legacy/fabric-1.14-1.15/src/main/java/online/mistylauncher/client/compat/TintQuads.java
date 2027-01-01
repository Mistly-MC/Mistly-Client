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

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import online.mistylauncher.client.map.Tint;
import org.lwjgl.opengl.GL11;

/** The coloured blocks of the waypoints ({@link Tint}), drawn in the world: behind what hides them. */
public final class TintQuads {
	private TintQuads() {
	}

	/** Seen from there. */
	public static void draw(final Tint tint, final double x, final double y, final double z) {
		int count = tint.draw(x, y, z);
		if (count == 0) {
			return;
		}
		boolean fog = GL11.glIsEnabled(GL11.GL_FOG);
		boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.disableTexture();
		RenderSystem.disableLighting();
		RenderSystem.disableFog();
		BufferBuilder to = Tesselator.getInstance().getBuilder();
		to.begin(7, DefaultVertexFormat.POSITION_COLOR);
		float[] at = tint.corners;
		for (int i = 0; i < count; i++) {
			int color = tint.colors[i];
			for (int corner = i * 12; corner < i * 12 + 12; corner += 3) {
				to.vertex(at[corner], at[corner + 1], at[corner + 2]).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24).endVertex();
			}
		}
		Tesselator.getInstance().end();
		if (fog) {
			RenderSystem.enableFog();
		}
		if (lighting) {
			RenderSystem.enableLighting();
		}
		RenderSystem.enableTexture();
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
	}
}
