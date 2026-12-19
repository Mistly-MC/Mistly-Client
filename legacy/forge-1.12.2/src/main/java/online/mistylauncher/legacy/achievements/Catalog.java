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

package online.mistylauncher.legacy.achievements;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every Minecraft advancement (1.12 and later) and every achievement (1.7 to 1.11) of the versions
 * Mistly Client runs on (assets/misty/achievements.json, the same file as the Fabric versions'):
 * the same list in every version, so one got in 1.8.9 shows in 26.3 too. Each has the versions it
 * exists in and what a cheat command could give for it ("item", "mob", "travel", "effect", "xp",
 * "world"). Their texts are the game's where it has them, else the copy in
 * assets/misty/achievements/<language>.json.
 */
public final class Catalog {
	/** The tabs of the advancements, as the game's screen has them. */
	public static final List<String> TABS = Collections.unmodifiableList(Arrays.asList("story", "nether", "end", "adventure", "husbandry"));
	/** The tab of the achievements of 1.7 to 1.11 (ids "achievement/…"). */
	public static final String ACHIEVEMENTS = "achievement";

	/** One advancement or achievement ({@code story/mine_stone}, {@code achievement/open_inventory}). */
	public static final class Entry {
		public final String id;
		public final String tab;
		public final String icon;
		/** The item of the icon in the versions before the names of 1.13 ("log", "skull:1"), when it differs. */
		public final String oldIcon;
		public final String frame;
		public final String since;
		/** The last version that has it, when the game dropped it (null: still there). */
		public final String until;
		public final List<String> tags;
		public final boolean hidden;
		final List<String> aliases;
		/** Its text's key when it is not named after its id. */
		final String key;

		Entry(final String id, final String icon, final String oldIcon, final String frame, final String since, final String until, final List<String> tags,
			final boolean hidden, final List<String> aliases, final String key) {
			this.id = id;
			this.tab = id.substring(0, id.indexOf('/'));
			this.icon = icon;
			this.oldIcon = oldIcon;
			this.frame = frame;
			this.since = since;
			this.until = until;
			this.tags = tags;
			this.hidden = hidden;
			this.aliases = aliases;
			this.key = key;
		}

		/** Its name: the game's own text, or the mod's copy where the game does not have it. */
		public String title() {
			return this.text(true);
		}

		public String description() {
			return this.text(false);
		}

		private String text(final boolean title) {
			String own;
			if (this.achievement()) {
				own = this.key + (title ? "" : ".desc");
			} else {
				own = (this.key != null ? this.key : "advancements." + this.id.replace('/', '.')) + (title ? ".title" : ".description");
			}
			if (this.here() && Game.hasKey(own)) {
				return Game.translate(own);
			}
			String[] copy = texts().get(this.id);
			return copy == null ? this.id : copy[title ? 0 : 1];
		}

		/** Whether it exists in the version being played. */
		public boolean here() {
			return compare(Game.VERSION, this.since) >= 0 && !this.gone();
		}

		/** Gone from the version being played (the game dropped it before). */
		public boolean gone() {
			return this.until != null && compare(Game.VERSION, this.until + ".99") > 0;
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

	private static List<Entry> entries;
	private static final Map<String, Entry> BY_ID = new HashMap<String, Entry>();
	private static Map<String, String[]> texts;
	private static String textsLanguage = "";

	private Catalog() {
	}

	public static synchronized List<Entry> all() {
		if (entries == null) {
			entries = load();
		}
		return entries;
	}

	/**
	 * The entry of a game id: an advancement ("minecraft:story/mine_stone") or an achievement
	 * ("achievement.mineWood"); null when not in the list.
	 */
	public static synchronized Entry find(final String gameId) {
		all();
		String id = gameId.startsWith("minecraft:") ? gameId.substring("minecraft:".length()) : gameId;
		return id.contains(":") ? null : BY_ID.get(id);
	}

	/** The entries of a tab, in the game's order. */
	public static List<Entry> tab(final String tab) {
		List<Entry> list = new ArrayList<Entry>();
		for (Entry entry : all()) {
			if (entry.tab.equals(tab)) {
				list.add(entry);
			}
		}
		return list;
	}

	private static List<Entry> load() {
		List<Entry> list = new ArrayList<Entry>();
		try {
			byte[] bytes = read("/assets/misty/achievements.json");
			if (bytes == null) {
				return list;
			}
			JsonArray array = new JsonParser().parse(new String(bytes, StandardCharsets.UTF_8)).getAsJsonArray();
			for (JsonElement element : array) {
				JsonObject o = element.getAsJsonObject();
				Entry entry = new Entry(o.get("id").getAsString(), o.get("icon").getAsString(), string(o, "oldIcon"), o.get("frame").getAsString(),
					o.get("since").getAsString(), string(o, "until"), strings(o.get("tags")), o.has("hidden") && o.get("hidden").getAsBoolean(),
					strings(o.get("aliases")), string(o, "key"));
				list.add(entry);
				BY_ID.put(entry.id, entry);
				for (String alias : entry.aliases) {
					BY_ID.put(alias, entry);
				}
				if (entry.achievement()) {
					// as the game of 1.7 to 1.11 names them
					BY_ID.put(entry.key, entry);
				}
			}
		} catch (IOException e) {
			Game.warn("achievements list unreadable", e);
		} catch (RuntimeException e) {
			Game.warn("achievements list unreadable", e);
		}
		return Collections.unmodifiableList(list);
	}

	/** The mod's copy of the texts, in the game's language (English for the others). */
	private static synchronized Map<String, String[]> texts() {
		String language = Game.language();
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
		Map<String, String[]> map = new HashMap<String, String[]>();
		try {
			byte[] bytes = read("/assets/misty/achievements/" + language + ".json");
			if (bytes == null) {
				return map;
			}
			JsonObject object = new JsonParser().parse(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : object.entrySet()) {
				JsonArray pair = e.getValue().getAsJsonArray();
				map.put(e.getKey(), new String[] {pair.get(0).getAsString(), pair.get(1).getAsString()});
			}
		} catch (IOException e) {
			Game.warn("achievement texts unreadable", e);
		} catch (RuntimeException e) {
			Game.warn("achievement texts unreadable", e);
		}
		return map;
	}

	private static byte[] read(final String path) throws IOException {
		InputStream in = Catalog.class.getResourceAsStream(path);
		if (in == null) {
			return null;
		}
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int n;
			while ((n = in.read(buffer)) > 0) {
				out.write(buffer, 0, n);
			}
			return out.toByteArray();
		} finally {
			in.close();
		}
	}

	private static String string(final JsonObject o, final String name) {
		return o.has(name) ? o.get(name).getAsString() : null;
	}

	private static List<String> strings(final JsonElement element) {
		List<String> list = new ArrayList<String>();
		if (element != null && element.isJsonArray()) {
			for (JsonElement e : element.getAsJsonArray()) {
				list.add(e.getAsString());
			}
		}
		return Collections.unmodifiableList(list);
	}

	/** Compares two versions ("1.12.2" > "1.8.9", "26.1" > "1.21.11"); what is not a number counts as 0. */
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
