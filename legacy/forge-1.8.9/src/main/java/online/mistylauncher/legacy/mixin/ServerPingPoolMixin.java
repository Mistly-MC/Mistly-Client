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

import io.netty.channel.epoll.Epoll;
import java.util.concurrent.ThreadPoolExecutor;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.network.NetworkManager;
import online.mistylauncher.client.ping.FastPing;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server list: every server is pinged at the same time, see {@link FastPing}. */
@Mixin(ServerListEntryNormal.class)
abstract class ServerPingPoolMixin {
	@Shadow
	@Final
	private static ThreadPoolExecutor field_148302_b;

	@Inject(method = "<clinit>", at = @At("TAIL"))
	private static void misty$widen(final CallbackInfo ci) {
		// the game calls these loaded before they are: the other servers pinged at that moment got
		// nothing, and the first list showed "Can't connect to server" everywhere
		NetworkManager.CLIENT_NIO_EVENTLOOP.getValue();
		if (Epoll.isAvailable()) {
			NetworkManager.CLIENT_EPOLL_EVENTLOOP.getValue();
		}
		FastPing.widen(field_148302_b);
	}
}
