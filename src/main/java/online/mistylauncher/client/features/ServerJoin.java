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

package online.mistylauncher.client.features;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

/**
 * Joins the server a friend plays on (the profile's button): the world you are in is left first,
 * as the pause menu's Disconnect does, then the game connects as from the server list.
 */
public final class ServerJoin {
	private ServerJoin() {
	}

	/** Whether you already play on this server (same address, port aside). */
	public static boolean here(final String address) {
		Minecraft minecraft = Minecraft.getInstance();
		ServerData current = minecraft.getSingleplayerServer() == null ? minecraft.getCurrentServer() : null;
		return current != null && host(current.ip).equals(host(address));
	}

	private static String host(final String address) {
		String host = address.trim().toLowerCase(Locale.ROOT);
		int colon = host.lastIndexOf(':');
		return colon > 0 && host.substring(colon + 1).chars().allMatch(Character::isDigit) ? host.substring(0, colon) : host;
	}

	/** Leaves the world (if any) and connects to {@code address}. */
	public static void join(final String address) {
		Minecraft minecraft = Minecraft.getInstance();
		leaveWorld(minecraft);
		// back from the connection (or its failure): the server list, over the title screen
		JoinMultiplayerScreen back = new JoinMultiplayerScreen(new TitleScreen());
		//? if >=1.20.2 {
		ServerData server = new ServerData(address, address, ServerData.Type.OTHER);
		//?} else {
		/*ServerData server = new ServerData(address, address, false);
		*///?}
		//? if >=1.20.5 {
		net.minecraft.client.gui.screens.ConnectScreen.startConnecting(back, minecraft, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(address), server, false, null);
		//?} else if >=1.20 {
		/*net.minecraft.client.gui.screens.ConnectScreen.startConnecting(back, minecraft, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(address), server, false);
		*///?} else if >=1.17 {
		/*net.minecraft.client.gui.screens.ConnectScreen.startConnecting(back, minecraft, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(address), server);
		*///?} else {
		/*minecraft.setScreen(new net.minecraft.client.gui.screens.ConnectScreen(back, minecraft, server));
		*///?}
	}

	/** The world you are in is left, as the pause menu's Disconnect does in each version. */
	private static void leaveWorld(final Minecraft minecraft) {
		if (minecraft.level == null) {
			return;
		}
		Component quitting = Component.translatable("multiplayer.status.quitting");
		//? if >=1.21.11 {
		minecraft.disconnectFromWorld(quitting);
		//?} else if >=1.21.8 {
		/*net.minecraft.client.gui.screens.PauseScreen.disconnectFromWorld(minecraft, quitting);
		*///?} else if >=1.20.4 {
		/*minecraft.level.disconnect();
		minecraft.disconnect();
		*///?} else {
		/*minecraft.level.disconnect();
		minecraft.clearLevel();
		*///?}
	}
}
