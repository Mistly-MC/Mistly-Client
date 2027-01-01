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
	}

	private Game game;
	private final List<Row> rows = new ArrayList<>();
	private final List<Spot> colors = new ArrayList<>();
	private final List<Spot> icons = new ArrayList<>();
	private final Roll roll = new Roll();
	private Waypoint chosen;
	private Spot backSpot;
	private Spot shutSpot;
	private Spot addSpot;
	private Spot copySpot;
	private Spot binSpot;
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
	private String copied = "";
	private String elsewhere = "";
	private String own = "";
	private String keyName;
	private String keyTip = "";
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
		this.elsewhere = game.text("misty.waypoints.elsewhere");
		this.own = game.text("misty.waypoints.own");
		this.keyName = game.key();
		this.keyTip = game.text("misty.waypoints.key");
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
		this.icons.clear();
		this.sureAt = -100.0F;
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
		for (String icon : Waypoint.ICONS) {
			this.icons.add(this.pick(this.iconLabel + " " + (this.icons.size() + 1), () -> point.icon = icon, () -> point.icon.equals(icon)));
		}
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
		this.roll.wheel(ticks * (ROW_HIGH + ROW_GAP), this.time);
	}

	public void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		this.start(canvas, 1560.0F, 912.0F, FOOT + 20.0F, time, mouseX, mouseY);
		float right = this.innerX + this.innerW;
		float line = this.panelY + 30.0F;
		this.backSpot.at(this.innerX, line, BOX, BOX);
		this.shutSpot.at(right - BOX, line, BOX, BOX);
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
		this.foot(canvas, right);
		this.keyboard(canvas);
		this.end(canvas);
	}

	private void line(final Canvas canvas, final Row row, final float y, final float w) {
		Waypoint point = row.point;
		boolean on = point == this.chosen;
		boolean same = point.dimension.equals(this.game.dimension());
		float x = this.innerX;
		float middle = y + ROW_HIGH / 2.0F;
		canvas.push();
		canvas.fade(point.shown && same ? 1.0F : Ease.mix(0.55F, 0.8F, row.line.glow));
		canvas.round(x, y, w, ROW_HIGH, 24.0F, on ? CARD_OVER : Ease.blend(CARD, CARD_OVER, row.line.glow));
		if (on) {
			canvas.ring(x, y, w, ROW_HIGH, 24.0F, 2.0F, 0xFF3F3F46);
		}
		MapView.chip(canvas, point.icon, point.color, x + 46.0F, middle, 48.0F);
		String far = same ? point.said(point.from(this.game.x(), this.game.y(), this.game.z())) : this.elsewhere;
		float end = x + w - 92.0F;
		canvas.ending(TEXT_LINE, far, end, middle, MUTED);
		float room = end - canvas.width(TEXT_LINE, far) - 20.0F - x - 90.0F;
		canvas.text(ROW, canvas.cut(ROW, point.name, room), x + 90.0F, middle - 14.0F, TEXT);
		canvas.text(TEXT_LINE, row.where, x + 90.0F, middle + 16.0F, MUTED);
		canvas.text(TEXT_LINE, row.world, x + 90.0F + canvas.width(TEXT_LINE, row.where) + 18.0F, middle + 16.0F, DIM);
		canvas.round(x + w - 72.0F, y + 21.0F, 50.0F, 50.0F, 16.0F, Ease.blend(on ? BUTTON_OVER : BUTTON, 0xFF3A3A42, row.eye.glow));
		canvas.icon(point.shown ? "eye" : "hidden", x + w - 47.0F, middle, 24.0F, 2.0F, point.shown ? TEXT : DIM);
		canvas.pop();
	}

	// ── the chosen one ──

	// where the parts of the card are; they come closer in a small window
	private float fieldY;
	private float placeY;
	private float colorY;
	private float iconY;
	private float lastY;

	private void lay(final float x) {
		float inside = x + AROUND;
		float wide = CARD_WIDE - AROUND * 2.0F;
		float free = this.bottom - this.top - AROUND * 2.0F - 64.0F - BOX * 4.0F - 42.0F - 27.0F * 4.0F;
		float gap = Ease.clamp(free / 5.0F, 4.0F, 24.0F);
		this.fieldY = this.top + AROUND + 64.0F + gap + 27.0F;
		this.placeY = this.fieldY + BOX + gap + 27.0F;
		this.colorY = this.placeY + BOX + gap + 27.0F;
		this.iconY = this.colorY + 42.0F + gap + 27.0F;
		this.lastY = this.iconY + BOX + gap;
		this.nameField.at(inside, this.fieldY, wide, BOX);
		float third = (wide - 24.0F) / 3.0F;
		for (int i = 0; i < 3; i++) {
			this.places[i].at(inside + (third + 12.0F) * i, this.placeY, third, BOX);
		}
		for (int i = 0; i < this.colors.size(); i++) {
			this.colors.get(i).at(inside + 56.0F * i, this.colorY, 42.0F, 42.0F);
		}
		for (int i = 0; i < this.icons.size(); i++) {
			this.icons.get(i).at(inside + 68.0F * i, this.iconY, BOX, BOX);
		}
		this.copySpot.at(inside, this.lastY, wide - BOX - 12.0F, BOX);
		this.binSpot.at(inside + wide - BOX, this.lastY, BOX, BOX);
	}

	private void paint(final Canvas canvas, final Waypoint point, final float x) {
		float inside = x + AROUND;
		canvas.round(x, this.top, CARD_WIDE, Math.min(this.bottom - this.top, this.lastY + BOX + AROUND - this.top), 28.0F, CARD);
		float head = this.top + AROUND + 32.0F;
		MapView.chip(canvas, point.icon, point.color, inside + 32.0F, head, 64.0F);
		canvas.text(CHOSEN, canvas.cut(CHOSEN, point.name, CARD_WIDE - AROUND * 2.0F - 82.0F), inside + 82.0F, head - 15.0F, TEXT);
		canvas.text(PLACE, this.away(point), inside + 82.0F, head + 17.0F, MUTED);
		this.box(canvas, this.nameField, this.nameLabel);
		for (Field place : this.places) {
			this.box(canvas, place, place.label);
		}
		canvas.text(TEXT_LINE, this.colorLabel, inside, this.colorY - 20.0F, MUTED);
		for (int i = 0; i < this.colors.size(); i++) {
			Spot spot = this.colors.get(i);
			float middleX = spot.x + 21.0F;
			float middleY = spot.y + 21.0F;
			if (spot.on.getAsBoolean()) {
				canvas.ring(middleX - 28.0F, middleY - 28.0F, 56.0F, 56.0F, 28.0F, 3.0F, WHITE);
			}
			canvas.disc(middleX, middleY, 21.0F, Ease.blend(Waypoint.COLORS.get(i), WHITE, spot.glow * 0.25F));
		}
		canvas.text(TEXT_LINE, this.iconLabel, inside, this.iconY - 20.0F, MUTED);
		for (int i = 0; i < this.icons.size(); i++) {
			Spot spot = this.icons.get(i);
			boolean on = spot.on.getAsBoolean();
			canvas.round(spot.x, spot.y, BOX, BOX, 18.0F, on ? WHITE : Ease.blend(BUTTON, BUTTON_OVER, spot.glow));
			canvas.icon(Waypoint.ICONS.get(i), spot.x + BOX / 2.0F, spot.y + BOX / 2.0F, 26.0F, 2.0F, on ? INK : TEXT);
		}
		button(canvas, this.copySpot, null, this.time - this.copiedAt < SAID_FOR ? this.copied : this.copySpot.label, false);
		boolean sure = this.time - this.sureAt < SURE_FOR;
		canvas.round(this.binSpot.x, this.binSpot.y, BOX, BOX, 18.0F, sure ? ALERT : Ease.blend(RED_BACK, 0xFF43211F, this.binSpot.glow));
		canvas.icon(sure ? "check" : "trash", this.binSpot.x + BOX / 2.0F, this.binSpot.y + BOX / 2.0F, 24.0F, 2.0F, sure ? INK : ALERT);
	}

	private void box(final Canvas canvas, final Field field, final String label) {
		canvas.text(TEXT_LINE, label, field.x, field.y - 20.0F, MUTED);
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

	private void foot(final Canvas canvas, final float right) {
		float y = this.panelY + this.panelH - FOOT;
		float middle = y + FOOT / 2.0F;
		canvas.rect(this.panelX, y, this.panelW, 1.0F, BUTTON);
		float from = this.innerX;
		if (this.keyName != null) {
			float tip = canvas.width(TEXT_LINE, this.keyTip);
			float key = canvas.width(CHIP_ON, this.keyName) + 28.0F;
			from = right - tip - 14.0F - key;
			canvas.text(TEXT_LINE, this.keyTip, right - tip, middle, MUTED);
			canvas.round(from, middle - 18.0F, key, 36.0F, 12.0F, BUTTON);
			canvas.centered(CHIP_ON, this.keyName, from + key / 2.0F, middle, TEXT);
		}
		canvas.text(TEXT_LINE, canvas.cut(TEXT_LINE, this.own, this.keyName == null ? this.innerW : from - this.innerX - 20.0F), this.innerX, middle, MUTED);
	}
}
