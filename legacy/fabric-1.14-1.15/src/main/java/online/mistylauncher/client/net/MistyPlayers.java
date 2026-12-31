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

package online.mistylauncher.client.net;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Outfit;

/**
 * Who plays with Misty among the players around, and what they wear. Filled by
 * {@link MistyNetwork} from its own thread, read by the game thread.
 */
public final class MistyPlayers {
	/** An answer of the Misty network about one player ({@code misty} false: not a Misty player). */
	record Entry(boolean misty, Outfit outfit, String wings, int minime, String minimeSkin, long fetchedAt) {
	}

	/** An emote another Mistly player plays: its id and when it started (System.currentTimeMillis()). */
	public record Emote(String id, long startedAt) {
	}

	private static final Map<UUID, Entry> KNOWN = new ConcurrentHashMap<>();
	private static final Map<UUID, Emote> EMOTES = new ConcurrentHashMap<>();

	private MistyPlayers() {
	}

	public static boolean isSelf(final UUID id) {
		net.minecraft.client.User user = Minecraft.getInstance().getUser();
		Own known = own;
		if (known == null || known.user != user) {
			known = new Own(user, user.getGameProfile().getId());
			own = known;
		}
		return id.equals(known.id);
	}

	/** This account's id, kept: the game makes it again from its text each time, and it is asked for each player seen, several times a frame. */
	private record Own(net.minecraft.client.User user, UUID id) {
	}

	private static volatile Own own;

	/** True for yourself and for the players the Misty network reports as online with Misty. */
	public static boolean isMisty(final UUID id) {
		if (isSelf(id)) {
			return true;
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty();
	}

	/** What a player wears (yourself: what the launcher or the wardrobe chose). */
	public static Outfit outfit(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.client.cosmetics.Extras.outfit();
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty() ? entry.outfit() : Outfit.NONE;
	}

	/** What a player wears on the back. */
	public static Cosmetic cosmetic(final UUID id) {
		return outfit(id).back();
	}

	static Entry get(final UUID id) {
		return KNOWN.get(id);
	}

	/** The colour of a player's mist wings, null: none (or the cosmetics are turned off). */
	public static String wings(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.client.cosmetics.Extras.wings();
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty() && online.mistylauncher.client.MistyClient.config().cosmetics ? entry.wings() : null;
	}

	/** The shoulder a player's Minime sits on: 1 the left, -1 the right, 0 none. */
	public static int minime(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.client.cosmetics.Extras.minime();
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty() && online.mistylauncher.client.MistyClient.config().cosmetics ? entry.minime() : 0;
	}

	/** The name of the player whose skin a player's Minime wears ("": their own). */
	public static String minimeSkin(final UUID id) {
		if (isSelf(id)) {
			return online.mistylauncher.client.cosmetics.MinimeSkin.clean(online.mistylauncher.client.MistyClient.config().minimeSkin);
		}
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty() ? entry.minimeSkin() : "";
	}

	/** The emote another Mistly player plays, null: none (or the cosmetics are turned off). */
	public static Emote emote(final UUID id) {
		Entry entry = KNOWN.get(id);
		return entry != null && entry.misty() && online.mistylauncher.client.MistyClient.config().cosmetics ? EMOTES.get(id) : null;
	}

	/** The Mistly players around (yourself left out): the ones whose emotes are asked. */
	static java.util.List<UUID> mistyAround(final java.util.List<UUID> around) {
		return around.stream().filter(id -> {
			Entry entry = KNOWN.get(id);
			return entry != null && entry.misty();
		}).collect(java.util.stream.Collectors.toList());
	}

	/** The emotes of these players, as the network says them now (the others play none). */
	static void emotes(final java.util.List<UUID> asked, final Map<UUID, Emote> playing) {
		for (UUID id : asked) {
			Emote now = playing.get(id);
			Emote before = EMOTES.get(id);
			if (now == null) {
				EMOTES.remove(id);
			} else if (before == null || !before.id().equals(now.id()) || Math.abs(before.startedAt() - now.startedAt()) > 1500) {
				// the same emote keeps its start (the answers' times differ a little)
				EMOTES.put(id, now);
			}
		}
	}

	static void put(final UUID id, final boolean misty, final Outfit outfit, final String wings, final int minime, final String minimeSkin) {
		KNOWN.put(id, new Entry(misty, outfit, wings, minime, minimeSkin, System.currentTimeMillis()));
	}

	static void clear() {
		KNOWN.clear();
		EMOTES.clear();
	}
}
