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

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelOption;
//? if <1.17 {
/*import java.net.InetAddress;
*///?}
import net.minecraft.network.Connection;
import online.mistylauncher.client.ping.FastPing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if <1.17 {
/*import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A server of the list that does not answer is given up sooner, and a connection is used once it is ready: see {@link FastPing}. */
@Mixin(Connection.class)
abstract class PingConnectionMixin {
	@Shadow
	private Channel channel;

	//? if >=1.20 {
	@Redirect(method = "connect", at = @At(value = "NEW", target = "io/netty/bootstrap/Bootstrap"), require = 0)
	//?} else {
	/*@Redirect(method = "connectToServer", at = @At(value = "NEW", target = "io/netty/bootstrap/Bootstrap"), require = 0)
	*///?}
	private static Bootstrap misty$connect() {
		final Bootstrap bootstrap = new Bootstrap();
		return FastPing.pinging() ? bootstrap.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, FastPing.CONNECT_MS) : bootstrap;
	}

	//? if <1.17 {
	/*@ModifyVariable(method = "connectToServer", at = @At("HEAD"), argsOnly = true)
	private static InetAddress misty$address(final InetAddress address) {
		return FastPing.named(address);
	}
	*///?}

	@Inject(method = "connectToServer", at = @At("RETURN"))
	private static void misty$settle(final CallbackInfoReturnable<Connection> cir) {
		final Connection connection = cir.getReturnValue();
		if (FastPing.opened(connection::isConnected)) {
			// what the network thread is doing with the connection is over once it gets to this
			((PingConnectionMixin)(Object)connection).channel.eventLoop().submit(() -> {
			}).awaitUninterruptibly(1000);
		}
	}
}
