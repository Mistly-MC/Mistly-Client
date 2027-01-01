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
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;
import online.mistylauncher.client.map.Waypoint;
import online.mistylauncher.client.map.Waypoints;

/**
 * The waypoints of this world or server: the list on the left, and on the right what one can change of
 * the chosen one. It changes {@link Waypoints} by itself; the game only says where the player is.
 */
public final class WaypointsView extends Panel {
	/** The game. */
	public interface Game {
		String text(String key, Object... with);

		/** The name of the world, or the address of the server. */
		String place();

		/** Where the player is; not asked for out of a world. */
		double x();

		double y();

		double z();

		String dimension();

		/** The key that adds a point, as it is written on it; null: there is none. */
		String key();

		/** The one that opens this page. */
		String openKey();

		/** All the items of this version of the game, as it calls them. */
		List<String> items();

		/** The name of an item, in the language of the game. */
		String named(String item);

		/** The keyboard goes to this text box. */
		void write(Field field);

		/** To the game, to choose the blocks that are in the colour of this point; then back here. */
		void paint(Waypoint point);

		void copy(String text);

		/** A point is added: they are shown from now on. */
		void added();

		/** To the screen before. */
		void out();

		/** To the game. */
		void quit();
	}

	private static final float ROW_HIGH = 92.0F;
	private static final float ROW_GAP = 12.0F;
	private static final float FOOT = 84.0F;
	private static final float CARD_WIDE = 530.0F;
	private static final float AROUND = 28.0F;
	private static final float BOX = 56.0F;
	private static final float SAID_FOR = 2.0F;
	/** The second click on the bin comes before this. */
	private static final float SURE_FOR = 3.0F;
	/** The items: how wide their places are, in how many columns, and how many are seen at once. */
	private static final float TILE = 78.0F;
	private static final int COLUMNS = 16;
	private static final int SHOWN = COLUMNS * 10;
	private static final int RED_BACK = 0xFF2A1618;
	private static final String[] SIDES = { "n", "ne", "e", "se", "s", "sw", "w", "nw" };
	private static final Type HEAD = bold(28.0F, -0.02F);
	private static final Type CHOSEN = bold(26.0F, -0.02F);
	private static final Type INPUT = medium(21.0F, 0.0F);
	private static final Type PLACE = regular(21.0F, 0.0F);

	/** A point of the list. */
	private static final class Row {
		final Waypoint point;
		final Spot line;
		final Spot eye;
		String where;
		final String world;
		private int painted;
		private String about;

		Row(final Waypoint point, final Spot line, final Spot eye, final String world) {
			this.point = point;
			this.line = line;
			this.eye = eye;
			this.world = world;
			this.moved();
		}

		void moved() {
			this.where = this.point.x + "  " + this.point.y + "  " + this.point.z;
		}

		/** "Overworld · 7 blocks". */
		String about(final WaypointsView view) {
			int painted = this.point.painted();
			if (painted == 0) {
				return this.world;
			}
			if (painted != this.painted) {
				this.painted = painted;
				this.about = this.world + " · " + view.blocks(painted);
			}
			return this.about;
		}
	}

	/** An item one can choose. */
	private static final class Item {
		final String id;
		final String name;
		final String plain;

		Item(final String id, final String name) {
			this.id = id;
			this.name = name;
			this.plain = GridView.plain(name);
		}
	}

	private Game game;
	private final List<Row> rows = new ArrayList<>();
	private final List<Spot> colors = new ArrayList<>();
	private final List<Item> items = new ArrayList<>();
	private final List<Item> found = new ArrayList<>();
	private final List<Spot> itemSpots = new ArrayList<>();
	private final Roll itemRoll = new Roll();
	private final Field search = new Field("", "", 40, this::look);
	/** The page of the items is there, in place of the points. */
	private boolean picking;
	/** It goes to the item the point has. */
	private boolean toItem;
	private int firstItem;
	private final Roll roll = new Roll();
	private Waypoint chosen;
	private Spot backSpot;
	private Spot shutSpot;
	private Spot addSpot;
	private Spot copySpot;
	private Spot binSpot;
	private Spot iconSpot;
	private Spot blocksSpot;
	private Field nameField;
	private final Field[] places = new Field[3];
	/** The chosen one was just added: the list goes to it. */
	private boolean follow;
	private float copiedAt = -100.0F;
	private float sureAt = -100.0F;

	private String title = "";
	private String about = "";
	private String empty = "";
	private String nameLabel = "";
	private String colorLabel = "";
	private String iconLabel = "";
	private String iconName = "";
	private String change = "";
	private String blocksLabel = "";
	private String inGame = "";
	private String itemTitle = "";
	private String itemFor = "";
	private String noItem = "";
	private String allItems = "";
	private String enterName = "";
	private String firstFound = "";
	private String copied = "";
	private String elsewhere = "";
	private String own = "";
	private String keyName;
	private String keyTip = "";
	private String openKeyName;
	private String openKeyTip = "";
	private int saidNumber = -1;
	private String saidBlocks = "";
	private final String[] sides = new String[SIDES.length];
	private String said;
	private int saidSide = -1;
	private String saidFar;

	/** For this game: {@code changed} is called each time its places are others. */
	public void open(final Game game, final Runnable changed) {
		this.game = game;
		this.changed = changed;
		this.chosen = null;
		this.roll.top();
		this.title = game.text("misty.waypoints.title");
		this.nameLabel = game.text("misty.waypoints.name");
		this.colorLabel = game.text("misty.waypoints.color");
		this.iconLabel = game.text("misty.waypoints.icon");
		this.copied = game.text("misty.waypoints.copied");
		this.change = game.text("misty.waypoints.change");
		this.blocksLabel = game.text("misty.waypoints.blocks");
		this.inGame = game.text("misty.waypoints.blocks.pick");
		this.itemTitle = game.text("misty.waypoints.items.title");
		this.noItem = game.text("misty.waypoints.items.none");
		this.allItems = game.text("misty.waypoints.items.all");
		this.enterName = game.text("misty.waypoints.enter");
		this.firstFound = game.text("misty.waypoints.items.first");
		this.search.label = game.text("misty.waypoints.items.search");
		this.saidNumber = -1;
		this.picking = false;
		// in the language the game has now
		this.items.clear();
		this.found.clear();
		this.elsewhere = game.text("misty.waypoints.elsewhere");
		this.own = game.text("misty.waypoints.own");
		this.keyName = game.key();
		this.keyTip = game.text("misty.waypoints.key");
		this.openKeyName = game.openKey();
		this.openKeyTip = game.text("misty.waypoints.openKey");
		for (int i = 0; i < SIDES.length; i++) {
			this.sides[i] = game.text("misty.waypoints.side." + SIDES[i]);
		}
		if (Waypoints.there()) {
			double nearest = Double.MAX_VALUE;
			for (Waypoint point : Waypoints.all()) {
				double away = point.dimension.equals(game.dimension()) ? point.from(game.x(), game.y(), game.z()) : 1.0E9;
				if (away < nearest) {
					nearest = away;
					this.chosen = point;
				}
			}
			this.follow = this.chosen != null;
		}
		this.fill();
		this.enter();
	}

	/** What a click does, then the places are made again: one of the list may be gone, or there. */
	private Spot refill(final String label, final Runnable action) {
		return this.add(new Spot(label, () -> {
			action.run();
			this.fill();
		}));
	}

	private void fill() {
		Game game = this.game;
		boolean there = Waypoints.there();
		this.spots.clear();
		this.rows.clear();
		this.colors.clear();
		this.itemSpots.clear();
		this.sureAt = -100.0F;
		if (this.picking) {
			this.itemFor = game.text("misty.waypoints.items.for", this.chosen.name);
			this.backSpot = this.add(new Spot(game.text("gui.back"), this::back));
			this.backSpot.tip = this.backSpot.label;
			this.shutSpot = this.add(new Spot(game.text("misty.waypoints.close"), game::quit));
			this.shutSpot.tip = this.shutSpot.label;
			this.itemPage();
			this.changed.run();
			return;
		}
		this.backSpot = this.add(new Spot(game.text("gui.back"), game::out));
		this.backSpot.tip = this.backSpot.label;
		if (there) {
			this.addSpot = this.refill(game.text("misty.waypoints.here"), this::here);
		}
		this.shutSpot = this.add(new Spot(game.text("misty.waypoints.close"), game::quit));
		this.shutSpot.tip = this.shutSpot.label;
		if (there) {
			List<Waypoint> all = Waypoints.all();
			this.about = game.place() + " · " + (all.size() == 1 ? game.text("misty.waypoints.one") : game.text("misty.waypoints.count", all.size()));
			this.empty = game.text("misty.waypoints.empty");
			for (Waypoint point : all) {
				this.row(point);
			}
			if (this.chosen != null) {
				this.card(this.chosen);
			}
		} else {
			this.chosen = null;
			this.about = "";
			this.empty = game.text("misty.waypoints.nowhere");
		}
		this.changed.run();
	}

	private void row(final Waypoint point) {
		Game game = this.game;
		Spot eye = new Spot(game.text(point.shown ? "misty.waypoints.hide" : "misty.waypoints.show"), () -> {
			point.shown = !point.shown;
			Waypoints.changed();
			this.fill();
		});
		eye.said = eye.label + ": " + point.name;
		eye.tip = eye.label;
		Spot line = new Spot(point.name, () -> {
			if (this.chosen != point) {
				this.chosen = point;
				this.fill();
			}
		});
		// the button is over the line
		this.spots.add(eye);
		this.spots.add(line);
		this.rows.add(new Row(point, line, eye, this.world(point.dimension)));
	}

	private String world(final String dimension) {
		if (dimension.equals(Waypoints.OVERWORLD)) {
			return this.game.text("misty.waypoints.overworld");
		} else if (dimension.equals(Waypoints.NETHER)) {
			return this.game.text("misty.waypoints.nether");
		} else if (dimension.equals(Waypoints.END)) {
			return this.game.text("misty.waypoints.end");
		}
		// "aether:the_aether": one of a mod
		String name = dimension.substring(dimension.indexOf(':') + 1).replace('_', ' ');
		return name.isEmpty() ? dimension : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + name.substring(1);
	}

	private void here() {
		Game game = this.game;
		Waypoint point = Waypoints.add(game.text("misty.waypoints.new", "%s"), floor(game.x()), floor(game.y()), floor(game.z()), game.dimension());
		if (point != null) {
			this.chosen = point;
			this.follow = true;
			game.added();
		}
	}

	private static int floor(final double at) {
		return (int)Math.floor(at);
	}

	private void card(final Waypoint point) {
		Game game = this.game;
		this.nameField = this.add(new Field(this.nameLabel, point.name, 40, typed -> {
			if (!typed.trim().isEmpty()) {
				point.name = typed.trim();
				Waypoints.changed();
			}
		}));
		this.places[0] = this.place("X", point, () -> point.x, to -> point.x = to);
		this.places[1] = this.place("Y", point, () -> point.y, to -> point.y = to);
		this.places[2] = this.place("Z", point, () -> point.z, to -> point.z = to);
		for (int color : Waypoint.COLORS) {
			this.colors.add(this.pick(this.colorLabel + " " + (this.colors.size() + 1), () -> point.color = color, () -> point.color == color));
		}
		this.iconName = game.named(point.icon);
		this.iconSpot = this.add(new Spot(this.iconLabel + ": " + this.iconName, this::pickItem));
		this.blocksSpot = this.add(new Spot(this.blocksLabel + ": " + this.inGame, () -> game.paint(point)));
		this.blocksSpot.enabled = point.dimension.equals(game.dimension());
		this.copySpot = this.add(new Spot(game.text("misty.waypoints.copy"), () -> {
			game.copy(point.x + " " + point.y + " " + point.z);
			this.copiedAt = clock();
		}));
		this.binSpot = this.add(new Spot(game.text("misty.waypoints.delete"), () -> {
			if (clock() - this.sureAt > SURE_FOR) {
				this.sureAt = clock();
				return;
			}
			int at = Waypoints.all().indexOf(point);
			Waypoints.remove(point);
			List<Waypoint> left = Waypoints.all();
			this.chosen = left.isEmpty() ? null : left.get(Math.max(0, Math.min(at, left.size() - 1)));
			this.fill();
		}));
		this.binSpot.tip = game.text("misty.waypoints.sure");
	}

	private Spot pick(final String label, final Runnable change, final java.util.function.BooleanSupplier on) {
		Spot spot = this.add(new Spot(label, () -> {
			change.run();
			Waypoints.changed();
		}));
		spot.on = on;
		return spot;
	}

	private Field place(final String label, final Waypoint point, final IntSupplier now, final IntConsumer change) {
		Consumer<String> typed = text -> {
			String number = text.trim();
			// while it is not one ("-", nothing), the point stays where it was
			if (number.matches("[+-]?[0-9]{1,8}")) {
				int to = Math.max(-30_000_000, Math.min(30_000_000, Integer.parseInt(number)));
				if (to != now.getAsInt()) {
					change.accept(to);
					Waypoints.changed();
					for (Row row : this.rows) {
						if (row.point == point) {
							row.moved();
						}
					}
				}
			}
		};
		Field field = new Field(label, Integer.toString(now.getAsInt()), 9, typed);
		field.whole = true;
		return this.add(field);
	}

	@Override
	public void leave() {
		Waypoints.save();
	}

	@Override
	public void scroll(final float ticks) {
		if (this.picking) {
			this.itemRoll.wheel(ticks * (TILE + 12.0F) * 1.5F, this.time);
		} else {
			this.roll.wheel(ticks * (ROW_HIGH + ROW_GAP), this.time);
		}
	}

	public void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		this.start(canvas, 1560.0F, 912.0F, FOOT + 20.0F, time, mouseX, mouseY);
		float right = this.innerX + this.innerW;
		float line = this.panelY + 30.0F;
		this.backSpot.at(this.innerX, line, BOX, BOX);
		this.shutSpot.at(right - BOX, line, BOX, BOX);
		if (this.picking) {
			this.drawItems(canvas, right, line);
			return;
		}
		boolean there = Waypoints.there();
		if (there) {
			float wide = buttonW(canvas, "plus", this.addSpot.label);
			this.addSpot.at(right - BOX - 14.0F - wide, line, wide, BOX);
		}
		float listW = this.chosen == null ? this.innerW : this.innerW - CARD_WIDE - AROUND;
		float each = ROW_HIGH + ROW_GAP;
		if (this.follow) {
			this.follow = false;
			for (int i = 0; i < this.rows.size(); i++) {
				if (this.rows.get(i).point == this.chosen) {
					float to = i * each;
					this.roll.aim = Ease.clamp(this.roll.aim, to + ROW_HIGH - (this.bottom - this.top), to);
				}
			}
		}
		this.roll.follow(this.rows.size() * each - ROW_GAP - (this.bottom - this.top), this.passed, canvas.pixels());
		for (int i = 0; i < this.rows.size(); i++) {
			Row row = this.rows.get(i);
			float y = this.top + i * each - this.roll.at;
			this.put(row.eye, this.innerX + listW - 72.0F, y + 21.0F, 50.0F, 50.0F, this.top);
			this.put(row.line, this.innerX, y, listW, ROW_HIGH, this.top);
		}
		float cardX = right - CARD_WIDE;
		if (this.chosen != null) {
			this.lay(cardX);
		}
		this.hover();

		this.panel(canvas, Look.panel());
		iconButton(canvas, this.backSpot, "back");
		iconButton(canvas, this.shutSpot, "close");
		canvas.text(HEAD, this.title, this.innerX + 76.0F, line + BOX / 2.0F, TEXT);
		if (there) {
			float from = this.innerX + 76.0F + canvas.width(HEAD, this.title) + 18.0F;
			canvas.text(PLACE, canvas.cut(PLACE, this.about, Math.max(40.0F, this.addSpot.x - from - 18.0F)), from, line + BOX / 2.0F, DIM);
			button(canvas, this.addSpot, "plus", this.addSpot.label, true);
		}
		if (this.rows.isEmpty()) {
			canvas.centered(EMPTY, this.empty, this.innerX + this.innerW / 2.0F, (this.top + this.bottom) / 2.0F, MUTED);
		}
		canvas.push();
		canvas.clip(this.panelX, this.top, this.panelW, this.bottom - this.top);
		for (int i = 0; i < this.rows.size(); i++) {
			float y = this.top + i * each - this.roll.at;
			if (y + ROW_HIGH > this.top && y < this.bottom) {
				this.line(canvas, this.rows.get(i), y, listW);
			}
		}
		canvas.pop();
		bar(canvas, this.roll, this.innerX + listW + 12.0F, this.top, this.bottom, this.time);
		if (this.chosen != null) {
			this.paint(canvas, this.chosen, cardX);
		}
		this.foot(canvas, right, this.own, this.keyName, this.keyTip, this.openKeyName, this.openKeyTip);
		this.keyboard(canvas);
		this.end(canvas);
	}

	private void line(final Canvas canvas, final Row row, final float y, final float w) {
		Waypoint point = row.point;
		boolean on = point == this.chosen;
		boolean same = point.dimension.equals(this.game.dimension());
		float x = this.innerX;
		float middle = y + ROW_HIGH / 2.0F;
		boolean pale = !point.shown || !same;
		canvas.push();
		canvas.fade(pale ? Ease.mix(0.55F, 0.8F, row.line.glow) : 1.0F);
		canvas.round(x, y, w, ROW_HIGH, 24.0F, on ? CARD_OVER : Ease.blend(CARD, CARD_OVER, row.line.glow));
		if (on) {
			canvas.ring(x, y, w, ROW_HIGH, 24.0F, 2.0F, 0xFF3F3F46);
		}
		if (!pale) {
			MapView.chip(canvas, point.icon, point.color, x + 49.0F, middle, 54.0F);
		}
		String far = same ? point.said(point.from(this.game.x(), this.game.y(), this.game.z())) : this.elsewhere;
		float end = x + w - 92.0F;
		canvas.ending(TEXT_LINE, far, end, middle, MUTED);
		float room = end - canvas.width(TEXT_LINE, far) - 20.0F - x - 96.0F;
		canvas.text(ROW, canvas.cut(ROW, point.name, room), x + 96.0F, middle - 14.0F, TEXT);
		canvas.text(TEXT_LINE, row.where, x + 96.0F, middle + 16.0F, MUTED);
		float after = canvas.width(TEXT_LINE, row.where) + 18.0F;
		canvas.text(TEXT_LINE, canvas.cut(TEXT_LINE, row.about(this), Math.max(40.0F, room - after)), x + 96.0F + after, middle + 16.0F, DIM);
		canvas.round(x + w - 72.0F, y + 21.0F, 50.0F, 50.0F, 16.0F, Ease.blend(on ? BUTTON_OVER : BUTTON, 0xFF3A3A42, row.eye.glow));
		canvas.icon(point.shown ? "eye" : "hidden", x + w - 47.0F, middle, 24.0F, 2.0F, point.shown ? TEXT : DIM);
		canvas.pop();
		if (pale) {
			// an item cannot be seen through: a veil over it instead
			MapView.chip(canvas, point.icon, point.color, x + 49.0F, middle, 54.0F);
			canvas.rect(x + 20.0F, middle - 29.0F, 58.0F, 58.0F, Ease.fade(on ? CARD_OVER : Ease.blend(CARD, CARD_OVER, row.line.glow), Ease.mix(0.5F, 0.25F, row.line.glow)));
		}
	}

	// ── the chosen one ──

	// where the parts of the card are; all of it is lower in a small window
	private float headY;
	private float chipW;
	private float fieldY;
	private float placeY;
	private float colorY;
	private float iconY;
	private float blocksY;
	private float lastY;
	private float endY;

	private void lay(final float x) {
		float inside = x + AROUND;
		float wide = CARD_WIDE - AROUND * 2.0F;
		float high = this.bottom - this.top;
		float big = Ease.clamp((high - 478.0F) / 200.0F);
		// lower than that, its head goes: the name is in its field too
		boolean low = high < 478.0F;
		float pad = low ? 8.0F : Ease.mix(12.0F, 22.0F, big);
		float gap = low ? 2.0F : Ease.mix(6.0F, 18.0F, big);
		float label = low ? 22.0F : Ease.mix(24.0F, 28.0F, big);
		float box = Ease.mix(42.0F, 52.0F, big);
		float line = Ease.mix(44.0F, 60.0F, big);
		float disc = Ease.mix(34.0F, 38.0F, big);
		this.headY = this.top + pad;
		this.chipW = low ? 0.0F : Ease.mix(48.0F, 64.0F, big);
		this.fieldY = this.headY + (low ? 0.0F : this.chipW + gap) + label;
		this.placeY = this.fieldY + box + gap + label;
		this.colorY = this.placeY + box + gap + label;
		this.iconY = this.colorY + disc + gap + label;
		this.blocksY = this.iconY + line + gap + label;
		this.lastY = this.blocksY + line + gap + 2.0F;
		this.endY = this.lastY + box + pad;
		this.nameField.at(inside, this.fieldY, wide, box);
		float third = (wide - 24.0F) / 3.0F;
		for (int i = 0; i < 3; i++) {
			this.places[i].at(inside + (third + 12.0F) * i, this.placeY, third, box);
		}
		for (int i = 0; i < this.colors.size(); i++) {
			this.colors.get(i).at(inside + 54.0F * i, this.colorY, disc, disc);
		}
		this.iconSpot.at(inside, this.iconY, wide, line);
		this.blocksSpot.at(inside, this.blocksY, wide, line);
		this.copySpot.at(inside, this.lastY, wide - box - 12.0F, box);
		this.binSpot.at(inside + wide - box, this.lastY, box, box);
	}

	private void paint(final Canvas canvas, final Waypoint point, final float x) {
		float inside = x + AROUND;
		canvas.round(x, this.top, CARD_WIDE, this.endY - this.top, 28.0F, CARD);
		if (this.chipW > 0.0F) {
			float head = this.headY + this.chipW / 2.0F;
			float from = inside + this.chipW + 18.0F;
			MapView.chip(canvas, point.icon, point.color, inside + this.chipW / 2.0F, head, this.chipW);
			canvas.text(CHOSEN, canvas.cut(CHOSEN, point.name, x + CARD_WIDE - AROUND - from), from, head - 15.0F, TEXT);
			canvas.text(PLACE, this.away(point), from, head + 17.0F, MUTED);
		}
		this.box(canvas, this.nameField, this.nameLabel);
		for (Field place : this.places) {
			this.box(canvas, place, place.label);
		}
		label(canvas, this.colorLabel, inside, this.colorY);
		for (int i = 0; i < this.colors.size(); i++) {
			Spot spot = this.colors.get(i);
			float half = spot.w / 2.0F;
			if (spot.on.getAsBoolean()) {
				canvas.ring(spot.x - 7.0F, spot.y - 7.0F, spot.w + 14.0F, spot.w + 14.0F, half + 7.0F, 3.0F, WHITE);
			}
			canvas.disc(spot.x + half, spot.y + half, half, Ease.blend(Waypoint.COLORS.get(i), WHITE, spot.glow * 0.25F));
		}
		label(canvas, this.iconLabel, inside, this.iconY);
		this.choice(canvas, this.iconSpot, 68.0F, this.iconName, this.change);
		canvas.item(point.icon, this.iconSpot.x + 34.0F, this.iconSpot.y + this.iconSpot.h / 2.0F, 36.0F);
		label(canvas, this.blocksLabel, inside, this.blocksY);
		this.choice(canvas, this.blocksSpot, 58.0F, this.blocks(point.painted()), this.blocksSpot.enabled ? this.inGame : this.elsewhere);
		canvas.icon("cube", this.blocksSpot.x + 30.0F, this.blocksSpot.y + this.blocksSpot.h / 2.0F, 28.0F, 2.0F, point.color);
		button(canvas, this.copySpot, null, this.time - this.copiedAt < SAID_FOR ? this.copied : this.copySpot.label, false);
		boolean sure = this.time - this.sureAt < SURE_FOR;
		canvas.round(this.binSpot.x, this.binSpot.y, this.binSpot.w, this.binSpot.h, 18.0F, sure ? ALERT : Ease.blend(RED_BACK, 0xFF43211F, this.binSpot.glow));
		canvas.icon(sure ? "check" : "trash", this.binSpot.x + this.binSpot.w / 2.0F, this.binSpot.y + this.binSpot.h / 2.0F, 24.0F, 2.0F, sure ? INK : ALERT);
	}

	private static void label(final Canvas canvas, final String text, final float x, final float y) {
		canvas.text(TEXT_LINE, text, x, y - 18.0F, MUTED);
	}

	/** A line that leads somewhere: what it is now, and what a click does. */
	private void choice(final Canvas canvas, final Spot spot, final float from, final String now, final String does) {
		float middle = spot.y + spot.h / 2.0F;
		boolean goes = spot.enabled;
		canvas.round(spot.x, spot.y, spot.w, spot.h, 18.0F, Ease.blend(BUTTON, BUTTON_OVER, goes ? spot.glow : 0.0F));
		float end = spot.x + spot.w - (goes ? 54.0F : 20.0F);
		canvas.ending(PLACE, does, end, middle, goes ? Ease.blend(MUTED, TEXT, spot.glow) : DIM);
		if (goes) {
			canvas.icon("right", spot.x + spot.w - 29.0F, middle, 22.0F, 2.0F, Ease.blend(MUTED, TEXT, spot.glow));
		}
		canvas.text(INPUT, canvas.cut(INPUT, now, end - canvas.width(PLACE, does) - 16.0F - spot.x - from), spot.x + from, middle, TEXT);
	}

	/** "7 blocks": made again only when it is another number. */
	private String blocks(final int number) {
		if (number != this.saidNumber) {
			this.saidNumber = number;
			this.saidBlocks = number == 0 ? this.game.text("misty.waypoints.blocks.none") : number == 1 ? this.game.text("misty.waypoints.blocks.one") : this.game.text("misty.waypoints.blocks.many", number);
		}
		return this.saidBlocks;
	}

	private void box(final Canvas canvas, final Field field, final String label) {
		label(canvas, label, field.x, field.y);
		canvas.round(field.x, field.y, field.w, field.h, 18.0F, field.writing ? BUTTON_OVER : Ease.blend(BUTTON, BUTTON_OVER, field.glow));
		field.draw(canvas, INPUT, field.x + 20.0F, field.y + field.h / 2.0F, field.w - 40.0F, "", this.time);
	}

	/** "86 m, to the south-east". */
	private String away(final Waypoint point) {
		if (!point.dimension.equals(this.game.dimension())) {
			return this.elsewhere;
		}
		double toX = point.x + 0.5 - this.game.x();
		double toZ = point.z + 0.5 - this.game.z();
		double blocks = point.from(this.game.x(), this.game.y(), this.game.z());
		String far = point.said(blocks);
		if (blocks < 2.0) {
			return far;
		}
		int side = (int)Math.round(Math.atan2(toX, -toZ) / (Math.PI / 4.0)) & 7;
		if (side != this.saidSide || !far.equals(this.saidFar)) {
			this.saidSide = side;
			this.saidFar = far;
			this.said = far + ", " + this.sides[side];
		}
		return this.said;
	}

	/** Under it: what there is to know, and the keys. */
	private void foot(final Canvas canvas, final float right, final String about, final String key, final String does, final String secondKey, final String secondDoes) {
		float y = this.panelY + this.panelH - FOOT;
		float middle = y + FOOT / 2.0F;
		canvas.rect(this.panelX, y, this.panelW, 1.0F, BUTTON);
		float from = right;
		if (secondKey != null) {
			from = keyed(canvas, from, middle, secondKey, secondDoes) - 28.0F;
		}
		if (key != null) {
			from = keyed(canvas, from, middle, key, does) - 28.0F;
		}
		if (from - this.innerX > 120.0F) {
			canvas.text(TEXT_LINE, canvas.cut(TEXT_LINE, about, from - this.innerX), this.innerX, middle, MUTED);
		}
	}

	/** A key and what it does, up to {@code right}; returns where it starts. */
	static float keyed(final Canvas canvas, final float right, final float middle, final String key, final String does) {
		float tip = canvas.width(TEXT_LINE, does);
		float wide = canvas.width(CHIP_ON, key) + 28.0F;
		float from = right - tip - 14.0F - wide;
		canvas.text(TEXT_LINE, does, right - tip, middle, MUTED);
		canvas.round(from, middle - 18.0F, wide, 36.0F, 12.0F, BUTTON);
		canvas.centered(CHIP_ON, key, from + wide / 2.0F, middle, TEXT);
		return from;
	}

	// ── its item ──

	/** Opens the page of the items, at the one it has. */
	private void pickItem() {
		if (this.items.isEmpty()) {
			for (String item : this.game.items()) {
				this.items.add(new Item(item, this.game.named(item)));
			}
		}
		this.picking = true;
		this.search.text = "";
		this.look("");
		this.itemRoll.top();
		this.toItem = true;
		this.fill();
		this.game.write(this.search);
	}

	private void picked(final Item item) {
		this.chosen.icon = item.id;
		Waypoints.changed();
		this.back();
	}

	/** The items whose name has this; those that start with it come first. */
	private void look(final String text) {
		String wanted = GridView.plain(text.trim());
		this.found.clear();
		for (int pass = 0; pass < 3; pass++) {
			for (Item item : this.items) {
				int at = wanted.isEmpty() ? 0 : item.plain.indexOf(wanted);
				int rank = at == 0 ? 0 : at > 0 ? 1 : item.id.replace('_', ' ').contains(wanted) ? 2 : 3;
				if (rank == pass) {
					this.found.add(item);
				}
			}
		}
		this.itemRoll.aim = 0.0F;
	}

	/** The key Enter, while one writes: the first item found. */
	public boolean enterKey() {
		if (!this.picking || this.found.isEmpty() || this.search.text.trim().isEmpty()) {
			return false;
		}
		this.picked(this.found.get(0));
		return true;
	}

	@Override
	public boolean back() {
		if (!this.picking) {
			return false;
		}
		this.picking = false;
		this.fill();
		return true;
	}

	private void itemPage() {
		this.spots.add(this.search);
		for (int i = 0; i < SHOWN; i++) {
			int place = i;
			Spot spot = this.add(new Spot("", () -> {
				int at = this.firstItem + place;
				if (at < this.found.size()) {
					this.picked(this.found.get(at));
				}
			}));
			spot.tipAfter = 0.15F;
			spot.shown = false;
			this.itemSpots.add(spot);
		}
	}

	private void drawItems(final Canvas canvas, final float right, final float line) {
		float room = this.innerW - 26.0F;
		int columns = Math.max(4, Math.min(COLUMNS, (int)((room + 12.0F) / (TILE + 12.0F))));
		float step = (room - TILE) / (columns - 1);
		float each = TILE + 12.0F;
		int rows = (this.found.size() + columns - 1) / columns;
		float high = this.bottom - this.top;
		if (this.toItem) {
			this.toItem = false;
			for (int i = 0; i < this.found.size(); i++) {
				if (this.found.get(i).id.equals(this.chosen.icon)) {
					this.itemRoll.aim = Math.max(0.0F, i / columns * each - each * 2.0F);
				}
			}
		}
		this.itemRoll.follow(rows * each - 12.0F - high, this.passed, canvas.pixels());
		int firstRow = (int)(this.itemRoll.at / each);
		this.firstItem = firstRow * columns;
		for (int i = 0; i < SHOWN; i++) {
			Spot spot = this.itemSpots.get(i);
			int at = this.firstItem + i;
			float y = this.top + (firstRow + i / columns) * each - this.itemRoll.at;
			if (at >= this.found.size() || y >= this.bottom) {
				spot.shown = false;
				spot.at(0.0F, 0.0F, 0.0F, 0.0F);
				continue;
			}
			Item item = this.found.get(at);
			spot.label = item.name;
			spot.tip = item.name;
			this.put(spot, this.innerX + i % columns * step, y, TILE, TILE, this.top);
		}
		float searchW = Math.min(480.0F, this.innerW * 0.4F);
		this.search.at(right - BOX - 18.0F - searchW, line, searchW, BOX);
		this.hover();

		this.panel(canvas, Look.panel());
		iconButton(canvas, this.backSpot, "back");
		iconButton(canvas, this.shutSpot, "close");
		canvas.text(HEAD, this.itemTitle, this.innerX + 76.0F, line + BOX / 2.0F, TEXT);
		float from = this.innerX + 76.0F + canvas.width(HEAD, this.itemTitle) + 18.0F;
		if (this.search.x - from > 80.0F) {
			canvas.text(PLACE, canvas.cut(PLACE, this.itemFor, this.search.x - from - 18.0F), from, line + BOX / 2.0F, DIM);
		}
		canvas.round(this.search.x, this.search.y, this.search.w, BOX, 16.0F, Ease.blend(CARD, CARD_OVER, this.search.writing ? 1.0F : this.search.glow));
		canvas.icon("search", this.search.x + 31.5F, this.search.y + 28.0F, 23.0F, 2.0F, DIM);
		this.search.draw(canvas, INPUT, this.search.x + 57.0F, this.search.y + 28.0F, this.search.w - 73.0F, this.search.label, this.time);
		if (this.found.isEmpty()) {
			canvas.centered(EMPTY, this.noItem, this.innerX + this.innerW / 2.0F, (this.top + this.bottom) / 2.0F, MUTED);
		}
		canvas.push();
		canvas.clip(this.panelX, this.top, this.panelW, high);
		for (int i = 0; i < SHOWN; i++) {
			Spot spot = this.itemSpots.get(i);
			if (!spot.shown) {
				continue;
			}
			float y = this.top + (firstRow + i / columns) * each - this.itemRoll.at;
			Item item = this.found.get(this.firstItem + i);
			boolean on = item.id.equals(this.chosen.icon);
			canvas.round(spot.x, y, TILE, TILE, 18.0F, on ? CARD_OVER : Ease.blend(CARD, BUTTON_OVER, spot.glow));
			if (on) {
				canvas.ring(spot.x, y, TILE, TILE, 18.0F, 3.0F, WHITE);
			}
			canvas.item(item.id, spot.x + TILE / 2.0F, y + TILE / 2.0F, 48.0F);
		}
		canvas.pop();
		bar(canvas, this.itemRoll, right, this.top, this.bottom, this.time);
		this.foot(canvas, right, this.allItems, this.enterName, this.firstFound, null, null);
		this.keyboard(canvas);
		this.end(canvas);
	}
}
