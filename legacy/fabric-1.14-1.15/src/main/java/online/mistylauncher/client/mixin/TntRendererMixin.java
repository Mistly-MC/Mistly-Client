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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;

import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.world.entity.item.PrimedTnt;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.features.TntCountdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// TNT countdown before 1.21.5 (render states): the game's name tag drawn over the TNT once it is drawn
@Mixin(TntRenderer.class)
abstract class TntRendererMixin extends EntityRenderer<PrimedTnt> {
	protected TntRendererMixin(final net.minecraft.client.renderer.entity.EntityRenderDispatcher context) {
		super(context);
	}

	@Inject(method = "render(Lnet/minecraft/world/entity/item/PrimedTnt;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("TAIL"))
	private void misty$countdown(final PrimedTnt tnt, final float yaw, final float partialTicks, final PoseStack poseStack, final MultiBufferSource buffer,
		final int light, final CallbackInfo ci) {
		if (MistyClient.config().tntCountdown) {
			this.renderNameTag(tnt, online.mistylauncher.client.compat.Texts.str(TntCountdown.text(tnt.getLife() - partialTicks + 1.0F)), poseStack, buffer, light);
		}
	}
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// Not on 1.14 (its entities are drawn straight with GL): skipped by MistyMixinPlugin, its target is
// not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class TntRendererMixin {
}
*///?}
