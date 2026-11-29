package online.mistylauncher.legacy.compat;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPlayerInfo;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The players, on 1.7.10: its player list only has names (no ids, no profiles), so the ids come
 * from the players loaded around you.
 */
public final class Players {
	private Players() {
	}

	/** The profiles (id and name) of the players loaded in the world, yourself included. */
	public static List<GameProfile> loaded() {
		List<GameProfile> profiles = new ArrayList<GameProfile>();
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.theWorld == null) {
			return profiles;
		}
		for (Object entity : minecraft.theWorld.playerEntities) {
			profiles.add(((EntityPlayer)entity).getGameProfile());
		}
		return profiles;
	}

	/** The player list's line of this name, or null. */
	public static GuiPlayerInfo listed(final NetHandlerPlayClient connection, final String name) {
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
