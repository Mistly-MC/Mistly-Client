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
import java.util.List;
import java.util.function.BooleanSupplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * The editor of the HUD, which Mistly's key opens over the game: every module is where it is in the game,
 * to move, resize or hide, and the button in the middle goes to the grid that turns them on and off. What
 * pulls a module while one moves it is in {@link Magnet}; what a module is and where it is saved, only the
 * game knows ({@link Piece}).
 */
public final class EditorView extends View {
	/** How small and how big a module can be made. */
	public static final float SMALLEST = 0.5F;
	public static final float BIGGEST = 2.0F;

	/** What it says. */
	public static final class Words {
		public String modules;
		public String undo;
		public String redo;
		public String magnet;
		public String reset;
		public String done;
		public String settings;
		public String back;
		public String hide;
		/** How one uses it. */
		public String hint;
		/** What was just hidden, with its name in place of %s. */
		public String hidden;
		/** Several modules, with how many in place of %s. */
		public String several;
	}

	/** Where a module is, as it is saved: on or not, the part of the window it follows (0 to 8), from there, and how big. */
	public static final class Place {
		public final boolean shown;
		public final int anchor;
		public final int x;
		public final int y;
		public final float scale;

		public Place(final boolean shown, final int anchor, final int x, final int y, final float scale) {
			this.shown = shown;
			this.anchor = anchor;
			this.x = x;
			this.y = y;
			this.scale = scale;
		}

		private Place with(final boolean shown, final float scale) {
			return new Place(shown, this.anchor, this.x, this.y, scale);
		}

		private boolean same(final Place other) {
			return this.shown == other.shown && this.anchor == other.anchor && this.x == other.x && this.y == other.y && this.scale == other.scale;
		}
	}

	/** A module of the HUD: the screen of the game says where it is, and puts it elsewhere. Lengths are the pixels of the game's interface. */
	public abstract static class Piece extends Magnet.Box {
		private final String name;
		/** Opens its settings; null: it has none. */
		private final Runnable settings;
		/** For Tab and the narrator: it has no size, the mouse is not its business. */
		private final Spot spot;
		private float scale = 1.0F;
		/** It is on the HUD now. */
		private boolean on;
		private boolean chosen;
		/** It was, before the area one draws. */
		private boolean before;
		private boolean focused;
		/** Where it was when one took it, and those it moves with, in one piece. */
		private int fromX;
		private int fromY;
		private int group;

		protected Piece(final String name, final Runnable settings) {
			this.name = name;
			this.settings = settings;
			this.spot = new Spot(name, () -> {
				if (settings != null) {
					settings.run();
				}
			});
		}

		/** It is turned on: one that is off is not here either. */
		protected abstract boolean shown();

		/** Says where it is, with {@link #at}. */
		protected abstract void find();

		/** Moves its top left corner there; it follows this part of the window from now on. */
		protected abstract void put(int x, int y, int anchor);

		protected abstract Place place();

		protected abstract void place(Place place);

		/** Where it is as long as nobody moves it. */
		protected abstract Place first();

		protected final void at(final int x, final int y, final int w, final int h, final int anchor, final float scale) {
			this.set(x, y, w, h, anchor);
			this.scale = scale;
		}

		/** It is on the HUD: the game has to draw it. */
		public final boolean on() {
			return this.on;
		}
	}

	private enum Doing {
		NOTHING, MOVING, SIZING, CHOOSING
	}

	/** Several turns of the wheel, or several strokes of the arrow keys, are one change. */
	private enum How {
		MOUSE, WHEEL, ARROWS
	}

	/** A change that can be undone: which modules, where they were, where they are. */
	private static final class Step {
		final How how;
		final List<Piece> pieces;
		final List<Place> before;
		List<Place> after;
		float time;

		Step(final How how, final List<Piece> pieces) {
			this.how = how;
			this.pieces = pieces;
			this.before = places(pieces);
		}

		static List<Place> places(final List<Piece> pieces) {
			List<Place> places = new ArrayList<>();
			for (Piece piece : pieces) {
				places.add(piece.place());
			}
			return places;
		}

		/** Puts them there. One that was turned on or off since, on the grid, stays so: the change was not about that. */
		void put(final List<Place> places) {
			for (int i = 0; i < this.pieces.size(); i++) {
				Piece piece = this.pieces.get(i);
				Place place = places.get(i);
				boolean shown = this.after == null || this.before.get(i).shown != this.after.get(i).shown ? place.shown : piece.shown();
				piece.place(place.with(shown, place.scale));
			}
		}

		boolean changed() {
			for (int i = 0; i < this.before.size(); i++) {
				if (!this.before.get(i).same(this.after.get(i))) {
					return true;
				}
			}
			return false;
		}
	}

	/** So many changes can be undone. */
	private static final int STEPS = 100;
	/** The magnet pulls from this far. */
	private static final float REACH = 9.0F;
	/** A press that moves less than this is a click. */
	private static final float SLOP = 5.0F;
	/** Around a corner, where one takes it. */
	private static final float CORNER = 12.0F;

	/** What is in the middle: the logo, the way to the modules, the tools and a line of text. */
	private static final float WIDE = 300.0F;
	private static final float LOGO = 104.0F;
	private static final float MODULES = 64.0F;
	private static final float TOOL = 54.0F;
	private static final float HINT = 34.0F;
	private static final float HIGH = LOGO + 10.0F + MODULES + 8.0F + TOOL + 14.0F + HINT;
	/**
	 * Its middle goes to the first of these places, from the top (0) to the bottom (1) of the window, where no
	 * module is. At the first one, the way to the modules is over the crosshair and under the mouse, which the
	 * game puts there.
	 */
	private static final float[] PLACES = {0.5F, 0.33F, 0.67F, 0.2F, 0.8F};
	private static final float BAR = 48.0F;
	private static final float BAR_BUTTON = 36.0F;
	private static final float NOTE = 5.0F;

	private static final int FRAME = 0x66FFFFFF;
	private static final int CHOSEN = 0x26FFFFFF;
	private static final int BEHIND = 0xF2000000;
	private static final int SHADOW = 0x73000000;
	/** The blue behind what is on, as on the tiles. */
	private static final int ON_TOP = 0xFF1B3064;
	private static final int ON_BOTTOM = 0xFF3B5AA3;

	private static final Type NAME = bold(18.0F, -0.01F);
	private static final Type SAID = medium(17.0F, -0.005F);

	private final Spot modules = new Spot("", null);
	private final Spot undo = new Spot("", this::undo);
	private final Spot redo = new Spot("", this::redo);
	private final Spot magnet = new Spot("", null);
	private final Spot reset = new Spot("", this::reset);
	private final Spot done = new Spot("", null);
	private final Spot[] tools = {this.undo, this.redo, this.magnet, this.reset, this.done};
	private static final String[] ICONS = {"undo", "redo", "magnet", "reset", "check"};
	/** Over what is chosen. */
	private final Spot settings = new Spot("", this::settings);
	private final Spot back = new Spot("", this::toFirst);
	private final Spot hide = new Spot("", this::hide);
	private final Spot[] bar = {this.settings, this.back, this.hide};
	private static final String[] BAR_ICONS = {"gear", "reset", "hidden"};

	/** The screen of the game it was filled for: back from another one, it is as it was left. */
	public Object owner;
	private Words words = new Words();
	/** All the modules, the last one on top. */
	private final List<Piece> pieces = new ArrayList<>();
	private int width;
	private int height;
	/** The game's pixels in one of ours. */
	private float unit = 1.0F;
	/** The magnet lets go for now. */
	private boolean free;

	private Doing doing = Doing.NOTHING;
	private final Magnet pull = new Magnet();
	private final Magnet.Box box = new Magnet.Box();
	private int groups;
	private float pressX;
	private float pressY;
	private boolean moved;
	/** The module under the mouse, and which of its corners when it is on one. */
	private Piece over;
	private boolean corner;
	private boolean right;
	private boolean bottom;
	/** Resizing: the corner that stays, from the mouse to the one it holds, and how big the module is at 100 %. */
	private int stayX;
	private int stayY;
	private float gripX;
	private float gripY;
	private float fullW;
	private float fullH;

	private final List<Step> steps = new ArrayList<>();
	/** How many of them are done: the last one of these can be undone, the next one done again. */
	private int stepped;
	private Step step;
	private float wheel;

	/** How much of everything is there, and of what is in the middle: it leaves while a module moves. */
	private float in;
	private float shown;
	private float top = -1.0F;
	private float barX;
	private float barY;
	private float barW;
	private float besideX;
	private float besideY;
	/** What the bar says, and of what. */
	private String said = "";
	private Piece saidOf;
	private int saidCount;
	private int saidScale;
	private String note;
	private float noted;
	/** The line under the tools: what it says, how much of it is there, and how wide it is. */
	private String line;
	private float lineIn;
	private float lineW;

	// ── what is on it ──

	/** Fills it. {@code pulls}: the magnet is on, {@code magnet} turns it on and off; {@code modules} opens the grid. */
	public void clear(final Words words, final List<? extends Piece> pieces, final BooleanSupplier pulls, final Runnable magnet, final Runnable modules, final Runnable done) {
		this.words = words;
		this.pieces.clear();
		this.pieces.addAll(pieces);
		name(this.modules, words.modules, null, modules);
		// no tip: the line under them says it
		name(this.undo, words.undo, null, this.undo.action);
		name(this.redo, words.redo, null, this.redo.action);
		name(this.magnet, words.magnet, null, magnet);
		this.magnet.on = pulls;
		name(this.reset, words.reset, null, this.reset.action);
		name(this.done, words.done, null, done);
		name(this.settings, words.settings, words.settings, this.settings.action);
		name(this.back, words.back, words.back, this.back.action);
		name(this.hide, words.hide, words.hide, this.hide.action);
		this.spots.clear();
		for (Spot spot : this.bar) {
			this.spots.add(spot);
		}
		this.spots.add(this.modules);
		for (Spot spot : this.tools) {
			this.spots.add(spot);
		}
		for (Piece piece : pieces) {
			this.spots.add(piece.spot);
		}
		this.steps.clear();
		this.stepped = 0;
		this.step = null;
		this.doing = Doing.NOTHING;
		this.saidOf = null;
		this.saidCount = 0;
		this.note = null;
		this.line = null;
		this.in = 0.0F;
		this.shown = 0.0F;
		this.top = -1.0F;
	}

	private static void name(final Spot spot, final String label, final String tip, final Runnable action) {
		spot.label = label;
		spot.tip = tip;
		spot.action = action;
	}

	// ── a frame ──

	/**
	 * Where everything is in this frame, before the game draws the modules: what one holds is under the
	 * mouse. {@code unit}: the game's pixels in one of ours; the window is {@code width} × {@code height}
	 * of them. {@code free}: the magnet lets go.
	 */
	public void start(final float time, final float mouseX, final float mouseY, final float unit, final int width, final int height, final boolean free) {
		this.frame(time, mouseX, mouseY);
		this.unit = unit;
		this.width = width;
		this.height = height;
		this.free = free || !this.magnet.on.getAsBoolean();
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			find(piece);
			// for the arrow keys, which go to the nearest
			piece.spot.at((piece.x + piece.w / 2.0F) / unit, (piece.y + piece.h / 2.0F) / unit, 0.0F, 0.0F);
			if (piece.spot.focused && !piece.focused) {
				this.choose(piece);
			}
			piece.focused = piece.spot.focused;
		}
		if (this.doing == Doing.MOVING) {
			this.move();
		} else if (this.doing == Doing.SIZING) {
			this.size();
		} else if (this.doing == Doing.CHOOSING) {
			this.area();
		}
	}

	private static void find(final Piece piece) {
		piece.on = piece.shown();
		piece.spot.shown = piece.on;
		if (piece.on) {
			piece.find();
		} else {
			piece.chosen = false;
		}
	}

	/** Draws what is over the modules. */
	public void draw(final Canvas canvas) {
		boolean busy = this.doing == Doing.SIZING || this.doing != Doing.NOTHING && this.moved;
		this.in = Ease.mix(this.in, 1.0F, Ease.follow(this.passed, 16.0F));
		this.shown = Ease.mix(this.shown, busy ? 0.0F : 1.0F, Ease.follow(this.passed, 18.0F));
		this.middle(canvas, busy);
		this.over(canvas, busy);
		this.hover();
		if (this.doing == Doing.NOTHING) {
			this.look();
		}
		canvas.push();
		canvas.fade(this.in);
		this.frames(canvas);
		this.guides(canvas);
		if (this.shown > 0.01F) {
			canvas.push();
			canvas.fade(this.shown);
			this.drawMiddle(canvas);
			canvas.pop();
		}
		this.names(canvas, busy);
		canvas.pop();
		if (!busy) {
			this.tip(canvas);
		}
	}

	/** The frames of the modules, and the corners that resize them. */
	private void frames(final Canvas canvas) {
		int chosen = this.chosen();
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			if (!piece.on) {
				continue;
			}
			float x = piece.x / this.unit - 3.0F;
			float y = piece.y / this.unit - 3.0F;
			float w = piece.w / this.unit + 6.0F;
			float h = piece.h / this.unit + 6.0F;
			if (piece.chosen) {
				canvas.round(x, y, w, h, 9.0F, CHOSEN);
			}
			canvas.ring(x, y, w, h, 9.0F, 2.0F, piece.chosen || piece == this.over ? WHITE : FRAME);
			if (piece.chosen ? chosen == 1 : piece == this.over && chosen < 2) {
				for (int j = 0; j < 4; j++) {
					boolean held = piece == this.over && this.corner && this.right == (j % 2 == 1) && this.bottom == (j > 1);
					float cornerX = x + 1.0F + (w - 2.0F) * (j % 2);
					float cornerY = y + 1.0F + (h - 2.0F) * (j / 2);
					canvas.disc(cornerX, cornerY, held ? 11.0F : 8.0F, INK);
					canvas.disc(cornerX, cornerY, held ? 8.0F : 5.5F, WHITE);
				}
			}
		}
	}

	/** What is moved is in line with these, and as far from these; the area one draws. */
	private void guides(final Canvas canvas) {
		if (this.doing == Doing.MOVING && this.moved) {
			for (int i = 0; i < this.pull.gapped * 4; i += 4) {
				canvas.rect(this.pull.gaps[i] / this.unit, this.pull.gaps[i + 1] / this.unit, this.pull.gaps[i + 2] / this.unit, this.pull.gaps[i + 3] / this.unit, 0xB3FFFFFF);
			}
			for (int i = 0; i < this.pull.lined * 4; i += 4) {
				canvas.rect(this.pull.lines[i] / this.unit - 1.0F, this.pull.lines[i + 1] / this.unit - 1.0F, this.pull.lines[i + 2] / this.unit + 2.0F, this.pull.lines[i + 3] / this.unit + 2.0F, WHITE);
			}
		} else if (this.doing == Doing.CHOOSING && this.moved) {
			float x = Math.min(this.pressX, this.mouseX);
			float y = Math.min(this.pressY, this.mouseY);
			float w = Math.abs(this.pressX - this.mouseX);
			float h = Math.abs(this.pressY - this.mouseY);
			canvas.rect(x, y, w, h, 0x1FFFFFFF);
			canvas.ring(x, y, w, h, 2.0F, 1.5F, WHITE);
		}
	}

	// ── the middle ──

	/** Finds where it goes, out of the way of the modules. */
	private void middle(final Canvas canvas, final boolean busy) {
		if (!busy) {
			// not while one moves a module: it would run away from it
			int free = 0;
			while (free < PLACES.length && !this.free(canvas, this.place(canvas, free))) {
				free++;
			}
			float aim = this.place(canvas, free == PLACES.length ? 0 : free);
			this.top = this.top < 0.0F || this.shown < 0.05F ? aim : Ease.mix(this.top, aim, Ease.follow(this.passed, 14.0F));
		}
		float x = Math.round((canvas.width() - WIDE) / 2.0F);
		float y = Math.round(this.top) + LOGO + 10.0F;
		this.modules.at(x, y, WIDE, MODULES);
		y += MODULES + 8.0F;
		for (int i = 0; i < this.tools.length; i++) {
			this.tools[i].at(x + i * (WIDE - TOOL) / (this.tools.length - 1), y, TOOL, TOOL);
			this.tools[i].enabled = !busy;
		}
		this.modules.enabled = !busy;
		this.undo.enabled = !busy && this.stepped > 0;
		this.redo.enabled = !busy && this.stepped < this.steps.size();
	}

	private float place(final Canvas canvas, final int i) {
		return Math.round(Ease.clamp(PLACES[i] * canvas.height() - HIGH / 2.0F, 8.0F, Math.max(8.0F, canvas.height() - HIGH - 8.0F)));
	}

	/** No module is there. */
	private boolean free(final Canvas canvas, final float y) {
		float wide = Math.max(WIDE, canvas.width(SAID, this.words.hint) + 32.0F) + 24.0F;
		return this.covered((canvas.width() - wide) / 2.0F, y - 12.0F, wide, HIGH + 24.0F) == 0.0F;
	}

	private void drawMiddle(final Canvas canvas) {
		float middle = canvas.width() / 2.0F;
		float logo = Math.round(this.top) + LOGO / 2.0F;
		// dark around it, for a bright sky
		canvas.icon("mistly", middle, logo, LOGO, 3.4F, SHADOW);
		canvas.icon("mistly", middle, logo, LOGO, 1.6F, WHITE);
		Panel.button(canvas, this.modules, "mods", this.modules.label, true);
		ring(canvas, this.modules, 19.0F);
		for (int i = 0; i < this.tools.length; i++) {
			Spot tool = this.tools[i];
			canvas.push();
			canvas.fade(tool == this.undo && this.stepped == 0 || tool == this.redo && this.stepped == this.steps.size() ? 0.45F : 1.0F);
			Panel.iconButton(canvas, tool, ICONS[i]);
			if (tool.on != null && tool.on.getAsBoolean()) {
				canvas.round(tool.x, tool.y, tool.w, tool.h, 16.0F, Ease.blend(ON_TOP, ON_BOTTOM, tool.glow * 0.5F), ON_BOTTOM);
				canvas.icon(ICONS[i], tool.x + tool.w / 2.0F, tool.y + tool.h / 2.0F, 25.0F, 2.0F, WHITE);
			}
			canvas.pop();
			ring(canvas, tool, 19.0F);
		}
		this.line(canvas, middle, this.done.y + TOOL + 14.0F);
	}

	/** Under the tools: what the one the mouse is on does; else what was just hidden, or how one uses all this. */
	private void line(final Canvas canvas, final float middle, final float y) {
		String text = this.note != null && this.time < this.noted + NOTE ? this.note : this.words.hint;
		for (int i = 0; i < this.tools.length; i++) {
			if (this.tools[i].focused || this.tools[i].holds(this.mouseX, this.mouseY)) {
				text = this.tools[i].label;
			}
		}
		float wide = canvas.width(SAID, text) + 32.0F;
		if (this.line == null) {
			this.lineIn = 1.0F;
			this.lineW = wide;
		} else if (!text.equals(this.line)) {
			this.lineIn = 0.0F;
		}
		this.line = text;
		this.lineIn = Math.min(1.0F, this.lineIn + this.passed / 0.18F);
		this.lineW = Ease.mix(this.lineW, wide, Ease.follow(this.passed, 26.0F));
		canvas.round(middle - this.lineW / 2.0F, y, this.lineW, HINT, HINT / 2.0F, 0xB3000000);
		canvas.centered(SAID, text, middle, y + HINT / 2.0F, Ease.fade(TEXT, Ease.smooth(this.lineIn)));
	}

	/** The keyboard is on it. */
	private static void ring(final Canvas canvas, final Spot spot, final float radius) {
		if (spot.focused) {
			canvas.ring(spot.x - 3.0F, spot.y - 3.0F, spot.w + 6.0F, spot.h + 6.0F, radius, 2.0F, WHITE);
		}
	}

	// ── over what is chosen ──

	/** Finds where the bar goes, and what it says. */
	private void over(final Canvas canvas, final boolean busy) {
		int chosen = this.chosen();
		Piece one = this.one();
		int scale = one == null ? 100 : Math.round(one.scale * 100.0F);
		if (chosen > 0 && (one != this.saidOf || chosen != this.saidCount || scale != this.saidScale)) {
			this.saidOf = one;
			this.saidCount = chosen;
			this.saidScale = scale;
			this.said = one == null ? String.format(this.words.several, chosen) : scale == 100 ? one.name : one.name + "  " + scale + " %";
		}
		boolean there = chosen > 0 && !busy;
		this.settings.shown = there && one != null && one.settings != null;
		this.back.shown = there;
		this.hide.shown = there;
		if (chosen == 0) {
			return;
		}
		int buttons = busy ? 0 : this.settings.shown ? 3 : 2;
		this.barW = 32.0F + canvas.width(NAME, this.said) + (buttons == 0 ? 0.0F : 2.0F + buttons * (BAR_BUTTON + 2.0F) - 8.0F);
		this.beside(canvas, this.around(0, false), this.barW, BAR);
		this.barX = this.besideX;
		this.barY = this.besideY;
		float x = this.barX + this.barW - 6.0F;
		for (int i = this.bar.length - 1; i >= 0; i--) {
			if (this.bar[i].shown) {
				x -= BAR_BUTTON;
				this.bar[i].at(x, this.barY + (BAR - BAR_BUTTON) / 2.0F, BAR_BUTTON, BAR_BUTTON);
				x -= 2.0F;
			}
		}
	}

	/**
	 * Finds a place next to a module for something of this size: over it, under it, on its right or on its
	 * left, the one where it hides the least of the other modules.
	 */
	private void beside(final Canvas canvas, final Magnet.Box box, final float wide, final float high) {
		float x = box.x / this.unit;
		float y = box.y / this.unit;
		float w = box.w / this.unit;
		float h = box.h / this.unit;
		float across = Ease.clamp(x + (w - wide) / 2.0F, 8.0F, Math.max(8.0F, canvas.width() - wide - 8.0F));
		float down = Ease.clamp(y + (h - high) / 2.0F, 6.0F, Math.max(6.0F, canvas.height() - high - 6.0F));
		float least = Float.MAX_VALUE;
		for (int i = 0; i < 4; i++) {
			float placeX = Math.round(i < 2 ? across : i == 2 ? x + w + 14.0F : x - wide - 14.0F);
			float placeY = Math.round(i > 1 ? down : i == 0 ? y - high - 14.0F : y + h + 14.0F);
			if (placeX < 6.0F || placeY < 6.0F || placeX + wide > canvas.width() - 6.0F || placeY + high > canvas.height() - 6.0F) {
				continue;
			}
			float hidden = this.covered(placeX, placeY, wide, high);
			if (hidden < least) {
				least = hidden;
				this.besideX = placeX;
				this.besideY = placeY;
			}
		}
		if (least == Float.MAX_VALUE) {
			// it fills the window
			this.besideX = Math.round(across);
			this.besideY = Math.round(down);
		}
	}

	/** How much of the modules something there would hide. */
	private float covered(final float x, final float y, final float w, final float h) {
		float hidden = 0.0F;
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			if (piece.on) {
				hidden += Math.max(0.0F, Math.min(x + w, (piece.x + piece.w) / this.unit) - Math.max(x, piece.x / this.unit))
					* Math.max(0.0F, Math.min(y + h, (piece.y + piece.h) / this.unit) - Math.max(y, piece.y / this.unit));
			}
		}
		return hidden;
	}

	/** The name of the module the mouse is on; of what is chosen, with what one can do with it. */
	private void names(final Canvas canvas, final boolean busy) {
		if (!busy && this.over != null && !this.over.chosen) {
			float wide = canvas.width(NAME, this.over.name) + 28.0F;
			this.beside(canvas, this.over, wide, 36.0F);
			canvas.round(this.besideX, this.besideY, wide, 36.0F, 12.0F, BEHIND);
			canvas.text(NAME, this.over.name, this.besideX + 14.0F, this.besideY + 18.0F, TEXT);
		}
		if (this.saidCount == 0 || this.chosen() == 0 || busy && this.doing != Doing.SIZING) {
			return;
		}
		canvas.round(this.barX, this.barY, this.barW, BAR, 16.0F, BEHIND);
		canvas.text(NAME, this.said, this.barX + 16.0F, this.barY + BAR / 2.0F, TEXT);
		for (int i = 0; i < this.bar.length; i++) {
			Spot spot = this.bar[i];
			if (spot.shown) {
				canvas.round(spot.x, spot.y, spot.w, spot.h, 11.0F, Ease.fade(BUTTON_OVER, spot.glow));
				canvas.icon(BAR_ICONS[i], spot.x + spot.w / 2.0F, spot.y + spot.h / 2.0F, 20.0F, 2.0F, Ease.blend(MUTED, WHITE, spot.glow));
				ring(canvas, spot, 14.0F);
			}
		}
	}

	// ── the mouse ──

	/** Finds the module under the mouse, or the corner of one: the nearest. */
	private void look() {
		this.over = null;
		this.corner = false;
		if (this.mouseX < 0.0F || this.onButton()) {
			return;
		}
		int chosen = this.chosen();
		float x = this.mouseX * this.unit;
		float y = this.mouseY * this.unit;
		float reach = CORNER * this.unit;
		float away = reach;
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			if (!piece.on) {
				continue;
			}
			if (!this.corner && x >= piece.x && x < piece.x + piece.w && y >= piece.y && y < piece.y + piece.h) {
				this.over = piece;
			}
			for (int j = 0; j < 4 && chosen < 2; j++) {
				float from = Math.max(Math.abs(x - piece.x - piece.w * (j % 2)), Math.abs(y - piece.y - piece.h * (j / 2)));
				// between two of them, that of the chosen one
				float weight = piece.chosen ? from * 0.5F : from;
				if (from < reach && weight < away) {
					away = weight;
					this.over = piece;
					this.corner = true;
					this.right = j % 2 == 1;
					this.bottom = j > 1;
				}
			}
		}
	}

	/** The mouse is on a button: what is under it cannot be taken. */
	private boolean onButton() {
		for (int i = 0; i < this.spots.size(); i++) {
			if (this.spots.get(i).holds(this.mouseX, this.mouseY)) {
				return true;
			}
		}
		return this.chosen() > 0 && this.mouseX >= this.barX && this.mouseX < this.barX + this.barW && this.mouseY >= this.barY && this.mouseY < this.barY + BAR;
	}

	/**
	 * A button of the mouse is pressed: on a module it takes it, or opens its settings ({@code settings}),
	 * beside them it starts an area; {@code more}: what was chosen stays so. False: it is on a button.
	 */
	public boolean press(final float x, final float y, final boolean settings, final boolean more) {
		if (this.doing != Doing.NOTHING) {
			return true;
		}
		this.mouseX = x;
		this.mouseY = y;
		if (this.onButton()) {
			return false;
		}
		this.look();
		Piece piece = this.over;
		if (settings) {
			if (piece != null) {
				this.choose(piece);
				this.settings();
			}
			return true;
		}
		this.pressX = x;
		this.pressY = y;
		this.moved = false;
		if (piece == null) {
			if (!more) {
				this.choose(null);
			}
			for (Piece other : this.pieces) {
				other.before = other.chosen;
			}
			this.doing = Doing.CHOOSING;
			return true;
		}
		if (this.corner) {
			this.choose(piece);
			this.doing = Doing.SIZING;
			this.stayX = this.right ? piece.x : piece.x + piece.w;
			this.stayY = this.bottom ? piece.y : piece.y + piece.h;
			this.gripX = (this.right ? piece.x + piece.w : piece.x) - x * this.unit;
			this.gripY = (this.bottom ? piece.y + piece.h : piece.y) - y * this.unit;
			this.fullW = Math.max(1.0F, piece.w / piece.scale);
			this.fullH = Math.max(1.0F, piece.h / piece.scale);
		} else {
			if (more) {
				piece.chosen = !piece.chosen;
			} else if (!piece.chosen) {
				this.choose(piece);
			}
			if (!piece.chosen) {
				return true;
			}
			this.doing = Doing.MOVING;
		}
		this.begin(How.MOUSE, false);
		this.take();
		return true;
	}

	/** The button of the mouse is let go; false: it held nothing. */
	public boolean release(final boolean more) {
		if (this.doing == Doing.NOTHING) {
			return false;
		}
		if (this.doing == Doing.MOVING && !this.moved && !more && this.over != null) {
			// a click on one of those chosen: it alone
			this.choose(this.over);
		}
		if (this.step != null) {
			this.end();
		}
		this.doing = Doing.NOTHING;
		return true;
	}

	/** Escape: what one holds goes back to where it was; false: one holds nothing. */
	public boolean back() {
		if (this.doing == Doing.NOTHING) {
			return false;
		}
		if (this.step != null) {
			this.step.put(this.step.before);
			this.step = null;
		}
		this.doing = Doing.NOTHING;
		return true;
	}

	/** The wheel makes the module under the mouse bigger or smaller; false: there is none. */
	public boolean scroll(final float ticks) {
		if (this.doing != Doing.NOTHING) {
			return true;
		}
		this.look();
		if (this.over == null) {
			return false;
		}
		// a trackpad turns it by small parts
		this.wheel = ticks * this.wheel < 0.0F ? ticks : this.wheel + ticks;
		if (Math.abs(this.wheel) >= 1.0F) {
			float scale = Math.round((this.over.scale + (this.wheel > 0.0F ? 0.1F : -0.1F)) * 10.0F) / 10.0F;
			this.wheel = 0.0F;
			this.choose(this.over);
			this.begin(How.WHEEL, false);
			// it grows from the side of the window it follows
			this.over.place(this.over.place().with(true, Ease.clamp(scale, SMALLEST, BIGGEST)));
			this.end();
		}
		return true;
	}

	private void move() {
		float x = (this.mouseX - this.pressX) * this.unit;
		float y = (this.mouseY - this.pressY) * this.unit;
		if (!this.moved && Math.max(Math.abs(x), Math.abs(y)) < SLOP * this.unit) {
			return;
		}
		this.moved = true;
		Magnet.Box box = this.around(0, true);
		int fromX = box.x;
		int fromY = box.y;
		this.pull.pull(box, fromX + x, fromY + y, this.free ? 0.0F : REACH * this.unit);
		this.put(box.x - fromX, box.y - fromY);
		if (this.free) {
			this.pull.lined = 0;
			this.pull.gapped = 0;
		} else {
			this.pull.guide(this.around(0, false));
		}
	}

	private void size() {
		Piece piece = this.step.pieces.get(0);
		float x = this.mouseX * this.unit + this.gripX;
		float y = this.mouseY * this.unit + this.gripY;
		float scale = Math.max((this.right ? x - this.stayX : this.stayX - x) / this.fullW, (this.bottom ? y - this.stayY : this.stayY - y) / this.fullH);
		// by steps of 5 %, and 100 % holds it a little
		float steps = this.free ? 100.0F : 20.0F;
		scale = Ease.clamp(Math.round(scale * steps) / steps, SMALLEST, BIGGEST);
		scale = !this.free && Math.abs(scale - 1.0F) < 0.06F ? 1.0F : scale;
		if (scale != piece.scale) {
			piece.place(piece.place().with(true, scale));
			piece.find();
			this.box.set(this.right ? this.stayX : this.stayX - piece.w, this.bottom ? this.stayY : this.stayY - piece.h, piece.w, piece.h, 0);
			this.pull.keep(this.box);
			piece.put(this.box.x, this.box.y, this.pull.anchor(this.box));
			piece.find();
		}
	}

	/** Chooses what the area touches. */
	private void area() {
		this.moved |= Math.max(Math.abs(this.mouseX - this.pressX), Math.abs(this.mouseY - this.pressY)) >= SLOP;
		if (!this.moved) {
			return;
		}
		float left = Math.min(this.pressX, this.mouseX) * this.unit;
		float right = Math.max(this.pressX, this.mouseX) * this.unit;
		float top = Math.min(this.pressY, this.mouseY) * this.unit;
		float bottom = Math.max(this.pressY, this.mouseY) * this.unit;
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			piece.chosen = piece.on && (piece.before || piece.x < right && piece.x + piece.w > left && piece.y < bottom && piece.y + piece.h > top);
		}
	}

	// ── what is chosen ──

	/** This one alone; null: none. */
	private void choose(final Piece piece) {
		for (int i = 0; i < this.pieces.size(); i++) {
			this.pieces.get(i).chosen = this.pieces.get(i) == piece;
		}
	}

	private int chosen() {
		int chosen = 0;
		for (int i = 0; i < this.pieces.size(); i++) {
			chosen += this.pieces.get(i).chosen ? 1 : 0;
		}
		return chosen;
	}

	/** The one that is chosen; null: none, or several. */
	private Piece one() {
		Piece one = null;
		for (int i = 0; i < this.pieces.size(); i++) {
			if (this.pieces.get(i).chosen) {
				if (one != null) {
					return null;
				}
				one = this.pieces.get(i);
			}
		}
		return one;
	}

	/** They are about to move: from where, which ones go together, and what will pull them. */
	private void take() {
		this.pull.clear(this.width, this.height);
		this.groups = 0;
		for (Piece piece : this.pieces) {
			piece.group = 0;
			piece.fromX = piece.x;
			piece.fromY = piece.y;
			if (piece.on && !piece.chosen) {
				this.pull.add(piece);
			}
		}
		for (Piece piece : this.pieces) {
			if (piece.chosen && piece.group == 0) {
				this.join(piece, ++this.groups);
			}
		}
	}

	private void join(final Piece piece, final int group) {
		piece.group = group;
		for (Piece other : this.pieces) {
			if (other.chosen && other.group == 0 && other.against(piece)) {
				this.join(other, group);
			}
		}
	}

	/** Around those that go together ({@code group}), or all that is chosen (0): where they are, or where they were {@code taken}. */
	private Magnet.Box around(final int group, final boolean taken) {
		int left = Integer.MAX_VALUE;
		int top = Integer.MAX_VALUE;
		int right = Integer.MIN_VALUE;
		int bottom = Integer.MIN_VALUE;
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			if (piece.chosen && (group == 0 || piece.group == group)) {
				int x = taken ? piece.fromX : piece.x;
				int y = taken ? piece.fromY : piece.y;
				left = Math.min(left, x);
				top = Math.min(top, y);
				right = Math.max(right, x + piece.w);
				bottom = Math.max(bottom, y + piece.h);
			}
		}
		return this.box.set(left, top, right - left, bottom - top, 0);
	}

	/** Puts what is chosen this far from where it was taken. What goes together follows the same part of the window, or it would come apart when that one changes size. */
	private void put(final int x, final int y) {
		for (Piece piece : this.pieces) {
			if (piece.chosen) {
				piece.x = piece.fromX + x;
				piece.y = piece.fromY + y;
			}
		}
		for (int group = 1; group <= this.groups; group++) {
			int anchor = this.pull.anchor(this.around(group, false));
			for (Piece piece : this.pieces) {
				if (piece.chosen && piece.group == group) {
					piece.put(piece.x, piece.y, anchor);
				}
			}
		}
		for (Piece piece : this.pieces) {
			find(piece);
		}
	}

	// ── what one does with it ──

	private void settings() {
		Piece one = this.one();
		if (one != null && one.settings != null) {
			one.settings.run();
		}
	}

	/** Back to where they are when nobody moves them, as big as they were. */
	private void toFirst() {
		this.begin(How.MOUSE, false);
		for (Piece piece : this.step.pieces) {
			piece.place(piece.first().with(true, piece.first().scale));
		}
		this.end();
	}

	/** The same for all of them; what is off stays off. */
	private void reset() {
		this.begin(How.MOUSE, true);
		for (Piece piece : this.pieces) {
			piece.place(piece.first().with(piece.shown(), piece.first().scale));
		}
		this.end();
	}

	/** Turns off what is chosen; false: nothing is. */
	public boolean hide() {
		int chosen = this.chosen();
		if (this.doing != Doing.NOTHING || chosen == 0) {
			return false;
		}
		Piece one = this.one();
		this.note = String.format(this.words.hidden, one == null ? String.format(this.words.several, chosen) : one.name);
		this.noted = this.time;
		this.begin(How.MOUSE, false);
		for (Piece piece : this.step.pieces) {
			piece.place(piece.place().with(false, piece.scale));
		}
		this.end();
		return true;
	}

	/** An arrow key: moves what is chosen by so many pixels; false: nothing is, the key is for something else. */
	public boolean nudge(final int x, final int y) {
		if (this.doing != Doing.NOTHING || this.chosen() == 0) {
			return false;
		}
		this.begin(How.ARROWS, false);
		this.take();
		Magnet.Box box = this.around(0, true);
		int fromX = box.x;
		int fromY = box.y;
		box.x += x;
		box.y += y;
		this.pull.keep(box);
		this.put(box.x - fromX, box.y - fromY);
		this.end();
		return true;
	}

	/**
	 * Control and a key: Z undoes, Y (or Shift and Z) does it again, A chooses everything; false: another one.
	 * {@code written}: the letter on it, which is not at the same place on every keyboard; {@code place}: the
	 * one an American keyboard has there, from A (0) to Z (25), for those without Latin letters.
	 */
	public boolean control(final String written, final int place, final boolean shift) {
		char key = written == null || written.length() != 1 ? 0 : Character.toLowerCase(written.charAt(0));
		// nothing is written on it, or a letter of another alphabet
		boolean other = key == 0 || Character.isLetter(key) && Character.UnicodeScript.of(key) != Character.UnicodeScript.LATIN;
		if (other && place >= 0 && place < 26) {
			key = (char)('a' + place);
		}
		if (key != 'z' && key != 'y' && key != 'a') {
			return false;
		}
		if (this.doing == Doing.NOTHING) {
			if (key == 'a') {
				for (Piece piece : this.pieces) {
					piece.chosen = piece.on;
				}
			} else if (key == 'z' && !shift) {
				this.undo();
			} else {
				this.redo();
			}
		}
		return true;
	}

	/** What follows is a change: to all of them, or to those chosen. */
	private void begin(final How how, final boolean all) {
		List<Piece> about = new ArrayList<>();
		for (Piece piece : this.pieces) {
			if (all || piece.chosen) {
				about.add(piece);
			}
		}
		this.step = new Step(how, about);
	}

	/** The change is over: it can be undone, those undone before cannot be done again. */
	private void end() {
		Step step = this.step;
		this.step = null;
		step.after = Step.places(step.pieces);
		step.time = this.time;
		for (Piece piece : step.pieces) {
			find(piece);
		}
		if (!step.changed()) {
			return;
		}
		this.steps.subList(this.stepped, this.steps.size()).clear();
		Step last = this.stepped == 0 ? null : this.steps.get(this.stepped - 1);
		if (last != null && step.how != How.MOUSE && last.how == step.how && last.pieces.equals(step.pieces) && step.time - last.time < 1.0F) {
			last.after = step.after;
			last.time = step.time;
			return;
		}
		if (this.steps.size() == STEPS) {
			this.steps.remove(0);
		}
		this.steps.add(step);
		this.stepped = this.steps.size();
	}

	private void undo() {
		if (this.stepped > 0) {
			Step step = this.steps.get(--this.stepped);
			step.put(step.before);
			this.note = null;
		}
	}

	private void redo() {
		if (this.stepped < this.steps.size()) {
			Step step = this.steps.get(this.stepped++);
			step.put(step.after);
		}
	}
}
