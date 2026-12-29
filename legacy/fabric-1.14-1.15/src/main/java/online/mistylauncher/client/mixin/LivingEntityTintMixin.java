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
//? if <1.15 {
/*import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import online.mistylauncher.client.features.HitColor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// The colour of what is hit: the first four numbers the game writes there are its red.
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityTintMixin {
	@ModifyArg(method = "setupOverlayColor(Lnet/minecraft/world/entity/LivingEntity;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 0, remap = false))
	private float misty$hitRed(final float game) {
		return HitColor.part(0, game);
	}

	@ModifyArg(method = "setupOverlayColor(Lnet/minecraft/world/entity/LivingEntity;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 1, remap = false))
	private float misty$hitGreen(final float game) {
		return HitColor.part(1, game);
	}

	@ModifyArg(method = "setupOverlayColor(Lnet/minecraft/world/entity/LivingEntity;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 2, remap = false))
	private float misty$hitBlue(final float game) {
		return HitColor.part(2, game);
	}

	@ModifyArg(method = "setupOverlayColor(Lnet/minecraft/world/entity/LivingEntity;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 3, remap = false))
	private float misty$hitStrength(final float game) {
		return HitColor.part(3, game);
	}
}
*///?} else {

// From 1.15 the game has a texture for it (see HitColor): skipped by MistyMixinPlugin, its target is not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class LivingEntityTintMixin {
}
//?}
