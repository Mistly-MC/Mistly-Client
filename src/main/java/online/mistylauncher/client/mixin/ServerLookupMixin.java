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

//? if >=1.17 {
import java.net.InetSocketAddress;
import java.util.Optional;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddressResolver;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;
import net.minecraft.client.multiplayer.resolver.ServerRedirectHandler;
import online.mistylauncher.client.ping.FastPing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The SRV records of the servers are looked up side by side, see {@link FastPing#srv}. */
@Mixin(ServerNameResolver.class)
abstract class ServerLookupMixin {
	@Redirect(method = "resolveAddress", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/resolver/ServerAddressResolver;resolve(Lnet/minecraft/client/multiplayer/resolver/ServerAddress;)Ljava/util/Optional;"), require = 0)
	private Optional<ResolvedServerAddress> misty$resolve(final ServerAddressResolver game, final ServerAddress address) {
		final Optional<ResolvedServerAddress> found = game.resolve(address);
		return !FastPing.pinging() ? found : found.map(server -> {
			final InetSocketAddress socket = server.asInetSocketAddress();
			return socket.getAddress() == null ? server
				: ResolvedServerAddress.from(new InetSocketAddress(FastPing.named(socket.getAddress()), socket.getPort()));
		});
	}

	@Redirect(method = "resolveAddress", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/resolver/ServerRedirectHandler;lookupRedirect(Lnet/minecraft/client/multiplayer/resolver/ServerAddress;)Ljava/util/Optional;"), require = 0)
	private Optional<ServerAddress> misty$lookup(final ServerRedirectHandler game, final ServerAddress address) {
		final String[] found = address.getPort() == 25565 ? FastPing.srv(address.getHost()) : null;
		if (found == null) {
			return Optional.empty();
		}
		int port = 25565;
		try {
			port = Integer.parseInt(found[1].trim());
		} catch (NumberFormatException e) {
			// like the game: the usual port
		}
		//? if >=26.4 {
		/*return Optional.of(address.withHostAndPort(found[0], port));
		*///?} else {
		return Optional.of(new ServerAddress(found[0], port));
		//?}
	}
}
//?} else {
/*import com.mojang.datafixers.util.Pair;
import net.minecraft.client.multiplayer.ServerAddress;
import online.mistylauncher.client.ping.FastPing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerAddress.class)
abstract class ServerLookupMixin {
	@Inject(method = "lookupSrv", at = @At("HEAD"), cancellable = true)
	private static void misty$lookup(final String host, final CallbackInfoReturnable<Pair<String, Integer>> cir) {
		final String[] found = FastPing.srv(host);
		int port = 25565;
		try {
			port = found == null ? port : Integer.parseInt(found[1].trim());
		} catch (NumberFormatException e) {
			// like the game: the usual port
		}
		cir.setReturnValue(Pair.of(found == null ? host : found[0], port));
	}
}
*///?}
