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
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import online.mistylauncher.client.cosmetics.HatHolder;
import online.mistylauncher.client.features.Emotes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The emote a player plays (yours, or another Mistly player's: see {@link Emotes}), on the player model once the game posed
 * it: the parts are put back each frame by the game, the sleeves and the other layers are their
 * children.
 */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void misty$emote(final AvatarRenderState state, final CallbackInfo ci) {
		Emotes.Playing emote = ((HatHolder)state).misty$emote();
		if (emote != null) {
			PlayerModel model = (PlayerModel)(Object)this;
			Emotes.animate(emote, model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
		}
	}
}
//?} else {
/*import net.minecraft.client.Minecraft;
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

// The emote you play (or another Mistly player), on the player model once the game posed it. The game does not put back
// every part each frame before 1.21.2: what the emote moved is put back first (Emotes.Rest); the
// layers of the skin then follow their parts
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Unique
	private Emotes.@org.jspecify.annotations.Nullable Rest misty$rest;

	@Unique
	private PlayerModel<?> misty$self() {
		return (PlayerModel<?>)(Object)this;
	}

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
	private void misty$putBack(final LivingEntity entity, final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw,
		final float headPitch, final CallbackInfo ci) {
		if (this.misty$rest == null) {
			PlayerModel<?> model = this.misty$self();
			this.misty$rest = new Emotes.Rest(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
		}
		this.misty$rest.before();
		Emotes.bodyMoved = false;
	}

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void misty$emote(final LivingEntity entity, final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw,
		final float headPitch, final CallbackInfo ci) {
		if (!(entity instanceof Player player)) {
			return;
		}
		boolean self = MistyPlayers.isSelf(player.getUUID());
		// your arm in first person is posed by this model too: left as it is
		if (Minecraft.getInstance().options.getCameraType().isFirstPerson() && Minecraft.getInstance().getCameraEntity() == entity) {
			return;
		}
		// yours, or the one the network says another Mistly player plays
		Emotes.Playing emote = self ? Emotes.playing() : Emotes.of(player.getUUID());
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
*///?}
