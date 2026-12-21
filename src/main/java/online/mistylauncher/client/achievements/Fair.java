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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.Difficulty;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.mixin.ClientLevelDataAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Whether an advancement was got fairly, before it counts for Mistly: not in creative or
 * spectator, not in peaceful nor in a flat world, no cheat mod, no flying without the right to,
 * and no cheat command that gives what it asks for.
 *
 * <p>A cheat command only blocks the advancements it could give ({@link Catalog.Entry#tags()}):
 * {@code /give} the ones about items, {@code /tp} the ones about places… {@code /advancement grant}
 * the one granted, or all of them. In a world of your own it lasts as long as the world (kept in
 * the config folder), as does having played it in creative; on a server, until you leave it.
 */
public final class Fair {
	/** Why an advancement did not count (misty.achievements.blocked.<name>). */
	public enum Reason {
		CREATIVE, PEACEFUL, FLAT, COMMAND, MOD, FLYING, SERVER;

		public String key() {
			return "misty.achievements.blocked." + this.name().toLowerCase(Locale.ROOT);
		}
	}

	/** Mods made to cheat: with one of them loaded, nothing counts. */
	private static final List<String> CHEAT_MODS = List.of("meteor-client", "wurst", "aristois", "bleachhack", "liquidbounce", "inertia",
		"thunderhack", "rusherhack", "impact", "kamiblue", "lambda", "salhack", "coffeeclient", "wolfram", "boze", "prestige", "doomsday",
		"futureclient", "phobos", "3arthh4ck", "nhack", "mio");
	/** Servers whose advancements do not count (anyone can be given anything there): the domain and its subdomains. */
	private static final List<String> EXCLUDED_SERVERS = List.of("hyping.fun");
	/** After flying without the right to, nothing counts for this long. */
	private static final long FLIGHT_MS = 60_000;
	/** Blocks everything in this world. */
	private static final String ALL = "*";
	/** The world was played in creative or spectator. */
	private static final String CREATIVE = "creative";

	/** What each cheat command could give. */
	private static final Map<String, String> COMMANDS = new HashMap<>();
	/** On a server, commands a plugin may let anyone use: they count even without being an operator. */
	private static final Set<String> PLUGIN_GIVES = Set.of("give", "i", "item", "more", "enchant", "xp", "exp", "experience", "effect", "potion",
		"summon", "spawnmob", "advancement");

	static {
		for (String command : List.of("give", "i", "item", "replaceitem", "loot", "clone", "fill", "setblock", "data", "enchant", "more", "recipe")) {
			COMMANDS.put(command, "item");
		}
		for (String command : List.of("summon", "spawnmob", "ride", "damage", "attribute")) {
			COMMANDS.put(command, "mob");
		}
		for (String command : List.of("tp", "teleport", "spreadplayers", "tppos", "tphere", "tpo", "rotate")) {
			COMMANDS.put(command, "travel");
		}
		COMMANDS.put("effect", "effect");
		COMMANDS.put("potion", "effect");
		for (String command : List.of("xp", "exp", "experience")) {
			COMMANDS.put(command, "xp");
		}
		COMMANDS.put("time", "world");
		COMMANDS.put("weather", "world");
	}

	/** What is blocked in each world ("sp:<folder>", "mp:<address>"). */
	private static final Map<String, Set<String>> BLOCKED = new HashMap<>();
	private static boolean loaded;
	private static @Nullable Object connection;
	private static long flewAt;
	private static @Nullable Boolean cheatMod;

	private Fair() {
	}

	/** Each tick: notes creative in a world of your own and flying without the right to. */
	public static void tick(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		Object now = minecraft.getConnection();
		if (now != connection) {
			// a new connection: what was blocked on a server is forgotten
			connection = now;
			BLOCKED.keySet().removeIf(key -> key.startsWith("mp:"));
			flewAt = 0;
		}
		if (player == null || minecraft.level == null) {
			return;
		}
		boolean creative = player.isCreative() || player.isSpectator();
		if (creative && minecraft.getSingleplayerServer() != null) {
			block(CREATIVE);
		}
		//? if >=1.17 {
		net.minecraft.world.entity.player.Abilities abilities = player.getAbilities();
		//?} else {
		/*net.minecraft.world.entity.player.Abilities abilities = player.abilities;
		*///?}
		if (abilities.flying && !abilities.mayfly && !creative) {
			flewAt = System.currentTimeMillis();
		}
	}

	/** Why {@code entry}, just got, does not count; null when it does. Game thread. */
	public static @Nullable Reason why(final Catalog.Entry entry) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.level == null) {
			return Reason.COMMAND;
		}
		if (cheatMod()) {
			return Reason.MOD;
		}
		if (excludedServer(minecraft.getCurrentServer())) {
			return Reason.SERVER;
		}
		Set<String> blocked = blocked();
		if (player.isCreative() || player.isSpectator() || blocked.contains(CREATIVE)) {
			return Reason.CREATIVE;
		}
		if (minecraft.level.getDifficulty() == Difficulty.PEACEFUL) {
			return Reason.PEACEFUL;
		}
		if (((ClientLevelDataAccessor)minecraft.level.getLevelData()).misty$flat()) {
			return Reason.FLAT;
		}
		if (System.currentTimeMillis() - flewAt < FLIGHT_MS) {
			return Reason.FLYING;
		}
		if (blocked.contains(ALL) || blocked.contains("id:" + entry.id()) || entry.tags().stream().anyMatch(blocked::contains)) {
			return Reason.COMMAND;
		}
		return null;
	}

	/** A command the player sent ({@code /give …}, without the slash or with it). */
	public static void command(final String sent) {
		String command = sent.strip().toLowerCase(Locale.ROOT);
		if (command.startsWith("/")) {
			command = command.substring(1);
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		boolean server = minecraft.getSingleplayerServer() == null;
		boolean allowed = gamemaster(minecraft.player);
		command(command, server, allowed);
	}

	private static void command(final String command, final boolean server, final boolean allowed) {
		String[] words = command.split("\\s+");
		if (words.length == 0 || words[0].isEmpty()) {
			return;
		}
		// "minecraft:give", "essentials:give"
		String name = words[0].substring(words[0].indexOf(':') + 1);
		if (!allowed && !(server && PLUGIN_GIVES.contains(name))) {
			return;
		}
		if (name.equals("execute")) {
			// another dimension, then the command it runs
			if (command.contains(" in ")) {
				block("travel");
			}
			int run = command.indexOf(" run ");
			if (run >= 0) {
				command(command.substring(run + 5).strip(), server, allowed);
			}
			return;
		}
		if (name.equals("advancement")) {
			// "advancement grant @s only minecraft:story/mine_diamond": that one; everything, from, until…: all
			if (words.length > 1 && words[1].equals("grant")) {
				Catalog.Entry only = words.length > 4 && words[3].equals("only") ? Catalog.find(words[4]) : null;
				block(only != null ? "id:" + only.id() : ALL);
			}
			return;
		}
		String tag = COMMANDS.get(name);
		if (tag != null) {
			block(tag);
		}
	}

	/** Allowed to use the game's cheat commands (an operator, or cheats on in a world of your own). */
	private static boolean gamemaster(final LocalPlayer player) {
		//? if >=1.21.11 {
		return player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
		//?} else {
		/*return player.hasPermissions(2);
		*///?}
	}

	private static boolean cheatMod() {
		if (cheatMod == null) {
			cheatMod = CHEAT_MODS.stream().anyMatch(id -> FabricLoader.getInstance().isModLoaded(id));
		}
		return cheatMod;
	}

	/** On a server whose advancements do not count. */
	private static boolean excludedServer(final @Nullable ServerData server) {
		if (server == null || minecraft().getSingleplayerServer() != null) {
			return false;
		}
		String host = server.ip.toLowerCase(Locale.ROOT).trim();
		int colon = host.lastIndexOf(':');
		if (colon > 0 && host.substring(colon + 1).chars().allMatch(Character::isDigit)) {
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

	private static Minecraft minecraft() {
		return Minecraft.getInstance();
	}

	// ── what is blocked, world by world ──

	/** This world: "sp:<its folder>" or "mp:<the server's address>"; null out of a world. */
	private static @Nullable String world() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getSingleplayerServer() != null) {
			Path folder = minecraft.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
			return "sp:" + (folder.getFileName() == null ? "" : folder.getFileName().toString());
		}
		ServerData server = minecraft.getCurrentServer();
		return server == null ? null : "mp:" + server.ip.toLowerCase(Locale.ROOT);
	}

	/** Where the player is, for the list: "solo:<world name>", the server's address, or "solo". */
	public static String place() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getSingleplayerServer() != null) {
			return "solo:" + minecraft.getSingleplayerServer().getWorldData().getLevelName();
		}
		ServerData server = minecraft.getCurrentServer();
		return server == null ? "solo" : server.ip.toLowerCase(Locale.ROOT);
	}

	private static Set<String> blocked() {
		load();
		String world = world();
		return world == null ? Set.of() : BLOCKED.getOrDefault(world, Set.of());
	}

	private static void block(final String what) {
		load();
		String world = world();
		if (world != null && BLOCKED.computeIfAbsent(world, key -> new HashSet<>()).add(what) && world.startsWith("sp:")) {
			save();
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("mistly-achievements-blocked.json");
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
			JsonObject saved = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> world : saved.entrySet()) {
				Set<String> what = new HashSet<>();
				world.getValue().getAsJsonArray().forEach(e -> what.add(e.getAsString()));
				BLOCKED.put(world.getKey(), what);
			}
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Misty: blocked achievements unreadable", e);
		}
	}

	private static void save() {
		JsonObject saved = new JsonObject();
		BLOCKED.forEach((world, what) -> {
			if (world.startsWith("sp:")) {
				JsonArray list = new JsonArray();
				what.forEach(list::add);
				saved.add(world, list);
			}
		});
		try {
			Path file = file();
			Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(temporary, saved.toString(), StandardCharsets.UTF_8);
			Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException | RuntimeException e) {
			MistyClient.LOG.debug("Misty: blocked achievements not saved", e);
		}
	}
}
