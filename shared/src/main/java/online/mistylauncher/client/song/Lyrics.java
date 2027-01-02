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

package online.mistylauncher.client.song;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The words of the song that plays, each line with the moment it is sung, from LRCLIB (lrclib.net): free, no
 * account. Its title, its artist and how long it lasts are sent, nothing else, and only while the Lyrics
 * module is on. Two requests for a song at most, one after the other, on a thread that is there only then.
 */
public final class Lyrics {
	/** A line of a song, and when it is sung, in milliseconds; an empty one: nothing is sung from there. */
	public static final class Line {
		public final long at;
		public final String text;

		Line(final long at, final String text) {
			this.at = at;
			this.text = text;
		}
	}

	private static final List<Line> NONE = Collections.emptyList();
	private static final String SITE = System.getProperty("misty.lyrics", "https://lrclib.net");
	/** A song that one skips is not asked for. */
	private static final long SETTLED = 700L;
	private static final long APART = 400L;
	private static final int BIGGEST = 2 * 1024 * 1024;
	/** How far from the song the length of other lyrics can be, in seconds: a clip lasts a little longer than its song. */
	private static final double CLOSE = 4.0;
	private static final int KEPT = 40;

	private static final Pattern TIME = Pattern.compile("\\G\\s*\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]");
	private static final Pattern WORD_TIME = Pattern.compile("<\\d{1,3}:\\d{1,2}(?:[.:]\\d{1,3})?>");
	private static final Pattern OFFSET = Pattern.compile("(?im)^\\s*\\[offset:\\s*([+-]?\\d{1,6})\\s*]");
	/** What the title of a video says besides the name of the song. */
	private static final Pattern EXTRA = Pattern.compile(
		"(?i)\\s*[(\\[][^)\\]]*\\b(?:official|officiel|oficial|clip|video|vidéo|audio|lyrics?|paroles|letra|testo|visuali[sz]er|explicit|hd|hq|4k|mv|m/v|prod|feat|ft)\\b[^)\\]]*[)\\]]");
	/** "Song - Remastered 2011": still that song. */
	private static final Pattern EDITION = Pattern.compile("(?i)\\s+-\\s+[^-]*\\b(?:remaster(?:ed|isé)?|radio edit|(?:single|album|original) (?:version|mix)|mono|stereo|bonus track)\\b.*$");
	private static final Pattern FEATURING = Pattern.compile("(?i)\\s+(?:feat|ft)\\.?\\s.*$");
	private static final Pattern CHANNEL = Pattern.compile("(?i)\\s*(?:- topic|vevo|official)$");

	/** Those already found (or not: an empty list), the last ones asked for. */
	private static final Map<String, List<Line>> KNOWN = new LinkedHashMap<String, List<Line>>(16, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(final Map.Entry<String, List<Line>> eldest) {
			return this.size() > KEPT;
		}
	};
	private static volatile String version = "";

	// the render thread's
	private static String title = "";
	private static String artist = "";
	private static long length;

	/** The song they are wanted for, and its lines once they are there. */
	private static volatile String wanted = "";
	private static volatile List<Line> lines = NONE;
	private static boolean working;
	/** LRCLIB asked not to be called before then. */
	private static long notBefore;

	private Lyrics() {
	}

	/** The version of the mod: LRCLIB asks who calls it. */
	public static void version(final String version) {
		Lyrics.version = version;
	}

	/** The lines of this song, none as long as they are not there. Asked at each frame: it never waits. */
	public static List<Line> of(final String title, final String artist, final long duration) {
		long seconds = Math.round(duration / 1000.0);
		if (!title.equals(Lyrics.title) || !artist.equals(Lyrics.artist) || seconds != length) {
			Lyrics.title = title;
			Lyrics.artist = artist;
			length = seconds;
			want(title, artist, seconds);
		}
		return lines;
	}

	/** This text, sung for a few seconds: for the editor. */
	public static List<Line> sample(final String text) {
		return Arrays.asList(new Line(0L, text), new Line(4500L, ""));
	}

	private static synchronized void want(final String title, final String artist, final long seconds) {
		String song = title + "\n" + artist + "\n" + seconds;
		wanted = song;
		List<Line> known = title.trim().isEmpty() ? NONE : KNOWN.get(song);
		lines = known == null ? NONE : known;
		if (known == null && !working) {
			working = true;
			Thread thread = new Thread(Lyrics::work, "Mistly lyrics");
			thread.setDaemon(true);
			thread.start();
		}
	}

	/** The next one to find; null: none, and the thread ends. */
	private static synchronized String next() {
		if (wanted.startsWith("\n") || KNOWN.containsKey(wanted)) {
			working = false;
			return null;
		}
		return wanted;
	}

	private static synchronized void found(final String song, final List<Line> found) {
		KNOWN.put(song, found);
		if (song.equals(wanted)) {
			lines = found;
		}
	}

	private static void work() {
		try {
			for (String song = next(); song != null; song = next()) {
				Thread.sleep(Math.max(SETTLED, notBefore - System.currentTimeMillis()));
				if (!song.equals(wanted)) {
					continue;
				}
				String[] parts = song.split("\n", -1);
				List<Line> found;
				try {
					found = find(parts[0], parts[1], Long.parseLong(parts[2]));
				} catch (IOException | RuntimeException e) {
					// no network, or LRCLIB is down: not asked again for this song
					found = NONE;
				}
				if (found != null) {
					found(song, found);
				}
			}
		} catch (InterruptedException e) {
			synchronized (Lyrics.class) {
				working = false;
			}
		}
	}

	// ── LRCLIB ──

	/** Null: LRCLIB asked to wait, it is asked again later. */
	private static List<Line> find(final String title, final String artist, final long seconds) throws IOException, InterruptedException {
		String name = name(title);
		String by = CHANNEL.matcher(artist.trim()).replaceAll("").trim();
		if (!by.isEmpty()) {
			boolean timed = seconds >= 1 && seconds <= 3600;
			String answer = get("/api/get?track_name=" + encoded(name) + "&artist_name=" + encoded(by) + (timed ? "&duration=" + seconds : ""));
			if (answer == null) {
				return null;
			}
			List<Line> lines = answer.isEmpty() ? NONE : lines(new JsonParser().parse(answer).getAsJsonObject());
			if (!lines.isEmpty()) {
				return lines;
			}
			Thread.sleep(APART);
		}
		// the title of a video often says "Artist - Song": then the channel's name only gets in the way
		String answer = get("/api/search?q=" + encoded(name.contains(" - ") || by.isEmpty() ? name.replace(" - ", " ") : by + " " + name));
		if (answer == null) {
			return null;
		}
		return answer.isEmpty() ? NONE : best(new JsonParser().parse(answer).getAsJsonArray(), name, by, seconds);
	}

	/** Of what the search found, the one that is this song, with the closest length. */
	static List<Line> best(final JsonArray found, final String name, final String by, final long seconds) {
		String wanted = plain(name);
		double nearest = Double.MAX_VALUE;
		List<Line> best = NONE;
		for (JsonElement element : found) {
			JsonObject record = element.getAsJsonObject();
			String other = plain(name(text(record, "trackName")));
			double apart = seconds <= 0 || !record.has("duration") || record.get("duration").isJsonNull() ? CLOSE : Math.abs(record.get("duration").getAsDouble() - seconds);
			if (other.isEmpty() || !wanted.contains(other) && !other.contains(wanted) || !sings(text(record, "artistName"), name + by, by) || apart > CLOSE || apart >= nearest) {
				continue;
			}
			List<Line> lines = lines(record);
			if (!lines.isEmpty()) {
				nearest = apart;
				best = lines;
			}
		}
		return best;
	}

	/** Another song can have the same name: one of its artists has to be in the title or in the name of who plays it. */
	private static boolean sings(final String artists, final String said, final String by) {
		String all = plain(said);
		for (String one : artists.split("(?i)[,&;/]| feat\\.? | ft\\.? | x ")) {
			if (!plain(one).isEmpty() && all.contains(plain(one))) {
				return true;
			}
		}
		return !plain(by).isEmpty() && plain(artists).contains(plain(by));
	}

	private static List<Line> lines(final JsonObject record) {
		return read(text(record, "syncedLyrics"));
	}

	private static String text(final JsonObject json, final String key) {
		return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : "";
	}

	/** The name of the song, without what a video's title adds to it. */
	static String name(final String title) {
		String name = FEATURING.matcher(EDITION.matcher(EXTRA.matcher(title).replaceAll("")).replaceAll("")).replaceAll("").trim();
		return name.isEmpty() ? title.trim() : name;
	}

	/** Its letters and digits only, to compare two titles. */
	private static String plain(final String text) {
		return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "");
	}

	private static String encoded(final String text) throws IOException {
		return URLEncoder.encode(text, "UTF-8");
	}

	/** What it answers; empty: it does not have it; null: it asks to wait. */
	private static String get(final String path) throws IOException {
		HttpURLConnection http = (HttpURLConnection)new URL(SITE + path).openConnection();
		try {
			http.setConnectTimeout(8000);
			http.setReadTimeout(12000);
			http.setRequestProperty("User-Agent", "MistlyClient/" + version + " (https://mistly.cc)");
			http.setRequestProperty("Accept", "application/json");
			int code = http.getResponseCode();
			if (code == 404) {
				return "";
			}
			if (code == 429 || code == 503) {
				int wait = http.getHeaderFieldInt("Retry-After", 60);
				// not all the players at the same moment
				notBefore = System.currentTimeMillis() + (long)(Math.max(5, Math.min(wait, 3600)) * (1000 + Math.random() * 300));
				return null;
			}
			if (code != 200) {
				throw new IOException("HTTP " + code);
			}
			try (InputStream in = http.getInputStream()) {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				byte[] buffer = new byte[8192];
				for (int n = in.read(buffer); n > 0; n = in.read(buffer)) {
					if (out.size() + n > BIGGEST) {
						throw new IOException("Answer too large");
					}
					out.write(buffer, 0, n);
				}
				return out.toString("UTF-8");
			}
		} finally {
			http.disconnect();
		}
	}

	// ── its format ──

	/** Reads "[01:23.45] words", a line of it for each time; what has no time is left out. */
	static List<Line> read(final String lrc) {
		List<Line> lines = new ArrayList<>();
		Matcher offset = OFFSET.matcher(lrc);
		// a positive one: they come sooner
		long sooner = offset.find() ? Long.parseLong(offset.group(1).replace("+", "")) : 0;
		for (String row : lrc.split("\n")) {
			Matcher time = TIME.matcher(row);
			List<Long> times = new ArrayList<>();
			int end = 0;
			while (time.find()) {
				String part = time.group(3);
				long millis = part == null ? 0 : Long.parseLong((part + "00").substring(0, 3));
				times.add(Math.max(0, Long.parseLong(time.group(1)) * 60_000 + Long.parseLong(time.group(2)) * 1000 + millis - sooner));
				end = time.end();
			}
			String words = WORD_TIME.matcher(row.substring(end)).replaceAll("").replaceAll("\\s+", " ").trim();
			if (!plainly(words)) {
				words = "";
			}
			for (long at : times) {
				lines.add(new Line(at, words.length() > 160 ? words.substring(0, 160) : words));
			}
		}
		lines.sort(Comparator.comparingLong(line -> line.at));
		return lines;
	}

	/** It has something to read: not only a note or dashes. */
	private static boolean plainly(final String words) {
		return words.codePoints().anyMatch(Character::isLetterOrDigit);
	}
}
