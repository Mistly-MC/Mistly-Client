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

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.MouseHandler;
import online.mistylauncher.client.features.Marks;
import online.mistylauncher.client.features.Zoom;
import online.mistylauncher.client.hud.Clicks;
import online.mistylauncher.client.ui.Toasts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts the mouse clicks for the CPS module; the button of a notification and choosing the blocks of a waypoint take them; the zoom slows the mouse and takes the wheel. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	//? if >=1.21.9 {
	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void misty$click(final long handle, final net.minecraft.client.input.MouseButtonInfo button, final int action, final CallbackInfo ci) {
		if (Toasts.click(button.button(), action == 1) || Marks.click(button.button(), action == 1)) {
			ci.cancel();
			return;
		}
		Clicks.held(button.button(), action == 1);
		if (action == 1) {
			Clicks.pressed(button.button());
		}
	}
	//?} else {
	/*@Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
	private void misty$click(final long handle, final int button, final int action, final int modifiers, final CallbackInfo ci) {
		if (Toasts.click(button, action == 1) || Marks.click(button, action == 1)) {
			ci.cancel();
			return;
		}
		Clicks.held(button, action == 1);
		if (action == 1) {
			Clicks.pressed(button);
		}
	}
	*///?}

	/** Zoomed in: the mouse turns slower (the sensitivity option read by turnPlayer). */
	@ModifyExpressionValue(method = "turnPlayer", at = @At(value = "INVOKE", target = "Ljava/lang/Double;doubleValue()D", ordinal = 0))
	private double misty$zoomSensitivity(final double sensitivity) {
		return sensitivity * Zoom.sensitivity();
	}

	/** The wheel while zooming changes the zoom instead of the hotbar slot. */
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void misty$zoomScroll(final long handle, final double scrollX, final double scrollY, final CallbackInfo ci) {
		if (Zoom.scroll(scrollY)) {
			ci.cancel();
		}
	}
}
