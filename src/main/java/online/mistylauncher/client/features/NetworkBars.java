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

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.MistyClient;

/**
 * Network Bars (the resource pack of the same name, built in): the connection bars of the player
 * list and the server list in colours, red for a bad connection to light green for a good one (the
 * full bars keep the game's green), and the server being pinged in red.
 */
public final class NetworkBars {
	// the game's sprites the pack changes (1.20.2 and later) and the mod's coloured ones
	private static final Map<Identifier, Identifier> SPRITES = new HashMap<>();
	// before 1.20.2 the bars are in the game's icons texture: the mod's copy of the pack's, the bars
	// at the same place (the rest left empty, the copy is only drawn for the bars)
	private static final Identifier ICONS = MistyClient.id("textures/gui/network_bars.png");

	static {
		for (int bars = 1; bars <= 4; bars++) {
			colored("icon/ping_" + bars);
			colored("server_list/ping_" + bars);
		}
		for (int frame = 1; frame <= 5; frame++) {
			colored("server_list/pinging_" + frame);
		}
	}

	private NetworkBars() {
	}

	private static void colored(final String sprite) {
		SPRITES.put(Identifier.withDefaultNamespace(sprite), MistyClient.id("network_bars/" + sprite));
	}

	/** The sprite to draw in place of the game's one (the same when the option is off or the sprite unchanged). */
	public static Identifier sprite(final Identifier sprite) {
		return MistyClient.config().networkBars ? SPRITES.getOrDefault(sprite, sprite) : sprite;
	}

	/** Before 1.20.2: the texture the bars are drawn from in place of the game's icons. */
	public static Identifier icons(final Identifier icons) {
		return MistyClient.config().networkBars ? ICONS : icons;
	}
}
