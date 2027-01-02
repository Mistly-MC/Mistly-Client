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

package online.mistylauncher.client.view;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;
import online.mistylauncher.client.song.Lyrics;

/**
 * The words of the song that plays, one line at a time, letter by letter as it is sung. Each line has its own
 * place, its own layout and its own way to come: to the left, all the way to the right, down a staircase, one
 * word bigger than the others… They go over the whole window, in a frame, or in the world in front of the
 * player, where each letter is put in perspective.
 */
public final class LyricsView {
	public static final int AROUND = 0;
	public static final int WORLD = 1;
	public static final int FRAMED = 2;

	/** The frame, at 100 %. */
	private static final float WIDE = 760.0F;
	private static final float HIGH = 190.0F;

	private static final Type TYPE = View.bold(92.0F, -0.035F);
	private static final float SIZE = 92.0F;
	/** From one row to the next, for letters of size 1. */
	private static final float ROW = SIZE * 1.04F;
	private static final float SPACE = SIZE * 0.24F;
	/** The word one sees first. */
	private static final float LOUD = 1.42F;

	/** How long a letter takes to come, a line to go, and a line stays when nothing follows it, in seconds. */
	private static final float COMES = 0.5F;
	private static final float GOES = 0.38F;
	private static final float STAYS = 7.0F;

	/** In the world: how far the lines are, in blocks, and how many units are in one there. */
	private static final float AWAY = 10.0F;
	private static final float BLOCK = 78.0F;

	private enum Layout {
		LEFT, RIGHT, HIGH, LOW, STAIRS, BROKEN
	}

	private static final Layout[] LAYOUTS = Layout.values();

	private enum Entry {
		RISE, POP, SIDE, DROP
	}

	private static final Entry[] ENTRIES = Entry.values();

	/** A letter: where its middle is from the middle of the line, how big it is, and when it comes. */
	private static final class Letter {
		final String text;
		final boolean loud;
		float x;
		float y;
		float size;
		float half;
		float at;

		Letter(final String text, final boolean loud) {
			this.text = text;
			this.loud = loud;
		}
	}

	/** A line, laid out. */
	private static final class Shown {
		final List<Letter> letters = new ArrayList<>();
		Entry entry;
		/** The middle of it, in units of the window. */
		float x;
		float y;
		float wide;
		float high;
		/** The game's font writes it, with a shadow of its own or none. */
		boolean foreign;
		/** In the world: the way to its middle, in degrees, and how much closer one end is than the other. */
		float yaw;
		float pitch;
		float closer;
	}

	private List<Lyrics.Line> lines;
	private List<Lyrics.Line> sample;
	private int index = -1;
	private Shown now;
	private Shown before;
	/** Since when the one before is going, in seconds. */
	private float left;
	private float last;
	private Layout look = Layout.LOW;
	private int place = -1;
	private float wide;
	private float high;
	private float scale;

	private float yaw;
	private float pitch;
	private float fov = 70.0F;
	private final Supplier<List<float[]>> taken;

	/** {@code taken}: what is on the screen already (left, top, width, height), asked for when a line comes. */
	public LyricsView(final Supplier<List<float[]>> taken) {
		this.taken = taken;
	}

	public static float wide() {
		return WIDE;
	}

	public static float high() {
		return HIGH;
	}

	/** Where the camera looks, in degrees, as the game says it; its field of view is from top to bottom. */
	public void look(final float yaw, final float pitch, final float fov) {
		this.yaw = yaw;
		this.pitch = pitch;
		this.fov = fov;
	}

	/**
	 * {@code millis}: where the song is. {@code place}: {@link #AROUND}, {@link #WORLD} or {@link #FRAMED}, then
	 * in this rectangle. {@code color}: of the word one sees first; the others are white. {@code time}: seconds.
	 */
	public void draw(final Canvas canvas, final List<Lyrics.Line> lines, final long millis, final int place, final float x, final float y, final float w, final float h,
		final float scale, final int color, final float time) {
		float passed = Ease.clamp(time - this.last, 0.0F, 0.1F);
		if (lines != this.lines || place != this.place || canvas.width() != this.wide || canvas.height() != this.high || scale != this.scale) {
			this.lines = lines;
			this.place = place;
			this.wide = canvas.width();
			this.high = canvas.height();
			this.scale = scale;
			this.index = -1;
			this.now = null;
			this.before = null;
		}
		this.last = time;
		int at = at(lines, millis, this.index);
		if (at != this.index) {
			this.before = this.now;
			this.left = time;
			this.index = at;
			this.now = at < 0 || lines.get(at).text.isEmpty() ? null : this.lay(canvas, lines, at, w, h);
		}
		if (this.now != null) {
			float since = (millis - lines.get(this.index).at) / 1000.0F;
			if (since > this.now.letters.get(this.now.letters.size() - 1).at + STAYS) {
				// a long part without words
				this.before = this.now;
				this.left = time;
				this.now = null;
			} else {
				if (place == WORLD) {
					this.follow(canvas, this.now, 1.0F - (float)Math.exp(-passed * 7.0F));
				}
				this.show(canvas, this.now, x, y, since, -1.0F, color, time);
			}
		}
		if (this.before != null) {
			float going = Ease.still ? GOES : time - this.left;
			if (going >= GOES + 0.15F || going < 0.0F || Ease.still) {
				this.before = null;
			} else {
				this.show(canvas, this.before, x, y, 1000.0F, going, color, time);
			}
		}
	}

	/** A line for the editor, written again and again. */
	public void sample(final Canvas canvas, final String text, final float x, final float y, final float w, final float h, final float scale, final int color, final float time) {
		if (this.sample == null || !this.sample.get(0).text.equals(text)) {
			this.sample = Lyrics.sample(text);
		}
		this.draw(canvas, this.sample, (long)(time % 5.0F * 1000.0F), FRAMED, x, y, w, h, scale, color, time);
	}

	/** The line sung then; {@code now}: the one shown, kept when the song seems to go back by a hair (its position was just measured again). */
	private static int at(final List<Lyrics.Line> lines, final long millis, final int now) {
		if (now >= 0 && now < lines.size() && millis < lines.get(now).at && lines.get(now).at - millis < 300) {
			return now;
		}
		int low = 0;
		int high = lines.size() - 1;
		while (low <= high) {
			int middle = (low + high) >>> 1;
			if (lines.get(middle).at <= millis) {
				low = middle + 1;
			} else {
				high = middle - 1;
			}
		}
		return high;
	}

	// ── its layout ──

	/** Always the same for a line of a song. */
	private static int chance(final String text, final int index, final int salt) {
		int mixed = (text.hashCode() * 31 + index) * 0x9E3779B1 + salt * 0x85EBCA6B;
		mixed ^= mixed >>> 15;
		mixed *= 0x2C1B3C6D;
		return (mixed ^ mixed >>> 12) & 0x7FFFFFFF;
	}

	private Shown lay(final Canvas canvas, final List<Lyrics.Line> lines, final int index, final float w, final float h) {
		String text = lines.get(index).text;
		Shown shown = new Shown();
		shown.foreign = canvas.foreign(TYPE, text);
		shown.entry = ENTRIES[chance(text, index, 1) % ENTRIES.length];
		boolean framed = this.place == FRAMED;
		String[] words = whole(text) ? new String[] { text } : text.split(" ");
		Layout look = LAYOUTS[(this.look.ordinal() + 1 + chance(text, index, 2) % (LAYOUTS.length - 1)) % LAYOUTS.length];
		if (look == Layout.STAIRS && (framed || words.length < 3 || words.length > 6 || text.length() > 30) || look == Layout.BROKEN && (framed || words.length < 4)) {
			look = this.look == Layout.RIGHT ? Layout.LEFT : Layout.RIGHT;
		}
		this.look = look;

		float big = text.length() <= 10 ? 1.55F : text.length() <= 20 ? 1.2F : text.length() <= 34 ? 0.95F : 0.76F;
		float areaW = framed ? w : canvas.width();
		float areaH = framed ? h : canvas.height();
		float room = (framed ? 1.0F : look == Layout.HIGH || look == Layout.LOW ? 0.6F : look == Layout.STAIRS ? 0.9F : 0.36F) * areaW / (big * this.scale);
		float side = look == Layout.LEFT ? -1.0F : look == Layout.RIGHT ? 1.0F : 0.0F;
		this.rows(canvas, shown, words, look, side, room);

		// as big as there is room for
		float fits = Math.min(1.0F, (framed ? 0.96F : 0.5F) * areaH / (shown.high * big * this.scale));
		float factor = big * this.scale * Math.min(fits, (framed ? 1.0F : 0.86F) * areaW / (shown.wide * big * this.scale));
		for (Letter letter : shown.letters) {
			letter.x *= factor;
			letter.y *= factor;
			letter.size *= factor;
			letter.half *= factor;
		}
		shown.wide *= factor;
		shown.high *= factor;
		this.times(shown, index + 1 < lines.size() ? (lines.get(index + 1).at - lines.get(index).at) / 1000.0F : 4.0F);

		if (framed) {
			shown.x = w / 2.0F + side * (w - shown.wide) / 2.0F;
			shown.y = h / 2.0F;
		} else if (this.place == WORLD) {
			float turn = 11.0F + chance(text, index, 3) % 12;
			shown.yaw = this.yaw + (side != 0.0F ? side * turn : (chance(text, index, 4) % 15 - 7));
			shown.pitch = Ease.clamp(this.pitch, -50.0F, 30.0F) + (look == Layout.LOW ? 13.0F : -7.0F - chance(text, index, 5) % 7);
			shown.closer = side != 0.0F ? side * 0.6F : (chance(text, index, 6) % 11 - 5) * 0.1F;
			this.follow(canvas, shown, 1.0F);
		} else {
			// clear of the middle, where one aims
			float margin = 0.07F * areaW;
			shown.x = side < 0.0F ? margin + shown.wide / 2.0F : side > 0.0F ? areaW - margin - shown.wide / 2.0F
				: areaW / 2.0F + (look == Layout.HIGH || look == Layout.LOW ? 0.0F : (chance(text, index, 3) % 2 == 0 ? -0.5F : 0.5F) * (areaW - margin * 2.0F - shown.wide) * 0.8F);
			float wanted = look == Layout.HIGH ? 0.2F : look == Layout.LOW ? 0.73F : side == 0.0F ? 0.34F : 0.3F + 0.14F * (chance(text, index, 4) % 4);
			shown.y = wanted * areaH;
			this.clear(shown, side, areaW, areaH);
		}
		return shown;
	}

	/** Moves a line to where it covers the least of what is on the screen, as close as can be to where it wanted to be. */
	private void clear(final Shown shown, final float side, final float areaW, final float areaH) {
		List<float[]> taken = new ArrayList<>(this.taken.get());
		// where one aims
		taken.add(new float[] { areaW / 2.0F - 45.0F, areaH / 2.0F - 45.0F, 90.0F, 90.0F });
		float top = 0.05F * areaH + shown.high / 2.0F;
		float bottom = Math.max(top, 0.87F * areaH - shown.high / 2.0F);
		float left = 0.04F * areaW + shown.wide / 2.0F;
		float right = Math.max(left, areaW - left);
		float wantedX = Ease.clamp(shown.x, left, right);
		float wantedY = Ease.clamp(shown.y, top, bottom);
		float best = Float.MAX_VALUE;
		for (int across = 0; across < 9; across++) {
			// from a side, only towards the middle; else one way then the other
			float shift = side != 0.0F ? -side * across * 0.05F : (across % 2 == 0 ? 1 : -1) * ((across + 1) / 2) * 0.06F;
			float x = Ease.clamp(wantedX + shift * areaW, left, right);
			for (int down = 0; down <= 16; down++) {
				float y = down == 16 ? wantedY : top + (bottom - top) * down / 15.0F;
				float covered = 0.0F;
				for (float[] box : taken) {
					float w = Math.min(x + shown.wide / 2.0F, box[0] + box[2]) - Math.max(x - shown.wide / 2.0F, box[0]) + 16.0F;
					float h = Math.min(y + shown.high / 2.0F, box[1] + box[3]) - Math.max(y - shown.high / 2.0F, box[1]) + 8.0F;
					covered += w > 0.0F && h > 0.0F ? w * h : 0.0F;
				}
				float cost = 6.0F * covered / (shown.wide * shown.high) + Math.abs(y - wantedY) / areaH + Math.abs(x - wantedX) / areaW * 1.3F;
				if (cost < best) {
					best = cost;
					shown.x = x;
					shown.y = y;
				}
			}
		}
	}

	/** Its letters hold together (Arabic, Hebrew, the writings of India…): a word, or all of it, comes at once. */
	private static boolean whole(final String text) {
		for (int i = 0; i < text.length(); i++) {
			char letter = text.charAt(i);
			if (letter >= 0x0590 && letter <= 0x08FF || letter >= 0x0900 && letter <= 0x109F || letter >= 0x1780 && letter <= 0x17FF || letter >= 0xFB1D && letter <= 0xFEFC) {
				return true;
			}
		}
		return false;
	}

	/** What one reads as one letter: with its accents, and both halves of an emoji. */
	private static List<String> letters(final String word) {
		List<String> letters = new ArrayList<>();
		BreakIterator breaks = BreakIterator.getCharacterInstance();
		breaks.setText(word);
		for (int from = breaks.first(), to = breaks.next(); to != BreakIterator.DONE; from = to, to = breaks.next()) {
			letters.add(word.substring(from, to));
		}
		return letters;
	}

	/** Puts the letters in rows, at size 1, around the middle of the line. */
	private void rows(final Canvas canvas, final Shown shown, final String[] words, final Layout look, final float side, final float widest) {
		int loud = -1;
		if (words.length > 1 && !shown.foreign) {
			for (int i = 0; i < words.length; i++) {
				if (words[i].length() >= 4 && (loud < 0 || words[i].length() >= words[loud].length())) {
					loud = i;
				}
			}
		}
		float[] wides = new float[words.length];
		float least = 0.0F;
		for (int i = 0; i < words.length; i++) {
			wides[i] = canvas.width(TYPE, words[i]) * (i == loud ? LOUD : 1.0F);
			least = Math.max(least, wides[i]);
		}
		// rows of about the same length, not one word alone in the last
		int count = count(wides, widest);
		float room = widest;
		while (room * 0.95F >= least && count(wides, room * 0.95F) == count) {
			room *= 0.95F;
		}
		List<List<Letter>> rows = new ArrayList<>();
		List<Letter> row = new ArrayList<>();
		float pen = 0.0F;
		int inRow = 0;
		for (int i = 0; i < words.length; i++) {
			float size = i == loud ? LOUD : 1.0F;
			float wide = wides[i];
			boolean cut = wide > widest && packed(words[i]);
			boolean alone = look == Layout.STAIRS || look == Layout.BROKEN && inRow >= 2;
			if (!row.isEmpty() && (alone || pen + SPACE + wide > room)) {
				rows.add(row);
				row = new ArrayList<>();
				pen = 0.0F;
				inRow = 0;
			}
			if (!row.isEmpty()) {
				pen += SPACE;
			}
			inRow++;
			List<String> letters = whole(words[i]) ? java.util.Collections.singletonList(words[i]) : letters(words[i]);
			StringBuilder written = new StringBuilder();
			float from = pen;
			float start = 0.0F;
			for (String one : letters) {
				written.append(one);
				float end = canvas.width(TYPE, written.toString()) * size;
				if (cut && from + end > widest && from + start > 0.0F) {
					// a text without spaces (Japanese, Chinese)
					rows.add(row);
					row = new ArrayList<>();
					from = -start;
				}
				Letter letter = new Letter(one, i == loud);
				letter.size = size;
				letter.half = canvas.width(TYPE, one) * size / 2.0F;
				// its end is known with what is before it
				letter.x = from + end - letter.half;
				row.add(letter);
				start = end;
			}
			pen = from + start;
		}
		rows.add(row);

		float longest = 0.0F;
		float high = 0.0F;
		for (List<Letter> one : rows) {
			longest = Math.max(longest, end(one));
			high += tall(one);
		}
		float step = look == Layout.STAIRS ? Math.min(SIZE * 1.1F, longest * 0.6F) : look == Layout.BROKEN ? longest * 0.24F : 0.0F;
		float y = -high / 2.0F;
		float leftmost = Float.MAX_VALUE;
		float rightmost = -Float.MAX_VALUE;
		for (int i = 0; i < rows.size(); i++) {
			List<Letter> one = rows.get(i);
			float end = end(one);
			float x = look == Layout.STAIRS ? i * step : side < 0.0F ? 0.0F : side > 0.0F ? longest - end : (longest - end) / 2.0F + (i % 2 == 0 ? -step : step);
			float tall = tall(one);
			for (Letter letter : one) {
				letter.x += x;
				// on the same feet, whatever their size
				letter.y = y + tall * 0.5F + (tall / ROW - letter.size) * SIZE * 0.355F;
				shown.letters.add(letter);
			}
			leftmost = Math.min(leftmost, x);
			rightmost = Math.max(rightmost, x + end);
			y += tall;
		}
		for (Letter letter : shown.letters) {
			letter.x -= (leftmost + rightmost) / 2.0F;
		}
		shown.wide = Math.max(1.0F, rightmost - leftmost);
		shown.high = high;
	}

	/** How many rows these words take. */
	private static int count(final float[] wides, final float room) {
		int count = 1;
		float pen = 0.0F;
		for (float wide : wides) {
			if (pen > 0.0F && pen + SPACE + wide > room) {
				count++;
				pen = 0.0F;
			}
			pen += (pen > 0.0F ? SPACE : 0.0F) + wide;
		}
		return count;
	}

	/** Written without spaces (Japanese, Chinese): it can be cut anywhere. */
	private static boolean packed(final String word) {
		return word.codePoints().anyMatch(letter -> letter >= 0x2E80 && letter <= 0x9FFF || letter >= 0xAC00 && letter <= 0xD7A3 || letter >= 0x20000);
	}

	private static float end(final List<Letter> row) {
		Letter last = row.get(row.size() - 1);
		return last.x + last.half;
	}

	private static float tall(final List<Letter> row) {
		float tall = 1.0F;
		for (Letter letter : row) {
			tall = Math.max(tall, letter.size);
		}
		return tall * ROW;
	}

	/** When each letter comes: over most of the time the line is sung, never slower than one reads. */
	private void times(final Shown shown, final float lasts) {
		if (Ease.still) {
			return;
		}
		float weight = 0.0F;
		for (Letter letter : shown.letters) {
			letter.at = weight;
			weight += Character.isLetterOrDigit(letter.text.codePointAt(0)) ? letter.loud ? 1.3F : 1.0F : 2.6F;
		}
		float each = Math.min(0.085F, Math.max(0.1F, lasts * 0.7F) / Math.max(1.0F, weight));
		for (Letter letter : shown.letters) {
			letter.at *= each;
		}
	}

	// ── its drawing ──

	/** In the world, a line stays where it came; when one turns too far from it, it follows, so that all of it can be read. */
	private void follow(final Canvas canvas, final Shown line, final float part) {
		double half = Math.tan(Math.toRadians(this.fov) / 2.0);
		float across = (float)Math.toDegrees(Math.atan(half * canvas.width() / canvas.height()) - line.wide / 2.0F / BLOCK / AWAY * 1.15F) - 3.0F;
		float up = this.fov / 2.0F - (float)Math.toDegrees(line.high / 2.0F / BLOCK / AWAY * 1.15F) - 4.0F;
		float off = (line.yaw - this.yaw) % 360.0F;
		off = off > 180.0F ? off - 360.0F : off < -180.0F ? off + 360.0F : off;
		line.yaw += (Ease.clamp(off, -Math.max(0.0F, across), Math.max(0.0F, across)) - off) * part;
		float over = line.pitch - this.pitch;
		line.pitch += (Ease.clamp(over, -Math.max(0.0F, up), Math.max(0.0F, up)) - over) * part;
	}

	/** {@code since}: for how long it is sung; {@code going}: for how long it is leaving, under 0 when it stays. */
	private void show(final Canvas canvas, final Shown line, final float x, final float y, final float since, final float going, final int color, final float time) {
		// the shadows first: they are in the same texture, and under all the letters
		if (!line.foreign) {
			this.pass(canvas, line, x, y, since, going, 0, time, true);
		}
		this.pass(canvas, line, x, y, since, going, color, time, false);
	}

	private void pass(final Canvas canvas, final Shown line, final float x, final float y, final float since, final float going, final int color, final float time, final boolean shadow) {
		float drift = Ease.still ? 0.0F : (float)Math.sin(time * 0.9F) * 3.0F;
		int count = line.letters.size();
		for (int i = 0; i < count; i++) {
			Letter letter = line.letters.get(i);
			float t = since - letter.at;
			if (t < 0.0F) {
				break;
			}
			float come = Ease.out(t / COMES);
			float rest = 1.0F - come;
			float alpha = Ease.still ? 1.0F : Ease.clamp(t / 0.16F);
			float shiftX = 0.0F;
			float shiftY = drift;
			float zoom = 1.0F;
			if (line.entry == Entry.RISE) {
				shiftY += rest * 46.0F * letter.size;
			} else if (line.entry == Entry.DROP) {
				shiftY -= rest * 46.0F * letter.size;
			} else if (line.entry == Entry.SIDE) {
				shiftX = rest * 60.0F * letter.size;
			} else {
				zoom = 1.0F + rest * 0.9F;
			}
			if (going >= 0.0F) {
				// in a frame the next one comes at the same place
				float gone = Ease.clamp(this.place == FRAMED ? going / 0.14F : (going - 0.15F * i / count) / GOES);
				alpha *= 1.0F - gone;
				shiftY -= gone * gone * 26.0F;
				zoom *= 1.0F + gone * 0.08F;
			}
			if (alpha <= 0.01F) {
				continue;
			}
			float atX = letter.x + shiftX;
			float atY = letter.y + shiftY;
			if (this.place == WORLD) {
				if (!this.find(canvas, line, atX, atY)) {
					continue;
				}
				atX = this.spotX;
				atY = this.spotY;
				zoom *= this.spotZoom;
			} else {
				atX += x + line.x;
				atY += y + line.y;
			}
			float size = letter.size * zoom;
			canvas.push();
			canvas.move(atX, atY);
			canvas.zoom(0.0F, 0.0F, size);
			if (shadow) {
				canvas.fade(alpha * alpha * 0.65F);
				canvas.text(TYPE, letter.text, -letter.half / letter.size + 2.0F, 5.0F, 0xFF000000);
			} else {
				canvas.fade(alpha);
				canvas.text(TYPE, letter.text, -letter.half / letter.size, 0.0F, letter.loud ? color : View.TEXT);
			}
			canvas.pop();
		}
	}

	private float spotX;
	private float spotY;
	private float spotZoom;

	/** Where this place of a line of the world is on the screen, and how big things are there; false: behind. */
	private boolean find(final Canvas canvas, final Shown line, final float x, final float y) {
		// around the one who looks, closer and closer from one end to the other: the letters are as far
		// from each other as they are big
		double along = x / BLOCK / AWAY;
		double away = AWAY * Math.exp(-line.closer * along);
		double yaw = Math.toRadians(line.yaw) + (Math.abs(line.closer) < 0.01F ? along : (Math.exp(line.closer * along) - 1.0) / line.closer);
		// on a straight line for the one who looks, not on a circle
		double facing = Math.max(0.3, Math.cos(yaw - Math.toRadians(this.yaw)));
		float toX = (float)(-Math.sin(yaw) * away);
		float toY = (float)(-Math.tan(Math.toRadians(line.pitch)) * away * facing - y / BLOCK / facing);
		float toZ = (float)(Math.cos(yaw) * away);
		float sinYaw = (float)Math.sin(Math.toRadians(this.yaw));
		float cosYaw = (float)Math.cos(Math.toRadians(this.yaw));
		float sinPitch = (float)Math.sin(Math.toRadians(this.pitch));
		float cosPitch = (float)Math.cos(Math.toRadians(this.pitch));
		float ahead = -toX * sinYaw + toZ * cosYaw;
		float depth = ahead * cosPitch - toY * sinPitch;
		if (depth < 0.5F) {
			return false;
		}
		float half = canvas.height() / 2.0F;
		float per = half / (float)Math.tan(Math.toRadians(this.fov) / 2.0) / depth;
		this.spotX = canvas.width() / 2.0F - (toX * cosYaw + toZ * sinYaw) * per;
		this.spotY = half - (ahead * sinPitch + toY * cosPitch) * per;
		// a flat screen draws what is on its sides further apart: as much bigger
		this.spotZoom = per / BLOCK * (float)away / depth;
		return true;
	}
}
