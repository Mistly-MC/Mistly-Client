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

package online.mistylauncher.legacy.features;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import online.mistylauncher.legacy.Config;

/**
 * Auto GG beyond CubeCraft: on Hypixel, BedwarsPractice, PvP Land, Minemen and Mineplex, the end of
 * a game is found by the lines of AutoGG (https://github.com/ModLabsCC/AutoGG, MIT License,
 * Copyright (c) 2024 ModLabs): a server line that contains one of them. And the message said,
 * everywhere: the player's ("gg" at first; with "|", one of them at random).
 */
public final class AutoGGServers {
	/** The servers AutoGG knows, by domain (their subdomains too), and the lines that end a game there. */
	private static final Map<String, List<String>> SERVERS = new LinkedHashMap<String, List<String>>();

	static {
		SERVERS.put("hypixel.net", Arrays.asList("Your Overall Winstreak:", "1st Place -", "1st Killer -", " - Damage Dealt -", "Winning Team -", "1st -",
			"Winners:", "Winner:", "Winning Team:", " won the game!", "Top Seeker:", "1st Place:", "Last team standing!", "Winner #1 (", "Top Survivors",
			"Winners -", "Sumo Duel -", "Most Wool Placed -", "This game has been recorded."));
		SERVERS.put("bedwarspractice.club", Arrays.asList("Winners -", "Game Won!", "Game Lost!", "The winning team is"));
		SERVERS.put("pvp.land", Arrays.asList("The match has ended!", "Match Results", "Winner:", "Loser:"));
		SERVERS.put("minemen.club", Arrays.asList("Match Results"));
		SERVERS.put("mineplex.com", Arrays.asList("Chat> Chat is no longer silenced."));
	}

	/** A player talking ("Name: …", "Name » …") before the words: not the server. */
	private static final java.util.regex.Pattern SPEAKER = java.util.regex.Pattern.compile("^[^:»>]{1,48}(?::|»|>>) ");

	private static final long DELAY_MS = 1500;
	/** One gg per game: the end messages come several at once. */
	private static final long COOLDOWN_MS = 15_000;
	private static final Random RANDOM = new Random();

	/** On Mineplex the same line opens and ends a game: it ends one only after a "1st Place". */
	private static boolean mineplexPlaying;
	/** The last gg said: Hypixel refuses the same message twice in a row. */
	private static String lastSaid = "";
	private static String toSay = "gg";
	private static long lastGg = -COOLDOWN_MS;
	private static long sendAt = -1;

	private AutoGGServers() {
	}

	/** A chat line: on a server AutoGG knows, a game ends when it contains one of its lines. */
	public static void chat(final String text) {
		String domain = knownServer(Minecraft.getMinecraft());
		if (domain == null || text == null) {
			return;
		}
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
				say(text, "hypixel.net".equals(domain));
				return;
			}
		}
	}

	/** Each tick: sends the gg once its short delay is over. */
	public static void tick(final Minecraft minecraft) {
		if (sendAt < 0 || System.currentTimeMillis() < sendAt) {
			return;
		}
		sendAt = -1;
		send(minecraft, toSay);
	}

	/** Says that in the chat (and remembers it for Hypixel). */
	public static void send(final Minecraft minecraft, final String message) {
		if (message != null && minecraft.thePlayer != null && minecraft.getNetHandler() != null) {
			minecraft.thePlayer.sendChatMessage(message);
			lastSaid = message;
		}
	}

	private static void say(final String what, final boolean hypixel) {
		long now = System.currentTimeMillis();
		if (!Config.get().autoGG || now - lastGg < COOLDOWN_MS) {
			return;
		}
		String message = pick(hypixel);
		if (message == null) {
			return;
		}
		System.out.println("[Mistly Client] Auto GG: " + what);
		lastGg = now;
		toSay = message;
		sendAt = now + DELAY_MS;
	}

	/**
	 * One of the player's messages at random; on Hypixel not the one said last when there is
	 * another (it refuses the same twice), and none when there is no other.
	 */
	public static String pick(final boolean hypixel) {
		List<String> messages = messages(Config.get().autoGGMessage);
		if (hypixel) {
			List<String> others = new ArrayList<String>();
			for (String message : messages) {
				if (!message.equals(lastSaid)) {
					others.add(message);
				}
			}
			if (others.isEmpty()) {
				return null;
			}
			messages = others;
		}
		return messages.get(RANDOM.nextInt(messages.size()));
	}

	/** The messages of the setting ("|" between them), without commands nor formatting: "gg" when there is none. */
	public static List<String> messages(final String setting) {
		List<String> messages = new ArrayList<String>();
		for (String part : (setting == null ? "" : setting).split("\\|")) {
			String message = part.replaceAll("[\\p{Cntrl}§]", "").trim();
			if (!message.isEmpty() && !message.startsWith("/") && message.length() <= 100) {
				messages.add(message);
			}
		}
		if (messages.isEmpty()) {
			messages.add("gg");
		}
		return messages;
	}

	/** The domain of the server you play on when AutoGG knows it, else null. */
	private static String knownServer(final Minecraft minecraft) {
		ServerData server = minecraft.isIntegratedServerRunning() ? null : minecraft.getCurrentServerData();
		if (server == null || server.serverIP == null) {
			mineplexPlaying = false;
			return null;
		}
		String host = server.serverIP.toLowerCase(Locale.ROOT).trim();
		int colon = host.lastIndexOf(':');
		if (colon > 0 && host.substring(colon + 1).matches("\\d+")) {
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
}
