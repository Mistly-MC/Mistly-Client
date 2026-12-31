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
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.ui.Corner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pause menu: the Mistly settings, conversations and players of the server in its top-right corner; and the question before leaving (option {@code confirmLeave}). */
@Mixin(GuiIngameMenu.class)
abstract class GuiIngameMenuMixin extends GuiScreen {
	/** The player said yes. */
	@Unique
	private boolean misty$sure;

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
			return;
		}
		// "Disconnect", or "Save and Quit to Title"
		if (button.id == 1 && !this.misty$sure && Config.get().confirmLeave) {
			ci.cancel();
			this.misty$ask(button);
		}
	}

	/** The question before leaving; the answers wait for half a second, a double click must not answer. */
	@Unique
	private void misty$ask(final GuiButton button) {
		String where = this.mc.isIntegratedServerRunning() ? "misty.leave.world" : "misty.leave.server";
		GuiYesNo question = new GuiYesNo((yes, id) -> {
			if (yes) {
				this.misty$sure = true;
				try {
					this.actionPerformed(button);
				} catch (java.io.IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			} else {
				this.mc.displayGuiScreen(this);
			}
		}, I18n.format(where), I18n.format(where + ".text"), I18n.format("misty.leave.yes"), I18n.format("misty.leave.no"), 0);
		this.mc.displayGuiScreen(question);
		question.setButtonDelay(10);
	}
}
