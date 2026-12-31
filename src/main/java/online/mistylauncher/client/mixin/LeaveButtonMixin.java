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

import net.minecraft.client.gui.components.Button;
import online.mistylauncher.client.features.ConfirmLeave;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pause menu's button that leaves the server or the world asks first ({@link ConfirmLeave}). */
@Mixin(Button.class)
abstract class LeaveButtonMixin {
	@Shadow
	@Final
	protected Button.OnPress onPress;

	@Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
	//? if >=1.21.9 {
	private void misty$leave(final net.minecraft.client.input.InputWithModifiers input, final CallbackInfo ci) {
	//?} else {
	/*private void misty$leave(final CallbackInfo ci) {
	*///?}
		Button button = (Button)(Object)this;
		if (ConfirmLeave.asks(button, () -> this.onPress.onPress(button))) {
			ci.cancel();
		}
	}
}
