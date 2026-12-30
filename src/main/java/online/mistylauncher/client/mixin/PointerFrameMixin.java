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

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;

/** Before 1.21.9: once a frame is drawn, the mouse takes the shape it asked for. */
@Mixin(Window.class)
abstract class PointerFrameMixin {
	//? if <1.21.9 {
	/*@org.spongepowered.asm.mixin.injection.Inject(method = "updateDisplay", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void misty$frame(final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		online.mistylauncher.client.compat.Pointer.frame();
	}
	*///?}
}
