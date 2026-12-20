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

import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.MistyClient;

/**
 * Network Bars (the resource pack of the same name, built in): the connection bars of the player
 * list and the server list in colours, red for a bad connection to light green for a good one (the
 * full bars keep the game's green), and the server being pinged in red.
 *
 * <p>The bars are in the game's icons texture: the mod's copy of the pack's has them at the same
 * place (the rest left empty, the copy is only drawn for the bars).
 */
public final class NetworkBars {
	private static final ResourceLocation ICONS = MistyClient.id("textures/gui/network_bars.png");

	private NetworkBars() {
	}

	/** The texture the bars are drawn from in place of the game's icons. */
	public static ResourceLocation icons(final ResourceLocation icons) {
		return MistyClient.config().networkBars ? ICONS : icons;
	}
}
