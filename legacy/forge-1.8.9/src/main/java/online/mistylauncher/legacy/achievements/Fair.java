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
import com.google.gson.JsonPrimitive;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Whether an advancement or achievement was got fairly, before it counts for Mistly: not in
 * creative or spectator, not in peaceful nor in a flat world, no cheat mod, no flying without the
 * right to, and no cheat command that gives what it asks for (the same rules as the Fabric
 * versions').
 *
 * <p>A cheat command only blocks what it could give ({@link Catalog.Entry#tags}): {@code /give} the
 * ones about items, {@code /tp} the ones about places… {@code /achievement give} and
 * {@code /advancement grant} the one given, or all of them. In a world of your own it lasts as long
 * as the world (kept in the config folder), as does having played it in creative; on a server,
 * until you leave it.
 */
public final class Fair {
	/** Why one did not count (misty.achievements.blocked.<name>). */
	public enum Reason {
		CREATIVE, PEACEFUL, FLAT, COMMAND, MOD, FLYING, SERVER;

		public String key() {
			return "misty.achievements.blocked." + this.name().toLowerCase(Locale.ROOT);
		}
	}

	/** Mods made to cheat: with one of them loaded, nothing counts. */
	private static final List<String> CHEAT_MODS = Arrays.asList("wurst", "aristois", "impact", "liquidbounce", "sigma", "huzuni", "wolfram", "kamiblue",
		"lambda", "salhack", "future", "phobos", "3arthh4ck", "rusherhack", "inertia", "meteor-client", "bleachhack", "konas", "pyro", "vape", "raven");
	/** After flying without the right to, nothing counts for this long. */
	private static final long FLIGHT_MS = 60_000;
	/** Blocks everything in this world. */
	private static final String ALL = "*";
	/** The world was played in creative or spectator. */
	private static final String CREATIVE = "creative";

	/** What each cheat command could give. */
	private static final Map<String, String> COMMANDS = new HashMap<String, String>();
	/** On a server, commands a plugin may let anyone use: they count even without being an operator. */
	private static final Set<String> PLUGIN_GIVES = new HashSet<String>(Arrays.asList("give", "i", "item", "more", "enchant", "xp", "exp", "experience",
		"effect", "potion", "summon", "spawnmob", "advancement", "achievement"));

	static {
		for (String command : Arrays.asList("give", "i", "item", "replaceitem", "loot", "clone", "fill", "setblock", "blockdata", "entitydata", "enchant",
			"more", "recipe")) {
			COMMANDS.put(command, "item");
		}
		for (String command : Arrays.asList("summon", "spawnmob", "ride")) {
			COMMANDS.put(command, "mob");
		}
		for (String command : Arrays.asList("tp", "teleport", "spreadplayers", "tppos", "tphere", "tpo")) {
			COMMANDS.put(command, "travel");
		}
		COMMANDS.put("effect", "effect");
		COMMANDS.put("potion", "effect");
		for (String command : Arrays.asList("xp", "exp", "experience")) {
			COMMANDS.put(command, "xp");
		}
		COMMANDS.put("time", "world");
		COMMANDS.put("weather", "world");
	}

	/** What is blocked in each world ("sp:<folder>", "mp:<address>"). */
	private static final Map<String, Set<String>> BLOCKED = new HashMap<String, Set<String>>();
	private static boolean loaded;
	private static Object connection;
	private static long flewAt;
	private static Boolean cheatMod;

	private Fair() {
	}

	/** Each tick: notes creative in a world of your own and flying without the right to. */
	public static void tick() {
		Object now = Game.connection();
		if (now != connection) {
			// a new connection: what was blocked on a server is forgotten
			connection = now;
			Iterator<String> worlds = BLOCKED.keySet().iterator();
			while (worlds.hasNext()) {
				if (worlds.next().startsWith("mp:")) {
					worlds.remove();
				}
			}
			flewAt = 0;
		}
		if (!Game.inWorld()) {
			return;
		}
		boolean creative = Game.creative();
		if (creative && Game.singleplayer()) {
			block(CREATIVE);
		}
		if (Game.flyingWithoutRight() && !creative) {
			flewAt = System.currentTimeMillis();
		}
	}

	/** Why {@code entry}, just got, does not count; null when it does. Game thread. */
	public static Reason why(final Catalog.Entry entry) {
		if (!Game.inWorld()) {
			return Reason.COMMAND;
		}
		if (cheatMod()) {
			return Reason.MOD;
		}
		if (excludedServer(Game.serverAddress())) {
			return Reason.SERVER;
		}
		Set<String> blocked = blocked();
		if (Game.creative() || blocked.contains(CREATIVE)) {
			return Reason.CREATIVE;
		}
		if (Game.peaceful()) {
			return Reason.PEACEFUL;
		}
		if (Game.flat()) {
			return Reason.FLAT;
		}
		if (System.currentTimeMillis() - flewAt < FLIGHT_MS) {
			return Reason.FLYING;
		}
		if (blocked.contains(ALL) || blocked.contains("id:" + entry.id)) {
			return Reason.COMMAND;
		}
		for (String tag : entry.tags) {
			if (blocked.contains(tag)) {
				return Reason.COMMAND;
			}
		}
		return null;
	}

	/** A message the player sent: a command ({@code /give …}) blocks what it could give. */
	public static void chat(final String sent) {
		String command = sent.trim().toLowerCase(Locale.ROOT);
		if (!command.startsWith("/") || !Game.inWorld()) {
			return;
		}
		command(command.substring(1), !Game.singleplayer(), Game.gamemaster());
	}

	private static void command(final String command, final boolean server, final boolean allowed) {
		String[] words = command.trim().split("\\s+");
		if (words.length == 0 || words[0].isEmpty()) {
			return;
		}
		// "minecraft:give", "essentials:give"
		String name = words[0].substring(words[0].indexOf(':') + 1);
		if (!allowed && !(server && PLUGIN_GIVES.contains(name))) {
			return;
		}
		if (name.equals("execute")) {
			// "execute <who> <x> <y> <z> [detect …] <command>": the command it runs, where it starts
			for (int i = 1; i < words.length; i++) {
				if (COMMANDS.containsKey(words[i]) || words[i].equals("advancement") || words[i].equals("achievement")) {
					StringBuilder rest = new StringBuilder();
					for (int j = i; j < words.length; j++) {
						rest.append(words[j]).append(' ');
					}
					command(rest.toString(), server, allowed);
					return;
				}
			}
			return;
		}
		if (name.equals("advancement")) {
			// "advancement grant @s only minecraft:story/mine_diamond": that one; everything, from, until…: all
			if (words.length > 1 && words[1].equals("grant")) {
				Catalog.Entry only = words.length > 4 && words[3].equals("only") ? Catalog.find(words[4]) : null;
				block(only != null ? "id:" + only.id : ALL);
			}
			return;
		}
		if (name.equals("achievement")) {
			// "achievement give achievement.mineWood": that one (and the ones before it); "*": all
			if (words.length > 2 && words[1].equals("give")) {
				Catalog.Entry one = Catalog.find(fromCommand(words[2]));
				block(one != null ? "id:" + one.id : ALL);
			}
			return;
		}
		String tag = COMMANDS.get(name);
		if (tag != null) {
			block(tag);
		}
	}

	/** The command is lower case: "achievement.minewood" → "achievement.mineWood" as the list names it. */
	private static String fromCommand(final String word) {
		for (Catalog.Entry entry : Catalog.all()) {
			if (entry.achievement() && entry.key.toLowerCase(Locale.ROOT).equals(word)) {
				return entry.key;
			}
		}
		return word;
	}

	/** The servers whose achievements do not count (their subdomains too). */
	private static final String[] EXCLUDED_SERVERS = {"hyping.fun"};

	/** On a server whose achievements do not count. */
	private static boolean excludedServer(final String address) {
		if (address == null) {
			return false;
		}
		String host = address.toLowerCase(Locale.ROOT).trim();
		int colon = host.lastIndexOf(':');
		if (colon > 0 && host.substring(colon + 1).matches("[0-9]+")) {
			host = host.substring(0, colon);
		}
		while (host.endsWith(".")) {
			host = host.substring(0, host.length() - 1);
		}
		for (String domain : EXCLUDED_SERVERS) {
			if (host.equals(domain) || host.endsWith("." + domain)) {
				return true;
			}
		}
		return false;
	}

	private static boolean cheatMod() {
		if (cheatMod == null) {
			boolean found = false;
			for (String id : CHEAT_MODS) {
				found |= Game.modLoaded(id);
			}
			cheatMod = found;
		}
		return cheatMod;
	}

	// ── what is blocked, world by world ──

	/** This world: "sp:<its folder>" or "mp:<the server's address>"; null out of a world. */
	private static String world() {
		if (Game.singleplayer()) {
			return "sp:" + Game.worldFolder();
		}
		String server = Game.serverAddress();
		return server == null ? null : "mp:" + server.toLowerCase(Locale.ROOT);
	}

	/** Where the player is, for the list: "solo:<world name>", the server's address, or "solo". */
	public static String place() {
		if (Game.singleplayer()) {
			return "solo:" + Game.worldName();
		}
		String server = Game.serverAddress();
		return server == null ? "solo" : server.toLowerCase(Locale.ROOT);
	}

	private static Set<String> blocked() {
		load();
		String world = world();
		Set<String> what = world == null ? null : BLOCKED.get(world);
		return what == null ? new HashSet<String>() : what;
	}

	private static void block(final String what) {
		load();
		String world = world();
		if (world == null) {
			return;
		}
		Set<String> set = BLOCKED.get(world);
		if (set == null) {
			set = new HashSet<String>();
			BLOCKED.put(world, set);
		}
		if (set.add(what) && world.startsWith("sp:")) {
			save();
		}
	}

	private static File file() {
		return new File(Game.configDir(), "mistly-achievements-blocked.json");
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
			for (Map.Entry<String, JsonElement> world : saved.entrySet()) {
				Set<String> what = new HashSet<String>();
				for (JsonElement e : world.getValue().getAsJsonArray()) {
					what.add(e.getAsString());
				}
				BLOCKED.put(world.getKey(), what);
			}
		} catch (IOException e) {
			Game.warn("blocked achievements unreadable", e);
		} catch (RuntimeException e) {
			Game.warn("blocked achievements unreadable", e);
		}
	}

	private static void save() {
		JsonObject saved = new JsonObject();
		for (Map.Entry<String, Set<String>> world : BLOCKED.entrySet()) {
			if (world.getKey().startsWith("sp:")) {
				JsonArray list = new JsonArray();
				for (String what : world.getValue()) {
					list.add(new JsonPrimitive(what));
				}
				saved.add(world.getKey(), list);
			}
		}
		try {
			File file = file();
			File temporary = new File(file.getPath() + ".tmp");
			Files.write(temporary.toPath(), saved.toString().getBytes(StandardCharsets.UTF_8));
			Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			Game.warn("blocked achievements not saved", e);
		} catch (RuntimeException e) {
			Game.warn("blocked achievements not saved", e);
		}
	}
}
