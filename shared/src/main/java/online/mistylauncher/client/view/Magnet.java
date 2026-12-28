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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Where a module of the HUD goes when one moves it: the edges and the middle of the window, the other
 * modules, the hotbar and the gaps between them all pull it, and where there is nothing, the squares of
 * {@link Lattice} do. Lengths are the pixels of the game's interface, as in what is saved.
 */
final class Magnet {
	/** A rectangle of the window, and the part of the window it follows when that one changes size: column + 3 × row, from 0 to 8. */
	static class Box {
		int x;
		int y;
		int w;
		int h;
		int anchor;

		final Box set(final int x, final int y, final int w, final int h, final int anchor) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.anchor = anchor;
			return this;
		}

		/** Where it starts, across the window or down it. */
		final int from(final boolean down) {
			return down ? this.y : this.x;
		}

		final int size(final boolean down) {
			return down ? this.h : this.w;
		}

		final int to(final boolean down) {
			return this.from(down) + this.size(down);
		}

		/** A part of each is at the same height ({@code down}), or one over the other. */
		private boolean faces(final Box other, final boolean down) {
			return this.from(down) < other.to(down) && other.from(down) < this.to(down);
		}

		/** Next to each other, with little between them. */
		final boolean against(final Box other) {
			return this.faces(other, true) && near(this, other, false) || this.faces(other, false) && near(this, other, true);
		}

		private static boolean near(final Box one, final Box other, final boolean down) {
			int apart = Math.max(other.from(down) - one.to(down), one.from(down) - other.to(down));
			return apart >= 0 && apart <= TOGETHER;
		}
	}

	/** Between a module and the edge of the window. */
	private static final int MARGIN = 4;
	/** Between a module and the next. */
	private static final int GAP = 2;
	/** Modules no further than this from each other stay together when the window changes size: at first, 5 between the keys and the clicks. */
	private static final int TOGETHER = 8;
	/** Between two modules, more than this is not a gap that one makes again. */
	private static final int WIDEST = 80;
	/** The first ones of {@link #others}, that are not modules. */
	private static final int WINDOW = 0;
	private static final int HOTBAR = 1;
	private static final int HEARTS = 2;

	private static final Comparator<Box> ACROSS = (one, other) -> one.x - other.x;
	private static final Comparator<Box> DOWN = (one, other) -> one.y - other.y;

	private int width;
	private int height;
	/** How wide the squares are, and a corner of one. */
	private int cell;
	private int cellX;
	private int cellY;
	/** What does not move, and pulls. */
	private final List<Box> others = new ArrayList<>();
	/** Those of them that are in the way of what moves, in order. */
	private final List<Box> lane = new ArrayList<>();
	private float best;
	private float away;

	/** What to show of where it is, x, y, width and height of each: the lines it is on, and the equal gaps. */
	final float[] lines = new float[4 * 6];
	final float[] gaps = new float[4 * 24];
	int lined;
	int gapped;

	Magnet() {
		for (int i = 0; i <= HEARTS; i++) {
			this.others.add(new Box());
		}
	}

	/** In a window of this size, over squares as wide as this with a corner there, without any module yet: {@link #add} those that do not move. */
	void clear(final int width, final int height, final int cell, final int cellX, final int cellY) {
		this.width = width;
		this.height = height;
		this.cell = cell;
		this.cellX = cellX;
		this.cellY = cellY;
		this.others.subList(HEARTS + 1, this.others.size()).clear();
		this.others.get(WINDOW).set(MARGIN, MARGIN, width - 2 * MARGIN, height - 2 * MARGIN, 4);
		this.others.get(HOTBAR).set(width / 2 - 91, height - 22, 182, 22, 7);
		// what the game draws over it: the experience, the hearts and the armour
		this.others.get(HEARTS).set(width / 2 - 91, height - 49, 182, 27, 7);
		this.lined = 0;
		this.gapped = 0;
	}

	void add(final Box other) {
		this.others.add(other);
	}

	/** Puts the box where it is pulled when one holds it at (x, y): {@code reach} away at most, and never out of the window. */
	void pull(final Box box, final float x, final float y, final float reach) {
		box.x = Math.round(x);
		box.y = Math.round(y);
		if (reach > 0.0F) {
			box.x = this.along(box, false, x, reach);
			box.y = this.along(box, true, y, reach);
		}
		this.keep(box);
	}

	/** Never out of the window. */
	void keep(final Box box) {
		box.x = Math.max(0, Math.min(box.x, this.width - box.w));
		box.y = Math.max(0, Math.min(box.y, this.height - box.h));
	}

	private int along(final Box box, final boolean down, final float at, final float reach) {
		int size = box.size(down);
		this.best = at;
		this.away = reach;
		for (int i = 0; i < this.others.size(); i++) {
			for (int side = 0; side < 3 && lines(i, down); side++) {
				this.near(at, line(this.others.get(i), side, size, down));
			}
		}
		this.lane(box, down);
		for (int i = 0; i < this.lane.size(); i++) {
			Box one = this.lane.get(i);
			this.near(at, one.to(down) + GAP);
			this.near(at, one.from(down) - GAP - size);
			int gap = i == 0 ? 0 : this.gap(i, down);
			if (gap > 0 && gap <= WIDEST) {
				// as far from them as they are from each other
				this.near(at, one.to(down) + gap);
				this.near(at, this.lane.get(i - 1).from(down) - gap - size);
			}
			if (gap > size && gap - size <= WIDEST * 2) {
				this.near(at, one.from(down) - (gap - size) / 2 - size);
			}
		}
		if (this.away == reach) {
			// nothing around: from square to square, by its start or by its end
			this.away = Math.min(reach, this.cell * 0.4F);
			this.near(at, this.square(at, down));
			this.near(at, this.square(at + size, down) - size);
		}
		return Math.round(this.best);
	}

	/** The nearest line of the squares. */
	private int square(final float at, final boolean down) {
		int from = down ? this.cellY : this.cellX;
		return from + Math.round((at - from) / this.cell) * this.cell;
	}

	private void near(final float at, final int place) {
		float away = Math.abs(place - at);
		if (away < this.away) {
			this.away = away;
			this.best = place;
		}
	}

	/** Whether one lines things up with it: nobody does with the height of the hotbar. */
	private static boolean lines(final int other, final boolean down) {
		return !down || other != HOTBAR && other != HEARTS;
	}

	/** Where something of this size starts, for its start (0), its middle (1) or its end (2) to be in line with that of the other. */
	private static int line(final Box other, final int side, final int size, final boolean down) {
		return other.from(down) + (side == 0 ? 0 : side == 1 ? Math.floorDiv(other.size(down) - size, 2) : other.size(down) - size);
	}

	/** Finds what is in the way of the box when it goes across the window, or down it. */
	private void lane(final Box box, final boolean down) {
		this.lane.clear();
		for (int i = WINDOW + 1; i < this.others.size(); i++) {
			if (this.others.get(i).faces(box, !down)) {
				this.lane.add(this.others.get(i));
			}
		}
		this.lane.sort(down ? DOWN : ACROSS);
	}

	/** Between this one of the lane and the one before it. */
	private int gap(final int at, final boolean down) {
		return this.lane.get(at).from(down) - this.lane.get(at - 1).to(down);
	}

	/**
	 * The part of the window it follows: that of what it is against, so that they stay together, or the
	 * third of the window it is in.
	 */
	int anchor(final Box box) {
		for (int i = WINDOW + 1; i < this.others.size(); i++) {
			if (this.others.get(i).against(box)) {
				return this.others.get(i).anchor;
			}
		}
		return third(box.x + box.w / 2, this.width) + 3 * third(box.y + box.h / 2, this.height);
	}

	private static int third(final int position, final int room) {
		return position < room / 3 ? 0 : position > room * 2 / 3 ? 2 : 1;
	}

	/** Finds the {@link #lines} the box is on, and the {@link #gaps} it made equal. */
	void guide(final Box box) {
		this.lined = 0;
		this.gapped = 0;
		for (int axis = 0; axis < 2; axis++) {
			boolean down = axis == 1;
			// the middle comes last: with something as wide as it, the edges say enough
			boolean edge = this.line(box, 0, down, false);
			edge |= this.line(box, 2, down, false);
			this.line(box, 1, down, edge);
			this.gaps(box, down);
		}
	}

	/** {@code window}: only a line of the window counts. */
	private boolean line(final Box box, final int side, final boolean down, final boolean window) {
		int room = down ? this.width : this.height;
		int from = room;
		int to = 0;
		for (int i = 0; i < (window ? WINDOW + 1 : this.others.size()); i++) {
			Box other = this.others.get(i);
			if (lines(i, down) && box.from(down) == line(other, side, box.size(down), down)) {
				from = Math.min(from, i == WINDOW ? 0 : Math.min(other.from(!down), box.from(!down)));
				to = Math.max(to, i == WINDOW ? room : Math.max(other.to(!down), box.to(!down)));
			}
		}
		if (from < to) {
			float at = box.from(down) + box.size(down) * side / 2.0F;
			this.lined = mark(this.lines, this.lined, down, at, 0.0F, from, to - from);
		}
		return from < to;
	}

	private void gaps(final Box box, final boolean down) {
		this.lane(box, down);
		this.lane.add(box);
		this.lane.sort(down ? DOWN : ACROSS);
		int at = this.lane.indexOf(box);
		int before = at == 0 ? 0 : this.gap(at, down);
		int after = at == this.lane.size() - 1 ? 0 : this.gap(at + 1, down);
		for (int i = 1; i < this.lane.size(); i++) {
			int gap = this.gap(i, down);
			if (gap <= 0 || gap != before && gap != after) {
				continue;
			}
			int same = 0;
			for (int j = 1; j < this.lane.size(); j++) {
				same += this.gap(j, down) == gap ? 1 : 0;
			}
			if (same > 1 || gap == GAP) {
				Box one = this.lane.get(i - 1);
				Box next = this.lane.get(i);
				int from = Math.max(one.from(!down), next.from(!down));
				int to = Math.min(one.to(!down), next.to(!down));
				if (from >= to) {
					from = box.from(!down);
					to = box.to(!down);
				}
				this.gapped = mark(this.gaps, this.gapped, down, one.to(down), gap, from, to - from);
			}
		}
	}

	/** Adds a rectangle: where it is and its size along this way, then along the other. */
	private static int mark(final float[] marks, final int count, final boolean down, final float at, final float size, final float from, final float wide) {
		int i = count * 4;
		if (i >= marks.length) {
			return count;
		}
		marks[i] = down ? from : at;
		marks[i + 1] = down ? at : from;
		marks[i + 2] = down ? wide : size;
		marks[i + 3] = down ? size : wide;
		return count + 1;
	}
}
