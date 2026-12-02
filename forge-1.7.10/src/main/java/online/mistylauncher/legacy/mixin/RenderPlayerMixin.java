package online.mistylauncher.legacy.mixin;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import online.mistylauncher.legacy.features.Cape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The cosmetics (the Mistly cape and the hat), drawn with the player's equipment as the game draws its cape. */
@Mixin(RenderPlayer.class)
abstract class RenderPlayerMixin {
	@Inject(method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V", at = @At("TAIL"))
	private void misty$cosmetics(final AbstractClientPlayer player, final float partialTicks, final CallbackInfo ci) {
		RenderPlayer self = (RenderPlayer)(Object)this;
		Cape.CapeLayer.draw(self, player, partialTicks);
		Cape.HatLayer.draw(self, player, partialTicks);
		online.mistylauncher.legacy.features.Extras.drawOn(self, player, partialTicks);
	}
}
