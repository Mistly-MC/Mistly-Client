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

import java.lang.ref.WeakReference;
import java.util.Arrays;

/**
 * The ground seen from above, for the mini-map: the colours of the blocks, kept chunk by chunk as the
 * player goes, and a picture of those around them. A few chunks are looked at in each tick, and the
 * picture is only made again when one of them changed, or when the player gets near its edge, on
 * another thread; between two, it slides under its frame.
 */
public final class Ground {
	/** The game. */
	public interface Source {
		/** The 256 colours of a chunk, west to east then north to south (0: nothing there); null when the game does not have it. */
		int[] chunk(int x, int z);
	}

	/** So many chunks are kept each way. */
	private static final int SIDE = 32;
	/** How far they can be asked for, around the player's. */
	public static final int REACH = SIDE / 2 - 1;
	/** New ones in a tick, at most. */
	private static final int FRESH = 6;
	/** The blocks the picture has in advance, on each side. */
	private static final int MARGIN = 16;
	/** Between two pictures of the same place, in nanoseconds. */
	private static final long PAUSE = 250_000_000L;
	/** The edges of the chunks, where the ground is not known. */
	private static final int GRID = 0x16FFFFFF;
	/** The chunks around one, the nearest first: east in the first 8 bits, south in the others, from -{@link #REACH}. */
	private static final int[] ORDER = order();

	private final int texture;
	private final long[] places = new long[SIDE * SIDE];
	private final int[][] tiles = new int[SIDE * SIDE][];
	/** Not held: a world that is left is a lot of memory. */
	private WeakReference<Object> world = new WeakReference<>(null);
	private int version;
	private int near;
	private int far;
	/** Used on the pictures' thread only. */
	private int[] pixels = new int[0];
	private Shot shot;
	private boolean coming;
	private long askedAt;

	/** What the picture shows: from this block, so many of them each way, each so many pixels wide. */
	private static final class Shot {
		final int x;
		final int z;
		final int blocks;
		final int zoom;
		final int version;

		Shot(final int x, final int z, final int blocks, final int zoom, final int version) {
			this.x = x;
			this.z = z;
			this.blocks = blocks;
			this.zoom = zoom;
			this.version = version;
		}

		/** It has all the blocks around this one, with some to spare. */
		boolean holds(final int blockX, final int blockZ, final int blocks, final int zoom) {
			return blocks == this.blocks && zoom == this.zoom && Math.abs(blockX - this.x - blocks / 2) < MARGIN - 1 && Math.abs(blockZ - this.z - blocks / 2) < MARGIN - 1;
		}
	}

	/** {@code texture}: its number, from {@link Target#PICTURES}. */
	public Ground(final int texture) {
		this.texture = texture;
	}

	private static int[] order() {
		int wide = REACH * 2 + 1;
		long[] sorted = new long[wide * wide];
		for (int i = 0; i < sorted.length; i++) {
			long x = i % wide - REACH;
			long z = i / wide - REACH;
			sorted[i] = (x * x + z * z) << 16 | (z + REACH) << 8 | (x + REACH);
		}
		Arrays.sort(sorted);
		int[] order = new int[sorted.length];
		for (int i = 0; i < order.length; i++) {
			order[i] = (int)sorted[i] & 0xFFFF;
		}
		return order;
	}

	/** Water is no darker when it is deeper than this. */
	public static final int DEEPEST = 10;

	/** The shade of water this deep: 1, light, where it is shallow; 0, then -1, dark. One block in two changes a little sooner, as on the maps of the game. */
	public static int water(final int depth, final int place) {
		float dark = depth * 0.1F + (place & 1) * 0.2F;
		return dark < 0.5F ? 1 : dark > 0.9F ? -1 : 0;
	}

	private static long place(final int x, final int z) {
		return (long)x << 32 | z & 0xFFFFFFFFL;
	}

	private static int slot(final int x, final int z) {
		return (z & SIDE - 1) * SIDE + (x & SIDE - 1);
	}

	/** In each tick: the chunks {@code reach} around this one, in this world; another world has another ground. */
	public void follow(final Object world, final int x, final int z, final int reach, final Source source) {
		if (this.world.get() != world) {
			this.world = new WeakReference<>(world);
			Arrays.fill(this.tiles, null);
			this.version++;
		}
		int fresh = 0;
		for (int i = 0; i < ORDER.length && fresh < FRESH; i++) {
			int toX = (ORDER[i] & 0xFF) - REACH;
			int toZ = (ORDER[i] >> 8) - REACH;
			if (Math.max(Math.abs(toX), Math.abs(toZ)) <= reach && !this.knows(x + toX, z + toZ) && this.take(source, x + toX, z + toZ)) {
				fresh++;
			}
		}
		// what was built or dug since: twice a second around the player, then all of it in turn
		this.near = (this.near + 1) % 9;
		this.take(source, x + (ORDER[this.near] & 0xFF) - REACH, z + (ORDER[this.near] >> 8) - REACH);
		int toX;
		int toZ;
		do {
			this.far = (this.far + 1) % ORDER.length;
			toX = (ORDER[this.far] & 0xFF) - REACH;
			toZ = (ORDER[this.far] >> 8) - REACH;
		} while (Math.max(Math.abs(toX), Math.abs(toZ)) > reach);
		this.take(source, x + toX, z + toZ);
	}

	private boolean knows(final int x, final int z) {
		int slot = slot(x, z);
		return this.tiles[slot] != null && this.places[slot] == place(x, z);
	}

	/** One the game no longer has stays as it was. */
	private boolean take(final Source source, final int x, final int z) {
		int[] colors = source.chunk(x, z);
		if (colors == null) {
			return false;
		}
		for (int i = 0; i < colors.length; i++) {
			colors[i] = tone(colors[i]);
		}
		if (!this.knows(x, z) || !Arrays.equals(colors, this.tiles[slot(x, z)])) {
			this.tiles[slot(x, z)] = colors;
			this.places[slot(x, z)] = place(x, z);
			this.version++;
		}
		return true;
	}

	/** The colours of the game's maps, a little greyer: the points and the arrow stand out. */
	private static int tone(final int argb) {
		if (argb >>> 24 == 0) {
			return 0;
		}
		float red = argb >> 16 & 0xFF;
		float green = argb >> 8 & 0xFF;
		float blue = argb & 0xFF;
		float grey = (red * 0.213F + green * 0.715F + blue * 0.072F) * 0.18F;
		return 0xFF000000 | (int)((red * 0.82F + grey) * 0.95F) << 16 | (int)((green * 0.82F + grey) * 0.95F) << 8 | (int)((blue * 0.82F + grey) * 0.95F);
	}

	/**
	 * Draws it around this block of the world, {@code half} units each way from there, with round corners (as
	 * large as {@code half}: a disc), a block {@code zoom} pixels wide.
	 */
	public void draw(final Canvas canvas, final double x, final double z, final float centerX, final float centerY, final float half, final float corner, final int zoom) {
		int blockX = (int)Math.floor(x);
		int blockZ = (int)Math.floor(z);
		int reach = Math.round(half * canvas.scale());
		int blocks = (reach * 2 + zoom - 1) / zoom + MARGIN * 2;
		boolean there = this.shot != null && this.shot.holds(blockX, blockZ, blocks, zoom);
		if (!this.coming && (!there || this.shot.version != this.version && System.nanoTime() - this.askedAt > PAUSE)) {
			this.make(canvas, new Shot(blockX - blocks / 2, blockZ - blocks / 2, blocks, zoom, this.version));
		}
		if (this.shot == null) {
			return;
		}
		int middleX = Math.round(centerX * canvas.scale());
		int middleY = Math.round(centerY * canvas.scale());
		int left = middleX - (int)Math.round((x - this.shot.x) * this.shot.zoom);
		int top = middleY - (int)Math.round((z - this.shot.z) * this.shot.zoom);
		int round = Canvas.square ? 0 : Math.min(reach, Math.round(corner * canvas.scale()));
		// the corners in strips of two pixels: what is drawn over the edge hides their steps
		for (int y = 0; y < round; y += 2) {
			float up = round - y - 1.0F;
			int in = round - (int)Math.sqrt(round * round - up * up);
			this.part(canvas, left, top, middleX - reach + in, middleY - reach + y, middleX + reach - in, middleY - reach + y + 2);
			this.part(canvas, left, top, middleX - reach + in, middleY + reach - y - 2, middleX + reach - in, middleY + reach - y);
		}
		int last = round + (round & 1);
		if (last < reach) {
			this.part(canvas, left, top, middleX - reach, middleY - reach + last, middleX + reach, middleY + reach - last);
		}
	}

	/** What the picture, which starts at {@code left} and {@code top}, has between these pixels. */
	private void part(final Canvas canvas, final int left, final int top, final int x0, final int y0, final int x1, final int y1) {
		int side = this.shot.blocks * this.shot.zoom;
		float fromX = Math.max(x0, left);
		float fromY = Math.max(y0, top);
		float toX = Math.min(x1, left + side);
		float toY = Math.min(y1, top + side);
		if (toX > fromX && toY > fromY) {
			float scale = canvas.scale();
			canvas.picture(this.texture, fromX / scale, fromY / scale, (toX - fromX) / scale, (toY - fromY) / scale,
				(fromX - left) / side, (fromY - top) / side, (toX - left) / side, (toY - top) / side, 0xFFFFFFFF);
		}
	}

	private void make(final Canvas canvas, final Shot next) {
		this.coming = true;
		this.askedAt = System.nanoTime();
		int firstX = next.x >> 4;
		int firstZ = next.z >> 4;
		int wide = (next.x + next.blocks - 1 >> 4) - firstX + 1;
		int high = (next.z + next.blocks - 1 >> 4) - firstZ + 1;
		int[][] seen = new int[wide * high][];
		for (int i = 0; i < seen.length; i++) {
			int x = firstX + i % wide;
			int z = firstZ + i / wide;
			seen[i] = this.knows(x, z) ? this.tiles[slot(x, z)] : null;
		}
		canvas.later(() -> {
			int side = next.blocks * next.zoom;
			if (this.pixels.length != side * side) {
				this.pixels = new int[side * side];
			}
			for (int row = 0; row < next.blocks; row++) {
				this.row(next, seen, wide, firstX, firstZ, row, side);
			}
			canvas.bring(this.texture, this.pixels, side, side, () -> {
				this.shot = next;
				this.coming = false;
			});
		});
	}

	/** One row of blocks of the picture. */
	private void row(final Shot next, final int[][] seen, final int wide, final int firstX, final int firstZ, final int row, final int side) {
		int zoom = next.zoom;
		int z = next.z + row;
		int from = row * zoom * side;
		boolean unknown = false;
		for (int column = 0; column < next.blocks; column++) {
			int x = next.x + column;
			int[] tile = seen[((z >> 4) - firstZ) * wide + (x >> 4) - firstX];
			int at = from + column * zoom;
			Arrays.fill(this.pixels, at, at + zoom, tile == null ? 0 : tile[(z & 15) << 4 | x & 15]);
			unknown |= tile == null;
			if (tile == null && (x & 15) == 0) {
				this.pixels[at] = GRID;
			}
		}
		for (int i = 1; i < zoom; i++) {
			System.arraycopy(this.pixels, from, this.pixels, from + i * side, side);
		}
		if (unknown && (z & 15) == 0) {
			for (int column = 0; column < next.blocks; column++) {
				if (seen[((z >> 4) - firstZ) * wide + (next.x + column >> 4) - firstX] == null) {
					Arrays.fill(this.pixels, from + column * zoom, from + (column + 1) * zoom, GRID);
				}
			}
		}
	}
}
