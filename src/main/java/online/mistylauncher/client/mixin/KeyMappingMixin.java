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

import net.minecraft.client.KeyMapping;
import online.mistylauncher.client.hud.modules.SprintModule;
import online.mistylauncher.client.keys.Held;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sprint and sneak held by a press (see SprintModule). */
//? if forge {
/*// these two keys are ToggleKeyMappings, where Forge writes isDown again
@Mixin({KeyMapping.class, net.minecraft.client.ToggleKeyMapping.class})
*///?} else {
@Mixin(KeyMapping.class)
//?}
abstract class KeyMappingMixin {
	@Inject(method = "isDown", at = @At("RETURN"), cancellable = true)
	private void misty$held(final CallbackInfoReturnable<Boolean> cir) {
		Held held = SprintModule.held((KeyMapping)(Object)this);
		if (held != null) {
			cir.setReturnValue(held.on());
		}
	}
}
