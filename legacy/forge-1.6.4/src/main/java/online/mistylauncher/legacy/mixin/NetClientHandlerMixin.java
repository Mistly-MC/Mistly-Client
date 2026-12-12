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

import net.minecraft.client.multiplayer.NetClientHandler;
import online.mistylauncher.legacy.features.JoinRetry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Joining a server: 1.6.4 tells Mojang through its old session server; the current one is told
 * instead (with the launcher's token), tried again after a 429 (see JoinRetry). "ok" lets the game
 * go on; an offline game keeps the game's own way.
 */
@Mixin(NetClientHandler.class)
abstract class NetClientHandlerMixin {
	@Inject(method = "sendSessionRequest", at = @At("HEAD"), cancellable = true)
	private void misty$join(final String user, final String session, final String serverId, final CallbackInfoReturnable<String> cir) {
		String answer = JoinRetry.join(serverId);
		if (answer != null) {
			cir.setReturnValue(answer);
		}
	}
}
