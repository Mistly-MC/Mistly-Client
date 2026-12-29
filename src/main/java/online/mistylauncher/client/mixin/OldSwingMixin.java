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

//? if <1.21.11 {
/*import online.mistylauncher.client.MistyClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 1.7 animations: the item in your hand stays where it is after a hit, instead of going down until the next one is ready.
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
abstract class OldSwingMixin {
	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"))
	private float misty$staysUp(final net.minecraft.client.player.LocalPlayer player, final float partialTick) {
		return MistyClient.config().oldAnimations ? 1.0F : player.getAttackStrengthScale(partialTick);
	}
}
*///?} else {
import org.spongepowered.asm.mixin.Mixin;

// Since 1.21.11 the game does it itself: skipped by MistyMixinPlugin, its target is not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class OldSwingMixin {
}
//?}
