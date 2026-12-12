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
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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
		// yours only; your arm in first person is posed by this model too: left as it is
		if (entity == null || entity != minecraft.thePlayer || minecraft.gameSettings.thirdPersonView == 0 || this.misty$rest == null) {
			return;
		}
		ModelBiped model = (ModelBiped)(Object)this;
		if (Emotes.animate(model.bipedHead, model.bipedBody, model.bipedRightArm, model.bipedLeftArm, model.bipedRightLeg, model.bipedLeftLeg)) {
			this.misty$rest.moved();
			Emotes.bodyMoved = true;
			Emotes.copy(model.bipedHead, model.bipedHeadwear);
		}
	}
}
