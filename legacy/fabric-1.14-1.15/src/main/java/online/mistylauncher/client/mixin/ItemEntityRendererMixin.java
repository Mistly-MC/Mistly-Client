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
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Dropped items lying flat (physics) or as flat pictures turned to you (2D), before 1.21.5
@Mixin(ItemEntityRenderer.class)
abstract class ItemEntityRendererMixin {
	@Shadow
	@Final
	private java.util.Random random;
	@Shadow
	@Final
	private ItemRenderer itemRenderer;

	@Inject(method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
		at = @At("HEAD"), cancellable = true)
	private void misty$items(final ItemEntity entity, final float yaw, final float partialTicks, final PoseStack poseStack, final MultiBufferSource buffer,
		final int light, final CallbackInfo ci) {
		MistyConfig config = MistyClient.config();
		ItemStack stack = entity.getItem();
		if (!config.items2D && !config.itemPhysics || stack.isEmpty()) {
			return;
		}
		this.random.setSeed(seed(stack));
		BakedModel model = this.itemRenderer.getModel(stack, entity.level, null);
		boolean block = model.isGui3d();
		poseStack.pushPose();
		if (config.items2D) {
			// standing on the ground, turned to the camera, flat (the ground transform lifts a flat item by its half)
			poseStack.translate(0.0F, block ? 0.0F : 0.13F, 0.0F);
			poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
			poseStack.scale(1.0F, 1.0F, 0.02F);
		} else {
			// lying on its back, its lowest point on the ground
			poseStack.translate(0.0F, block ? 0.125F : 0.02F, 0.0F);
			poseStack.mulPose(Vector3f.YP.rotationDegrees(entity.bobOffs * 57.29578F));
			poseStack.mulPose(Vector3f.XP.rotationDegrees(90.0F));
		}
		this.renderCopies(poseStack, buffer, light, stack, model, block);
		poseStack.popPose();
		ci.cancel();
	}

	// The seed of a stack's copies, as the game sets it (its helper came in 1.20.5)
	private static long seed(final ItemStack stack) {
		return stack.isEmpty() ? 187 : net.minecraft.world.item.Item.getId(stack.getItem()) + stack.getDamageValue();
	}

	// The stack drawn as the game draws it: one copy per size step, spread a little (its helper came in 1.20.5)
	private void renderCopies(final PoseStack poseStack, final MultiBufferSource buffer, final int light, final ItemStack stack, final BakedModel model,
		final boolean block) {
		int size = stack.getCount();
		int copies = size > 48 ? 5 : size > 32 ? 4 : size > 16 ? 3 : size > 1 ? 2 : 1;
		float depth = model.getTransforms().ground.scale.z();
		for (int i = 0; i < copies; i++) {
			poseStack.pushPose();
			if (i > 0) {
				if (block) {
					poseStack.translate((this.random.nextFloat() * 2.0F - 1.0F) * 0.15F, (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F,
						(this.random.nextFloat() * 2.0F - 1.0F) * 0.15F);
				} else {
					poseStack.translate((this.random.nextFloat() * 2.0F - 1.0F) * 0.075F, (this.random.nextFloat() * 2.0F - 1.0F) * 0.075F, 0.0F);
				}
			}
			this.itemRenderer.render(stack, net.minecraft.client.renderer.block.model.ItemTransforms.TransformType.GROUND, false, poseStack, buffer, light,
				net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, model);
			poseStack.popPose();
			if (!block) {
				poseStack.translate(0.0F, 0.0F, 0.09375F * depth);
			}
		}
	}
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// Not on 1.14 (its entities are drawn straight with GL): skipped by MistyMixinPlugin, its target is
// not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class ItemEntityRendererMixin {
}
*///?}
