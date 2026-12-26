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

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.compat.GlStateManager;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.features.MinimeSkin;
import org.lwjgl.opengl.GL11;

/** A player's head from their skin (face and hat layer), for the lists and the profiles. */
public final class Heads {
	private Heads() {
	}

	/**
	 * The head of the player {@code uuid} named {@code name} in a view of Mistly: their skin once Mojang
	 * gave it, a default one meanwhile. In pixels of the window, nothing above {@code top} nor under {@code bottom}.
	 */
	static void head(final String uuid, final String name, final float x, final float y, final float size, final float top, final float bottom) {
		ResourceLocation texture = MinimeSkin.texture(name);
		if (texture == null) {
			texture = AbstractClientPlayer.locationStevePng;
		}
		boolean cut = y < top || y + size > bottom;
		if (cut) {
			Minecraft minecraft = Minecraft.getMinecraft();
			GL11.glEnable(GL11.GL_SCISSOR_TEST);
			GL11.glScissor(0, minecraft.displayHeight - Math.round(bottom), minecraft.displayWidth, Math.max(0, Math.round(bottom) - Math.round(top)));
		}
		face(texture, x, y, size);
		if (cut) {
			GL11.glDisable(GL11.GL_SCISSOR_TEST);
		}
	}

	/** The face of a skin and what is over it, in pixels of the window (before 1.8, a skin is twice as wide as high). */
	static void face(final ResourceLocation skin, final float x, final float y, final float size) {
		float unit = 1.0F / Painter.pixels();
		int whole = Math.round(size);
		GlStateManager.pushMatrix();
		GlStateManager.scale(unit, unit, 1.0F);
		GlStateManager.disableDepth();
		Ui.blit(skin, x, y, 8.0F, 8.0F, whole, whole, 8, 8, 64, 32, 0xFFFFFFFF);
		Ui.blit(skin, x, y, 40.0F, 8.0F, whole, whole, 8, 8, 64, 32, 0xFFFFFFFF);
		GlStateManager.enableDepth();
		GlStateManager.popMatrix();
	}

	static UUID id(final String uuid) {
		try {
			String hex = uuid.replace("-", "");
			return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16, 32), 16));
		} catch (RuntimeException e) {
			return new UUID(0L, 0L);
		}
	}
}
