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
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.features.Cape;
import online.mistylauncher.legacy.features.ModernSkins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The cosmetics (the Mistly cape and the hat), drawn with the player's equipment as the game draws
 * its cape. And the skins of today (ModernSkins): a player whose whole skin Mistly has is drawn
 * with the 1.8 model and that texture, the others with the game's model, as before.
 */
@Mixin(RenderPlayer.class)
abstract class RenderPlayerMixin extends RendererLivingEntity {
	@Shadow
	public ModelBiped modelBipedMain;
	/** The game's own model, put back for a skin Mistly has no whole picture of. */
	@Unique
	private ModelBiped misty$vanilla;

	private RenderPlayerMixin(final ModelBase model, final float shadow) {
		super(model, shadow);
	}

	/** The model for this skin: the 1.8 one (wide or slim) for a whole skin, the game's one else. */
	@Unique
	private void misty$modelFor(final ResourceLocation skin) {
		if (this.misty$vanilla == null) {
			this.misty$vanilla = this.modelBipedMain;
		}
		ModelBiped model = ModernSkins.texture(skin) != null ? ModernSkins.model(ModernSkins.slim(skin)) : this.misty$vanilla;
		this.modelBipedMain = model;
		this.mainModel = model;
	}

	@Inject(method = "doRender(Lnet/minecraft/client/entity/AbstractClientPlayer;DDDFF)V", at = @At("HEAD"))
	private void misty$model(final AbstractClientPlayer player, final double x, final double y, final double z, final float yaw, final float partialTicks,
		final CallbackInfo ci) {
		this.misty$modelFor(player.getLocationSkin());
	}

	@Inject(method = "getEntityTexture(Lnet/minecraft/client/entity/AbstractClientPlayer;)Lnet/minecraft/util/ResourceLocation;", at = @At("RETURN"), cancellable = true)
	private void misty$wholeSkin(final AbstractClientPlayer player, final CallbackInfoReturnable<ResourceLocation> cir) {
		ResourceLocation whole = ModernSkins.texture(cir.getReturnValue());
		if (whole != null) {
			cir.setReturnValue(whole);
		}
	}

	/** Your arm in first person: the game bound your skin; the whole one instead, and its sleeve over the arm. */
	@Inject(method = "renderFirstPersonArm(Lnet/minecraft/entity/player/EntityPlayer;)V", at = @At("HEAD"))
	private void misty$armModel(final EntityPlayer player, final CallbackInfo ci) {
		if (!(player instanceof AbstractClientPlayer)) {
			return;
		}
		ResourceLocation skin = ((AbstractClientPlayer)player).getLocationSkin();
		this.misty$modelFor(skin);
		ResourceLocation whole = ModernSkins.texture(skin);
		if (whole != null) {
			Minecraft.getMinecraft().getTextureManager().bindTexture(whole);
		}
	}

	@Inject(method = "renderFirstPersonArm(Lnet/minecraft/entity/player/EntityPlayer;)V", at = @At("TAIL"))
	private void misty$sleeve(final EntityPlayer player, final CallbackInfo ci) {
		if (this.modelBipedMain instanceof ModernSkins.Model) {
			((ModernSkins.Model)this.modelBipedMain).renderRightSleeve(0.0625F);
		}
	}
	@Inject(method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V", at = @At("TAIL"))
	private void misty$cosmetics(final AbstractClientPlayer player, final float partialTicks, final CallbackInfo ci) {
		RenderPlayer self = (RenderPlayer)(Object)this;
		Cape.CapeLayer.draw(self, player, partialTicks);
		Cape.HatLayer.draw(self, player, partialTicks);
		online.mistylauncher.legacy.features.Extras.drawOn(self, player, partialTicks);
	}
}
