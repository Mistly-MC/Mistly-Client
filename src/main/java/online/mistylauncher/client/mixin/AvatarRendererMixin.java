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

//? if >=1.21.2 {
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.cosmetics.CloudHatLayer;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.HatHolder;
import online.mistylauncher.client.net.MistyPlayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Misty hat on the players: its layer, and which hat each player wears. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "<init>", at = @At("TAIL"))
	@SuppressWarnings("unchecked")
	private void misty$hatLayer(final EntityRendererProvider.Context context, final boolean slim, final CallbackInfo ci) {
		RenderLayerParent<AvatarRenderState, PlayerModel> parent = (RenderLayerParent<AvatarRenderState, PlayerModel>)(Object)this;
		((LivingEntityRendererAccessor)this).misty$addLayer(new CloudHatLayer(parent));
		((LivingEntityRendererAccessor)this).misty$addLayer(new online.mistylauncher.client.cosmetics.ExtrasLayer(parent,
			context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_SLIM)));
	}

	// the method name is split in two: stonecutter.gradle.kts renames the screens' "extractRenderState", not this one
	//? if >=1.21.9 {
	@Inject(method = "extract" + "RenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void misty$hat(final net.minecraft.world.entity.Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
	//?} else {
	/*@Inject(method = "extract" + "RenderState(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;F)V", at = @At("TAIL"))
	private void misty$hat(final net.minecraft.client.player.AbstractClientPlayer entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
	*///?}
		Cosmetic hat = entity instanceof Player player && MistyClient.config().cosmetics ? MistyPlayers.outfit(player.getUUID()).hat() : Cosmetic.NONE;
		((HatHolder)state).misty$setHat(hat);
		// the wings and the Minime: yours, and the other Mistly players' (the Misty network says them)
		boolean self = entity instanceof Player player && MistyPlayers.isSelf(player.getUUID());
		((HatHolder)state).misty$setWings(entity instanceof Player player ? MistyPlayers.wings(player.getUUID()) : null);
		((HatHolder)state).misty$setMinime(entity instanceof Player player ? MistyPlayers.minime(player.getUUID()) : 0);
		((HatHolder)state).misty$setMinimeSkin(entity instanceof Player player ? MistyPlayers.minimeSkin(player.getUUID()) : null);
		// the emote: yours, or the one the network says another Mistly player plays
		((HatHolder)state).misty$setEmote(self ? online.mistylauncher.client.features.Emotes.playing()
			: entity instanceof Player player ? online.mistylauncher.client.features.Emotes.of(player.getUUID()) : null);
		// a piggyback rider: drawn on the carrier's back, turned the same way
		net.minecraft.world.phys.Vec3 offset = entity instanceof Player player ? online.mistylauncher.client.features.Piggyback.drawnOffset(player, partialTicks) : null;
		((HatHolder)state).misty$setOffset(offset);
		Player carrier = offset != null && entity instanceof Player player ? online.mistylauncher.client.features.Piggyback.carrierOf(player) : null;
		if (carrier != null) {
			float body = online.mistylauncher.client.features.Piggyback.carrierBody(carrier, partialTicks);
			float head = entity.yHeadRotO + net.minecraft.util.Mth.wrapDegrees(entity.yHeadRot - entity.yHeadRotO) * partialTicks;
			state.bodyRot = body;
			state.yRot = net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(head - body), -75.0F, 75.0F);
		}
	}

	//? if >=1.21.9 {
	@Inject(method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
	//?} else {
	/*@Inject(method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
	*///?}
	private void misty$piggyback(final AvatarRenderState state, final org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.phys.Vec3> cir) {
		net.minecraft.world.phys.Vec3 offset = ((HatHolder)state).misty$offset();
		if (offset != null) {
			cir.setReturnValue(cir.getReturnValue().add(offset));
		}
	}
}
//?} else {
/*import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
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
	@Inject(method = "<init>", at = @At("TAIL"))
	@SuppressWarnings("unchecked")
	private void misty$hatLayer(final EntityRendererProvider.Context context, final boolean slim, final CallbackInfo ci) {
		RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent = (RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>)(Object)this;
		((LivingEntityRendererAccessor)this).misty$addLayer(new CloudHatLayer(parent));
		((LivingEntityRendererAccessor)this).misty$addLayer(new online.mistylauncher.client.cosmetics.ExtrasLayer(parent));
	}
}
*///?}
