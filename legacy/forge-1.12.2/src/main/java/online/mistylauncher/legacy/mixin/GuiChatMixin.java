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

import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import online.mistylauncher.legacy.hud.modules.ChatModule;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The messages selected with the mouse, and Ctrl + C for them ({@link ChatModule}). */
@Mixin(GuiChat.class)
abstract class GuiChatMixin {
	@Shadow
	protected GuiTextField inputField;

	@Inject(method = "drawScreen", at = @At("TAIL"))
	private void misty$selection(final CallbackInfo ci) {
		ChatModule.draw((GuiScreen)(Object)this, this.inputField);
	}

	@Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
	private void misty$copy(final char typed, final int key, final CallbackInfo ci) {
		if (!GuiScreen.isCtrlKeyDown()) {
			return;
		}
		if (key == Keyboard.KEY_A) {
			ChatModule.clear();
		} else if (key == Keyboard.KEY_C && ChatModule.copy()) {
			ci.cancel();
		}
	}
}
