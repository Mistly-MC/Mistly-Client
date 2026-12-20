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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.ui.Toasts;

/**
 * Notifications in game about your Mistly friends (the Friends page of the launcher): a friend
 * comes online (in game or in the launcher), writes to you, or asks to be your friend.
 *
 * <p>Fed by {@link MistyNetwork} from its thread every {@link #EVERY_MS}; the first answer only
 * notes how things are, so starting the game does not pop a notification per friend already online.
 */
final class Friends {
	static final long EVERY_MS = 20_000;
	/** A friend seen online this recently is not announced again (a game restart, a short cut). */
	private static final long BACK_AFTER_MS = 5 * 60_000;
	private static final int MAX_TEXT = 60;

	private static boolean started;
	/** When each friend was last seen online (uuid with dashes). */
	private static final Map<String, Long> SEEN_ONLINE = new HashMap<String, Long>();
	/** The last unread message of each friend already shown (its id). */
	private static final Map<String, Long> SHOWN_MESSAGE = new HashMap<String, Long>();
	private static final Set<String> SHOWN_REQUESTS = new HashSet<String>();
	/** The last message a friend wrote, for the conversations key (read on the game thread). */
	private static volatile Chat.Last lastMessage;
	/** The friends for the conversations window: unread first, then online, then by name. */
	private static volatile List<Chat.Friend> roster = Collections.emptyList();

	private Friends() {
	}

	/** Forgets everything (signed out, or the network turned off): the next answer starts again. */
	static void reset() {
		started = false;
		SEEN_ONLINE.clear();
		SHOWN_MESSAGE.clear();
		SHOWN_REQUESTS.clear();
		lastMessage = null;
		roster = Collections.emptyList();
	}

	static Chat.Last lastMessage() {
		return lastMessage;
	}

	static List<Chat.Friend> roster() {
		return roster;
	}

	/**
	 * One answer of {@code GET /friends} and, for those friends, which keys of {@code POST /players}
	 * ({@code players} in game, {@code launcher} in the launcher) say they are online.
	 */
	static void update(final JsonObject list, final Set<String> online, final long now) {
		Map<String, String> names = new HashMap<String, String>();
		for (JsonElement friend : array(list, "friends")) {
			JsonObject f = friend.getAsJsonObject();
			names.put(text(f, "uuid"), text(f, "name"));
		}
		boolean first = !started;
		started = true;
		boolean alertOnline = Config.get().friendOnline;
		boolean alertMessages = Config.get().friendMessages;

		for (String uuid : online) {
			Long last = SEEN_ONLINE.put(uuid, now);
			String name = names.get(uuid);
			if (!first && alertOnline && name != null && !name.isEmpty() && (last == null || now - last > BACK_AFTER_MS)) {
				final String who = clean(name, 16);
				MistyNetwork.onGame(new Runnable() {
					@Override
					public void run() {
						Toasts.show(I18n.format("misty.friends.title"), I18n.format("misty.friends.online", who));
					}
				});
			}
		}

		JsonObject latest = list.has("latest") && list.get("latest").isJsonObject() ? list.getAsJsonObject("latest") : new JsonObject();
		Set<String> unread = new HashSet<String>();
		for (Map.Entry<String, JsonElement> entry : latest.entrySet()) {
			unread.add(entry.getKey());
			if (!entry.getValue().isJsonObject()) {
				continue;
			}
			JsonObject message = entry.getValue().getAsJsonObject();
			long id = message.has("id") ? message.get("id").getAsLong() : 0L;
			Long shown = SHOWN_MESSAGE.put(entry.getKey(), id);
			String name = names.containsKey(entry.getKey()) ? names.get(entry.getKey()) : "";
			if ((shown == null || shown != id) && !name.isEmpty()) {
				final String said = clean(text(message, "text"), MAX_TEXT);
				final String who = clean(name, 16);
				// the conversations key answers it, even an unread one found when the game started
				lastMessage = new Chat.Last(entry.getKey(), who, said);
				if (!first && alertMessages) {
					MistyNetwork.onGame(new Runnable() {
						@Override
						public void run() {
							Toasts.show(I18n.format("misty.friends.message", who, GameSettings.getKeyDisplayString(Keys.REPLY.getKeyCode())), said);
						}
					});
				}
			}
		}
		// read in the launcher: a new message from this friend is shown again
		SHOWN_MESSAGE.keySet().retainAll(unread);

		// the conversations window: unread first, then online, then by name
		List<Chat.Friend> friends = new ArrayList<Chat.Friend>();
		for (Map.Entry<String, String> entry : names.entrySet()) {
			if (!entry.getKey().isEmpty() && !entry.getValue().isEmpty()) {
				friends.add(new Chat.Friend(entry.getKey(), clean(entry.getValue(), 16), online.contains(entry.getKey()), unread.contains(entry.getKey())));
			}
		}
		Collections.sort(friends, new Comparator<Chat.Friend>() {
			@Override
			public int compare(final Chat.Friend a, final Chat.Friend b) {
				if (a.unread != b.unread) {
					return a.unread ? -1 : 1;
				}
				if (a.online != b.online) {
					return a.online ? -1 : 1;
				}
				return a.name.toLowerCase(Locale.ROOT).compareTo(b.name.toLowerCase(Locale.ROOT));
			}
		});
		roster = Collections.unmodifiableList(friends);

		Set<String> requests = new HashSet<String>();
		for (JsonElement request : array(list, "incoming")) {
			JsonObject r = request.getAsJsonObject();
			String uuid = text(r, "uuid");
			requests.add(uuid);
			String name = text(r, "name");
			if (SHOWN_REQUESTS.add(uuid) && !first && alertMessages && !name.isEmpty()) {
				final String who = clean(name, 16);
				MistyNetwork.onGame(new Runnable() {
					@Override
					public void run() {
						Toasts.show(I18n.format("misty.friends.title"), I18n.format("misty.friends.request", who));
					}
				});
			}
		}
		SHOWN_REQUESTS.retainAll(requests);
	}

	/** The uuids of the friends (at most {@code max}), for {@code POST /players}. */
	static JsonArray uuids(final JsonObject list, final int max) {
		JsonArray uuids = new JsonArray();
		for (JsonElement friend : array(list, "friends")) {
			if (uuids.size() == max) {
				break;
			}
			uuids.add(new JsonPrimitive(text(friend.getAsJsonObject(), "uuid")));
		}
		return uuids;
	}

	/** A text written by a player: no colour codes, no line breaks, and not too long. */
	static String clean(final String text, final int max) {
		String plain = text.replaceAll("(?i)§[0-9a-fk-or]", "").replaceAll("[\\p{Cntrl}§]", " ").trim();
		return plain.length() > max ? plain.substring(0, max - 1) + "…" : plain;
	}

	private static JsonArray array(final JsonObject object, final String key) {
		JsonElement value = object.get(key);
		return value != null && value.isJsonArray() ? value.getAsJsonArray() : new JsonArray();
	}

	private static String text(final JsonObject data, final String key) {
		JsonElement value = data.get(key);
		return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
	}
}
