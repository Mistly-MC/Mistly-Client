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

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
//? if <1.19 {
/*import online.mistylauncher.client.achievements.Fair;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/** Before 1.19 commands were sent as chat ("/give …"): the cheat commands block their advancements. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerChatMixin {
	//? if <1.19 {
	/*@Inject(method = "chat", at = @At("HEAD"))
	private void misty$command(final String message, final CallbackInfo ci) {
		if (message.startsWith("/")) {
			Fair.command(message);
		}
	}
	*///?}
	// since 1.19 commands go through ClientPacketListener (ClientPacketListenerMixin)
}
