package online.mistylauncher.client.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;

/** Answers to the ping requests of the Ping module (the game's debug chart still gets them). */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	// before 1.20.5 there is no ping request while playing: nothing to answer
}
