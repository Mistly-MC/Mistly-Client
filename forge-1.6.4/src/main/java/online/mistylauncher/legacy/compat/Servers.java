package online.mistylauncher.legacy.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** The server played on: kept private by the 1.6.4 game (read through a mixin accessor). */
public final class Servers {
	private Servers() {
	}

	/** The server's entry (null in singleplayer). */
	public static ServerData current() {
		return ((online.mistylauncher.legacy.mixin.MinecraftAccessor)Minecraft.getMinecraft()).misty$serverData();
	}
}
