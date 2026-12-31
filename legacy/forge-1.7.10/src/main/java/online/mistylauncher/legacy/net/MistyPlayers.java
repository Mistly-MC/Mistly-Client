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

package online.mistylauncher.legacy.net;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import online.mistylauncher.legacy.features.Outfit;

/**
 * Who plays with Mistly among the players around, and what they wear. Filled by
 * {@link MistyNetwork} from its own thread, read by the game thread.
 */
public final class MistyPlayers {
	/** An answer of the Mistly network about one player ({@code misty} false: not a Mistly player). */
	static final class Entry {
		final boolean misty;
		final String back;
		final String hat;
		/** The wings' colour, null: none. */
		final String wings;
		/** The Minime's shoulder: 1 the left, -1 the right, 0 none. */
		final int minime;
		/** The player whose skin the Minime wears ("": the wearer's own). */
		final String minimeSkin;
		final long fetchedAt;

		Entry(final boolean misty, final String back, final String hat, final String wings, final int minime, final String minimeSkin,
			final long fetchedAt) {
			this.misty = misty;
			this.back = back;
			this.hat = hat;
			this.wings = wings;
			this.minime = minime;
			this.minimeSkin = minimeSkin;
			this.fetchedAt = fetchedAt;
		}
	}

	/** An emote a Mistly player around plays: which, and when it started (System.currentTimeMillis). */
	public static final class Emote {
		public final String id;
		public final long startedAt;

		Emote(final String id, final long startedAt) {
			this.id = id;
			this.startedAt = startedAt;
		}
	}

	private static final Map<UUID, Entry> KNOWN = new ConcurrentHashMap<UUID, Entry>();
	private static final Map<UUID, Emote> EMOTES = new ConcurrentHashMap<UUID, Emote>();

	private MistyPlayers() {
	}

	/** The session's account, and the session it was read from. */
	private static final class Own {
		final net.minecraft.util.Session session;
		final UUID id;

		Own(final net.minecraft.util.Session session) {
			this.session = session;
			this.id = session.func_148256_e().getId();
		}
	}

	private static volatile Own own;

	/**
	 * This account's id (null when the game has none). Kept: the game makes it again from its text, with a
	 * regular expression, each time it is asked, and it is asked for each player seen, several times a frame.
	 */
	public static UUID own() {
		net.minecraft.util.Session session = Minecraft.getMinecraft().getSession();
		Own known = own;
		if (known == null || known.session != session) {
			known = new Own(session);
			own = known;
		}
		return known.id;
	}

	private static boolean isSelf(final UUID id) {
		Minecraft minecraft = Minecraft.getMinecraft();
		// the session's account, or the player of this world (an offline name has its own id)
		return id.equals(own()) || minecraft.thePlayer != null && id.equals(minecraft.thePlayer.getUniqueID());
	}

	/** True for yourself and for the players the Mistly network reports as online with Mistly. */
	public static boolean isMisty(final UUID id) {
		if (id == null) {
			return false;
		}
		if (isSelf(id)) {
			return true;
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty;
	}

	/** What a player wears on the back (yourself: what the launcher or the wardrobe chose). */
	public static String back(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.legacy.features.Allowed.filter(Outfit.back());
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty ? entry.back : Outfit.NONE;
	}

	/** What a player wears on the head. */
	public static String hat(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.legacy.features.Allowed.filter(Outfit.hat());
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty ? entry.hat : Outfit.NONE;
	}

	/** The colour of a player's wings, null: none. */
	public static String wings(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.legacy.features.Extras.wings();
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty ? entry.wings : null;
	}

	/** The shoulder a player's Minime sits on: 1 the left, -1 the right, 0 none. */
	public static int minime(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.legacy.features.Extras.minime();
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty ? entry.minime : 0;
	}

	/** The player whose skin a player's Minime wears ("": the wearer's own). */
	public static String minimeSkin(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.legacy.Config.get().minimeSkin;
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty ? entry.minimeSkin : "";
	}

	/** The emote a Mistly player around plays, null: none (yours is in Emotes). */
	public static Emote emote(final UUID id) {
		return EMOTES.get(id);
	}

	/** The Mistly players around (not you), whose emotes are asked. */
	static java.util.List<UUID> mistyAround(final java.util.List<UUID> around) {
		java.util.List<UUID> found = new java.util.ArrayList<UUID>();
		for (UUID id : around) {
			Entry entry = KNOWN.get(id);
			if (entry != null && entry.misty && !isSelf(id)) {
				found.add(id);
			}
		}
		return found;
	}

	/** The emotes of the players asked: {@code found} holds those who play one (an emote going on keeps its start). */
	static void emotes(final java.util.List<UUID> asked, final Map<UUID, Emote> found) {
		for (UUID id : asked) {
			Emote now = found.get(id);
			Emote before = EMOTES.get(id);
			if (now == null) {
				EMOTES.remove(id);
			} else if (before == null || !before.id.equals(now.id)) {
				EMOTES.put(id, now);
			}
		}
	}

	static Entry get(final UUID id) {
		return KNOWN.get(id);
	}

	static void put(final UUID id, final boolean misty, final String back, final String hat, final String wings, final int minime,
		final String minimeSkin) {
		KNOWN.put(id, new Entry(misty, back, hat, wings, minime, minimeSkin, System.currentTimeMillis()));
	}

	static void clear() {
		KNOWN.clear();
		EMOTES.clear();
	}
}
