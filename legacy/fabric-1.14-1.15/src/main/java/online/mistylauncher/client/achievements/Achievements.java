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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import net.minecraft.client.gui.components.toasts.SystemToast;
import online.mistylauncher.client.net.MistyNetwork;
import org.jspecify.annotations.Nullable;

/**
 * The Minecraft advancements got with Mistly, in every version: kept by the Mistly site for the
 * account ({@code /api/client/achievements}), so one got in 1.20.6 is got in 26.3 too.
 *
 * <p>Only those got from now on count, and only fairly ({@link Fair}). One got while the site
 * can't be reached waits in {@code misty-achievements.json} (next to the launcher, so every
 * instance shares it) until it can; that file also keeps the last list the site gave, to show it
 * without the network.
 */
public final class Achievements {
	/** Where and when an advancement was got: a version, its date (seconds), "solo:<world>" or a server. */
	public record Got(String version, long date, String place) {
	}

	/** Got, not sent to the site yet. */
	private record Waiting(String account, String id, String version, String place, long date) {
	}

	/** What the site gave last, account by account (uuid → advancement → where it was got). */
	private static final Map<String, Map<String, List<Got>>> KNOWN = new HashMap<>();
	private static final List<Waiting> WAITING = new ArrayList<>();
	private static boolean loaded;
	/** Whether the site answered since the game started (the list is the account's, not a copy). */
	private static volatile boolean synced;
	/** How many times the lists changed: what shows them makes its own again when it does. */
	private static volatile int changes;

	private Achievements() {
	}

	/** An advancement the server says you just got (game thread, from ClientAdvancementsMixin). */
	public static void earned(final String gameId) {
		Catalog.Entry entry = Catalog.find(gameId);
		UUID self = Minecraft.getInstance().getUser().getGameProfile().getId();
		if (entry == null || self == null) {
			return;
		}
		Fair.Reason reason = Fair.why(entry);
		if (reason != null) {
			MistyClient.LOG.info("Misty: advancement {} not counted ({})", entry.id(), reason);
			toast(new net.minecraft.network.chat.TranslatableComponent("misty.achievements.notCounted"), new net.minecraft.network.chat.TranslatableComponent(reason.key()));
			return;
		}
		String version = Versions.minecraftVersion();
		String account = self.toString();
		synchronized (Achievements.class) {
			load();
			boolean known = KNOWN.getOrDefault(account, Map.of()).getOrDefault(entry.id(), List.of()).stream().anyMatch(got -> got.version().equals(version));
			boolean waiting = WAITING.stream().anyMatch(w -> w.account().equals(account) && w.id().equals(entry.id()) && w.version().equals(version));
			if (known || waiting) {
				return;
			}
			WAITING.add(new Waiting(account, entry.id(), version, Fair.place(), System.currentTimeMillis() / 1000));
			save();
		}
		MistyNetwork.refreshAchievements();
	}

	private static void toast(final Component title, final Component message) {
		SystemToast.addOrUpdate(Minecraft.getInstance().getToasts(), SystemToast.SystemToastIds.NARRATOR_TOGGLE, title, message);
	}

	/** Each advancement got by the account playing, with where (what waits for the site included). */
	public static synchronized Map<String, List<Got>> mine() {
		load();
		UUID self = Minecraft.getInstance().getUser().getGameProfile().getId();
		String account = self == null ? "" : self.toString();
		Map<String, List<Got>> all = new HashMap<>();
		KNOWN.getOrDefault(account, Map.of()).forEach((id, got) -> all.put(id, new ArrayList<>(got)));
		for (Waiting w : WAITING) {
			if (w.account().equals(account)) {
				List<Got> got = all.computeIfAbsent(w.id(), key -> new ArrayList<>());
				if (got.stream().noneMatch(g -> g.version().equals(w.version()))) {
					got.add(new Got(w.version(), w.date(), w.place()));
				}
			}
		}
		return all;
	}

	/** How many wait to be sent, for this account. */
	public static synchronized int waiting(final String account) {
		load();
		return (int)WAITING.stream().filter(w -> w.account().equals(account)).count();
	}

	public static boolean synced() {
		return synced;
	}

	public static int changes() {
		return changes;
	}

	// ── the site (from the network thread of MistyNetwork) ──

	/** The body of {@code POST /achievements} for what waits for this account (at most 200), null when nothing does. */
	public static synchronized @Nullable JsonObject toSend(final String account) {
		load();
		JsonArray unlocked = new JsonArray();
		for (Waiting w : WAITING) {
			if (w.account().equals(account) && unlocked.size() < 200) {
				JsonObject got = new JsonObject();
				got.addProperty("id", "minecraft:" + w.id());
				got.addProperty("version", w.version());
				got.addProperty("place", w.place());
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
	public static synchronized void answered(final String account, final JsonObject answer, final @Nullable JsonObject sent) {
		load();
		Map<String, List<Got>> mine = new HashMap<>();
		JsonElement list = answer.get("achievements");
		if (list != null && list.isJsonObject()) {
			for (Map.Entry<String, JsonElement> entry : list.getAsJsonObject().entrySet()) {
				Catalog.Entry known = Catalog.find(entry.getKey());
				if (known == null || !entry.getValue().isJsonArray()) {
					continue;
				}
				List<Got> got = new ArrayList<>();
				for (JsonElement element : entry.getValue().getAsJsonArray()) {
					JsonObject o = element.getAsJsonObject();
					got.add(new Got(o.get("version").getAsString(), o.get("date").getAsLong(), o.has("place") ? o.get("place").getAsString() : "solo"));
				}
				mine.computeIfAbsent(known.id(), key -> new ArrayList<>()).addAll(got);
			}
		}
		KNOWN.put(account, mine);
		if (sent != null) {
			// sent and kept by the site: the site's list has them now
			WAITING.removeIf(w -> w.account().equals(account) && mine.getOrDefault(w.id(), List.of()).stream().anyMatch(g -> g.version().equals(w.version())));
		}
		synced = true;
		save();
	}

	// ── misty-achievements.json ──

	private static Path file() {
		String dir = System.getProperty("misty.launcher.dir");
		Path folder = dir == null || dir.isBlank() ? FabricLoader.getInstance().getConfigDir() : Path.of(dir);
		return folder.resolve("misty-achievements.json");
	}

	private static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		try {
			Path file = file();
			if (!Files.isRegularFile(file)) {
				return;
			}
			JsonObject saved = new JsonParser().parse(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			if (saved.has("known")) {
				for (Map.Entry<String, JsonElement> account : saved.getAsJsonObject("known").entrySet()) {
					Map<String, List<Got>> mine = new HashMap<>();
					for (Map.Entry<String, JsonElement> entry : account.getValue().getAsJsonObject().entrySet()) {
						List<Got> got = new ArrayList<>();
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
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.warn("Misty: achievements file unreadable", e);
		}
	}

	private static void save() {
		changes++;
		JsonObject saved = new JsonObject();
		JsonObject known = new JsonObject();
		KNOWN.forEach((account, mine) -> {
			JsonObject list = new JsonObject();
			mine.forEach((id, got) -> {
				JsonArray versions = new JsonArray();
				for (Got g : got) {
					JsonObject o = new JsonObject();
					o.addProperty("version", g.version());
					o.addProperty("date", g.date());
					o.addProperty("place", g.place());
					versions.add(o);
				}
				list.add(id, versions);
			});
			known.add(account, list);
		});
		saved.add("known", known);
		JsonArray waiting = new JsonArray();
		for (Waiting w : WAITING) {
			JsonObject o = new JsonObject();
			o.addProperty("account", w.account());
			o.addProperty("id", w.id());
			o.addProperty("version", w.version());
			o.addProperty("place", w.place());
			o.addProperty("date", w.date());
			waiting.add(o);
		}
		saved.add("waiting", waiting);
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(temporary, saved.toString(), StandardCharsets.UTF_8);
			Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.warn("Misty: achievements not saved", e);
		}
	}
}
