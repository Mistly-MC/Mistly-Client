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

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelOption;
import java.net.InetAddress;
import net.minecraft.network.NetworkManager;
import online.mistylauncher.client.ping.FastPing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A server of the list that does not answer is given up sooner, and a connection is used once it is ready: see {@link FastPing}. */
@Mixin(NetworkManager.class)
abstract class PingConnectionMixin {
	@Shadow
	private Channel channel;

	@Redirect(method = "createNetworkManagerAndConnect", at = @At(value = "NEW", target = "io/netty/bootstrap/Bootstrap", remap = false), require = 0)
	private static Bootstrap misty$connect() {
		final Bootstrap bootstrap = new Bootstrap();
		return FastPing.pinging() ? bootstrap.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, FastPing.CONNECT_MS) : bootstrap;
	}

	@ModifyVariable(method = "createNetworkManagerAndConnect", at = @At("HEAD"), argsOnly = true)
	private static InetAddress misty$address(final InetAddress address) {
		return FastPing.named(address);
	}

	@Inject(method = "createNetworkManagerAndConnect", at = @At("RETURN"))
	private static void misty$settle(final CallbackInfoReturnable<NetworkManager> cir) {
		final NetworkManager connection = cir.getReturnValue();
		if (FastPing.opened(connection::isChannelOpen)) {
			// what the network thread is doing with the connection is over once it gets to this
			((PingConnectionMixin)(Object)connection).channel.eventLoop().submit(() -> {
			}).awaitUninterruptibly(1000);
		}
	}
}
