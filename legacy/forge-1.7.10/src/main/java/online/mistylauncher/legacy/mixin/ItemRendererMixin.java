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
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import online.mistylauncher.legacy.compat.GlStateManager;
import online.mistylauncher.legacy.features.Visuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low fire: the flames over the screen drawn lower; short swords: the sword in hand drawn smaller. */
@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
	@Inject(method = "renderFireInFirstPerson", at = @At("HEAD"), cancellable = true)
	private void misty$fire(final float partialTicks, final CallbackInfo ci) {
		if (Visuals.fire(Minecraft.getMinecraft())) {
			ci.cancel();
		}
	}

	// Forge's own way of drawing a held item (its name is not the game's obfuscated one)
	@Inject(method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;ILnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
		at = @At("HEAD"), remap = false)
	private void misty$swordBefore(final EntityLivingBase entity, final ItemStack stack, final int pass, final IItemRenderer.ItemRenderType type,
		final CallbackInfo ci) {
		if (type == IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON && Visuals.shortSword(stack)) {
			Visuals.shrinkSword();
		}
	}

	@Inject(method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;ILnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
		at = @At("RETURN"), remap = false)
	private void misty$swordAfter(final EntityLivingBase entity, final ItemStack stack, final int pass, final IItemRenderer.ItemRenderType type,
		final CallbackInfo ci) {
		if (type == IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON && Visuals.shortSword(stack)) {
			GlStateManager.popMatrix();
		}
	}
}
