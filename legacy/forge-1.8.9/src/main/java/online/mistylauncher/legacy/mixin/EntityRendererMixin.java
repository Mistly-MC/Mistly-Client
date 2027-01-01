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

import net.minecraft.client.renderer.EntityRenderer;
import online.mistylauncher.legacy.features.HitColor;
import online.mistylauncher.legacy.features.WorldLines;
import online.mistylauncher.legacy.features.Zoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The view: the zoom's field of view, and hitboxes and chunk borders once the world is drawn. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	/** The shake of the view when you are hit: 14 degrees at most in the game, what is left of them here. */
	@ModifyConstant(method = "hurtCameraEffect", constant = @Constant(floatValue = 14.0F))
	private float misty$shake(final float degrees) {
		return HitColor.shake(degrees);
	}

	@Inject(method = "getFOVModifier", at = @At("RETURN"), cancellable = true)
	private void misty$zoom(final float partialTicks, final boolean useFovSetting, final CallbackInfoReturnable<Float> cir) {
		cir.setReturnValue(Zoom.fov(cir.getReturnValueF()));
		// the field of view of the world, not the one of the hand: the waypoints are placed with it
		if (useFovSetting) {
			online.mistylauncher.legacy.features.Marks.seen(cir.getReturnValueF(), partialTicks);
		}
	}

	// the world drawn, before the hand
	@Inject(method = "renderWorldPass", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/profiler/Profiler;endStartSection(Ljava/lang/String;)V",
		args = "ldc=hand"))
	private void misty$lines(final int pass, final float partialTicks, final long finishTimeNano, final CallbackInfo ci) {
		WorldLines.draw(partialTicks);
	}

	// the frame drawn (the world, the HUD and the menu): the notifications over it
	@Inject(method = "updateCameraAndRender", at = @At("TAIL"))
	private void misty$toasts(final float partialTicks, final long nanoTime, final CallbackInfo ci) {
		online.mistylauncher.legacy.ui.Toasts.draw();
		online.mistylauncher.legacy.compat.Pointer.frame();
	}
}
