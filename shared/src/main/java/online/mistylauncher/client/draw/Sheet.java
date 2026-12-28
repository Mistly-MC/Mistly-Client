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

package online.mistylauncher.client.draw;

import java.util.Arrays;

/**
 * The texture of the letters, icons and rounded corners, drawn here at the size they have on
 * screen the first time they are needed: sharp at every window size, and one texture for the whole
 * interface. It grows when it is full, and starts again from empty when the window changes size.
 */
final class Sheet {
	private static final int WIDTH = 1024;
	private static final int MAX_HEIGHT = 4096;
	/** The letters are drawn at four places between two pixels: even spacing without blur. */
	static final int PHASES = 4;

	/** A picture in the sheet, in its pixels, and where it goes from the point it is drawn at. */
	static final class Cell {
		int x;
		int y;
		int width;
		int height;
		int left;
		int top;
	}

	private static final Cell NONE = new Cell();
	/** How thick the strokes of the mark are, on its grid of 24. */
	private static final float MARK_STROKE = 1.9F;

	private byte[] alpha = new byte[WIDTH * 512];
	private int height = 512;
	private int rowX;
	private int rowY;
	private int rowHeight;
	private int dirtyFrom;
	private int dirtyTo;
	private boolean full;
	/** Changes each time the cells given before are no longer good. */
	int generation = 1;

	private long[] keys = new long[1024];
	private Cell[] cells = new Cell[1024];
	private int count;
	/** A fully white spot, for the plain rectangles. */
	Cell white;

	Sheet() {
		this.clear();
	}

	/** Forgets everything: the window has another size. */
	void clear() {
		Arrays.fill(this.alpha, (byte)0);
		Arrays.fill(this.cells, null);
		this.count = 0;
		this.rowX = 0;
		this.rowY = 0;
		this.rowHeight = 0;
		this.full = false;
		this.generation++;
		this.white = this.place(6, 6, 0, 0);
		for (int y = 1; y < 5; y++) {
			Arrays.fill(this.alpha, (this.white.y + y) * WIDTH + this.white.x + 1, (this.white.y + y) * WIDTH + this.white.x + 5, (byte)255);
		}
		this.dirtyFrom = 0;
		this.dirtyTo = this.height;
	}

	/** Before a frame: a sheet that was too small for the last one starts again. */
	void begin() {
		if (this.full) {
			this.clear();
		}
	}

	void upload(final Target target) {
		if (this.dirtyTo > this.dirtyFrom) {
			target.sheet(this.alpha, WIDTH, this.height, this.dirtyFrom, this.dirtyTo);
			this.dirtyFrom = this.height;
			this.dirtyTo = 0;
		}
	}

	float width() {
		return WIDTH;
	}

	float height() {
		return this.height;
	}

	// ── what it holds ──

	Cell letter(final Outlines font, final int weight, final int halfPixels, final int phase, final int letter) {
		long key = 1L << 60 | (long)weight << 40 | (long)halfPixels << 24 | (long)phase << 20 | letter;
		Cell known = this.find(key);
		if (known != null) {
			return known;
		}
		Outlines.Shape shape = font.letter(weight, letter);
		return this.keep(key, shape == null ? NONE : this.fill(shape, halfPixels / 2.0F, phase / (float)PHASES));
	}

	/** An icon, {@code stroke} hundredths of its 24-wide grid thick. */
	Cell icon(final Outlines font, final String name, final int size, final int stroke) {
		long key = 2L << 60 | (long)stroke << 48 | (long)size << 32 | name.hashCode() & 0xFFFFFFFFL;
		Cell known = this.find(key);
		if (known != null) {
			return known;
		}
		float half = stroke / 2400.0F * size / 2.0F;
		int room = 1 + (int)Math.ceil(half);
		Cell cell = this.place(size + 2 * room, size + 2 * room, -room, -room);
		for (float[] line : font.icon(name).points) {
			for (int p = 0; p < Math.max(1, line.length / 2 - 1); p++) {
				int next = Math.min(p + 1, line.length / 2 - 1);
				this.stroke(cell, line[p * 2] * size + room, line[p * 2 + 1] * size + room, line[next * 2] * size + room, line[next * 2 + 1] * size + room, half);
			}
		}
		return this.keep(key, cell);
	}

	/**
	 * Mistly's mark, flat: the "mistly" icon with its cloud filled, on a grid this wide. What it covers is
	 * around the point it is drawn at.
	 */
	Cell mark(final Outlines font, final int size) {
		long key = 4L << 60 | size;
		Cell known = this.find(key);
		if (known != null) {
			return known;
		}
		float[][] lines = font.icon("mistly").points;
		float minX = 1.0F;
		float maxX = 0.0F;
		float minY = 1.0F;
		float maxY = 0.0F;
		for (float[] line : lines) {
			for (int p = 0; p < line.length; p += 2) {
				minX = Math.min(minX, line[p]);
				maxX = Math.max(maxX, line[p]);
				minY = Math.min(minY, line[p + 1]);
				maxY = Math.max(maxY, line[p + 1]);
			}
		}
		float half = size * MARK_STROKE / 48.0F;
		int room = 2 + (int)Math.ceil(half);
		int w = (int)Math.ceil((maxX - minX) * size) + 2 * room;
		int h = (int)Math.ceil((maxY - minY) * size) + 2 * room;
		Cell cell = this.place(w, h, -w / 2, -h / 2);
		if (cell == NONE) {
			return cell;
		}
		float dx = room - minX * size;
		float dy = room - minY * size;
		for (float[] line : lines) {
			for (int p = 0; p + 3 < line.length; p += 2) {
				this.stroke(cell, line[p] * size + dx, line[p + 1] * size + dy, line[p + 2] * size + dx, line[p + 3] * size + dy, half);
			}
		}
		// the inside of the cloud, its first line; its edge is already there, smooth
		float[] cloud = lines[0];
		for (int y = 0; y < h; y++) {
			float middle = y + 0.5F - dy;
			for (int x = 0; x < w; x++) {
				float at = x + 0.5F - dx;
				boolean in = false;
				for (int p = 0, last = cloud.length - 2; p < cloud.length; last = p, p += 2) {
					float y0 = cloud[p + 1] * size;
					float y1 = cloud[last + 1] * size;
					if (y0 > middle != y1 > middle && at < cloud[p] * size + (middle - y0) / (y1 - y0) * (cloud[last] - cloud[p]) * size) {
						in = !in;
					}
				}
				if (in) {
					this.alpha[(cell.y + y) * WIDTH + cell.x + x] = (byte)255;
				}
			}
		}
		return this.keep(key, cell);
	}

	/**
	 * The top left quarter of a disc (its radius in quarters of a pixel); of a ring this thick, in
	 * quarters too, when {@code ring} is over 0; what is around the disc when it is under 0.
	 */
	Cell corner(final int quarters, final int ring) {
		long key = 3L << 60 | (long)(ring + 1) << 32 | quarters;
		Cell known = this.find(key);
		if (known != null) {
			return known;
		}
		float radius = quarters / 4.0F;
		int size = (int)Math.ceil(radius);
		Cell cell = this.place(size + 2, size + 2, 0, 0);
		if (cell != NONE) {
			// one more pixel all around, the same as its neighbour: no seam while the interface is zoomed
			for (int y = -1; y <= size; y++) {
				for (int x = -1; x <= size; x++) {
					float distance = (float)Math.hypot(radius - Math.max(0, Math.min(size - 1, x)) - 0.5F, radius - Math.max(0, Math.min(size - 1, y)) - 0.5F);
					float in = Ease.clamp(radius - distance + 0.5F);
					if (ring > 0) {
						in -= Ease.clamp(radius - ring / 4.0F - distance + 0.5F);
					}
					this.alpha[(cell.y + 1 + y) * WIDTH + cell.x + 1 + x] = (byte)Math.round((ring < 0 ? 1.0F - in : in) * 255.0F);
				}
			}
		}
		return this.keep(key, cell);
	}

	// ── drawing in it ──

	/** A letter: the area its outline covers in each pixel, exactly. */
	private Cell fill(final Outlines.Shape shape, final float size, final float shift) {
		float minX = 9.0F;
		float maxX = -9.0F;
		float minY = 9.0F;
		float maxY = -9.0F;
		for (float[] points : shape.points) {
			for (int p = 0; p < points.length; p += 2) {
				minX = Math.min(minX, points[p]);
				maxX = Math.max(maxX, points[p]);
				minY = Math.min(minY, points[p + 1]);
				maxY = Math.max(maxY, points[p + 1]);
			}
		}
		if (minX > maxX) {
			return NONE;
		}
		int left = (int)Math.floor(minX * size + shift) - 1;
		int top = (int)Math.floor(-maxY * size) - 1;
		int w = (int)Math.ceil(maxX * size + shift) + 2 - left;
		int h = (int)Math.ceil(-minY * size) + 1 - top;
		Cell cell = this.place(w, h, left, top);
		if (cell == NONE) {
			return cell;
		}
		float[] area = new float[w * h + 1];
		for (int c = 0; c < shape.points.length; c++) {
			outline(area, w, h, shape.points[c], shape.curve[c], size, shift - left, -top);
		}
		for (int y = 0; y < h; y++) {
			float sum = 0.0F;
			for (int x = 0; x < w; x++) {
				sum += area[y * w + x];
				this.alpha[(cell.y + y) * WIDTH + cell.x + x] = (byte)Math.round(Math.min(1.0F, Math.abs(sum)) * 255.0F);
			}
		}
		return cell;
	}

	private static void outline(final float[] area, final int w, final int h, final float[] points, final boolean[] curve, final float size, final float dx, final float dy) {
		int count = curve.length;
		int first = 0;
		while (first < count && curve[first]) {
			first++;
		}
		// no point on the line at all: it starts between the first and the last one
		boolean bends = first == count;
		float startX = bends ? (points[0] + points[count * 2 - 2]) / 2.0F : points[first * 2];
		float startY = bends ? (points[1] + points[count * 2 - 1]) / 2.0F : points[first * 2 + 1];
		int visits = bends ? count : count - 1;
		float x = startX;
		float y = startY;
		boolean bent = false;
		float bendX = 0.0F;
		float bendY = 0.0F;
		for (int i = 0; i <= visits; i++) {
			boolean end = i == visits;
			int p = bends ? i % count : (first + 1 + i) % count;
			float px = end ? startX : points[p * 2];
			float py = end ? startY : points[p * 2 + 1];
			boolean off = !end && curve[p];
			if (bent) {
				// two bending points in a row: the line goes through their middle
				float toX = off ? (bendX + px) / 2.0F : px;
				float toY = off ? (bendY + py) / 2.0F : py;
				bend(area, w, h, x * size + dx, dy - y * size, bendX * size + dx, dy - bendY * size, toX * size + dx, dy - toY * size);
				x = toX;
				y = toY;
			} else if (!off) {
				edge(area, w, h, x * size + dx, dy - y * size, px * size + dx, dy - py * size);
				x = px;
				y = py;
			}
			bent = off;
			bendX = px;
			bendY = py;
		}
	}

	private static void bend(final float[] area, final int w, final int h, final float x0, final float y0, final float x1, final float y1, final float x2, final float y2) {
		float bow = Math.abs(x0 - 2.0F * x1 + x2) + Math.abs(y0 - 2.0F * y1 + y2);
		int steps = 1 + (int)Math.ceil(Math.sqrt(bow * 2.0F));
		float fromX = x0;
		float fromY = y0;
		for (int i = 1; i <= steps; i++) {
			float t = i / (float)steps;
			float s = 1.0F - t;
			float x = s * s * x0 + 2.0F * s * t * x1 + t * t * x2;
			float y = s * s * y0 + 2.0F * s * t * y1 + t * t * y2;
			edge(area, w, h, fromX, fromY, x, y);
			fromX = x;
			fromY = y;
		}
	}

	/**
	 * One straight edge. For each pixel it goes through, the area to its right is added there and the
	 * rest of its height to the next one: summed from left to right, that gives what is inside.
	 */
	private static void edge(final float[] area, final int w, final int h, final float x0, final float y0, final float x1, final float y1) {
		if (y0 == y1) {
			return;
		}
		boolean down = y0 < y1;
		float top = down ? y0 : y1;
		float bottom = down ? y1 : y0;
		float topX = down ? x0 : x1;
		float slope = (x1 - x0) / (y1 - y0);
		for (int row = Math.max(0, (int)top); row < h && row < bottom; row++) {
			float from = Math.max(top, row);
			float to = Math.min(bottom, row + 1);
			float a = topX + (from - top) * slope;
			float b = topX + (to - top) * slope;
			float left = Math.min(a, b);
			float right = Math.max(a, b);
			float tall = down ? to - from : from - to;
			for (int column = (int)left; column <= (int)right && column < w; column++) {
				float part = right - left < 1.0E-5F ? 1.0F : (Math.min(right, column + 1) - Math.max(left, column)) / (right - left);
				float middle = right - left < 1.0E-5F ? left - column : (Math.min(right, column + 1) + Math.max(left, column)) / 2.0F - column;
				area[row * w + column] += tall * part * (1.0F - middle);
				area[row * w + column + 1] += tall * part * middle;
			}
		}
	}

	/** One line of an icon, with round ends: each pixel by its distance to the line. */
	private void stroke(final Cell cell, final float x0, final float y0, final float x1, final float y1, final float half) {
		if (cell == NONE) {
			return;
		}
		float dx = x1 - x0;
		float dy = y1 - y0;
		float length = dx * dx + dy * dy;
		int fromX = Math.max(0, (int)(Math.min(x0, x1) - half - 1.0F));
		int toX = Math.min(cell.width - 1, (int)(Math.max(x0, x1) + half + 1.0F));
		int fromY = Math.max(0, (int)(Math.min(y0, y1) - half - 1.0F));
		int toY = Math.min(cell.height - 1, (int)(Math.max(y0, y1) + half + 1.0F));
		for (int y = fromY; y <= toY; y++) {
			for (int x = fromX; x <= toX; x++) {
				float px = x + 0.5F - x0;
				float py = y + 0.5F - y0;
				float t = length == 0.0F ? 0.0F : Ease.clamp((px * dx + py * dy) / length);
				int value = Math.round(Ease.clamp(half + 0.5F - (float)Math.hypot(px - t * dx, py - t * dy)) * 255.0F);
				int at = (cell.y + y) * WIDTH + cell.x + x;
				if (value > (this.alpha[at] & 0xFF)) {
					this.alpha[at] = (byte)value;
				}
			}
		}
	}

	// ── its places ──

	private Cell place(final int w, final int h, final int left, final int top) {
		if (this.rowX + w > WIDTH) {
			this.rowY += this.rowHeight;
			this.rowX = 0;
			this.rowHeight = 0;
		}
		while (this.rowY + h > this.height) {
			if (this.height * 2 > MAX_HEIGHT) {
				this.full = true;
				return NONE;
			}
			this.height *= 2;
			this.alpha = Arrays.copyOf(this.alpha, WIDTH * this.height);
			this.dirtyFrom = 0;
			this.dirtyTo = this.height;
		}
		Cell cell = new Cell();
		cell.x = this.rowX;
		cell.y = this.rowY;
		cell.width = w;
		cell.height = h;
		cell.left = left;
		cell.top = top;
		this.rowX += w;
		this.rowHeight = Math.max(this.rowHeight, h);
		this.dirtyFrom = Math.min(this.dirtyFrom, cell.y);
		this.dirtyTo = Math.max(this.dirtyTo, cell.y + h);
		return cell;
	}

	private Cell find(final long key) {
		for (int i = slot(key, this.keys.length); this.cells[i] != null; i = i + 1 & this.keys.length - 1) {
			if (this.keys[i] == key) {
				return this.cells[i];
			}
		}
		return null;
	}

	private Cell keep(final long key, final Cell cell) {
		if (this.full) {
			return cell;
		}
		if (this.count * 2 >= this.keys.length) {
			long[] oldKeys = this.keys;
			Cell[] oldCells = this.cells;
			this.keys = new long[oldKeys.length * 2];
			this.cells = new Cell[oldKeys.length * 2];
			this.count = 0;
			for (int i = 0; i < oldKeys.length; i++) {
				if (oldCells[i] != null) {
					this.keep(oldKeys[i], oldCells[i]);
				}
			}
		}
		int i = slot(key, this.keys.length);
		while (this.cells[i] != null) {
			i = i + 1 & this.keys.length - 1;
		}
		this.keys[i] = key;
		this.cells[i] = cell;
		this.count++;
		return cell;
	}

	private static int slot(final long key, final int size) {
		long mixed = key * 0x9E3779B97F4A7C15L;
		return (int)(mixed >>> 40) & size - 1;
	}
}
