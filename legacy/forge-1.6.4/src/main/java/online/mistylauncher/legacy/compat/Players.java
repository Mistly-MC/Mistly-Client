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

package online.mistylauncher.legacy.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPlayerInfo;
import net.minecraft.client.multiplayer.NetClientHandler;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The players, on 1.6.4: the game only knows their names (no ids at all), so the ids come from
 * Mojang, by name (see {@link Accounts}).
 */
public final class Players {
	private Players() {
	}

	/** The accounts (id and name) of the players loaded in the world whose id is known, yourself included. */
	public static List<Profile> loaded() {
		List<Profile> profiles = new ArrayList<Profile>();
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.theWorld == null) {
			return profiles;
		}
		for (Object entity : minecraft.theWorld.playerEntities) {
			String name = ((EntityPlayer)entity).username;
			UUID id = Accounts.idOf(name);
			if (id != null) {
				profiles.add(new Profile(id, name));
			}
		}
		return profiles;
	}

	/** The player list's line of this name, or null. */
	public static GuiPlayerInfo listed(final NetClientHandler connection, final String name) {
		if (connection == null) {
			return null;
		}
		for (Object info : connection.playerInfoList) {
			if (((GuiPlayerInfo)info).name.equals(name)) {
				return (GuiPlayerInfo)info;
			}
		}
		return null;
	}
}
