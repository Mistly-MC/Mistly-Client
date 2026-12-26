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
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiScreen;
import online.mistylauncher.legacy.ui.Corner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pause menu: the Mistly settings, conversations and players of the server in its top-right corner. */
@Mixin(GuiIngameMenu.class)
abstract class GuiIngameMenuMixin extends GuiScreen {
	@Inject(method = "initGui", at = @At("TAIL"))
	private void misty$corner(final CallbackInfo ci) {
		this.buttonList.add(Corner.pause(this));
	}

	/** It does its own work: the menu would take it for one of its buttons. */
	@Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
	private void misty$press(final GuiButton button, final CallbackInfo ci) {
		if (button instanceof Corner) {
			((Corner)button).press();
			ci.cancel();
		}
	}
}
