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
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import online.mistylauncher.legacy.net.MistyNetwork;

/**
 * The advancements and achievements got with Mistly, in every version: kept by the Mistly site for
 * the account ({@code /api/client/achievements}), so one got in 1.8.9 is got in 26.3 too.
 *
 * <p>Only those got from now on count, and only fairly ({@link Fair}). One got while the site
 * can't be reached waits in {@code misty-achievements.json} (the same file as the Fabric versions',
 * next to the launcher) until it can; that file also keeps the last list the site gave.
 */
public final class Achievements {
	/** Where and when one was got: a version, its date (seconds), "solo:<world>" or a server. */
	public static final class Got {
		public final String version;
		public final long date;
		public final String place;

		Got(final String version, final long date, final String place) {
			this.version = version;
			this.date = date;
			this.place = place;
		}
	}

	/** Got, not sent to the site yet. */
	private static final class Waiting {
		final String account;
		final String id;
		final String version;
		final String place;
		final long date;

		Waiting(final String account, final String id, final String version, final String place, final long date) {
			this.account = account;
			this.id = id;
			this.version = version;
			this.place = place;
			this.date = date;
		}
	}

	/** What the site gave last, account by account (uuid → id → where it was got). */
	private static final Map<String, Map<String, List<Got>>> KNOWN = new HashMap<String, Map<String, List<Got>>>();
	private static final List<Waiting> WAITING = new ArrayList<Waiting>();
	private static boolean loaded;
	/** Whether the site answered since the game started (the list is the account's, not a copy). */
	private static volatile boolean synced;
	private static volatile int changes;

	private Achievements() {
	}

	/** One the game says you just got (game thread, from the mixins): its id as the game names it. */
	public static void earned(final String gameId) {
		Catalog.Entry entry = Catalog.find(gameId);
		String account = Game.account();
		if (entry == null || account == null) {
			return;
		}
		Fair.Reason reason = Fair.why(entry);
		if (reason != null) {
			Game.info("advancement " + entry.id + " not counted (" + reason + ")");
			Game.notice("misty.achievements.notCounted", reason.key());
			return;
		}
		synchronized (Achievements.class) {
			load();
			if (has(KNOWN.get(account), entry.id, Game.VERSION)) {
				return;
			}
			for (Waiting w : WAITING) {
				if (w.account.equals(account) && w.id.equals(entry.id) && w.version.equals(Game.VERSION)) {
					return;
				}
			}
			WAITING.add(new Waiting(account, entry.id, Game.VERSION, Fair.place(), System.currentTimeMillis() / 1000));
			changes++;
			save();
		}
		MistyNetwork.refreshAchievements();
	}

	private static boolean has(final Map<String, List<Got>> mine, final String id, final String version) {
		List<Got> got = mine == null ? null : mine.get(id);
		if (got != null) {
			for (Got g : got) {
				if (g.version.equals(version)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Each one got by the account playing, with where (what waits for the site included). */
	public static synchronized Map<String, List<Got>> mine() {
		load();
		String account = Game.account();
		Map<String, List<Got>> all = new HashMap<String, List<Got>>();
		Map<String, List<Got>> known = KNOWN.get(account);
		if (known != null) {
			for (Map.Entry<String, List<Got>> e : known.entrySet()) {
				all.put(e.getKey(), new ArrayList<Got>(e.getValue()));
			}
		}
		for (Waiting w : WAITING) {
			if (w.account.equals(account) && !has(all, w.id, w.version)) {
				List<Got> got = all.get(w.id);
				if (got == null) {
					got = new ArrayList<Got>();
					all.put(w.id, got);
				}
				got.add(new Got(w.version, w.date, w.place));
			}
		}
		return all;
	}

	/** How many wait to be sent, for this account. */
	public static synchronized int waiting(final String account) {
		load();
		int n = 0;
		for (Waiting w : WAITING) {
			if (w.account.equals(account)) {
				n++;
			}
		}
		return n;
	}

	public static boolean synced() {
		return synced;
	}

	/** Goes up when one is got or when the site answered: an open grid then shows them again. */
	public static int changes() {
		return changes;
	}

	// ── the site (from the network thread of MistyNetwork) ──

	/** The body of {@code POST /achievements} for what waits for this account (at most 200), null when nothing does. */
	public static synchronized JsonObject toSend(final String account) {
		load();
		JsonArray unlocked = new JsonArray();
		for (Waiting w : WAITING) {
			if (w.account.equals(account) && unlocked.size() < 200) {
				JsonObject got = new JsonObject();
				got.addProperty("id", "minecraft:" + w.id);
				got.addProperty("version", w.version);
				got.addProperty("place", w.place);
				unlocked.add(got);
			}
		}
		if (unlocked.size() == 0) {
			return null;
		}
		JsonObject body = new JsonObject();
		body.add("unlocked", unlocked);
		return body;
	}

	/** The site's answer ({@code { "achievements": { id: [{ version, date, place }] } }}): what was sent is no longer waiting. */
	public static synchronized void answered(final String account, final String answer, final boolean sent) {
		load();
		Map<String, List<Got>> mine = new HashMap<String, List<Got>>();
		JsonElement list = new JsonParser().parse(answer).getAsJsonObject().get("achievements");
		if (list != null && list.isJsonObject()) {
			for (Map.Entry<String, JsonElement> entry : list.getAsJsonObject().entrySet()) {
				Catalog.Entry known = Catalog.find(entry.getKey());
				if (known == null || !entry.getValue().isJsonArray()) {
					continue;
				}
				List<Got> got = mine.get(known.id);
				if (got == null) {
					got = new ArrayList<Got>();
					mine.put(known.id, got);
				}
				for (JsonElement element : entry.getValue().getAsJsonArray()) {
					JsonObject o = element.getAsJsonObject();
					got.add(new Got(o.get("version").getAsString(), o.get("date").getAsLong(), o.has("place") ? o.get("place").getAsString() : "solo"));
				}
			}
		}
		KNOWN.put(account, mine);
		if (sent) {
			// sent and kept by the site: the site's list has them now
			Iterator<Waiting> waiting = WAITING.iterator();
			while (waiting.hasNext()) {
				Waiting w = waiting.next();
				if (w.account.equals(account) && has(mine, w.id, w.version)) {
					waiting.remove();
				}
			}
		}
		synced = true;
		changes++;
		save();
	}

	// ── misty-achievements.json ──

	private static File file() {
		String dir = System.getProperty("misty.launcher.dir");
		File folder = dir == null || dir.trim().isEmpty() ? Game.configDir() : new File(dir);
		return new File(folder, "misty-achievements.json");
	}

	private static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			File file = file();
			if (!file.isFile()) {
				return;
			}
			JsonObject saved = new JsonParser().parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)).getAsJsonObject();
			if (saved.has("known")) {
				for (Map.Entry<String, JsonElement> account : saved.getAsJsonObject("known").entrySet()) {
					Map<String, List<Got>> mine = new HashMap<String, List<Got>>();
					for (Map.Entry<String, JsonElement> entry : account.getValue().getAsJsonObject().entrySet()) {
						List<Got> got = new ArrayList<Got>();
						for (JsonElement element : entry.getValue().getAsJsonArray()) {
							JsonObject o = element.getAsJsonObject();
							got.add(new Got(o.get("version").getAsString(), o.get("date").getAsLong(), o.get("place").getAsString()));
						}
						mine.put(entry.getKey(), got);
					}
					KNOWN.put(account.getKey(), mine);
				}
			}
			if (saved.has("waiting")) {
				for (JsonElement element : saved.getAsJsonArray("waiting")) {
					JsonObject o = element.getAsJsonObject();
					WAITING.add(new Waiting(o.get("account").getAsString(), o.get("id").getAsString(), o.get("version").getAsString(),
						o.get("place").getAsString(), o.get("date").getAsLong()));
				}
			}
		} catch (IOException e) {
			Game.warn("achievements file unreadable", e);
		} catch (RuntimeException e) {
			Game.warn("achievements file unreadable", e);
		}
	}

	private static void save() {
		JsonObject saved = new JsonObject();
		JsonObject known = new JsonObject();
		for (Map.Entry<String, Map<String, List<Got>>> account : KNOWN.entrySet()) {
			JsonObject list = new JsonObject();
			for (Map.Entry<String, List<Got>> entry : account.getValue().entrySet()) {
				JsonArray versions = new JsonArray();
				for (Got g : entry.getValue()) {
					JsonObject o = new JsonObject();
					o.addProperty("version", g.version);
					o.addProperty("date", g.date);
					o.addProperty("place", g.place);
					versions.add(o);
				}
				list.add(entry.getKey(), versions);
			}
			known.add(account.getKey(), list);
		}
		saved.add("known", known);
		JsonArray waiting = new JsonArray();
		for (Waiting w : WAITING) {
			JsonObject o = new JsonObject();
			o.addProperty("account", w.account);
			o.addProperty("id", w.id);
			o.addProperty("version", w.version);
			o.addProperty("place", w.place);
			o.addProperty("date", w.date);
			waiting.add(o);
		}
		saved.add("waiting", waiting);
		try {
			File file = file();
			file.getParentFile().mkdirs();
			File temporary = new File(file.getPath() + ".tmp");
			Files.write(temporary.toPath(), saved.toString().getBytes(StandardCharsets.UTF_8));
			Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			Game.warn("achievements not saved", e);
		} catch (RuntimeException e) {
			Game.warn("achievements not saved", e);
		}
	}
}
