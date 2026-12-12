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
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.features.NetworkBars;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Network Bars: the connection bars of the server list in colours, and the bars of a server being
 * pinged in red. The bars are picked as the server's status changes (refreshStatus, since 1.20.5)
 * or as the entry is drawn.
 */
@Mixin(targets = "net.minecraft.client.gui.screens.multiplayer.ServerSelectionList$OnlineServerEntry")
abstract class ServerPingBarsMixin {
	//? if >=1.20.2 {
	//? if >=26.1 {
	@ModifyExpressionValue(method = { "extractContent", "refreshStatus" }, at = {
	//?} else if >=1.21.9 {
	/*@ModifyExpressionValue(method = { "renderContent", "refreshStatus" }, at = {
	*///?} else if >=1.20.5 {
	/*@ModifyExpressionValue(method = { "render", "refreshStatus" }, at = {
	*///?} else {
	/*@ModifyExpressionValue(method = "render", at = {
	*///?}
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PING_1_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PING_2_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PING_3_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PING_4_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PINGING_1_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PINGING_2_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PINGING_3_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PINGING_4_SPRITE:Lnet/minecraft/resources/Identifier;"),
		@At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;PINGING_5_SPRITE:Lnet/minecraft/resources/Identifier;")
	})
	private Identifier misty$bars(final Identifier sprite) {
		return NetworkBars.sprite(sprite);
	}
	//?} else {
	/*// the bars are drawn from the game's icons texture (the server list's own field since 1.20)
	//? if >=1.20 {
	@ModifyExpressionValue(method = "render", at = @At(value = "FIELD",
		target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;GUI_ICONS_LOCATION:Lnet/minecraft/resources/Identifier;"))
	//?} else {
	/^@ModifyExpressionValue(method = "render", at = @At(value = "FIELD",
		target = "Lnet/minecraft/client/gui/GuiComponent;GUI_ICONS_LOCATION:Lnet/minecraft/resources/Identifier;"))
	^///?}
	private Identifier misty$bars(final Identifier icons) {
		return NetworkBars.icons(icons);
	}
	*///?}
}
