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

import net.minecraft.client.settings.KeyBinding;
import online.mistylauncher.client.keys.KeyPlaces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The first key of an action is a place on the keyboard, as since 1.13: the controls go back to Z, Q, S, D on an AZERTY one. */
@Mixin(KeyBinding.class)
abstract class KeyBindingMixin {
	@Inject(method = "getKeyCodeDefault", at = @At("RETURN"), cancellable = true)
	private void misty$place(final CallbackInfoReturnable<Integer> cir) {
		int letter = cir.getReturnValueI();
		int here = KeyPlaces.at(letter);
		if (here != letter) {
			cir.setReturnValue(here);
		}
	}

	/** Sprint and sneak held by a press (see SprintModule). */
	@Inject(method = "getIsKeyPressed", at = @At("RETURN"), cancellable = true)
	private void misty$held(final CallbackInfoReturnable<Boolean> cir) {
		online.mistylauncher.client.keys.Held held = online.mistylauncher.legacy.hud.modules.SprintModule.held((KeyBinding)(Object)this);
		if (held != null) {
			cir.setReturnValue(held.on());
		}
	}
}
