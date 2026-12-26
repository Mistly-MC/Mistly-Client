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

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The screen of a new world, from 1.19.4 to 1.20.4: it had lighter dirt than the others, and gets the
 * same clouds as them ({@link online.mistylauncher.client.menu.MistyBackground}).
 */
@Mixin(CreateWorldScreen.class)
abstract class OldCreateWorldMixin {
	//? if >=1.19.4 <1.20.5 {
	/*@org.spongepowered.asm.mixin.injection.Inject(method = "renderDirtBackground", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true)
	private void misty$dirt(final GuiGraphicsExtractor graphics, final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (online.mistylauncher.client.MistyClient.config().customMenu) {
			online.mistylauncher.client.menu.MistyBackground.draw(graphics);
			ci.cancel();
		}
	}
	*///?}
}
