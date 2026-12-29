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
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import online.mistylauncher.legacy.features.Emotes;
import online.mistylauncher.legacy.features.OldAnimations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The emote you play, on your player model (and your armour's) once the game posed it. The game
 * does not put back every part each frame: what the emote moved is put back first
 * ({@link Emotes.Rest}); the layers of the skin then follow their parts (the game's player model copies them after).
 */
@Mixin(ModelBiped.class)
abstract class ModelBipedMixin {
	@Unique
	private Emotes.Rest misty$rest;

	/** 1.8 turns the arm of who blocks inwards, 1.7 did not (see OldAnimations). */
	@ModifyConstant(method = "setRotationAngles(FFFFFFLnet/minecraft/entity/Entity;)V", constant = @Constant(floatValue = -0.5235988F))
	private float misty$block(final float turned) {
		return OldAnimations.blockhit() ? 0.0F : turned;
	}

	@Inject(method = "setRotationAngles(FFFFFFLnet/minecraft/entity/Entity;)V", at = @At("HEAD"))
	private void misty$putBack(final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw, final float headPitch,
		final float scale, final Entity entity, final CallbackInfo ci) {
		ModelBiped model = (ModelBiped)(Object)this;
		if (this.misty$rest == null) {
			this.misty$rest = new Emotes.Rest(model.bipedHead, model.bipedBody, model.bipedRightArm, model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg);
		}
		this.misty$rest.before();
		Emotes.bodyMoved = false;
	}

	@Inject(method = "setRotationAngles(FFFFFFLnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
	private void misty$emote(final float limbSwing, final float limbSwingAmount, final float ageInTicks, final float headYaw, final float headPitch,
		final float scale, final Entity entity, final CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (entity == null || this.misty$rest == null) {
			return;
		}
		ModelBiped model = (ModelBiped)(Object)this;
		boolean moved;
		if (entity == minecraft.thePlayer) {
			// yours; your arm in first person is posed by this model too: left as it is
			if (minecraft.gameSettings.thirdPersonView == 0) {
				return;
			}
			moved = Emotes.animate(model.bipedHead, model.bipedBody, model.bipedRightArm, model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg);
		} else if (entity instanceof net.minecraft.entity.player.EntityPlayer && online.mistylauncher.legacy.Config.get().cape) {
			// the emote another Mistly player plays, as the site tells it
			online.mistylauncher.legacy.net.MistyPlayers.Emote emote = online.mistylauncher.legacy.net.MistyPlayers.emote(entity.getUniqueID());
			moved = emote != null && Emotes.animate(Emotes.find(emote.id), (System.currentTimeMillis() - emote.startedAt) / 1000.0F,
				model.bipedHead, model.bipedBody, model.bipedRightArm, model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg);
		} else {
			return;
		}
		if (moved) {
			this.misty$rest.moved();
			Emotes.bodyMoved = true;
			Emotes.copy(model.bipedHead, model.bipedHeadwear);
		}
	}
}
