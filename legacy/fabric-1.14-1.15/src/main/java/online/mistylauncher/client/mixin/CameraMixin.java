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

import online.mistylauncher.client.features.Zoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: the field of view divided by the magnification. */
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
abstract class CameraMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void misty$zoom(final net.minecraft.client.Camera camera, final float partialTicks, final boolean useFovSetting, final CallbackInfoReturnable<Double> cir) {
		float factor = Zoom.factor();
		// never hand the game a broken field of view: its culling loops forever on one
		if (factor > 1.0F && Float.isFinite(factor)) {
			cir.setReturnValue(cir.getReturnValue() / factor);
		}
		// the field of view of the world, not the one of the hand: the waypoints are placed with it
		if (useFovSetting) {
			online.mistylauncher.client.features.Marks.fov(cir.getReturnValue().floatValue());
		}
	}
}
