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

	/**
	 * The player list's line of this name, or null. Servers often write the names there with
	 * colours ("§aName"): the colours are left out.
	 */
	public static GuiPlayerInfo listed(final NetHandlerPlayClient connection, final String name) {
		return listed(connection, name, false);
	}

	/**
	 * The same, and when {@code loose}, a line where the name is a word of its own ("§7[VIP] §aName")
	 * is taken when none is the name alone.
	 */
	public static GuiPlayerInfo listed(final NetHandlerPlayClient connection, final String name, final boolean loose) {
		if (connection == null || name == null) {
			return null;
		}
		GuiPlayerInfo found = null;
		java.util.regex.Pattern word = java.util.regex.Pattern.compile("(?i)(^|[^A-Za-z0-9_])" + java.util.regex.Pattern.quote(name) + "($|[^A-Za-z0-9_])");
		for (Object entry : connection.playerInfoList) {
			GuiPlayerInfo info = (GuiPlayerInfo)entry;
			if (info.name == null) {
				continue;
			}
			if (info.name.equals(name)) {
				return info;
			}
			String plain = net.minecraft.util.EnumChatFormatting.getTextWithoutFormattingCodes(info.name);
			if (plain.equalsIgnoreCase(name)) {
				return info;
			}
			if (loose && found == null && word.matcher(plain).find()) {
				found = info;
			}
		}
		return found;
	}
}
