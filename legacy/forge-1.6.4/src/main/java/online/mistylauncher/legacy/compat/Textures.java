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

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureObject;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Textures on 1.6.4: its texture manager can't forget one, so its GL texture is freed by hand. */
public final class Textures {
	private Textures() {
	}

	/** Frees a texture's GL texture (the manager keeps its entry: loaded again on next use). */
	public static void delete(final ResourceLocation location) {
		TextureObject texture = Minecraft.getMinecraft().getTextureManager().getTexture(location);
		if (texture != null) {
			GL11.glDeleteTextures(texture.getGlTextureId());
			online.mistylauncher.legacy.mixin.TextureManagerAccessor accessor = (online.mistylauncher.legacy.mixin.TextureManagerAccessor)Minecraft.getMinecraft().getTextureManager();
			accessor.misty$textures().remove(location);
		}
	}
}
