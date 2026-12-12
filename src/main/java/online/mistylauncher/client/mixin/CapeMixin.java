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

//? if >=1.21.9 {
import org.spongepowered.asm.mixin.Mixin;

/**
 * The cape during an emote. From 1.21.9 the cape's model is a player model: the emote already
 * moves its body, the cape on it ({@link PlayerModelMixin}). Nothing to do here: this class of
 * older versions is missing, the mixin skipped.
 */
@Mixin(targets = "net.minecraft.client.model.PlayerCapeModel")
abstract class CapeMixin {
}
//?} else if >=1.21.2 {
/*import net.minecraft.client.model.PlayerCapeModel;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import online.mistylauncher.client.cosmetics.HatHolder;
import online.mistylauncher.client.features.Emotes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The cape during an emote: its model has its own body, the cape on it; the emote moves it as it
// moves the player's
@Mixin(PlayerCapeModel.class)
abstract class CapeMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;)V", at = @At("TAIL"))
	private void misty$emote(final PlayerRenderState state, final CallbackInfo ci) {
		Emotes.Playing emote = ((HatHolder)state).misty$emote();
		if (emote != null) {
			PlayerCapeModel<?> model = (PlayerCapeModel<?>)(Object)this;
			Emotes.animate(emote, model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
		}
	}
}
*///?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import online.mistylauncher.client.features.Emotes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The cape during an emote: drawn on its own, from the shoulders; it goes where the emote moved
// the body first
@Mixin(CapeLayer.class)
abstract class CapeMixin {
	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void misty$followBody(final PoseStack pose, final MultiBufferSource buffers, final int light, final AbstractClientPlayer player, final float limbSwing,
		final float limbSwingAmount, final float partialTicks, final float ageInTicks, final float headYaw, final float headPitch, final CallbackInfo ci) {
		if (Emotes.bodyMoved) {
			@SuppressWarnings("unchecked")
			PlayerModel<AbstractClientPlayer> model = ((RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>)(Object)this).getParentModel();
			model.body.translateAndRotate(pose);
		}
	}
}
*///?}
