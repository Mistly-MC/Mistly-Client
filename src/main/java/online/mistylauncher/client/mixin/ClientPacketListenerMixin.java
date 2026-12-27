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

import net.minecraft.client.multiplayer.ClientPacketListener;
//? if >=1.20.5 {
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import online.mistylauncher.client.hud.Ping;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.19 {
import online.mistylauncher.client.achievements.Fair;
//?}

/**
 * Answers to the ping requests of the Ping module (the game's debug chart still gets them), and the
 * commands sent, for the achievements: a cheat command blocks the advancements it could give.
 */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	//? if >=1.20.5 {
	@Inject(method = "handlePongResponse", at = @At("HEAD"))
	private void misty$pong(final ClientboundPongResponsePacket packet, final CallbackInfo ci) {
		Ping.pong(packet.time());
	}
	//?}
	// before 1.20.5 there is no ping request while playing: nothing to answer

	//? if >=1.21.11 {
	/** An item on the ground picked up: no gift of Pillars of Fortune (PillarsTimer). Called again on the game's thread. */
	@org.spongepowered.asm.mixin.injection.Inject(method = "handleTakeItemEntity", at = @org.spongepowered.asm.mixin.injection.At("TAIL"))
	private void misty$pickedUp(final net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket packet,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		//? if >=26.4 {
		/*online.mistylauncher.client.features.PillarsTimer.pickedUp(packet.playerId());
		*///?} else {
		online.mistylauncher.client.features.PillarsTimer.pickedUp(packet.getPlayerId());
		//?}
	}
	//?}

	//? if >=1.19 {
	@org.spongepowered.asm.mixin.injection.Inject(method = "sendCommand", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void misty$command(final String command, final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		Fair.command(command);
	}
	//?}
	//? if >=1.21.6 {
	@org.spongepowered.asm.mixin.injection.Inject(method = "sendUnattendedCommand", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void misty$unattendedCommand(final String command, final net.minecraft.client.gui.screens.Screen screen,
		final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		Fair.command(command);
	}
	//?} else if >=1.19 {
	/*@org.spongepowered.asm.mixin.injection.Inject(method = "sendUnsignedCommand", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
	private void misty$unsignedCommand(final String command, final org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
		Fair.command(command);
	}
	*///?}
}
