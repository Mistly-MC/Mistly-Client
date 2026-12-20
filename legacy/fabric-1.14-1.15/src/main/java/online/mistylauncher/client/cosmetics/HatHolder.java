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

package online.mistylauncher.client.cosmetics;

import org.jspecify.annotations.Nullable;

/**
 * Added to the game's player render state: the Misty hat the player wears ({@link CloudHatLayer},
 * {@link ExtrasLayer}), and the cosmetics only Mistly Client has (on every Mistly player, see {@link Extras}).
 */
public interface HatHolder {
	Cosmetic misty$hat();

	void misty$setHat(Cosmetic hat);

	/** The colour of the mist wings worn, null: none. */
	@Nullable String misty$wings();

	void misty$setWings(@Nullable String tint);

	/** The shoulder the Minime sits on: 1 the left, -1 the right, 0 none. */
	int misty$minime();

	void misty$setMinime(int side);
}
