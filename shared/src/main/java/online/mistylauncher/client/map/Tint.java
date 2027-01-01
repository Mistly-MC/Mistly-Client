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

package online.mistylauncher.client.map;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks shown in the colour of their waypoint, and the one that is aimed at while one chooses them: a
 * veil on the sides one can see, and a line around what goes together. The game draws the quads this
 * makes, in the world: behind what hides them. What the blocks look like is asked for now and then
 * ({@link #tick}), each frame only turns it towards the eye ({@link #draw}).
 */
public final class Tint {
	/** The game. */
	public interface Shapes {
		/** The box a block takes in its place, from 0 to 1: its lowest x, y and z, then its highest; the whole place when there is no block. False: the game does not have this place. */
		boolean box(int x, int y, int z, float[] box);

		/** Nothing shows through this block, nor beside it: the sides that touch it are not seen. */
		boolean solid(int x, int y, int z);
	}

	/** Further than this, they are not shown; they go from a little before. */
	private static final float FAR = 128.0F;
	private static final float GOING = 96.0F;
	private static final int MOST = 16384;
	private static final int VEIL = 0x6C;
	private static final int EDGE = 0xF2;
	private static final int AIMED_VEIL = 0x38FFFFFF;
	private static final int AIMED_EDGE = 0xFFFFFFFF;
	/** Between two looks at what the blocks are now, in ticks. */
	private static final int AGAIN = 20;
	/** A line is this wide for each block it is far, between these. */
	private static final float PER_BLOCK = 0.0042F;
	private static final float THIN = 0.014F;
	private static final float THICK = 0.3F;
	/** They come this much closer to the eye than the blocks: over them, never in them. */
	private static final float CLOSER = 0.998F;
	/** For each of the 6 sides (west, east, down, up, north, south): where it is, and the two ways it goes along. */
	private static final int[] AXIS = { 0, 0, 1, 1, 2, 2 };
	private static final int[] ALONG = { 2, 2, 0, 0, 0, 0 };
	private static final int[] ACROSS = { 1, 1, 2, 2, 1, 1 };
	private static final float NEAR = 0.001F;
	/** In place of the box of a block that is not there. */
	private static final float NOWHERE = -9.0F;

	/** The sides of the blocks of a waypoint that can be seen, as they were at the last look. */
	private static final class Made {
		int version = -1;
		int count;
		/** For each side: which of the 6, then the lines around it, in bits: at the start and the end along, then across. */
		int[] sides = new int[64];
		/** Its block, then where it is and its start and end each way, in the world less the block. */
		int[] places = new int[64 * 3];
		float[] spans = new float[64 * 5];
		boolean kept;

		void add(final int side, final int lines, final int x, final int y, final int z, final float at, final float a0, final float a1, final float b0, final float b1) {
			if (this.count == this.sides.length) {
				this.sides = Arrays.copyOf(this.sides, this.count * 2);
				this.places = Arrays.copyOf(this.places, this.count * 6);
				this.spans = Arrays.copyOf(this.spans, this.count * 10);
			}
			this.sides[this.count] = side | lines << 3;
			this.places[this.count * 3] = x;
			this.places[this.count * 3 + 1] = y;
			this.places[this.count * 3 + 2] = z;
			int to = this.count * 5;
			this.spans[to] = at;
			this.spans[to + 1] = a0;
			this.spans[to + 2] = a1;
			this.spans[to + 3] = b0;
			this.spans[to + 4] = b1;
			this.count++;
		}
	}

	private final Map<Waypoint, Made> made = new IdentityHashMap<>();
	private List<Waypoint> points;
	private String dimension = "";
	private int ticks;
	// the boxes of the blocks of one point, while its sides are made
	private float[] boxes = new float[0];
	private boolean aimed;
	private int aimedX;
	private int aimedY;
	private int aimedZ;
	private final float[] aimedBox = new float[6];

	/** Of each quad, its 4 corners in turn, seen from the eye: 12 numbers. */
	public float[] corners = new float[12 * 256];
	/** Of each quad, its colour (ARGB). */
	public int[] colors = new int[256];
	private int count;

	/** In each tick of the game: these points, seen from there; {@code points} is null out of a world, or when they are not shown. */
	public void tick(final List<Waypoint> points, final String dimension, final double x, final double y, final double z, final Shapes shapes) {
		this.points = points;
		this.dimension = dimension;
		if (points == null) {
			this.made.clear();
			this.aimed = false;
			return;
		}
		this.ticks++;
		for (Made one : this.made.values()) {
			one.kept = false;
		}
		for (int i = 0; i < points.size(); i++) {
			Waypoint point = points.get(i);
			if (point.painted() == 0 || !point.shown || !point.dimension.equals(dimension)) {
				continue;
			}
			Made one = this.made.get(point);
			if (one == null) {
				one = new Made();
				this.made.put(point, one);
			}
			one.kept = true;
			// not all in the same tick
			if (one.version != point.version || (this.ticks + i) % AGAIN == 0) {
				one.version = point.version;
				this.make(point, one, x, y, z, shapes);
			}
		}
		this.made.values().removeIf(one -> !one.kept);
	}

	/** The block that is aimed at, outlined in white. */
	public void aim(final int x, final int y, final int z, final Shapes shapes) {
		this.aimed = true;
		this.aimedX = x;
		this.aimedY = y;
		this.aimedZ = z;
		shapes.box(x, y, z, this.aimedBox);
	}

	public void aimAtNothing() {
		this.aimed = false;
	}

	private void make(final Waypoint point, final Made to, final double x, final double y, final double z, final Shapes shapes) {
		to.count = 0;
		int blocks = point.painted();
		if (this.boxes.length < blocks * 6) {
			this.boxes = new float[Waypoint.MOST_BLOCKS * 6];
		}
		float[] box = new float[6];
		for (int i = 0; i < blocks; i++) {
			long block = point.block(i);
			if (!near(block, x, y, z) || !shapes.box(Waypoint.x(block), Waypoint.y(block), Waypoint.z(block), box)) {
				Arrays.fill(box, NOWHERE);
			}
			System.arraycopy(box, 0, this.boxes, i * 6, 6);
		}
		int[] at = new int[3];
		for (int i = 0; i < blocks; i++) {
			long block = point.block(i);
			if (this.boxes[i * 6] == NOWHERE) {
				continue;
			}
			at[0] = Waypoint.x(block);
			at[1] = Waypoint.y(block);
			at[2] = Waypoint.z(block);
			for (int side = 0; side < 6; side++) {
				this.side(point, to, blocks, i * 6, side, at, shapes);
			}
		}
	}

	private static boolean near(final long block, final double x, final double y, final double z) {
		double toX = Waypoint.x(block) + 0.5 - x;
		double toY = Waypoint.y(block) + 0.5 - y;
		double toZ = Waypoint.z(block) + 0.5 - z;
		// a second of a fast flight more
		return toX * toX + toY * toY + toZ * toZ < (FAR + 40.0F) * (FAR + 40.0F);
	}

	/** The box of the painted block {@code by} blocks from this one that way, in {@link #boxes}; under 0: it is not painted. */
	private static int beside(final Waypoint point, final int blocks, final int[] at, final int axis, final int by) {
		long other = Waypoint.at(at[0] + (axis == 0 ? by : 0), at[1] + (axis == 1 ? by : 0), at[2] + (axis == 2 ? by : 0));
		for (int i = 0; i < blocks; i++) {
			if (point.block(i) == other) {
				return i * 6;
			}
		}
		return -1;
	}

	private static boolean same(final float one, final float other) {
		return Math.abs(one - other) < NEAR;
	}

	private void side(final Waypoint point, final Made to, final int blocks, final int mine, final int side, final int[] at, final Shapes shapes) {
		int axis = AXIS[side];
		int along = ALONG[side];
		int across = ACROSS[side];
		boolean high = (side & 1) == 1;
		float[] boxes = this.boxes;
		float where = boxes[mine + axis + (high ? 3 : 0)];
		float a0 = boxes[mine + along];
		float a1 = boxes[mine + along + 3];
		float b0 = boxes[mine + across];
		float b1 = boxes[mine + across + 3];
		if (same(where, high ? 1.0F : 0.0F)) {
			// against another: nobody sees it
			int by = high ? 1 : -1;
			if (shapes.solid(at[0] + (axis == 0 ? by : 0), at[1] + (axis == 1 ? by : 0), at[2] + (axis == 2 ? by : 0))) {
				return;
			}
			int other = beside(point, blocks, at, axis, by);
			if (other >= 0 && same(boxes[other + axis + (high ? 0 : 3)], high ? 0.0F : 1.0F) && boxes[other + along] <= a0 + NEAR && boxes[other + along + 3] >= a1 - NEAR
				&& boxes[other + across] <= b0 + NEAR && boxes[other + across + 3] >= b1 - NEAR) {
				return;
			}
		}
		int lines = (this.goesOn(point, blocks, at, axis, high, where, along, a0, -1, across, b0, b1) ? 0 : 1)
			| (this.goesOn(point, blocks, at, axis, high, where, along, a1, 1, across, b0, b1) ? 0 : 2)
			| (this.goesOn(point, blocks, at, axis, high, where, across, b0, -1, along, a0, a1) ? 0 : 4)
			| (this.goesOn(point, blocks, at, axis, high, where, across, b1, 1, along, a0, a1) ? 0 : 8);
		to.add(side, lines, at[0], at[1], at[2], where, a0, a1, b0, b1);
	}

	/** This side goes on, flat, on the painted block next to it that way: no line between the two. */
	private boolean goesOn(final Waypoint point, final int blocks, final int[] at, final int axis, final boolean high, final float where, final int way, final float end, final int by,
		final int other, final float from, final float to) {
		if (!same(end, by > 0 ? 1.0F : 0.0F)) {
			return false;
		}
		int next = beside(point, blocks, at, way, by);
		float[] boxes = this.boxes;
		return next >= 0 && same(boxes[next + axis + (high ? 3 : 0)], where) && same(boxes[next + way + (by > 0 ? 0 : 3)], by > 0 ? 0.0F : 1.0F)
			&& same(boxes[next + other], from) && same(boxes[next + other + 3], to);
	}

	/** There is something to draw. */
	public boolean any() {
		return this.aimed || !this.made.isEmpty();
	}

	/** Makes the quads, seen from this eye, in {@link #corners} and {@link #colors}; returns how many there are. */
	public int draw(final double eyeX, final double eyeY, final double eyeZ) {
		this.count = 0;
		if (this.points != null && !this.made.isEmpty()) {
			for (int i = 0; i < this.points.size(); i++) {
				Waypoint point = this.points.get(i);
				Made one = this.made.get(point);
				if (one == null || !point.shown || !point.dimension.equals(this.dimension)) {
					continue;
				}
				int rgb = point.color & 0xFFFFFF;
				for (int j = 0; j < one.count; j++) {
					int k = j * 5;
					this.side(one.sides[j] & 7, one.sides[j] >> 3, one.places[j * 3] - eyeX, one.places[j * 3 + 1] - eyeY, one.places[j * 3 + 2] - eyeZ,
						one.spans[k], one.spans[k + 1], one.spans[k + 2], one.spans[k + 3], one.spans[k + 4], VEIL << 24 | rgb, EDGE << 24 | rgb, CLOSER);
				}
			}
		}
		if (this.aimed) {
			float[] box = this.aimedBox;
			for (int side = 0; side < 6; side++) {
				this.side(side, 15, this.aimedX - eyeX, this.aimedY - eyeY, this.aimedZ - eyeZ, box[AXIS[side] + ((side & 1) == 1 ? 3 : 0)],
					box[ALONG[side]], box[ALONG[side] + 3], box[ACROSS[side]], box[ACROSS[side] + 3], AIMED_VEIL, AIMED_EDGE, CLOSER * CLOSER);
			}
		}
		return this.count;
	}

	/** One side: its lines, and the veil between them. */
	private void side(final int side, final int lines, final double x, final double y, final double z, final float where, final float a0, final float a1, final float b0, final float b1,
		final int veil, final int edge, final float closer) {
		int axis = AXIS[side];
		int along = ALONG[side];
		// added before they are rounded: two blocks side by side have the same edge, without a slit between them
		float at = (float)(where + (axis == 0 ? x : axis == 1 ? y : z));
		// seen from behind
		if ((side & 1) == 1 ? at >= 0.0F : at <= 0.0F) {
			return;
		}
		double a = along == 2 ? z : x;
		double b = axis == 1 ? z : y;
		float left = (float)(a0 + a);
		float right = (float)(a1 + a);
		float low = (float)(b0 + b);
		float up = (float)(b1 + b);
		float middleA = (left + right) / 2.0F;
		float middleB = (low + up) / 2.0F;
		float far = (float)Math.sqrt(at * at + middleA * middleA + middleB * middleB);
		if (far > FAR) {
			return;
		}
		float seen = far < GOING ? 1.0F : (FAR - far) / (FAR - GOING);
		int veiled = Math.round((veil >>> 24) * seen) << 24 | veil & 0xFFFFFF;
		int lined = Math.round((edge >>> 24) * seen) << 24 | edge & 0xFFFFFF;
		float wide = Math.min(Math.max(THIN, Math.min(THICK, far * PER_BLOCK)), Math.min(right - left, up - low) / 2.0F);
		float inLeft = (lines & 1) != 0 ? left + wide : left;
		float inRight = (lines & 2) != 0 ? right - wide : right;
		float inLow = (lines & 4) != 0 ? low + wide : low;
		float inUp = (lines & 8) != 0 ? up - wide : up;
		at *= closer;
		if (inLow > low) {
			this.quad(axis, at, left, right, low, inLow, lined, closer);
		}
		if (inUp < up) {
			this.quad(axis, at, left, right, inUp, up, lined, closer);
		}
		if (inLeft > left) {
			this.quad(axis, at, left, inLeft, inLow, inUp, lined, closer);
		}
		if (inRight < right) {
			this.quad(axis, at, inRight, right, inLow, inUp, lined, closer);
		}
		if (inRight > inLeft && inUp > inLow) {
			this.quad(axis, at, inLeft, inRight, inLow, inUp, veiled, closer);
		}
	}

	private void quad(final int axis, final float at, final float a0, final float a1, final float b0, final float b1, final int color, final float closer) {
		if (this.count == MOST) {
			return;
		}
		if (this.count == this.colors.length) {
			this.colors = Arrays.copyOf(this.colors, this.count * 2);
			this.corners = Arrays.copyOf(this.corners, this.count * 24);
		}
		this.colors[this.count] = color;
		int to = this.count++ * 12;
		// its corners turn the same way on each side, seen from the eye: some versions (1.21.11) hide those that turn the other way
		boolean turned = at > 0.0F == (axis == 2);
		float first = (turned ? b1 : b0) * closer;
		float last = (turned ? b0 : b1) * closer;
		this.corner(to, axis, at, a0 * closer, first);
		this.corner(to + 3, axis, at, a1 * closer, first);
		this.corner(to + 6, axis, at, a1 * closer, last);
		this.corner(to + 9, axis, at, a0 * closer, last);
	}

	private void corner(final int to, final int axis, final float at, final float a, final float b) {
		this.corners[to] = axis == 0 ? at : a;
		this.corners[to + 1] = axis == 1 ? at : b;
		this.corners[to + 2] = axis == 0 ? a : axis == 1 ? b : at;
	}
}
