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

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import online.mistylauncher.legacy.ui.Corner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game's own main menu, when Mistly's is turned off: the way to the Mistly settings, to turn it on again. */
@Mixin(GuiMainMenu.class)
abstract class GuiMainMenuMixin extends GuiScreen {
	@Inject(method = "initGui", at = @At("TAIL"))
	private void misty$corner(final CallbackInfo ci) {
		this.buttonList.add(Corner.title(this));
	}

	@Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
	private void misty$press(final GuiButton button, final CallbackInfo ci) {
		if (button instanceof Corner) {
			((Corner)button).press();
			ci.cancel();
		}
	}
}
