package online.mistylauncher.client.mixin;

//? if >=1.15 {
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;

import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import online.mistylauncher.client.cosmetics.CloudHatLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The Misty hat on the players before 1.21.2: its layer (it looks at the player itself)
@Mixin(PlayerRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "<init>(Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;Z)V", at = @At("TAIL"))
	@SuppressWarnings("unchecked")
	private void misty$hatLayer(final net.minecraft.client.renderer.entity.EntityRenderDispatcher context, final boolean slim, final CallbackInfo ci) {
		RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent = (RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>)(Object)this;
		((LivingEntityRendererAccessor)this).misty$addLayer(new CloudHatLayer(parent));
	}
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// Not on 1.14 (its entities are drawn straight with GL): skipped by MistyMixinPlugin, its target is
// not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class AvatarRendererMixin {
}
*///?}
