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
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import online.mistylauncher.legacy.features.OldAnimations;
import online.mistylauncher.legacy.features.Visuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low fire: the flames over the screen drawn lower. The item in hand as in 1.7 (see OldAnimations). */
@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
	@Shadow
	private ItemStack itemToRender;

	/** The swing of the arm in this frame. */
	@Unique
	private float misty$swing;

	@Inject(method = "renderItemInFirstPerson", at = @At("HEAD"))
	private void misty$swing(final float partialTicks, final CallbackInfo ci) {
		if (OldAnimations.blockhit()) {
			this.misty$swing = Minecraft.getMinecraft().thePlayer.getSwingProgress(partialTicks);
		}
	}

	/** The game gives none while an item is used: the arm swings all the same, as in 1.7. */
	@ModifyArg(method = "renderItemInFirstPerson", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemRenderer;transformFirstPersonItem(FF)V"), index = 1)
	private float misty$swings(final float swing) {
		return OldAnimations.blockhit() ? this.misty$swing : swing;
	}

	@Inject(method = "renderItemInFirstPerson", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V"))
	private void misty$place(final float partialTicks, final CallbackInfo ci) {
		OldAnimations.place(Minecraft.getMinecraft(), this.itemToRender);
	}

	@Redirect(method = "doBowTransformations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;scale(FFF)V"))
	private void misty$bow(final float x, final float y, final float drawn) {
		if (OldAnimations.bow()) {
			OldAnimations.draw(drawn);
		} else {
			GlStateManager.scale(x, y, drawn);
		}
	}

	@Inject(method = "renderFireInFirstPerson", at = @At("HEAD"), cancellable = true)
	private void misty$fire(final float partialTicks, final CallbackInfo ci) {
		if (Visuals.fire(Minecraft.getMinecraft())) {
			ci.cancel();
		}
	}
}
