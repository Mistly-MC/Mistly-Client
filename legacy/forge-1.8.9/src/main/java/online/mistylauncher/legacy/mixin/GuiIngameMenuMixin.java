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
import online.mistylauncher.legacy.Events;
import online.mistylauncher.legacy.ui.MistyButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pause menu: a way into the Mistly settings and conversations in its top-right corner, and the Mistly players of the server under them. */
@Mixin(GuiIngameMenu.class)
abstract class GuiIngameMenuMixin extends GuiScreen {
	@Inject(method = "initGui", at = @At("TAIL"))
	private void misty$settings(final CallbackInfo ci) {
		this.buttonList.add(Events.pauseButton((GuiIngameMenu)(Object)this));
		this.buttonList.add(Events.chatsButton((GuiIngameMenu)(Object)this));
		// the Mistly players of this server, under the two buttons
		if (!this.mc.isIntegratedServerRunning() && online.mistylauncher.legacy.Config.get().nearbyList) {
			online.mistylauncher.legacy.ui.NearbyPanel.add(this, this.buttonList, this.width - 8, 8 + 22 + 8, 150);
		}
	}

	/** The Mistly button runs its own action (the menu would take it for one of its own). */
	@Inject(method = "actionPerformed", at = @At("HEAD"), cancellable = true)
	private void misty$press(final GuiButton button, final CallbackInfo ci) {
		if (button instanceof MistyButton) {
			((MistyButton)button).press();
			ci.cancel();
		}
	}
}
