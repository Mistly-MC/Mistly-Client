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

package online.mistylauncher.client.features;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import online.mistylauncher.client.MistyClient;

/**
 * Auto GG on CubeCraft: "gg" in the chat once a game ends, in every mode but FFA, Parkour and
 * SkyBlock (they never end). Read in real CubeCraft logs, a game's end shows in four ways, not
 * all of them every time (in a party the leader often takes the group to the next game before the
 * end box), so any of them counts, once per game:
 * <ul>
 * <li>the end box: "Thank you for playing BedWars" (in English whatever the language);</li>
 * <li>the summary each player gets: a dashed line, then "● Vous avez atteint la 8e place.",
 * "● Durée du jeu: …" (BedWars has no place line, so any "●" line right after the dashes);</li>
 * <li>the player's own elimination: "You has been eliminated!";</li>
 * <li>the winners: "Light Blue won the game!" (and titles like "VICTORY" on other servers' wording).</li>
 * </ul>
 * A game's introduction tells how to win ("Survive from the snowmen to win the game!" in Snowman
 * Survival): "to win the game" is not a win, and in the first seconds of a game those loose
 * words do not count.
 * What set it off goes to the log ("Auto GG: …").
 *
 * <p>On Hypixel, BedwarsPractice, PvP Land, Minemen and Mineplex, the end of a game is found by the
 * lines of AutoGG (https://github.com/ModLabsCC/AutoGG, MIT License, Copyright (c) 2024 ModLabs):
 * a server line that contains one of them. The message said is the player's ("gg" at first; with
 * "|", one of them at random).
 */
public final class AutoGG {
	private static final Pattern THANKS = Pattern.compile("(?i)^(?:thank you|thanks) for playing\\s+(.+?)$");
	/** The dashed line that opens the summary. */
	private static final Pattern DASHES = Pattern.compile("^-{10,}");
	/** Other system chat lines that end a game. */
	private static final Pattern CHAT = Pattern.compile(
		"(?i)(?:(?<!\\bto )(?<!\\bcan )(?<!\\bmust )(?<!\\bwill )\\b(?:won|wins|win) the (?:game|match|round)\\b|\\b(?:is|are) the winners?\\b|^\\W*winners?\\W*[:!]|^\\W*(?:winning team|winner)\\b|\\bgame over\\b|\\bgame has ended\\b)");
	/** Titles that end a game (big text in the middle of the screen). */
	private static final Pattern TITLE = Pattern.compile("(?i)^\\W*(?:victory|you won|you win|winner|game over|defeat|draw|game ended)\\W*$");
	/** A player talking ("Name: …", "Name » …") before the words: not the server. */
	private static final Pattern SPEAKER = Pattern.compile("^[^:»>]{1,48}(?::|»|>>) ");

	private static final long DELAY_MS = 1500;
	/** One gg per game: the end messages come several at once. */
	private static final long COOLDOWN_MS = 15_000;

	/** After a game's countdown, its introduction: the loose end words are not trusted that long. */
	private static final long INTRO_MS = 20_000;

	/** The servers AutoGG knows, by domain (their subdomains too), and the lines that end a game there. */
	private static final java.util.Map<String, java.util.List<String>> SERVERS = java.util.Map.of(
		"hypixel.net", java.util.List.of("Your Overall Winstreak:", "1st Place -", "1st Killer -", " - Damage Dealt -", "Winning Team -", "1st -", "Winners:",
			"Winner:", "Winning Team:", " won the game!", "Top Seeker:", "1st Place:", "Last team standing!", "Winner #1 (", "Top Survivors", "Winners -",
			"Sumo Duel -", "Most Wool Placed -", "This game has been recorded."),
		"bedwarspractice.club", java.util.List.of("Winners -", "Game Won!", "Game Lost!", "The winning team is"),
		"pvp.land", java.util.List.of("The match has ended!", "Match Results", "Winner:", "Loser:"),
		"minemen.club", java.util.List.of("Match Results"),
		"mineplex.com", java.util.List.of("Chat> Chat is no longer silenced."));
	/** On Mineplex the same line opens and ends a game: it ends one only after a "1st Place". */
	private static boolean mineplexPlaying;
	/** The last gg said: Hypixel refuses the same message twice in a row. */
	private static String lastSaid = "";
	private static String toSay = "gg";
	private static final java.util.Random RANDOM = new java.util.Random();

	private static long lastGg = -COOLDOWN_MS;
	/** When the last game's countdown was seen. */
	private static long startedAt = -INTRO_MS;
	private static long sendAt = -1;
	/** The gg of this game is said (an elimination and then "X won the game!" are one game). */
	private static boolean said;
	/** The message before this one (the summary's "●" lines follow a dashed line). */
	private static String previous = "";

	private AutoGG() {
	}

	/** A new game starts (its countdown): it will get its own gg. */
	public static void newGame() {
		said = false;
		startedAt = Util.getMillis();
	}

	/** A system message from the server (not the action bar). */
	public static void chat(final Component message) {
		String known = knownServer(Minecraft.getInstance());
		if (known != null) {
			knownLine(known, message.getString());
			return;
		}
		String text = CubeCraftGame.flat(message);
		String before = previous;
		previous = text;
		Matcher thanks = THANKS.matcher(text);
		if (thanks.find()) {
			if (!CubeCraftGame.ENDLESS.matcher(thanks.group(1)).find()) {
				trigger(text);
			}
			return;
		}
		if (text.startsWith("●") && DASHES.matcher(before).find()) {
			trigger(text);
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null && text.equalsIgnoreCase(minecraft.player.getName().getString() + " has been eliminated!")) {
			trigger(text);
			return;
		}
		Matcher matcher = CHAT.matcher(text);
		if (matcher.find() && !SPEAKER.matcher(text.substring(0, matcher.start())).find() && Util.getMillis() - startedAt >= INTRO_MS) {
			trigger(text);
		}
	}

	/** A title from the server. */
	public static void title(final Component title) {
		String text = title.getString().strip();
		if (TITLE.matcher(text).matches()) {
			trigger(text);
		}
	}

	/** The domain of the server you play on when AutoGG knows it, else null. */
	private static String knownServer(final Minecraft minecraft) {
		net.minecraft.client.multiplayer.ServerData server = minecraft.getSingleplayerServer() == null ? minecraft.getCurrentServer() : null;
		if (server == null) {
			mineplexPlaying = false;
			return null;
		}
		String host = server.ip.toLowerCase(java.util.Locale.ROOT).trim();
		int colon = host.lastIndexOf(':');
		if (colon > 0 && host.substring(colon + 1).chars().allMatch(Character::isDigit)) {
			host = host.substring(0, colon);
		}
		while (host.endsWith(".")) {
			host = host.substring(0, host.length() - 1);
		}
		for (String domain : SERVERS.keySet()) {
			if (host.equals(domain) || host.endsWith("." + domain)) {
				return domain;
			}
		}
		return null;
	}

	/** A chat line that may be the server's (no sender to tell): read on the servers AutoGG knows only. */
	public static void serverLine(final Component message) {
		String known = knownServer(Minecraft.getInstance());
		if (known != null) {
			knownLine(known, message.getString());
		}
	}

	/** A server line on a server AutoGG knows: a game ends when it contains one of its lines. */
	private static void knownLine(final String domain, final String text) {
		if ("mineplex.com".equals(domain)) {
			if (text.contains("You have been sent from ") && text.contains(" to Lobby")) {
				mineplexPlaying = false;
			} else if (text.contains("1st Place")) {
				mineplexPlaying = true;
			}
		}
		for (String line : SERVERS.get(domain)) {
			int at = text.indexOf(line);
			// a player who writes these words does not make everybody say gg
			if (at >= 0 && !SPEAKER.matcher(text.substring(0, at)).find()) {
				if ("mineplex.com".equals(domain)) {
					// the same line opens a game and ends it
					mineplexPlaying = !mineplexPlaying;
					if (mineplexPlaying) {
						return;
					}
				}
				say(text, domain);
				return;
			}
		}
	}

	/** The gg of a server AutoGG knows: once per game (its end lines come several at once). */
	private static void say(final String what, final String domain) {
		long now = Util.getMillis();
		if (!MistyClient.config().autoGG || now - lastGg < COOLDOWN_MS) {
			return;
		}
		String message = pick("hypixel.net".equals(domain));
		if (message == null) {
			return;
		}
		MistyClient.LOG.info("Auto GG: {}", what);
		lastGg = now;
		toSay = message;
		sendAt = now + DELAY_MS;
	}

	/**
	 * One of the player's messages at random ("|" between them), without commands nor formatting;
	 * on Hypixel not the one said last when there is another (it refuses the same twice), and none
	 * when there is no other.
	 */
	private static String pick(final boolean hypixel) {
		java.util.List<String> messages = messages(MistyClient.config().autoGGMessage);
		if (hypixel) {
			java.util.List<String> others = messages.stream().filter(m -> !m.equals(lastSaid)).toList();
			if (others.isEmpty()) {
				return null;
			}
			messages = others;
		}
		return messages.get(RANDOM.nextInt(messages.size()));
	}

	/** The messages of the setting: "gg" when there is none. */
	public static java.util.List<String> messages(final String setting) {
		java.util.List<String> messages = new java.util.ArrayList<>();
		for (String part : (setting == null ? "" : setting).split("\\|")) {
			String message = part.replaceAll("[\\p{Cntrl}§]", "").strip();
			if (!message.isEmpty() && !message.startsWith("/") && message.length() <= 256) {
				messages.add(message);
			}
		}
		return messages.isEmpty() ? java.util.List.of("gg") : messages;
	}

	private static void trigger(final String what) {
		Minecraft minecraft = Minecraft.getInstance();
		long now = Util.getMillis();
		if (!MistyClient.config().autoGG || !CubeCraftGame.onCubeCraft(minecraft) || said || now - lastGg < COOLDOWN_MS || endless(minecraft)) {
			return;
		}
		MistyClient.LOG.info("Auto GG: {}", what);
		said = true;
		lastGg = now;
		toSay = pick(false);
		sendAt = now + DELAY_MS;
	}

	/** Each client tick: sends the gg once its short delay is over. */
	public static void tick(final Minecraft minecraft) {
		if (sendAt < 0 || Util.getMillis() < sendAt) {
			return;
		}
		sendAt = -1;
		ClientPacketListener connection = minecraft.getConnection();
		if (connection != null && minecraft.player != null) {
			connection.sendChat(toSay);
			lastSaid = toSay;
		}
	}

	/** FFA, Parkour or SkyBlock: by the mode's name, or by the sidebar. */
	private static boolean endless(final Minecraft minecraft) {
		String mode = CubeCraftGame.mode();
		return mode != null && CubeCraftGame.ENDLESS.matcher(mode).find() || CubeCraftGame.sidebarSays(minecraft, CubeCraftGame.ENDLESS);
	}
}
