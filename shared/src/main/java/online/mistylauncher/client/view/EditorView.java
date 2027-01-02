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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.draw.Type;

/**
 * The editor of the HUD, which Mistly's key opens over the game: every module is where it is in the game, to
 * move, resize or hide, on a grid ({@link Lattice}). Its tools are in a dock over the hotbar, with a tray of
 * all the modules, from which one drags them to the screen. What pulls a module while one moves it is in
 * {@link Magnet}; what a module is and where it is saved, only the game knows ({@link Piece}).
 */
public final class EditorView extends View {
	/** How small and how big a module can be made. */
	public static final float SMALLEST = 0.5F;
	public static final float BIGGEST = 2.0F;

	/** What it says. */
	public static final class Words {
		public String modules;
		/** Opens the tray of the HUD's modules. */
		public String tray;
		public String undo;
		public String redo;
		/** The squares, and all that pulls a module. */
		public String grid;
		public String reset;
		public String done;
		public String settings;
		public String back;
		public String hide;
		/** How one uses it, and the tray. */
		public String hint;
		public String trayHint;
		/** While one moves a module: where to let it go to hide it. */
		public String away;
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
		/** Its name on its tile. */
		private final String brief;
		private final String id;
		/** Opens its settings; null: it has none. */
		private final Runnable settings;
		/** For Tab and the narrator: it has no size, the mouse is not its business. */
		private final Spot spot;
		/** Its tile in the tray, what is on it, as much of its name as there is room for, and how lit it is. */
		private final Spot tile;
		private Sprites.Sprite item;
		private String cut;
		private float lit;
		/** It was just turned on: its frame shows where it is. */
		private float flash;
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

		/** {@code brief}: its name where there is little room; {@code id}: the one it has among the settings. */
		protected Piece(final String name, final String brief, final String id, final Runnable settings) {
			this.name = name;
			this.brief = brief;
			this.id = id;
			this.settings = settings;
			this.tile = new Spot(name, null);
			this.tile.on = this::shown;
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

	/** The dock: a tool, the way to the modules, what is between them and around them, and how high it is. */
	private static final float TOOL = 56.0F;
	private static final float WIDE = 212.0F;
	private static final float APART = 6.0F;
	private static final float INSET = 10.0F;
	private static final float DOCK = TOOL + INSET * 2.0F;
	private static final float ROUND = 26.0F;
	/** It is over what the game has at the bottom of its window, in its pixels: the hotbar, the hearts, the armour. */
	private static final int GAME = 52;
	/** It goes up by this much until it hides no module. */
	private static final float RISE = 20.0F;
	/** The tray takes this much of the window's width at most, for the modules on the sides to stay in sight: a tile, and its upper part, with the picture. */
	private static final float TRAY = 0.62F;
	private static final float TILE = 108.0F;
	private static final float TILE_HIGH = 94.0F;
	private static final float LOOK = 62.0F;
	private static final float TILE_ROUND = 16.0F;
	private static final float BETWEEN = 8.0F;
	private static final float AROUND = 14.0F;
	/** The line of text over them. */
	private static final float LINE = 36.0F;
	/** Over what is chosen. */
	private static final float BAR = 48.0F;
	private static final float BAR_BUTTON = 36.0F;
	private static final float NOTE = 5.0F;

	private static final int FRAME = 0x66FFFFFF;
	private static final int CHOSEN = 0x26FFFFFF;
	private static final int BEHIND = 0xF2000000;
	private static final int UNDONE = 0xFF45454C;

	private static final Type NAME = bold(18.0F, -0.01F);
	private static final Type SAID = medium(17.0F, -0.005F);
	private static final Type TILE_NAME = medium(15.5F, -0.005F);

	private final Spot modules = new Spot("", null);
	private final Spot undo = new Spot("", this::undo);
	private final Spot redo = new Spot("", this::redo);
	private final Spot reset = new Spot("", this::reset);
	private final Spot tray = new Spot("", this::tray);
	private final Spot grid = new Spot("", null);
	private final Spot done = new Spot("", null);
	/** On both sides of the way to the modules. */
	private final Spot[] tools = {this.undo, this.redo, this.reset, this.tray, this.grid, this.done};
	private static final String[] ICONS = {"undo", "redo", "reset", "plus", "chunks", "check"};
	/** Over what is chosen. */
	private final Spot settings = new Spot("", this::settings);
	private final Spot back = new Spot("", this::toFirst);
	private final Spot hide = new Spot("", this::hide);
	private final Spot[] bar = {this.settings, this.back, this.hide};
	private static final String[] BAR_ICONS = {"gear", "reset", "hidden"};
	/** What a module has on its tile: an item of the game's, that the player's resource pack may have changed. */
	private static final String[][] ITEMS = {
		{"fps", "item/painting"}, {"ping", "item/ender_pearl"}, {"cps", "item/iron_sword"}, {"reach", "item/fishing_rod"}, {"combo", "item/blaze_powder"},
		{"kills", "item/bone"}, {"leaderboard", "item/golden_helmet"}, {"coords", "item/compass_00"}, {"keystrokes", "item/chainmail_boots"},
		{"armor", "item/diamond_chestplate"}, {"effects", "mob_effect/speed"}, {"clock", "item/clock_00"}, {"server", "item/name_tag"},
		{"music", "item/music_disc_cat"}, {"saturation", "item/cooked_chicken"}, {"ram", "item/comparator"}, {"totems", "item/totem_of_undying"},
		{"minimap", "item/filled_map"}, {"sprint", "item/leather_boots"}, {"armorAlert", "item/iron_chestplate"}, {"cooldowns", "item/ender_eye"},
		{"session", "item/writable_book"}, {"lyrics", "item/music_disc_chirp"}, {"bossbar", "item/nether_star"}, {"", "item/paper"}
	};
	private static final float ITEM = 48.0F;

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
	private final Lattice lattice = new Lattice();
	private boolean opened;
	/** The dock, and how far it went up to leave the modules it would hide in sight; under 0: it is not there yet. */
	private float dockX;
	private float dockY;
	private float dockW;
	private float lift;
	/** The tray is open, how much of it one sees, and where it is. */
	private boolean trayOpen;
	private float trayIn;
	private float trayX;
	private float trayY;
	private float trayW;
	private float trayH;
	/** The items on its tiles, by the module; the one of those that have none is under "". */
	private final Sprites sprites;
	private final Map<String, Sprites.Sprite> items = new HashMap<>();
	/** The mouse went down on the tile of this one, which turned it on or off: it takes it out when it moves. */
	private Piece taken;
	/** How much one sees of the grid, and of the place where a module is let go to be hidden. */
	private float gridIn;
	private float awayIn;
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
	/** The last one, when it is a click on a tile of the tray. */
	private Step flipped;
	private float wheel;

	/** How much of everything is there, and of the dock: it leaves while a module moves. */
	private float in;
	private float shown;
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
	/** The line over the dock: what it says, how much of it is there, and how wide it is. */
	private String line;
	private float lineIn;
	private float lineW;

	/** {@code source}: where the game's pictures come from. */
	public EditorView(final Sprites.Source source) {
		this.sprites = new Sprites(source, Target.PICTURES + 15);
		for (String[] item : ITEMS) {
			this.items.put(item[0], this.sprites.item(ITEM, item[1]));
		}
		this.items.put("potions", this.sprites.item(ITEM, "item/potion_overlay", 0xF82423, "item/potion"));
	}

	// ── what is on it ──

	/** Fills it. {@code pulls}: the grid is there, {@code grid} shows and hides it; {@code modules} opens the page of all the modules. */
	public void clear(final Words words, final List<? extends Piece> pieces, final BooleanSupplier pulls, final Runnable grid, final Runnable modules, final Runnable done) {
		this.words = words;
		this.pieces.clear();
		this.pieces.addAll(pieces);
		// no tip: the line over them says it
		name(this.modules, words.modules, null, modules);
		name(this.tray, words.tray, null, this.tray.action);
		this.tray.on = () -> this.trayOpen;
		name(this.undo, words.undo, null, this.undo.action);
		name(this.redo, words.redo, null, this.redo.action);
		name(this.grid, words.grid, null, grid);
		this.grid.on = pulls;
		name(this.reset, words.reset, null, this.reset.action);
		name(this.done, words.done, null, done);
		name(this.settings, words.settings, words.settings, this.settings.action);
		name(this.back, words.back, words.back, this.back.action);
		name(this.hide, words.hide, words.hide, this.hide.action);
		this.spots.clear();
		for (Spot spot : this.bar) {
			this.spots.add(spot);
		}
		for (int i = 0; i < this.tools.length; i++) {
			if (i == this.tools.length / 2) {
				this.spots.add(this.modules);
			}
			this.spots.add(this.tools[i]);
		}
		for (Piece piece : pieces) {
			piece.tile.action = () -> this.flip(piece);
			piece.item = this.items.getOrDefault(piece.id, this.items.get(""));
			piece.lit = piece.shown() ? 1.0F : 0.0F;
			piece.cut = null;
			this.spots.add(piece.tile);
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
		this.shown = 1.0F;
		this.lift = -1.0F;
		this.taken = null;
		this.trayOpen = false;
		this.trayIn = 0.0F;
		this.gridIn = pulls.getAsBoolean() ? 1.0F : 0.0F;
		this.awayIn = 0.0F;
		this.lattice.close();
		this.opened = false;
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
	 * of them. {@code free}: nothing pulls what one moves.
	 */
	public void start(final float time, final float mouseX, final float mouseY, final float unit, final int width, final int height, final boolean free) {
		this.frame(time, mouseX, mouseY);
		this.unit = unit;
		this.width = width;
		this.height = height;
		this.free = free || !this.grid.on.getAsBoolean();
		// the same on both sides of the middle
		this.lattice.cover(width, height, Lattice.cell(unit), width / 2, height / 2);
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
		if (this.taken != null && Math.max(Math.abs(this.mouseX - this.pressX), Math.abs(this.mouseY - this.pressY)) >= SLOP) {
			this.takeOut();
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

	/** Draws what is under the modules: the grid. */
	public void under(final Canvas canvas) {
		boolean busy = this.busy();
		this.sprites.ready(canvas);
		this.dock(canvas, busy);
		if (!this.opened) {
			this.opened = true;
			this.lattice.open((this.dockX + this.dockW / 2.0F) * this.unit, (this.dockY + DOCK / 2.0F) * this.unit);
		}
		boolean pulled = busy && this.doing != Doing.CHOOSING;
		this.gridIn = Ease.mix(this.gridIn, !this.grid.on.getAsBoolean() ? 0.0F : pulled && this.free ? 0.35F : 1.0F, Ease.follow(this.passed, 14.0F));
		this.lattice.pass(this.passed);
		float x = this.mouseX * this.unit;
		float y = this.mouseY * this.unit;
		if (pulled) {
			Magnet.Box box = this.around(0, false);
			this.lattice.light(box, 1.0F);
			x = box.x + box.w / 2.0F;
			y = box.y + box.h / 2.0F;
		} else if (this.doing == Doing.NOTHING && this.mouseX >= 0.0F && this.over == null && !this.onButton()) {
			this.lattice.light(this.box.set((int)x, (int)y, 1, 1, 0), 0.5F);
		}
		if (this.gridIn > 0.01F) {
			canvas.push();
			canvas.fade(this.gridIn);
			this.lattice.draw(canvas, this.unit, pulled ? 0.17F : 0.1F, x, y, this.mouseX < 0.0F ? 0.0F : pulled ? 0.45F : 0.35F);
			canvas.pop();
		}
	}

	private boolean busy() {
		return this.doing == Doing.SIZING || this.doing != Doing.NOTHING && this.moved;
	}

	/** Draws what is over the modules. */
	public void draw(final Canvas canvas) {
		boolean busy = this.busy();
		this.in = Ease.mix(this.in, 1.0F, Ease.follow(this.passed, 13.0F));
		this.shown = Ease.mix(this.shown, busy ? 0.0F : 1.0F, Ease.follow(this.passed, 18.0F));
		this.trayIn = Ease.mix(this.trayIn, this.trayOpen ? 1.0F : 0.0F, Ease.follow(this.passed, 18.0F));
		this.awayIn = Ease.mix(this.awayIn, this.doing == Doing.MOVING && busy ? 1.0F : 0.0F, Ease.follow(this.passed, 18.0F));
		this.over(canvas, busy);
		this.hover();
		if (this.doing == Doing.NOTHING) {
			this.look();
		}
		canvas.push();
		canvas.fade(this.in);
		this.frames(canvas);
		this.guides(canvas);
		canvas.pop();
		if (this.awayIn > 0.01F) {
			canvas.push();
			canvas.fade(this.awayIn);
			this.drawAway(canvas);
			canvas.pop();
		}
		if (this.shown > 0.01F) {
			canvas.push();
			canvas.fade(this.shown);
			canvas.move(0.0F, (1.0F - this.in * this.shown) * 24.0F);
			this.drawDock(canvas);
			this.line(canvas, busy);
			canvas.pop();
		}
		this.names(canvas, busy);
		if (!busy) {
			this.tip(canvas);
		}
	}

	/** The frames of the modules, and the corners that resize them. */
	private void frames(final Canvas canvas) {
		int chosen = this.chosen();
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			piece.flash = Math.max(0.0F, piece.flash - Ease.step(this.passed, 0.9F));
			if (!piece.on) {
				continue;
			}
			float x = piece.x / this.unit - 3.0F;
			float y = piece.y / this.unit - 3.0F;
			float w = piece.w / this.unit + 6.0F;
			float h = piece.h / this.unit + 6.0F;
			if (piece.chosen || piece.flash > 0.0F) {
				canvas.round(x, y, w, h, 9.0F, Ease.fade(CHOSEN, piece.chosen ? 1.0F : piece.flash));
			}
			canvas.ring(x, y, w, h, 9.0F, 2.0F, piece.chosen || piece == this.over || onTile(piece) ? WHITE : Ease.blend(FRAME, WHITE, piece.flash));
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

	// ── the dock, and the tray over it ──

	/** Finds where they are, out of the way of the modules. */
	private void dock(final Canvas canvas, final boolean busy) {
		this.dockW = INSET * 2.0F + this.tools.length * (TOOL + APART) + WIDE;
		this.dockX = Math.round((canvas.width() - this.dockW) / 2.0F);
		float low = Math.round(canvas.height() - Math.max(14.0F, GAME / this.unit) - DOCK);
		if (!busy) {
			// not while one moves a module: it would run away from it
			float up = 0.0F;
			while (low - up >= 8.0F && this.covered(this.dockX - 6.0F, low - up - 6.0F, this.dockW + 12.0F, DOCK + 12.0F) > 0.0F) {
				up += RISE;
			}
			float aim = low - up < 8.0F ? 0.0F : up;
			this.lift = this.lift < 0.0F || this.shown < 0.05F ? aim : Ease.mix(this.lift, aim, Ease.follow(this.passed, 14.0F));
		}
		this.dockY = Math.round(low - Math.max(0.0F, this.lift));
		float x = this.dockX + INSET;
		float y = this.dockY + INSET;
		for (int i = 0; i < this.tools.length; i++) {
			if (i == this.tools.length / 2) {
				this.modules.at(x, y, WIDE, TOOL);
				x += WIDE + APART;
			}
			this.tools[i].at(x, y, TOOL, TOOL);
			this.tools[i].enabled = !busy;
			x += TOOL + APART;
		}
		this.modules.enabled = !busy;
		this.undo.enabled = !busy && this.stepped > 0;
		this.redo.enabled = !busy && this.stepped < this.steps.size();

		int count = this.pieces.size();
		int columns = Math.max(1, (int)((canvas.width() * TRAY - AROUND * 2.0F + BETWEEN) / (TILE + BETWEEN)));
		// two lines at least
		columns = Math.min(columns, Math.max(1, (count + 1) / 2));
		this.trayW = columns * (TILE + BETWEEN) - BETWEEN + AROUND * 2.0F;
		this.trayH = (count + columns - 1) / columns * (TILE_HIGH + BETWEEN) - BETWEEN + AROUND * 2.0F;
		this.trayX = Math.round((canvas.width() - this.trayW) / 2.0F);
		// over the dock, or under it when there is no room
		float over = this.dockY - BETWEEN - this.trayH;
		this.trayY = over > LINE + 20.0F ? over : this.dockY + DOCK + BETWEEN;
		for (int i = 0; i < count; i++) {
			Piece piece = this.pieces.get(i);
			piece.tile.at(this.trayX + AROUND + i % columns * (TILE + BETWEEN), this.trayY + AROUND + i / columns * (TILE_HIGH + BETWEEN), TILE, TILE_HIGH);
			piece.tile.shown = this.trayOpen && !busy;
			piece.lit = Ease.mix(piece.lit, piece.on ? 1.0F : 0.0F, Ease.follow(this.passed, 20.0F));
		}
	}

	private void drawDock(final Canvas canvas) {
		if (this.trayIn > 0.01F) {
			this.drawTray(canvas);
		}
		canvas.round(this.dockX, this.dockY, this.dockW, DOCK, ROUND, BEHIND);
		for (int i = 0; i < this.tools.length; i++) {
			Spot tool = this.tools[i];
			boolean on = tool.on != null && tool.on.getAsBoolean();
			boolean none = tool == this.undo && this.stepped == 0 || tool == this.redo && this.stepped == this.steps.size();
			if (on) {
				canvas.round(tool.x, tool.y, TOOL, TOOL, 16.0F, Ease.blend(Look.top(), Look.bottom(), tool.glow * 0.5F), Look.bottom());
			} else if (tool.glow > 0.01F) {
				canvas.round(tool.x, tool.y, TOOL, TOOL, 16.0F, Ease.fade(BUTTON_OVER, tool.glow));
			}
			canvas.icon(ICONS[i], tool.x + TOOL / 2.0F, tool.y + TOOL / 2.0F, 25.0F, 2.0F, none ? UNDONE : on ? WHITE : Ease.blend(MUTED, WHITE, tool.glow));
			ring(canvas, tool, 19.0F);
		}
		Panel.button(canvas, this.modules, "mods", this.modules.label, true);
		ring(canvas, this.modules, 19.0F);
	}

	/** The modules, each as on its tile of the grid of all the modules: blue on the screen, grey when it is not there. */
	private void drawTray(final Canvas canvas) {
		canvas.push();
		canvas.fade(this.trayIn);
		canvas.move(0.0F, (1.0F - this.trayIn) * (this.trayY < this.dockY ? 18.0F : -18.0F));
		canvas.round(this.trayX, this.trayY, this.trayW, this.trayH, ROUND, BEHIND);
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			Spot tile = piece.tile;
			if (piece.cut == null) {
				piece.cut = canvas.cut(TILE_NAME, piece.brief, TILE - 10.0F);
			}
			canvas.round(tile.x, tile.y, TILE, TILE_HIGH, TILE_ROUND, Ease.blend(CARD, BUTTON_OVER, piece == this.over ? 1.0F : tile.glow));
			canvas.push();
			// round at the top only
			canvas.clip(tile.x, tile.y, TILE, LOOK);
			canvas.round(tile.x, tile.y, TILE, LOOK + TILE_ROUND + 2.0F, TILE_ROUND, Ease.blend(Panel.GREY_TOP, Look.top(), piece.lit), Ease.blend(Panel.GREY_BOTTOM, Look.bottom(), piece.lit));
			canvas.pop();
			if (tile.glow > 0.01F) {
				canvas.round(tile.x, tile.y, TILE, TILE_HIGH, TILE_ROUND, Ease.fade(0x1FFFFFFF, tile.glow));
			}
			canvas.centered(TILE_NAME, piece.cut, tile.x + TILE / 2.0F, tile.y + (LOOK + TILE_HIGH) / 2.0F, Ease.blend(MUTED, TEXT, piece.lit));
			ring(canvas, tile, 19.0F);
		}
		for (int i = 0; i < this.pieces.size(); i++) {
			Piece piece = this.pieces.get(i);
			this.sprites.draw(canvas, piece.item, 1, piece.tile.x + TILE / 2.0F, piece.tile.y + LOOK / 2.0F, piece.lit);
		}
		canvas.pop();
	}

	/** The mouse or the keyboard is on its tile, in the open tray: the keyboard stays there when the tray closes. */
	private static boolean onTile(final Piece piece) {
		return piece.tile.shown && piece.tile.over;
	}

	/** The keyboard is on it. */
	private static void ring(final Canvas canvas, final Spot spot, final float radius) {
		if (spot.focused) {
			canvas.ring(spot.x - 3.0F, spot.y - 3.0F, spot.w + 6.0F, spot.h + 6.0F, radius, 2.0F, WHITE);
		}
	}

	/** The game's pictures changed (another resource pack). */
	public void forget() {
		this.sprites.forget();
	}

	/** On the game's hotbar: where a module is let go to be hidden. */
	private boolean away() {
		float x = this.mouseX * this.unit;
		float y = this.mouseY * this.unit;
		return this.doing == Doing.MOVING && this.moved && x >= this.width / 2 - 91 && x < this.width / 2 + 91 && y >= this.height - 22;
	}

	private void drawAway(final Canvas canvas) {
		float x = (this.width / 2 - 91) / this.unit;
		float y = (this.height - 22) / this.unit;
		float w = 182 / this.unit;
		float h = 22 / this.unit;
		boolean on = this.away();
		int color = on ? INK : TEXT;
		float text = canvas.width(SAID, this.words.away);
		boolean room = text + 64.0F < w;
		canvas.round(x, y, w, h, 14.0F, on ? WHITE : BEHIND);
		canvas.ring(x, y, w, h, 14.0F, 2.0F, on ? WHITE : FRAME);
		canvas.icon("hidden", x + (room ? (w - text - 10.0F) / 2.0F : w / 2.0F), y + h / 2.0F, 22.0F, 2.0F, color);
		if (room) {
			canvas.text(SAID, this.words.away, x + (w - text + 32.0F) / 2.0F, y + h / 2.0F, color);
		} else {
			this.said(canvas, this.words.away, y, 1.0F);
		}
	}

	/** A line of text, over what starts there. */
	private void said(final Canvas canvas, final String text, final float under, final float in) {
		float middle = canvas.width() / 2.0F;
		float y = Math.round(under - LINE - 12.0F);
		canvas.round(middle - this.lineW / 2.0F, y, this.lineW, LINE, LINE / 2.0F, 0xB3000000);
		canvas.centered(SAID, text, middle, y + LINE / 2.0F, Ease.fade(TEXT, in));
	}

	/** Over the dock: what the tool or the module under the mouse is; else what was just hidden, or how one uses all this. */
	private void line(final Canvas canvas, final boolean busy) {
		String text = this.note != null && this.time < this.noted + NOTE ? this.note : this.trayOpen ? this.words.trayHint : this.words.hint;
		for (int i = 0; i < this.tools.length; i++) {
			text = this.tools[i].focused || this.tools[i].holds(this.mouseX, this.mouseY) ? this.tools[i].label : text;
		}
		for (int i = 0; i < this.pieces.size(); i++) {
			text = onTile(this.pieces.get(i)) ? this.pieces.get(i).name : text;
		}
		if (busy) {
			text = this.words.away;
		}
		float wide = canvas.width(SAID, text) + 32.0F;
		if (this.line == null) {
			this.lineIn = 1.0F;
			this.lineW = wide;
		} else if (!text.equals(this.line)) {
			this.lineIn = 0.0F;
		}
		this.line = text;
		this.lineIn = Math.min(1.0F, this.lineIn + Ease.step(this.passed, 0.18F));
		this.lineW = Ease.mix(this.lineW, wide, Ease.follow(this.passed, 26.0F));
		if (!busy) {
			this.said(canvas, text, Math.min(this.dockY, Ease.mix(this.dockY, this.trayY, this.trayIn)), Ease.smooth(this.lineIn));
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
			// the dock is not to be hidden either
			float hidden = this.covered(placeX, placeY, wide, high) + (this.onDock(placeX, placeY, wide, high) ? 1.0E6F : 0.0F);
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

	/** Something there would be on the dock, or on the tray. */
	private boolean onDock(final float x, final float y, final float w, final float h) {
		return this.shown > 0.5F && (x < this.dockX + this.dockW && x + w > this.dockX && y < this.dockY + DOCK && y + h > this.dockY
			|| this.trayOpen && x < this.trayX + this.trayW && x + w > this.trayX && y < this.trayY + this.trayH && y + h > this.trayY);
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
			this.beside(canvas, this.over, wide, LINE);
			canvas.round(this.besideX, this.besideY, wide, LINE, 12.0F, BEHIND);
			canvas.text(NAME, this.over.name, this.besideX + 14.0F, this.besideY + LINE / 2.0F, TEXT);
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
		return this.onDock(this.mouseX, this.mouseY, 0.0F, 0.0F)
			|| this.chosen() > 0 && this.mouseX >= this.barX && this.mouseX < this.barX + this.barW && this.mouseY >= this.barY && this.mouseY < this.barY + BAR;
	}

	/**
	 * A button of the mouse is pressed: on a module, or on its tile in the tray, it takes it, or opens its
	 * settings ({@code settings}); beside them it starts an area; {@code more}: what was chosen stays so.
	 * False: it is on a button, which the game clicks on, a tile too.
	 */
	public boolean press(final float x, final float y, final boolean settings, final boolean more) {
		if (this.doing != Doing.NOTHING) {
			return true;
		}
		this.mouseX = x;
		this.mouseY = y;
		this.taken = null;
		if (this.onButton()) {
			for (Piece piece : this.pieces) {
				if (piece.tile.holds(x, y)) {
					if (settings) {
						if (piece.settings != null) {
							piece.settings.run();
						}
						return true;
					}
					this.taken = piece;
					this.pressX = x;
					this.pressY = y;
				}
			}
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

	/** The mouse moves with a module of the tray: it takes it out, and moves it from now on. */
	private void takeOut() {
		Piece piece = this.taken;
		this.taken = null;
		// the press turned it on or off: that and what follows are one change
		Step pressed = this.stepped > 0 && this.steps.get(this.stepped - 1) == this.flipped ? this.steps.remove(--this.stepped) : null;
		this.flipped = null;
		this.choose(piece);
		this.begin(How.MOUSE, false);
		if (pressed != null) {
			this.step.before.clear();
			this.step.before.addAll(pressed.before);
		}
		piece.place(piece.place().with(true, piece.place().scale));
		find(piece);
		piece.chosen = true;
		piece.flash = 0.0F;
		piece.put(Math.round(this.mouseX * this.unit - piece.w / 2.0F), Math.round(this.mouseY * this.unit - piece.h / 2.0F), piece.anchor);
		find(piece);
		this.pressX = this.mouseX;
		this.pressY = this.mouseY;
		this.moved = true;
		this.over = piece;
		this.corner = false;
		this.doing = Doing.MOVING;
		this.take();
	}

	/** A click on its tile in the tray: on the HUD, or off it. */
	private void flip(final Piece piece) {
		boolean on = !piece.shown();
		this.choose(piece);
		this.step = new Step(How.MOUSE, Collections.singletonList(piece));
		piece.place(piece.place().with(on, piece.place().scale));
		this.end();
		this.flipped = this.stepped == 0 ? null : this.steps.get(this.stepped - 1);
		this.choose(null);
		if (on) {
			// it says where it is
			piece.flash = 1.0F;
			this.lattice.wave(piece.x + piece.w / 2.0F, piece.y + piece.h / 2.0F, 6.0F, 0.6F, 0.8F);
		}
	}

	/** Opens the tray of the modules, or closes it. */
	public void tray() {
		if (this.doing == Doing.NOTHING) {
			this.trayOpen = !this.trayOpen;
		}
	}

	/** The button of the mouse is let go; false: it held nothing. */
	public boolean release(final boolean more) {
		this.taken = null;
		if (this.doing == Doing.NOTHING) {
			return false;
		}
		if (this.away()) {
			// back to where it was, and off
			this.putAway();
			return true;
		}
		if (this.doing == Doing.MOVING && this.moved && !this.free) {
			Magnet.Box box = this.around(0, false);
			this.lattice.wave(box.x + box.w / 2.0F, box.y + box.h / 2.0F, 4.0F + Math.max(box.w, box.h) / 2.0F / this.lattice.cell, 0.5F, 0.6F);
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

	private void putAway() {
		int chosen = this.step.pieces.size();
		this.note = String.format(this.words.hidden, chosen > 1 ? String.format(this.words.several, chosen) : this.step.pieces.get(0).name);
		this.noted = this.time;
		this.step.put(this.step.before);
		for (Piece piece : this.step.pieces) {
			piece.place(piece.place().with(false, piece.place().scale));
		}
		this.end();
		this.doing = Doing.NOTHING;
	}

	/** Escape: what one holds goes back to where it was, or the tray closes; false: there is neither. */
	public boolean back() {
		if (this.doing == Doing.NOTHING) {
			boolean open = this.trayOpen;
			this.trayOpen = false;
			return open;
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

	/** Chooses the module that has this name in the settings, if it is on the screen. */
	public void pick(final String id) {
		for (Piece piece : this.pieces) {
			if (piece.id.equals(id) && piece.shown()) {
				this.choose(piece);
			}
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
		this.pull.clear(this.width, this.height, this.lattice.cell, this.width / 2, this.height / 2);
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
