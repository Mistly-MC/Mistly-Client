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
 * {@link ExtrasLayer}), and the cosmetics only Mistly Client has (see {@link Extras}).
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

	/** The name of the player whose skin the Minime wears, null or empty: the player's own. */
	@Nullable String misty$minimeSkin();

	void misty$setMinimeSkin(@Nullable String name);

	/** The emote the player plays (yours, and the other Mistly players' the network tells), null: none. */
	online.mistylauncher.client.features.Emotes.@Nullable Playing misty$emote();

	void misty$setEmote(online.mistylauncher.client.features.Emotes.@Nullable Playing emote);

	/** Where the player is drawn from where the game draws it (a piggyback rider), null: there. */
	net.minecraft.world.phys.@Nullable Vec3 misty$offset();

	void misty$setOffset(net.minecraft.world.phys.@Nullable Vec3 offset);
}
