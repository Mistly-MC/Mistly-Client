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

/** A Misty cosmetic a player wears. The id is what the launcher and the Misty network exchange. */
public enum Cosmetic {
	NONE("", Slot.NONE),
	/** Misty cape (its elytra come with it, like the Mojang capes). */
	CAPE("misty_cape", Slot.BACK),
	/** Misty elytra only: no cape on the back. */
	ELYTRA("misty_elytra", Slot.BACK),
	/** Cape of the first Misty players (and its elytra): the Misty site says who may wear it. */
	EARLY_CAPE("early_cape", Slot.BACK),
	/** The Mistly team's cape, moving: only the accounts the site lists in the team. */
	TEAM_CAPE("team_cape", Slot.BACK),
	/** Cape of the Shattered SMP partnership (and its elytra), animated: the accounts that joined shatteredsmp.net with Mistly Client. */
	SHATTERED_CAPE("shattered_cape", Slot.BACK),
	/** A little cloud floating over the head. */
	CLOUDLY("cloudly", Slot.HAT),
	/** Bunny ears on the head. Only in Mistly Client: seen by the Mistly players (see Extras). */
	BUNNY("bunny", Slot.HAT),
	/** A Christmas hat (seen on every Mistly player). */
	CHRISTMAS_HAT("christmas_hat", Slot.HAT),
	/** A witch hat (seen on every Mistly player). */
	WITCH_HAT("witch_hat", Slot.HAT),
	/** Demon horns, curving back from the top of the head (seen on every Mistly player). */
	DEMON_HORNS("demon_horns", Slot.HAT),
	/** A halo floating over the head, glowing in the dark. */
	HALO("halo", Slot.HAT),
	/** Black sunglasses in one piece, close to the face. */
	DARK_SHADES("dark_shades", Slot.HAT),
	/** Mist wings, worn with a cape or without; in the colours chosen. Seen by the Mistly players (see Extras). */
	WINGS("mist_wings", Slot.WINGS),
	/** Demon wings: bat wings, crimson on black bones (one colour: they take no tint). */
	DEMON_WINGS("demon_wings", Slot.WINGS),
	/** Angel wings: white feathers, longer towards the outside (one colour: they take no tint). */
	ANGEL_WINGS("angel_wings", Slot.WINGS),
	/** Minime: a mini you sitting on your shoulder. Seen by the Mistly players (see Extras). */
	MINIME("minime", Slot.PET);

	/** Where a cosmetic is worn: one cosmetic per place. */
	public enum Slot {
		NONE, BACK, HAT, WINGS, PET
	}

	private final String id;
	private final Slot slot;

	Cosmetic(final String id, final Slot slot) {
		this.id = id;
		this.slot = slot;
	}

	public String id() {
		return this.id;
	}

	public Slot slot() {
		return this.slot;
	}

	public static Cosmetic of(final String id) {
		for (Cosmetic cosmetic : values()) {
			if (cosmetic.id.equals(id)) {
				return cosmetic;
			}
		}
		return NONE;
	}
}
