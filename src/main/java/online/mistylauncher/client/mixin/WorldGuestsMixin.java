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

//? if >=1.20 {
import java.net.SocketAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;
import online.mistylauncher.client.world.HostedWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only the account the relay announced gets in a hosted world. */
@Mixin(PlayerList.class)
abstract class WorldGuestsMixin {
	@Inject(method = "canPlayerLogin", at = @At("HEAD"), cancellable = true)
	//? if >=1.21.9 {
	private void misty$guest(final SocketAddress from, final net.minecraft.server.players.NameAndId player, final CallbackInfoReturnable<Component> cir) {
		java.util.UUID id = player.id();
	//?} else {
	/*private void misty$guest(final SocketAddress from, final com.mojang.authlib.GameProfile player, final CallbackInfoReturnable<Component> cir) {
		java.util.UUID id = online.mistylauncher.client.compat.Versions.id(player);
	*///?}
		if (HostedWorld.refuses(from, id)) {
			cir.setReturnValue(Component.literal(Component.translatable("misty.world.closed").getString()));
		}
	}
}
//?} else {
/*import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Minecraft.class)
abstract class WorldGuestsMixin {
}
*///?}
