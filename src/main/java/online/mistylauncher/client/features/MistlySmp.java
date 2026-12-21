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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import online.mistylauncher.client.MistyClient;

/**
 * Mistly SMP, the official Mistly server, at the top of the game's server list. Done once, the first
 * time the server list opens: the server is added if missing, or moved to the top if already there.
 * A marker file remembers it, so a player who moves or removes it afterwards keeps their own order.
 */
public final class MistlySmp {
	public static final String NAME = "Mistly SMP";
	public static final String ADDRESS = "play.mistly.cc";

	private MistlySmp() {
	}

	private static Path marker() {
		return FabricLoader.getInstance().getConfigDir().resolve("misty-client-smp-pinned");
	}

	/** Called just before the server list opens (it reads servers.dat when it opens). */
	public static void pinOnce(final Minecraft minecraft) {
		Path marker = marker();
		if (Files.exists(marker)) {
			return;
		}
		try {
			ServerList list = new ServerList(minecraft);
			list.load();
			pin(list);
			list.save();
			Files.createDirectories(marker.getParent());
			Files.writeString(marker, ADDRESS);
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.warn("Mistly SMP not added to the server list", e);
		}
	}

	/** Puts Mistly SMP first in {@code list}: added if missing, moved up otherwise. */
	static void pin(final ServerList list) {
		int index = -1;
		for (int i = 0; i < list.size(); i++) {
			if (host(list.get(i).ip).equals(ADDRESS)) {
				index = i;
				break;
			}
		}
		if (index < 0) {
			//? if >=1.20.2 {
			ServerData server = new ServerData(NAME, ADDRESS, ServerData.Type.OTHER);
			//?} else {
			/*ServerData server = new ServerData(NAME, ADDRESS, false);
			*///?}
			//? if >=1.19.3 {
			list.add(server, false);
			//?} else {
			/*list.add(server);
			*///?}
			index = list.size() - 1;
		}
		for (int i = index; i > 0; i--) {
			list.swap(i, i - 1);
		}
	}

	/** The address without its port, in lower case. */
	private static String host(final String address) {
		String host = address.trim().toLowerCase(Locale.ROOT);
		int colon = host.lastIndexOf(':');
		return colon > 0 && host.substring(colon + 1).chars().allMatch(Character::isDigit) ? host.substring(0, colon) : host;
	}
}
