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
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;

/**
 * Any server's sidebar (its leaderboard), read line by line for the Leaderboard module, as in the
 * Fabric versions: "label: value" lines become aligned pairs (also "Map:" over "Theatre"), the
 * other lines stay as they are, and only what is not information goes (separators, the date, the
 * server's address).
 */
public final class Sidebar {
	public enum Kind { TITLE, HEADER, PAIR, TEXT }

	public static final class Row {
		public final Kind kind;
		public final String label;
		public final String value;

		public Row(final Kind kind, final String label, final String value) {
			this.kind = kind;
			this.label = label;
			this.value = value;
		}
	}

	private static final Pattern BULLET = Pattern.compile("^[●•▪▸►»·*\\-]+\\s*");
	private static final Pattern WORDS = Pattern.compile("[\\p{L}\\p{N}]");
	private static final Pattern DATE = Pattern.compile("^\\d{1,2}/\\d{1,2}/\\d{2,4}\\b");
	private static final Pattern ADDRESS = Pattern.compile("(?i)^(?:www\\.)?[a-z0-9-]+(?:\\.[a-z0-9-]+)+$");
	/** 9 digits at most: a server can write any number, and a longer one does not fit in an int. */
	private static final Pattern MINUTES = Pattern.compile("(?iu)(\\d{1,9})\\s*(?:minutes?|minutos?|minuti|minuten|мин\\p{L}*)");
	private static final Pattern SECONDS = Pattern.compile("(?iu)(\\d{1,9})\\s*(?:secondes?|seconds?|segundos?|secondi|sekunden?|сек\\p{L}*)");
	private static final int MAX_ROWS = 16;

	private Sidebar() {
	}

	/** The sidebar taken away while the HUD is drawn (hidden, or shown by the Leaderboard module). */
	private static ScoreObjective hidden;

	/** The sidebar's objective, null without one (also while it is taken away). */
	public static ScoreObjective objective(final Minecraft minecraft) {
		if (hidden != null) {
			return hidden;
		}
		return minecraft.theWorld == null ? null : minecraft.theWorld.getScoreboard().getObjectiveInDisplaySlot(1);
	}

	/**
	 * Before the game draws its HUD: its sidebar taken away when it is hidden or replaced (the
	 * game has no way to leave it out), given back right after ({@link #giveBack}).
	 */
	public static void takeAway(final Minecraft minecraft, final boolean away) {
		if (!away || minecraft.theWorld == null) {
			return;
		}
		Scoreboard scoreboard = minecraft.theWorld.getScoreboard();
		ScoreObjective sidebar = scoreboard.getObjectiveInDisplaySlot(1);
		if (sidebar != null) {
			hidden = sidebar;
			scoreboard.setObjectiveInDisplaySlot(1, null);
		}
	}

	public static void giveBack(final Minecraft minecraft) {
		if (hidden != null && minecraft.theWorld != null) {
			Scoreboard scoreboard = minecraft.theWorld.getScoreboard();
			// unless the server changed it meanwhile
			if (scoreboard.getObjectiveInDisplaySlot(1) == null && scoreboard.getObjective(hidden.getName()) == hidden) {
				scoreboard.setObjectiveInDisplaySlot(1, hidden);
			}
		}
		hidden = null;
	}

	/** The sidebar's lines as drawn, top to bottom (flattened), its title first. Empty without one. */
	public static List<String> lines(final Minecraft minecraft, final ScoreObjective sidebar) {
		List<String> lines = new ArrayList<String>();
		for (String line : formattedLines(sidebar)) {
			lines.add(CubeCraft.flat(line));
		}
		return lines;
	}

	/** The sidebar's lines as the game draws them, title first, with their formatting codes (§). */
	private static List<String> formattedLines(final ScoreObjective sidebar) {
		List<String> lines = new ArrayList<String>();
		if (sidebar == null) {
			return lines;
		}
		Scoreboard scoreboard = sidebar.getScoreboard();
		lines.add(sidebar.getDisplayName());
		// as the game: the 15 highest scores, the highest on top, hidden entries ("#…") left out
		Collection<Score> sorted = scoreboard.getSortedScores(sidebar);
		List<Score> shown = new ArrayList<Score>();
		for (Score score : sorted) {
			if (score.getPlayerName() != null && !score.getPlayerName().startsWith("#")) {
				shown.add(score);
			}
		}
		if (shown.size() > 15) {
			shown = shown.subList(shown.size() - 15, shown.size());
		}
		for (int i = shown.size() - 1; i >= 0; i--) {
			Score score = shown.get(i);
			lines.add(ScorePlayerTeam.formatPlayerName(scoreboard.getPlayersTeam(score.getPlayerName()), score.getPlayerName()));
		}
		return lines;
	}

	/** The sidebar's lines as rows, in their colours (labels and values written with formatting codes). */
	/** How long the rows read from the sidebar are kept: the server changes it at most once a tick (50 ms). */
	private static final long ROWS_MS = 50L;
	private static List<Row> cachedRows = new ArrayList<Row>();
	private static long cachedAt;
	private static ScoreObjective cachedSidebar;

	/**
	 * The sidebar's rows. Read again at most every {@link #ROWS_MS}: the Leaderboard module asks for
	 * them several times a frame, and reading and sorting every score that often cost frames, the
	 * more as a server's sidebar grows during the game.
	 */
	public static List<Row> rows(final Minecraft minecraft, final ScoreObjective sidebar) {
		long now = System.currentTimeMillis();
		if (sidebar != cachedSidebar || now - cachedAt >= ROWS_MS || now < cachedAt) {
			cachedSidebar = sidebar;
			cachedAt = now;
			cachedRows = read(minecraft, sidebar);
		}
		return cachedRows;
	}

	private static List<Row> read(final Minecraft minecraft, final ScoreObjective sidebar) {
		List<String> lines = formattedLines(sidebar);
		List<Row> rows = new ArrayList<Row>();
		if (lines.isEmpty()) {
			return rows;
		}
		List<Colored> colored = new ArrayList<Colored>();
		for (String line : lines) {
			colored.add(Colored.parse(line));
		}
		Colored title = colored.get(0).strip();
		if (WORDS.matcher(title.text).find()) {
			rows.add(new Row(Kind.TITLE, title.formatted(), ""));
		}
		for (int i = 1; i < colored.size() && rows.size() < MAX_ROWS; i++) {
			Colored line = colored.get(i).unbulleted();
			if (!information(line.text)) {
				continue;
			}
			if (line.text.endsWith(":")) {
				Colored next = i + 1 < colored.size() ? colored.get(i + 1).unbulleted() : Colored.parse("");
				// the value on the next line ("Map:" then "Theatre"); or an icon
				if ((information(next.text) || icons(next.text)) && !next.text.endsWith(":") && !next.text.contains(": ")) {
					rows.add(new Row(Kind.PAIR, line.sub(0, line.text.length() - 1).strip().formatted(), next.as(shortTime(next.text)).formatted()));
					i++;
				}
				continue;
			}
			int colon = line.text.indexOf(": ");
			if (colon > 0) {
				Colored value = line.sub(colon + 2, line.text.length()).strip();
				if (!value.text.isEmpty()) {
					rows.add(new Row(Kind.PAIR, line.sub(0, colon).strip().formatted(), value.as(shortTime(value.text)).formatted()));
				}
				continue;
			}
			// a title of the lines under it ("Stats" over "● Wins: 70"), else a line of its own
			boolean header = i + 1 < colored.size() && BULLET.matcher(colored.get(i + 1).text).lookingAt();
			rows.add(new Row(header ? Kind.HEADER : Kind.TEXT, line.formatted(), ""));
		}
		return rows;
	}

	/** Only the server's icons (its own font's characters): a value, not a separator. */
	private static boolean icons(final String line) {
		boolean any = false;
		for (int i = 0; i < line.length(); ) {
			int c = line.codePointAt(i);
			i += Character.charCount(c);
			if (Character.getType(c) == Character.PRIVATE_USE) {
				any = true;
			} else if (c != ' ') {
				return false;
			}
		}
		return any;
	}

	private static boolean information(final String line) {
		return WORDS.matcher(line).find() && !DATE.matcher(line).find() && !ADDRESS.matcher(line).matches();
	}

	/** "4 minutes, 59 secondes" → "4:59", "45 seconds" → "0:45"; anything else as it is. */
	private static String shortTime(final String value) {
		Matcher minutes = MINUTES.matcher(value);
		Matcher seconds = SECONDS.matcher(value);
		boolean m = minutes.find();
		boolean s = seconds.find();
		if (!m && !s) {
			return value;
		}
		int sec = s ? Integer.parseInt(seconds.group(1)) : 0;
		return (m ? Integer.parseInt(minutes.group(1)) : 0) + ":" + (sec < 10 ? "0" : "") + sec;
	}

	/**
	 * A sidebar line flattened like the chat (no font icons, single spaces, none at the ends) with its
	 * colours kept: its text, and for each character the formatting codes it is drawn with ("§c",
	 * "§x§f§f§5§5§5§5" for any colour, then "§l" and the like), "" where the server gave none.
	 */
	static final class Colored {
		final String text;
		private final String[] codes;

		private Colored(final String text, final String[] codes) {
			this.text = text;
			this.codes = codes;
		}

		/** A line written with formatting codes (§). */
		static Colored parse(final String line) {
			StringBuilder text = new StringBuilder();
			List<String> codes = new ArrayList<String>();
			String code = "";
			boolean space = false;
			int i = 0;
			while (i < line.length()) {
				int c = line.codePointAt(i);
				if (c == '§' && i + 1 < line.length()) {
					char f = Character.toLowerCase(line.charAt(i + 1));
					i += 2;
					if ("0123456789abcdef".indexOf(f) >= 0) {
						code = "§" + f;
					} else if (f == 'r') {
						code = "";
					} else if ("lmno".indexOf(f) >= 0) {
						if (!code.contains("§" + f)) {
							code += "§" + f;
						}
					} else if (f == 'x' && hex(line, i)) {
						code = "§x" + line.substring(i, i + 12).toLowerCase(java.util.Locale.ROOT);
						i += 12;
					}
					continue;
				}
				i += Character.charCount(c);
				int type = Character.getType(c);
				// the server's icons (its own font's characters) are kept: a bed standing or broken is information
				if (type == Character.FORMAT) {
					continue;
				}
				if (Character.isWhitespace(c)) {
					space = text.length() > 0;
					continue;
				}
				if (space) {
					text.append(' ');
					codes.add(code);
					space = false;
				}
				int start = text.length();
				text.appendCodePoint(c);
				for (int k = start; k < text.length(); k++) {
					codes.add(code);
				}
			}
			return new Colored(text.toString(), codes.toArray(new String[0]));
		}

		/** Whether a colour's 6 digits follow at {@code at}, each after a §. */
		private static boolean hex(final String line, final int at) {
			if (at + 12 > line.length()) {
				return false;
			}
			for (int k = 0; k < 6; k++) {
				if (line.charAt(at + 2 * k) != '§' || Character.digit(line.charAt(at + 2 * k + 1), 16) < 0) {
					return false;
				}
			}
			return true;
		}

		Colored sub(final int from, final int to) {
			return new Colored(this.text.substring(from, to), java.util.Arrays.copyOfRange(this.codes, from, to));
		}

		Colored strip() {
			int from = 0;
			int to = this.text.length();
			while (from < to && this.text.charAt(from) == ' ') {
				from++;
			}
			while (to > from && this.text.charAt(to - 1) == ' ') {
				to--;
			}
			return this.sub(from, to);
		}

		/** Without its bullet ("● Wins: 70" → "Wins: 70"). */
		Colored unbulleted() {
			Matcher bullet = BULLET.matcher(this.text);
			return (bullet.lookingAt() ? this.sub(bullet.end(), this.text.length()) : this).strip();
		}

		/** Another text in this one's first colour (a time written shorter). */
		Colored as(final String other) {
			if (other.equals(this.text)) {
				return this;
			}
			String[] codes = new String[other.length()];
			java.util.Arrays.fill(codes, this.codes.length > 0 ? this.codes[0] : "");
			return new Colored(other, codes);
		}

		/** The text with its formatting codes, each change starting from none (§r). */
		String formatted() {
			StringBuilder out = new StringBuilder();
			String last = "";
			for (int k = 0; k < this.text.length(); k++) {
				if (!this.codes[k].equals(last)) {
					out.append("§r").append(this.codes[k]);
					last = this.codes[k];
				}
				out.append(this.text.charAt(k));
			}
			return out.toString();
		}
	}
}
