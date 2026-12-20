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

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import online.mistylauncher.client.features.Emotes;
import online.mistylauncher.client.net.MistyPlayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The emote you play, on your player model once the game posed it. The game does not put back
 * every part each frame: what the emote moved is put back first ({@link Emotes.Rest}); the
 * layers of the skin then follow their parts.
 */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Unique
	private Emotes.@org.jspecify.annotations.Nullable Rest misty$rest;

	@Unique
	private PlayerModel<?> misty$self() {
		return (PlayerModel<?>)(Object)this;
	}

	// 1.14's setupAnim also takes the model's scale
	//? if >=1.15 {
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
	private void misty$putBack(final LivingEntity entity, final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw,
		final float headPitch, final CallbackInfo ci) {
	//?} else {
	/*@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"))
	private void misty$putBack(final LivingEntity entity, final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw,
		final float headPitch, final float scale, final CallbackInfo ci) {
	*///?}
		if (this.misty$rest == null) {
			PlayerModel<?> model = this.misty$self();
			this.misty$rest = new Emotes.Rest(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
		}
		this.misty$rest.before();
		Emotes.bodyMoved = false;
	}

	//? if >=1.15 {
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void misty$emote(final LivingEntity entity, final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw,
		final float headPitch, final CallbackInfo ci) {
	//?} else {
	/*@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("TAIL"))
	private void misty$emote(final LivingEntity entity, final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw,
		final float headPitch, final float scale, final CallbackInfo ci) {
	*///?}
		if (!(entity instanceof Player)) {
			return;
		}
		// your arm in first person is posed by this model too: left as it is
		if (Minecraft.getInstance().options.thirdPersonView == 0 && Minecraft.getInstance().getCameraEntity() == entity) {
			return;
		}
		// yours, or the one another Mistly player plays (as the network says it)
		Emotes.Playing emote = MistyPlayers.isSelf(entity.getUUID()) ? Emotes.playing() : Emotes.of(entity.getUUID());
		if (emote == null || this.misty$rest == null) {
			return;
		}
		PlayerModel<?> model = this.misty$self();
		Emotes.animate(emote, model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
		this.misty$rest.moved();
		Emotes.bodyMoved = true;
		model.hat.copyFrom(model.head);
		model.jacket.copyFrom(model.body);
		model.rightSleeve.copyFrom(model.rightArm);
		model.leftSleeve.copyFrom(model.leftArm);
		model.rightPants.copyFrom(model.rightLeg);
		model.leftPants.copyFrom(model.leftLeg);
	}
}
