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

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.hud.modules.ChatModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The messages selected with the mouse, and Ctrl + C for them ({@link ChatModule}). */
@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
	@Shadow
	protected EditBox input;

	@Inject(method = "render", at = @At("TAIL"))
	private void misty$selection(final CallbackInfo ci) {
		ChatModule.draw(new GuiGraphics(), (ChatScreen)(Object)this, this.input);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void misty$copy(final int key, final int scan, final int modifiers, final CallbackInfoReturnable<Boolean> cir) {
		if (Screen.isSelectAll(key)) {
			ChatModule.clear();
		} else if (Screen.isCopy(key) && ChatModule.copy()) {
			cir.setReturnValue(true);
		}
	}
}
