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

//? if >=1.15 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import online.mistylauncher.client.features.PvpVisuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Low shield and short swords: the item in hand in first person, moved just before it is drawn
 * (the game pops the hand's pose right after, so nothing else moves).
 */
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
abstract class HeldItemMixin {
	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/renderer/block/model/ItemTransforms$TransformType;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
	private void misty$heldItem(
		final net.minecraft.client.player.AbstractClientPlayer player, final float partialTicks, final float xRot, final InteractionHand hand, final float attack,
		final ItemStack itemStack, final float inverseArmHeight, final PoseStack poseStack, final net.minecraft.client.renderer.MultiBufferSource buffer, final int lightCoords, final CallbackInfo ci
	) {
		PvpVisuals.heldItem(itemStack, poseStack);
	}
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// Not on 1.14 (its entities are drawn straight with GL): skipped by MistyMixinPlugin, its target is
// not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class HeldItemMixin {
}
*///?}
