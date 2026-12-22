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
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;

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
		if (minecraft.level != null) {
			minecraft.level.disconnect();
			minecraft.clearLevel();
		}
		minecraft.setScreen(new ConnectScreen(new JoinMultiplayerScreen(new TitleScreen()), minecraft, new ServerData(address, address, false)));
	}
}
