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
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The names above the players: the Mistly ones drawn with their cloud instead. */
@Mixin(RendererLivingEntity.class)
abstract class RendererLivingEntityMixin {
	// 1.7.10 draws the names above the entities here
	@Inject(method = "passSpecialRender(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At("HEAD"), cancellable = true)
	private void misty$name(final EntityLivingBase entity, final double x, final double y, final double z, final CallbackInfo ci) {
		if (Events.nameTag(entity, net.minecraft.client.renderer.entity.RenderManager.instance, x, y, z)) {
			ci.cancel();
		}
	}

	/** What is hit is drawn again over itself in red: in the colour chosen (the model, then its armour). */
	@Redirect(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glColor4f(FFFF)V", ordinal = 3, remap = false))
	private void misty$hit(final float red, final float green, final float blue, final float alpha) {
		misty$tint(red);
	}

	@Redirect(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glColor4f(FFFF)V", ordinal = 4, remap = false))
	private void misty$hitArmor(final float red, final float green, final float blue, final float alpha) {
		misty$tint(red);
	}

	/** {@code light}: how bright it is there, the game's red. */
	private static void misty$tint(final float light) {
		GL11.glColor4f(light * HitColor.part(0, 1.0F), light * HitColor.part(1, 0.0F), light * HitColor.part(2, 0.0F), HitColor.part(3, 0.4F));
	}
}
