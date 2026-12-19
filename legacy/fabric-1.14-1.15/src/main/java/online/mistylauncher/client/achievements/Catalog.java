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

package online.mistylauncher.client.achievements;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import org.jspecify.annotations.Nullable;

/**
 * Every Minecraft advancement (1.12 and later) and every achievement (1.7 to 1.11) of the versions
 * Mistly Client runs on (assets/misty/achievements.json, made from the game's own files): the same
 * list in every version, so one got in 1.20.6 shows in 26.3 too. Each has the versions it exists
 * in and what a cheat command could give for it ("item", "mob", "travel", "effect", "xp",
 * "world"). Their texts are the game's where it has them, else the copy in
 * assets/misty/achievements/<language>.json.
 */
public final class Catalog {
	/** The tabs, as the game's advancements screen has them. */
	public static final List<String> TABS = List.of("story", "nether", "end", "adventure", "husbandry");
	/** The tab of the achievements of 1.7 to 1.11 (ids "achievement/…"). */
	public static final String ACHIEVEMENTS = "achievement";

	/**
	 * One advancement or achievement. {@code id} without "minecraft:" ({@code story/mine_stone},
	 * {@code achievement/open_inventory}); {@code until} the last version that has it, when the game
	 * dropped it; {@code aliases} the ids it had in older versions; {@code key} its text's key when it
	 * is not named after its id.
	 */
	public record Entry(String id, String tab, String icon, String frame, String since, @Nullable String until, List<String> tags, boolean hidden,
		List<String> aliases, @Nullable String key) {
		/** Its name: the game's own text, or the mod's copy where the game does not have it yet. */
		public Component title() {
			return this.text("title");
		}

		public Component description() {
			return this.text("description");
		}

		private Component text(final String part) {
			boolean title = part.equals("title");
			String own;
			if (this.achievement()) {
				own = this.key + (title ? "" : ".desc");
			} else {
				own = (this.key != null ? this.key : "advancements." + this.id.replace('/', '.')) + "." + part;
			}
			if (this.here() && net.minecraft.locale.Language.getInstance().exists(own)) {
				return new net.minecraft.network.chat.TranslatableComponent(own);
			}
			String[] copy = texts().get(this.id);
			return new net.minecraft.network.chat.TextComponent(copy == null ? this.id : copy[title ? 0 : 1]);
		}

		/** Whether it exists in the version being played. */
		public boolean here() {
			String version = Versions.minecraftVersion();
			return compare(version, this.since) >= 0 && (this.until == null || compare(version, this.until + ".99") <= 0);
		}

		/** Gone from the version being played (the game dropped it before). */
		public boolean gone() {
			return this.until != null && compare(Versions.minecraftVersion(), this.until + ".99") > 0;
		}

		/** One of the achievements of 1.7 to 1.11. */
		public boolean achievement() {
			return this.tab.equals(ACHIEVEMENTS);
		}

		/** A challenge (purple frame in the game). */
		public boolean challenge() {
			return this.frame.equals("challenge");
		}
	}

	private static @Nullable List<Entry> entries;
	private static @Nullable Map<String, String[]> texts;
	private static String textsLanguage = "";
	private static final Map<String, Entry> BY_ID = new HashMap<>();

	private Catalog() {
	}

	public static synchronized List<Entry> all() {
		if (entries == null) {
			entries = load();
		}
		return entries;
	}

	/** The catalogue's id for a game id ("minecraft:nether/use_lodestone" → "adventure/use_lodestone"), null when not in it. */
	public static @Nullable Entry find(final String gameId) {
		all();
		String id = gameId.startsWith("minecraft:") ? gameId.substring("minecraft:".length()) : gameId;
		return id.contains(":") ? null : BY_ID.get(id);
	}

	/** The mod's copy of the texts, in the game's language (English for the others). */
	private static synchronized Map<String, String[]> texts() {
		String language = net.minecraft.client.Minecraft.getInstance().options.languageCode.toLowerCase(java.util.Locale.ROOT);
		if (texts == null || !language.equals(textsLanguage)) {
			textsLanguage = language;
			texts = readTexts(language);
			if (texts.isEmpty()) {
				texts = readTexts("en_us");
			}
		}
		return texts;
	}

	private static Map<String, String[]> readTexts(final String language) {
		Map<String, String[]> map = new HashMap<>();
		try (InputStream in = MistyClient.class.getResourceAsStream("/assets/misty/achievements/" + language + ".json")) {
			if (in == null) {
				return map;
			}
			JsonObject object = new JsonParser().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : object.entrySet()) {
				JsonArray pair = e.getValue().getAsJsonArray();
				map.put(e.getKey(), new String[] {pair.get(0).getAsString(), pair.get(1).getAsString()});
			}
		} catch (java.io.IOException | RuntimeException e) {
			MistyClient.LOG.warn("Misty: achievement texts unreadable ({})", language, e);
		}
		return map;
	}

	/** The entries of a tab, in the game's order. */
	public static List<Entry> tab(final String tab) {
		return all().stream().filter(entry -> entry.tab().equals(tab)).toList();
	}

	private static List<Entry> load() {
		List<Entry> list = new ArrayList<>();
		try (InputStream in = MistyClient.class.getResourceAsStream("/assets/misty/achievements.json")) {
			if (in == null) {
				return list;
			}
			JsonArray array = new JsonParser().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonArray();
			for (JsonElement element : array) {
				JsonObject o = element.getAsJsonObject();
				String id = o.get("id").getAsString();
				Entry entry = new Entry(id, id.substring(0, id.indexOf('/')), o.get("icon").getAsString(), o.get("frame").getAsString(),
					o.get("since").getAsString(), o.has("until") ? o.get("until").getAsString() : null, strings(o.get("tags")), o.has("hidden") && o.get("hidden").getAsBoolean(), strings(o.get("aliases")),
					o.has("key") ? o.get("key").getAsString() : null);
				list.add(entry);
				BY_ID.put(id, entry);
				entry.aliases().forEach(alias -> BY_ID.put(alias, entry));
			}
		} catch (java.io.IOException | RuntimeException e) {
			MistyClient.LOG.warn("Misty: achievements list unreadable", e);
		}
		return List.copyOf(list);
	}

	private static List<String> strings(final @Nullable JsonElement element) {
		List<String> list = new ArrayList<>();
		if (element != null && element.isJsonArray()) {
			element.getAsJsonArray().forEach(e -> list.add(e.getAsString()));
		}
		return List.copyOf(list);
	}

	/** Compares two versions ("1.21.11" > "1.21.4", "26.1" > "1.21.11"); what is not a number counts as 0. */
	public static int compare(final String a, final String b) {
		String[] x = a.split("[.\\-+ ]");
		String[] y = b.split("[.\\-+ ]");
		for (int i = 0; i < Math.max(x.length, y.length); i++) {
			int diff = Integer.compare(number(x, i), number(y, i));
			if (diff != 0) {
				return diff;
			}
		}
		return 0;
	}

	private static int number(final String[] parts, final int i) {
		if (i >= parts.length) {
			return 0;
		}
		try {
			return Integer.parseInt(parts[i]);
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
