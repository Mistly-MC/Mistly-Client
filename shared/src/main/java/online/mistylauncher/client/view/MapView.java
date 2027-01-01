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

import java.util.List;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Ground;
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.draw.Type;
import online.mistylauncher.client.map.Waypoint;

/**
 * The mini-map: the ground around the player, north up, in a dark ring with the four directions on it;
 * the waypoints, those too far held on its edge; the player, a white pointer. Under it, where one is.
 * Lengths are units of a {@link Canvas}, times {@code size}.
 */
public final class MapView {
	/** How many blocks are seen from side to side, in a window of 1920 × 1080: {@link #near}. */
	public static final int[] BLOCKS = { 100, 150, 300 };
	/** The ground, from side to side. */
	private static final float WIDE = 300.0F;
	/** What is around it: the ring, and the directions a little further. */
	private static final float AROUND = 14.0F;
	private static final float RING = 9.0F;
	private static final float PILL_GAP = 28.0F;
	private static final float PILL_HIGH = 38.0F;
	private static final int DARK = 0xD90A0A0C;
	private static final int SOLID = 0xFF0A0A0C;
	private static final int TURNS = 128;
	private static final int COLUMNS = 16;
	/** The pointer, in pixels as on the maps of the game: dark around, white, grey where it ends. */
	private static final String[] POINTER = {
		"...K...",
		"..KWK..",
		"..KWK..",
		".KWWWK.",
		".KWWWK.",
		"KWWWWWK",
		"KGWGWGK",
		".KKKKK.",
	};
	/** How wide each of its pixels is, and the room it turns in. */
	private static final float DOT = 3.7F;
	private static final float ARROW = 42.0F;

	private final Ground ground = new Ground(Target.PICTURES + 14);
	private final Picture arrows = new Picture(Target.PICTURES + 18, MapView::arrows);
	private final Object sample = new Object();

	/** Settings: round, or square with round corners; where one is written under it; the one of {@link #BLOCKS}. */
	public boolean round = true;
	public boolean info = true;
	public int near = 1;
	/** North, east, south, west: a letter each. */
	private String letters = "";
	private final String[] sides = new String[4];

	// made again when its size changes
	private float size;
	private Type letter;
	private Type text;
	// what is written under it
	private int writtenX;
	private int writtenZ;
	private String saidX;
	private String saidZ;

	/** As wide as this, in units, at its usual size. */
	public static float wide() {
		return WIDE + AROUND * 2.0F;
	}

	public static float high(final boolean info) {
		return wide() + (info ? PILL_GAP - AROUND + PILL_HIGH : 0.0F);
	}

	/** The directions, in the language of the game: "NESW". */
	public void letters(final String letters) {
		if (!letters.equals(this.letters) && letters.length() == 4) {
			this.letters = letters;
			for (int i = 0; i < 4; i++) {
				this.sides[i] = letters.substring(i, i + 1);
			}
		}
	}

	/** The pixels of a block: whole, or some would be wider than others. */
	private int zoom(final Canvas canvas, final float size) {
		return Math.max(1, Math.round(WIDE / BLOCKS[Math.max(0, Math.min(BLOCKS.length - 1, this.near))] * canvas.scale() * size));
	}

	/** In each tick of the game, with the block the player is on. */
	public void follow(final Canvas canvas, final float size, final Object world, final int x, final int z, final Ground.Source source) {
		int blocks = Math.round(WIDE / 2.0F * canvas.scale() * size) / this.zoom(canvas, size) + 18;
		this.ground.follow(world, x >> 4, z >> 4, Math.min(Ground.REACH, blocks / 16 + 1), source);
	}

	/** Out of a world: a made-up place, for the editor. */
	public void sample(final Canvas canvas, final float x, final float y, final float size, final String biome) {
		this.follow(canvas, size, this.sample, -550, 1029, (chunkX, chunkZ) -> {
			int[] colors = new int[256];
			for (int i = 0; i < 256; i++) {
				int blockX = (chunkX << 4) + (i & 15);
				int blockZ = (chunkZ << 4) + (i >> 4);
				colors[i] = 0xFF000000 | Preview.land(blockX * 0.28, blockZ * 0.28, (blockX + blockZ & 1) == 0);
			}
			return colors;
		});
		this.draw(canvas, x, y, size, -549.5, 1029.5, 140.0F, biome, null, "");
	}

	/** Draws it with its top left corner there; {@code points}: null, none. */
	public void draw(final Canvas canvas, final float x, final float y, final float size, final double atX, final double atZ, final float yaw, final String biome,
		final List<Waypoint> points, final String dimension) {
		if (size != this.size) {
			this.size = size;
			this.letter = View.bold(17.0F * size, 0.0F);
			this.text = View.medium(20.0F * size, -0.01F);
		}
		float half = WIDE / 2.0F * size;
		float middleX = x + (WIDE / 2.0F + AROUND) * size;
		float middleY = y + (WIDE / 2.0F + AROUND) * size;
		float corner = this.round ? half : 30.0F * size;
		float ring = RING * size;
		canvas.round(middleX - half - ring, middleY - half - ring, (half + ring) * 2.0F, (half + ring) * 2.0F, corner + ring, DARK);
		int zoom = this.zoom(canvas, size);
		this.ground.draw(canvas, atX, atZ, middleX, middleY, half, corner, zoom);
		// over the steps of its edge
		canvas.ring(middleX - half - 2.0F, middleY - half - 2.0F, half * 2.0F + 4.0F, half * 2.0F + 4.0F, corner + 2.0F, 4.0F, SOLID);
		for (int i = 0; i < 4 && this.sides[i] != null; i++) {
			float sideX = middleX + (i == 1 ? half : i == 3 ? -half : 0.0F);
			float sideY = middleY + (i == 0 ? -half : i == 2 ? half : 0.0F);
			canvas.disc(sideX, sideY, AROUND * size, SOLID);
			canvas.centered(this.letter, this.sides[i], sideX, sideY, i == 0 ? View.WHITE : View.MUTED);
		}
		if (points != null) {
			this.points(canvas, points, dimension, middleX, middleY, half, atX, atZ, zoom / canvas.scale(), size);
		}
		if (this.info) {
			this.where(canvas, middleX, middleY + half + PILL_GAP * size, (int)Math.floor(atX), (int)Math.floor(atZ), biome, size);
		}
		int turn = Math.round((yaw + 180.0F) / 360.0F * TURNS) & TURNS - 1;
		this.arrows.cell(canvas, turn % COLUMNS, turn / COLUMNS, COLUMNS, TURNS / COLUMNS, ARROW * size, middleX, middleY, 1.0F, false, View.WHITE);
	}

	private void points(final Canvas canvas, final List<Waypoint> points, final String dimension, final float middleX, final float middleY, final float half,
		final double atX, final double atZ, final float block, final float size) {
		float most = half - 4.0F * size;
		for (int i = 0; i < points.size(); i++) {
			Waypoint point = points.get(i);
			if (!point.shown || !point.dimension.equals(dimension)) {
				continue;
			}
			float toX = (float)(point.x + 0.5 - atX) * block;
			float toY = (float)(point.z + 0.5 - atZ) * block;
			float far = this.round && !Canvas.square ? (float)Math.sqrt(toX * toX + toY * toY) : Math.max(Math.abs(toX), Math.abs(toY));
			boolean out = far > most;
			if (out) {
				toX *= most / far;
				toY *= most / far;
			}
			float wide = (out ? 23.0F : 28.0F) * size;
			float edge = wide + 5.0F * size;
			canvas.round(middleX + toX - edge / 2.0F, middleY + toY - edge / 2.0F, edge, edge, edge * 0.33F, 0xE60A0A0C);
			chip(canvas, point.icon, point.color, middleX + toX, middleY + toY, wide);
		}
	}

	/** A waypoint: its item, in a ring of its colour. */
	static void chip(final Canvas canvas, final String icon, final int color, final float centerX, final float centerY, final float size) {
		canvas.round(centerX - size / 2.0F, centerY - size / 2.0F, size, size, size * 0.3F, 0xFF111114);
		canvas.ring(centerX - size / 2.0F, centerY - size / 2.0F, size, size, size * 0.3F, Math.max(2.0F, size * 0.065F), color);
		canvas.item(icon, centerX, centerY, size * 0.68F);
	}

	private void where(final Canvas canvas, final float middleX, final float y, final int x, final int z, final String biome, final float size) {
		if (this.saidX == null || x != this.writtenX || z != this.writtenZ) {
			this.writtenX = x;
			this.writtenZ = z;
			this.saidX = Integer.toString(x);
			this.saidZ = Integer.toString(z);
		}
		float gap = 7.0F * size;
		float between = 16.0F * size;
		float side = 18.0F * size;
		float labelX = canvas.width(this.text, "X");
		float labelZ = canvas.width(this.text, "Z");
		float wideX = canvas.width(this.text, this.saidX);
		float wideZ = canvas.width(this.text, this.saidZ);
		float numbers = labelX + gap + wideX + between + labelZ + gap + wideZ;
		String place = biome.isEmpty() ? "" : canvas.cut(this.text, biome, wide() * size - side * 2.0F - numbers - between);
		float wide = numbers + side * 2.0F + (place.isEmpty() ? 0.0F : between + canvas.width(this.text, place));
		float high = PILL_HIGH * size;
		float middle = y + high / 2.0F;
		canvas.round(middleX - wide / 2.0F, y, wide, high, 14.0F * size, DARK);
		float at = middleX - wide / 2.0F + side;
		canvas.text(this.text, "X", at, middle, View.MUTED);
		at += labelX + gap;
		canvas.text(this.text, this.saidX, at, middle, View.TEXT);
		at += wideX + between;
		canvas.text(this.text, "Z", at, middle, View.MUTED);
		at += labelZ + gap;
		canvas.text(this.text, this.saidZ, at, middle, View.TEXT);
		if (!place.isEmpty()) {
			canvas.text(this.text, place, at + wideZ + between, middle, 0xFF8E8E97);
		}
	}

	/** The pointer in all its directions, clockwise from the north. */
	private static void arrows(final int[] argb, final int width, final int height, final float scale) {
		float cell = width / (float)COLUMNS;
		float dot = cell / ARROW * DOT;
		float high = height * COLUMNS / (float)TURNS;
		for (int y = 0; y < height; y++) {
			int row = Math.min(TURNS / COLUMNS - 1, (int)(y / high));
			for (int x = 0; x < width; x++) {
				int column = Math.min(COLUMNS - 1, (int)(x / cell));
				double angle = Math.PI * 2.0 * (row * COLUMNS + column) / TURNS;
				float sin = (float)Math.sin(angle) / dot;
				float cos = (float)Math.cos(angle) / dot;
				int alpha = 0;
				int light = 0;
				// 16 places in each pixel: its edges are smooth once it is turned
				for (int i = 0; i < 16; i++) {
					float toX = x + (i % 4 + 0.5F) / 4.0F - (column + 0.5F) * cell;
					float toY = y + (i / 4 + 0.5F) / 4.0F - (row + 0.5F) * high;
					int at = (int)Math.floor(toX * cos + toY * sin + POINTER[0].length() / 2.0F);
					int down = (int)Math.floor(toY * cos - toX * sin + POINTER.length / 2.0F);
					char seen = at < 0 || down < 0 || down >= POINTER.length || at >= POINTER[0].length() ? '.' : POINTER[down].charAt(at);
					if (seen != '.') {
						alpha++;
						light += seen == 'W' ? 0xFF : seen == 'G' ? 0xC9 : 0x0A;
					}
				}
				if (alpha > 0) {
					int grey = light / alpha;
					argb[y * width + x] = alpha * 255 / 16 << 24 | grey << 16 | grey << 8 | grey;
				}
			}
		}
	}
}
