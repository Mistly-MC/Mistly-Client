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

package online.mistylauncher.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The texture laid over the entities that are hit (see HitColor). */
//? if <26.4 {
@Mixin(net.minecraft.client.renderer.texture.OverlayTexture.class)
public interface OverlayTextureAccessor {
	@Accessor("texture")
	net.minecraft.client.renderer.texture.DynamicTexture misty$texture();
}
//?} else {
/*@Mixin(net.minecraft.client.renderer.GameRenderer.class)
public interface OverlayTextureAccessor {
	@org.spongepowered.asm.mixin.Mutable
	@Accessor("overlayTexture")
	void misty$overlay(net.minecraft.client.renderer.texture.OverlayTexture texture);
}
*///?}
