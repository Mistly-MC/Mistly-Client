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

import online.mistylauncher.client.features.PvpVisuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The shake of the view when you are hit: 14 degrees at most in the game, what is left of them here. The fall when you die stays. */
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class DamageShakeMixin {
	//? if >=1.19.4 {
	@ModifyConstant(method = "bobHurt", constant = @Constant(doubleValue = 14.0))
	private double misty$shake(final double degrees) {
		return PvpVisuals.shake((float)degrees);
	}
	//?} else {
	/*@ModifyConstant(method = "bobHurt", constant = @Constant(floatValue = 14.0F))
	private float misty$shake(final float degrees) {
		return PvpVisuals.shake(degrees);
	}
	*///?}
}
