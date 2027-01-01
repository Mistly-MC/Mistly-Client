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

import net.minecraft.client.KeyboardHandler;
import online.mistylauncher.client.features.Marks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Enter and Escape while one chooses the coloured blocks of a waypoint: they end it, and the game does not get them. */
@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
	//? if >=1.21.9 {
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void misty$done(final long handle, final int action, final net.minecraft.client.input.KeyEvent event, final CallbackInfo ci) {
		if (action == 1 && Marks.key(event.key())) {
			ci.cancel();
		}
	}
	//?} else {
	/*@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void misty$done(final long handle, final int key, final int scanCode, final int action, final int modifiers, final CallbackInfo ci) {
		if (action == 1 && Marks.key(key)) {
			ci.cancel();
		}
	}
	*///?}
}
