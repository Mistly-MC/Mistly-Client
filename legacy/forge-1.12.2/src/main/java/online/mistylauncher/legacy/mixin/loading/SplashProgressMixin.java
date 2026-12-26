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

package online.mistylauncher.legacy.mixin.loading;

import online.mistylauncher.legacy.menu.MistyLoading;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's loading screen: Mistly's goes over each of its frames, right before it is shown. It has
 * mixins of its own (mixins.mistlyclient.loading.json), which the game can start without: this class
 * of Forge has no name, only a number, and another Forge may count otherwise.
 */
@Mixin(targets = "net.minecraftforge.fml.client.SplashProgress$2", remap = false)
abstract class SplashProgressMixin {
	@Inject(method = "run", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/Semaphore;acquireUninterruptibly()V"))
	private void misty$loading(final CallbackInfo ci) {
		MistyLoading.draw(Display.getWidth(), Display.getHeight());
	}
}
