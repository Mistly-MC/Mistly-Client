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

import java.util.UUID;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.features.AutoGG;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Auto GG before 1.19: the server's messages are the chat lines of the system type
@Mixin(Gui.class)
abstract class AutoGGChatMixin {
	@Inject(method = "handleChat", at = @At("HEAD"))
	private void misty$autoGG(final ChatType type, final Component message, final CallbackInfo ci) {
		if (type == ChatType.SYSTEM) {
			AutoGG.chat(message);
			online.mistylauncher.client.features.CubeCraftGame.chat(message);
		} else if (type == ChatType.CHAT) {
			// 1.14 tells no sender: on the servers AutoGG knows, their lines are read in the chat too
			AutoGG.serverLine(message);
		}
	}
}
