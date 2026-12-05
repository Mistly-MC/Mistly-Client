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
	record Entry(boolean misty, Outfit outfit, @org.jspecify.annotations.Nullable String wings, int minime, long fetchedAt) {
	}

	private static final Map<UUID, Entry> KNOWN = new ConcurrentHashMap<>();

	private MistyPlayers() {
	}

	public static boolean isSelf(final UUID id) {
		return id.equals(Minecraft.getInstance().getUser().getProfileId());
	}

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
	public static @org.jspecify.annotations.Nullable String wings(final UUID id) {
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

	static void put(final UUID id, final boolean misty, final Outfit outfit, final @org.jspecify.annotations.Nullable String wings, final int minime) {
		KNOWN.put(id, new Entry(misty, outfit, wings, minime, System.currentTimeMillis()));
	}

	static void clear() {
		KNOWN.clear();
	}
}
