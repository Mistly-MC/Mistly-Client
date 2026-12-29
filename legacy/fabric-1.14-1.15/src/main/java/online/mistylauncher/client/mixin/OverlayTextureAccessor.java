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
//? if >=1.15 {
import org.spongepowered.asm.mixin.gen.Accessor;

/** The texture laid over the entities that are hit (see HitColor). */
@Mixin(net.minecraft.client.renderer.texture.OverlayTexture.class)
public interface OverlayTextureAccessor {
	@Accessor("texture")
	net.minecraft.client.renderer.texture.DynamicTexture misty$texture();
}
//?} else {
/*
// Not on 1.14, which has no such texture: skipped by MistyMixinPlugin, its target is not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
public interface OverlayTextureAccessor {
}
*///?}
