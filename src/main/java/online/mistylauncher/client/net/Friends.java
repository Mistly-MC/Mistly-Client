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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.world.Invitation;

/**
 * Notifications in game about your Mistly friends (the Friends page of the launcher): a friend
 * comes online (in game or in the launcher), writes to you, or asks to be your friend.
 *
 * <p>Fed by {@link MistyNetwork} from its thread every {@link #EVERY_MS}; the first answer only
 * notes how things are, so starting the game does not pop a toast per friend already online.
 */
final class Friends {
	static final long EVERY_MS = 20_000;
	/** A friend seen online this recently is not announced again (a game restart, a short cut). */
	private static final long BACK_AFTER_MS = 5 * 60_000;
	private static final int MAX_TEXT = 60;

	private static boolean started;
	/** When each friend was last seen online (uuid with dashes). */
	private static final Map<String, Long> SEEN_ONLINE = new HashMap<>();
	/** The last unread message of each friend already shown (its id). */
	private static final Map<String, Long> SHOWN_MESSAGE = new HashMap<>();
	private static final Set<String> SHOWN_REQUESTS = new HashSet<>();
	/** The last message a friend wrote, for the conversations key (read on the game thread). */
	private static volatile FriendMessage lastMessage;
	/** The friends for the conversations window: unread first, then online, then by name. */
	private static volatile java.util.List<Chat.Friend> roster = java.util.List.of();

	private Friends() {
	}

	/** Forgets everything (signed out, or the network turned off): the next answer starts again. */
	static void reset() {
		started = false;
		SEEN_ONLINE.clear();
		SHOWN_MESSAGE.clear();
		SHOWN_REQUESTS.clear();
		lastMessage = null;
		roster = java.util.List.of();
	}

	/** The last message a friend wrote to you, null when none came. */
	static FriendMessage lastMessage() {
		return lastMessage;
	}

	/** Your Mistly friends, as last read (empty before the first answer). */
	static java.util.List<Chat.Friend> roster() {
		return roster;
	}

	/**
	 * One answer of {@code GET /friends} and, for those friends, which keys of {@code POST /players}
	 * ({@code players} in game, {@code launcher} in the launcher) say they are online.
	 */
	static void update(final JsonObject list, final Set<String> online, final long now) {
		Map<String, String> names = new HashMap<>();
		for (JsonElement friend : array(list, "friends")) {
			JsonObject f = friend.getAsJsonObject();
			names.put(text(f, "uuid"), text(f, "name"));
		}
		boolean first = !started;
		started = true;
		boolean alertOnline = MistyClient.config().friendOnline;
		boolean alertMessages = MistyClient.config().friendMessages;

		for (String uuid : online) {
			Long last = SEEN_ONLINE.put(uuid, now);
			String name = names.get(uuid);
			if (!first && alertOnline && name != null && !name.isEmpty() && (last == null || now - last > BACK_AFTER_MS)) {
				show(Component.translatable("misty.friends.title"), Component.translatable("misty.friends.online", clean(name, 16)));
			}
		}

		JsonObject latest = list.has("latest") && list.get("latest").isJsonObject() ? list.getAsJsonObject("latest") : new JsonObject();
		for (Map.Entry<String, JsonElement> entry : latest.entrySet()) {
			if (!entry.getValue().isJsonObject()) {
				continue;
			}
			JsonObject message = entry.getValue().getAsJsonObject();
			long id = message.has("id") ? message.get("id").getAsLong() : 0L;
			Long shown = SHOWN_MESSAGE.put(entry.getKey(), id);
			String name = names.getOrDefault(entry.getKey(), "");
			if ((shown == null || shown != id) && !name.isEmpty()) {
				String said = clean(text(message, "text"), MAX_TEXT);
				// the reply key answers it, even an unread one found when the game started
				lastMessage = new FriendMessage(entry.getKey(), clean(name, 16), said);
				if (!first && alertMessages) {
					Invitation invitation = Invitation.in(text(message, "text"), name);
					if (invitation != null) {
						invite(invitation, name);
					} else {
						show(Component.translatable("misty.friends.message", clean(name, 16), Versions.keyName(MistyClient.replyKey())),
							Component.literal(said));
					}
				}
			}
		}
		// read in the launcher: a new message from this friend is shown again
		Set<String> unread = new HashSet<>();
		latest.entrySet().forEach(entry -> unread.add(entry.getKey()));
		SHOWN_MESSAGE.keySet().retainAll(unread);

		// the conversations window: unread first, then online, then by name
		java.util.List<Chat.Friend> friends = new java.util.ArrayList<>();
		names.forEach((uuid, name) -> {
			if (!uuid.isEmpty() && !name.isEmpty()) {
				friends.add(new Chat.Friend(uuid, clean(name, 16), online.contains(uuid), unread.contains(uuid)));
			}
		});
		friends.sort(java.util.Comparator.comparing((Chat.Friend f) -> !f.unread()).thenComparing(f -> !f.online())
			.thenComparing(f -> f.name().toLowerCase(java.util.Locale.ROOT)));
		roster = java.util.List.copyOf(friends);

		Set<String> requests = new HashSet<>();
		for (JsonElement request : array(list, "incoming")) {
			JsonObject r = request.getAsJsonObject();
			String uuid = text(r, "uuid");
			requests.add(uuid);
			String name = text(r, "name");
			if (SHOWN_REQUESTS.add(uuid) && !first && alertMessages && !name.isEmpty()) {
				show(Component.translatable("misty.friends.title"), Component.translatable("misty.friends.request", clean(name, 16)));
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
			uuids.add(text(friend.getAsJsonObject(), "uuid"));
		}
		return uuids;
	}

	/** A friend invites you to a world: theirs, or another player's. */
	private static void invite(final Invitation invitation, final String friend) {
		Component title = invitation.host().equals(friend) ? Component.translatable("misty.friends.invite", clean(friend, 16))
			: Component.translatable("misty.friends.inviteOther", clean(friend, 16), invitation.host());
		Minecraft.getInstance().execute(() -> {
			if (!invitation.here()) {
				online.mistylauncher.client.ui.Toasts.show(title, Component.literal(invitation.address()), Component.translatable("misty.profile.join"), invitation::join);
			}
		});
	}

	private static void show(final Component title, final Component message) {
		Minecraft.getInstance().execute(() -> online.mistylauncher.client.ui.Toasts.show(title, message));
	}

	/** A text written by a player: no colour codes, no line breaks, and not too long. */
	private static String clean(final String text, final int max) {
		String plain = ChatFormatting.stripFormatting(text);
		plain = (plain == null ? "" : plain).replaceAll("[\\p{Cntrl}§]", " ").strip();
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
