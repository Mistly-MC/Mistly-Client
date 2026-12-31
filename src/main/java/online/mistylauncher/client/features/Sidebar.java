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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Any server's sidebar (its leaderboard), read line by line for the Leaderboard module. Every
 * server writes it its own way, so nothing is lost: "label: value" lines become aligned pairs
 * (also "Map:" over "Theatre", and with their bullets off: "● Wins: 70"), the other lines stay as
 * they are (a section title above bulleted lines in the accent colour), and only what is not
 * information goes: separator lines, the date, the server's address.
 */
public final class Sidebar {
	/** What a row is: the sidebar's title, a section title, a "label: value", or any other line. */
	public enum Kind { TITLE, HEADER, PAIR, TEXT }

	/** One row: for a pair its label and value, otherwise the text in {@code label}. */
	public record Row(Kind kind, String label, String value) {
	}

	private static final Pattern BULLET = Pattern.compile("^[●•▪▸►»·*\\-]+\\s*");
	private static final Pattern WORDS = Pattern.compile("[\\p{L}\\p{N}]");
	private static final Pattern DATE = Pattern.compile("^\\d{1,2}/\\d{1,2}/\\d{2,4}\\b");
	private static final Pattern ADDRESS = Pattern.compile("(?i)^(?:www\\.)?[a-z0-9-]+(?:\\.[a-z0-9-]+)+$");
	private static final int MAX_ROWS = 16;

	private Sidebar() {
	}

	/**
	 * The sidebar's lines as drawn, top to bottom (flattened like the chat: no font icons, no colour
	 * codes, single spaces), its title first. Empty without a sidebar.
	 */
	public static List<String> lines(final Minecraft minecraft) {
		List<String> lines = new ArrayList<>();
		for (Line line : components(minecraft)) {
			lines.add(CubeCraftGame.flat(line.name()));
		}
		return lines;
	}

	/** The sidebar's lines, title first, written with formatting codes (§): their colours kept. */
	public static List<String> formattedLines(final Minecraft minecraft) {
		List<String> lines = new ArrayList<>();
		for (Line line : components(minecraft)) {
			lines.add(formatted(line.name()));
		}
		return lines;
	}

	/** The values of the right column, line by line with formattedLines ("" where none is written). */
	private static List<String> formattedValues(final List<Line> lines) {
		List<String> values = new ArrayList<>();
		for (Line line : lines) {
			values.add(line.value() != null ? formatted(line.value()) : "");
		}
		return values;
	}

	/**
	 * A line of the sidebar: its name, and the text a server wrote in the right column in place of
	 * the score (null: the red score number, hidden as before, or nothing).
	 */
	private record Line(net.minecraft.network.chat.Component name, net.minecraft.network.chat.@org.jspecify.annotations.Nullable Component value) {
	}

	/** The sidebar's lines as the game draws them, title first. Empty without a sidebar. */
	private static List<Line> components(final Minecraft minecraft) {
		List<Line> lines = new ArrayList<>();
		if (minecraft.level == null) {
			return lines;
		}
		Scoreboard scoreboard = minecraft.level.getScoreboard();
		Objective sidebar = online.mistylauncher.client.compat.Versions.sidebar(scoreboard);
		if (sidebar == null) {
			return lines;
		}
		lines.add(new Line(sidebar.getDisplayName(), null));
		// the game's order: highest score first, then by name
		//? if >=1.20.3 {
		scoreboard.listPlayerScores(sidebar).stream()
			.filter(entry -> !entry.isHidden())
			.sorted(Comparator.comparing(net.minecraft.world.scores.PlayerScoreEntry::value).reversed().thenComparing(net.minecraft.world.scores.PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
			.limit(15)
			.forEach(entry -> {
				// since 1.20.3 a server can write a text of its own instead of the score ("$0", "12m"):
				// that is information, unlike the red number that only orders the lines
				net.minecraft.network.chat.numbers.NumberFormat format = entry.numberFormatOverride() != null ? entry.numberFormatOverride() : sidebar.numberFormat();
				net.minecraft.network.chat.Component value = format instanceof net.minecraft.network.chat.numbers.FixedFormat ? entry.formatValue(format) : null;
				lines.add(new Line(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName()), value));
			});
		//?} else {
		/*// before 1.20.3 the scores are plain ones, hidden when their owner starts with #
		scoreboard.getPlayerScores(sidebar).stream()
			.filter(score -> score.getOwner() != null && !score.getOwner().startsWith("#"))
			.sorted(Comparator.comparingInt(net.minecraft.world.scores.Score::getScore).reversed().thenComparing(net.minecraft.world.scores.Score::getOwner, String.CASE_INSENSITIVE_ORDER))
			.limit(15)
			.forEach(score -> lines.add(new Line(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(score.getOwner()), net.minecraft.network.chat.Component.literal(score.getOwner())), null)));
		*///?}
		return lines;
	}

	/** A line with its colours as formatting codes (§): any colour as §x and its 6 digits. */
	private static String formatted(final net.minecraft.network.chat.Component line) {
		StringBuilder out = new StringBuilder();
		line.visit((style, text) -> {
			out.append("§r");
			net.minecraft.network.chat.TextColor color = style.getColor();
			if (color != null) {
				out.append("§x");
				for (char digit : String.format(java.util.Locale.ROOT, "%06x", color.getValue() & 0xFFFFFF).toCharArray()) {
					out.append('§').append(digit);
				}
			}
			out.append(style.isBold() ? "§l" : "").append(style.isStrikethrough() ? "§m" : "").append(style.isUnderlined() ? "§n" : "").append(style.isItalic() ? "§o" : "");
			// a font of the server's (its icons): kept as §{n}, n its place in FONTS
			int font = font(style);
			if (font >= 0) {
				out.append("§{").append(font).append('}');
			}
			out.append(text);
			return java.util.Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
		return out.toString();
	}

	/** The fonts of the servers' sidebars other than the game's (for their icons), each in a style. */
	private static final List<net.minecraft.network.chat.Style> FONTS = new ArrayList<>();
	private static final int MAX_FONTS = 200;

	/** The place of a style's font in FONTS, -1: the game's own font. */
	private static int font(final net.minecraft.network.chat.Style style) {
		if (style.getFont().equals(net.minecraft.network.chat.Style.EMPTY.getFont())) {
			return -1;
		}
		for (int i = 0; i < FONTS.size(); i++) {
			if (FONTS.get(i).getFont().equals(style.getFont())) {
				return i;
			}
		}
		// a server that sends a new font each time does not fill the memory
		if (FONTS.size() >= MAX_FONTS) {
			return -1;
		}
		FONTS.add(net.minecraft.network.chat.Style.EMPTY.withFont(style.getFont()));
		return FONTS.size() - 1;
	}

	/** A row's text (written with formatting codes) in its colours; where it has none, in the colour it is drawn with. */
	public static net.minecraft.network.chat.Component text(final String formatted) {
		net.minecraft.network.chat.Component known = TEXTS.get(formatted);
		if (known != null) {
			return known;
		}
		if (TEXTS.size() >= MAX_TEXTS) {
			TEXTS.clear();
		}
		net.minecraft.network.chat.Component text = parseText(formatted);
		TEXTS.put(formatted, text);
		return text;
	}

	private static net.minecraft.network.chat.Component parseText(final String formatted) {
		net.minecraft.network.chat.MutableComponent out = net.minecraft.network.chat.Component.empty();
		for (String part : formatted.split("§r", -1)) {
			net.minecraft.network.chat.Style style = net.minecraft.network.chat.Style.EMPTY;
			int i = 0;
			while (i + 1 < part.length() && part.charAt(i) == '§') {
				char code = part.charAt(i + 1);
				if (code == 'x' && i + 14 <= part.length()) {
					StringBuilder hex = new StringBuilder();
					for (int k = 0; k < 6; k++) {
						hex.append(part.charAt(i + 3 + 2 * k));
					}
					style = style.withColor(net.minecraft.network.chat.TextColor.fromRgb(Integer.parseInt(hex.toString(), 16)));
					i += 14;
					continue;
				}
				int close = part.indexOf('}', i);
				if (code == '{' && close > i) {
					style = style.withFont(FONTS.get(Integer.parseInt(part.substring(i + 2, close))).getFont());
					i = close + 1;
					continue;
				}
				net.minecraft.ChatFormatting format = net.minecraft.ChatFormatting.getByCode(code);
				if (format != null) {
					style = style.applyFormat(format);
				}
				i += 2;
			}
			if (i < part.length()) {
				out.append(net.minecraft.network.chat.Component.literal(part.substring(i)).withStyle(style));
			}
		}
		return out;
	}

	/** How long the rows read from the sidebar are kept: the server changes it at most once a tick (50 ms). */
	private static final long ROWS_MS = 50L;
	private static List<Row> cachedRows = List.of();
	private static long cachedAt;
	private static @org.jspecify.annotations.Nullable Object cachedLevel;
	/** The texts of the rows, once turned into components (kept while they show: the HUD draws them each frame). */
	private static final java.util.Map<String, net.minecraft.network.chat.Component> TEXTS = new java.util.HashMap<>();
	private static final int MAX_TEXTS = 256;

	/**
	 * The sidebar of the server played on, as rows. Read again at most every {@link #ROWS_MS}: the
	 * Leaderboard module asks for them several times a frame, and sorting and reading every score
	 * that often cost frames, the more as a server's sidebar grows during the game.
	 */
	public static List<Row> rows(final Minecraft minecraft) {
		long now = net.minecraft.util.Util.getMillis();
		if (minecraft.level != cachedLevel || now - cachedAt >= ROWS_MS || now < cachedAt) {
			cachedLevel = minecraft.level;
			cachedAt = now;
			cachedRows = read(minecraft);
		}
		return cachedRows;
	}

	private static List<Row> read(final Minecraft minecraft) {
		List<Line> lines = components(minecraft);
		List<String> names = new ArrayList<>();
		for (Line line : lines) {
			names.add(formatted(line.name()));
		}
		return rows(names, formattedValues(lines));
	}

	/** {@code lines} (title first, written with formatting codes) as rows, in their colours. */
	public static List<Row> rows(final List<String> lines) {
		return rows(lines, List.of());
	}

	/**
	 * {@code lines} (title first, written with formatting codes) as rows, in their colours, with
	 * {@code values}: the text a server wrote in the right column of each line ("" none).
	 */
	public static List<Row> rows(final List<String> lines, final List<String> values) {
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
			Colored written = i < values.size() ? Colored.parse(values.get(i)).strip() : Colored.parse("");
			if (!written.text.isEmpty() && (information(line.text) || information(written.text))) {
				// a value in the right column: "Kills" and "0" make a pair, as "Kills: 0" would
				Colored label = line.text.endsWith(":") ? line.sub(0, line.text.length() - 1).strip() : line;
				rows.add(new Row(Kind.PAIR, label.formatted(), written.as(shortTime(written.text)).formatted()));
				continue;
			}
			if (!information(line.text)) {
				continue;
			}
			if (line.text.endsWith(":")) {
				Colored next = i + 1 < colored.size() ? colored.get(i + 1).unbulleted() : Colored.parse("");
				// the value on the next line ("Map:" then "Theatre", or an icon)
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

	/** Not information: empty or separator lines, the date, the server's address. */
	private static boolean information(final String line) {
		return WORDS.matcher(line).find() && !DATE.matcher(line).find() && !ADDRESS.matcher(line).matches();
	}

	/** 9 digits at most: a server can write any number, and a longer one does not fit in an int. */
	private static final Pattern MINUTES = Pattern.compile("(?iu)(\\d{1,9})\\s*(?:minutes?|minutos?|minuti|minuten|мин\\p{L}*)");
	private static final Pattern SECONDS = Pattern.compile("(?iu)(\\d{1,9})\\s*(?:secondes?|seconds?|segundos?|secondi|sekunden?|сек\\p{L}*)");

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
	 * A sidebar line flattened (single spaces, none at the ends, the server's icons kept) with its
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
					} else if (f == '{' && line.indexOf('}', i) > i) {
						// a font of the server's: it follows the colour and the styles
						int close = line.indexOf('}', i);
						// a server can write "§{" itself: only the places of FONTS are taken
						if (known(line.substring(i, close))) {
							code += line.substring(i - 2, close + 1);
							i = close + 1;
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

		/** Whether this is a place in FONTS. */
		private static boolean known(final String place) {
			return place.matches("[0-9]{1,3}") && Integer.parseInt(place) < FONTS.size();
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
