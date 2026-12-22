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

package online.mistylauncher.legacy.features;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.multiplayer.GuiConnecting;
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
		Minecraft minecraft = Minecraft.getMinecraft();
		ServerData current = minecraft.isIntegratedServerRunning() ? null : minecraft.getCurrentServerData();
		return current != null && host(current.serverIP).equals(host(address));
	}

	private static String host(final String address) {
		String host = address.trim().toLowerCase(Locale.ROOT);
		int colon = host.lastIndexOf(':');
		return colon > 0 && host.substring(colon + 1).matches("[0-9]+") ? host.substring(0, colon) : host;
	}

	/** Leaves the world (if any) and connects to {@code address}. */
	public static void join(final String address) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.theWorld != null) {
			minecraft.theWorld.sendQuittingDisconnectingPacket();
			minecraft.loadWorld(null);
		}
		ServerData server = new ServerData(address, address, false);
		minecraft.displayGuiScreen(new GuiConnecting(new GuiMultiplayer(new GuiMainMenu()), minecraft, server));
	}
}
