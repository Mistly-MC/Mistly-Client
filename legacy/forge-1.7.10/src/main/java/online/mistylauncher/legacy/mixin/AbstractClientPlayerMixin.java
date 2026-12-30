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

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.features.Cape;
import online.mistylauncher.legacy.features.OptiFineCape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A player wearing the Mistly cape has no cape of the game's (Mistly draws its own: see Cape). On
 * yourself, else, the OptiFine cape unless the wardrobe hides it, then the official cape chosen there
 * this session (Mojang's copy of your skin is not asked again).
 */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@Shadow
	private ResourceLocation locationCape;

	@Shadow
	public abstract ResourceLocation getLocationCape();

	@Inject(method = "getLocationCape", at = @At("HEAD"), cancellable = true)
	private void misty$noCape(final CallbackInfoReturnable<ResourceLocation> cir) {
		if (Cape.mistlyCape((AbstractClientPlayer)(Object)this)) {
			cir.setReturnValue(null);
		}
	}

	@Inject(method = "getLocationCape", at = @At("RETURN"), cancellable = true)
	private void misty$ownCape(final CallbackInfoReturnable<ResourceLocation> cir) {
		if ((Object)this == Minecraft.getMinecraft().thePlayer && !Cape.mistlyCape((AbstractClientPlayer)(Object)this)) {
			cir.setReturnValue(OptiFineCape.onSelf(cir.getReturnValue(), this.locationCape));
		}
	}

	/** Whether a cape is drawn (1.7.10 asks this before the texture). */
	@Inject(method = "func_152122_n", at = @At("RETURN"), cancellable = true, remap = false)
	private void misty$hasOfficialCape(final CallbackInfoReturnable<Boolean> cir) {
		if ((Object)this == Minecraft.getMinecraft().thePlayer || Cape.mistlyCape((AbstractClientPlayer)(Object)this)) {
			cir.setReturnValue(this.getLocationCape() != null);
		}
	}
}
