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

//? if >=26.4 {
/*import online.mistylauncher.client.features.HitColor;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// The colour of what is hit, as the game writes its texture (see HitColor).
@Mixin(net.minecraft.client.renderer.texture.OverlayTexture.class)
abstract class OverlayTextureMixin {
	@ModifyConstant(method = "<init>", constant = @Constant(intValue = -1291911168))
	private int misty$hit(final int red) {
		return HitColor.color();
	}
}
*///?} else {
// Before 26.4 the texture can be painted again (see HitColor): skipped by MistyMixinPlugin, its target is not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class OverlayTextureMixin {
}
//?}
