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

package online.mistylauncher.legacy.mixin;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import online.mistylauncher.legacy.Events;
import online.mistylauncher.legacy.features.HitColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The names above the players: the Mistly ones drawn with their cloud instead. */
@Mixin(RendererLivingEntity.class)
abstract class RendererLivingEntityMixin {
	@Inject(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At("HEAD"), cancellable = true)
	private void misty$name(final EntityLivingBase entity, final double x, final double y, final double z, final CallbackInfo ci) {
		if (Events.nameTag(entity, ((Render<?>)(Object)this).getRenderManager(), x, y, z)) {
			ci.cancel();
		}
	}

	// the colour of what is hit: the first four numbers the game writes there are its red
	@ModifyArg(method = "setBrightness(Lnet/minecraft/entity/EntityLivingBase;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 0, remap = false))
	private float misty$hitRed(final float game) {
		return HitColor.part(0, game);
	}

	@ModifyArg(method = "setBrightness(Lnet/minecraft/entity/EntityLivingBase;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 1, remap = false))
	private float misty$hitGreen(final float game) {
		return HitColor.part(1, game);
	}

	@ModifyArg(method = "setBrightness(Lnet/minecraft/entity/EntityLivingBase;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 2, remap = false))
	private float misty$hitBlue(final float game) {
		return HitColor.part(2, game);
	}

	@ModifyArg(method = "setBrightness(Lnet/minecraft/entity/EntityLivingBase;FZ)Z", at = @At(value = "INVOKE", target = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;", ordinal = 3, remap = false))
	private float misty$hitStrength(final float game) {
		return HitColor.part(3, game);
	}
}
