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

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.features.NetworkBars;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Network Bars: the connection bars of the player list in colours. */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerPingBarsMixin {
	//? if >=1.20.2 {
	@ModifyExpressionValue(method = "extractPingIcon", at = {
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;PING_1_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;PING_2_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;PING_3_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;PING_4_SPRITE:Lnet/minecraft/resources/Identifier;")
	})
	private Identifier misty$bars(final Identifier sprite) {
		return NetworkBars.sprite(sprite);
	}
	//?} else {
	/*// the bars are drawn from the game's icons texture
	@ModifyExpressionValue(method = "extractPingIcon", at = @At(value = "FIELD",
		target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;GUI_ICONS_LOCATION:Lnet/minecraft/resources/Identifier;"))
	private Identifier misty$bars(final Identifier icons) {
		return NetworkBars.icons(icons);
	}
	*///?}
}
