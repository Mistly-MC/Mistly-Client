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
import java.util.function.Supplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Clouds;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.draw.Type;

/**
 * The wardrobe: what one can wear on the left, by kind, and you on the right, standing in the clouds
 * in what you wear. A click puts it on.
 */
public final class WardrobeView extends Panel {
	/** What only the game can draw. */
	public interface Host {
		/** Your face, at this place in pixels. */
		void face(float x, float y, float size);

		/** You in what you wear, in this window (in pixels), your feet at this height; {@code down}: so much lower yet, you are coming. */
		void player(float left, float top, float right, float bottom, float feetY, float down);
	}

	/** Its own words, in the player's language. */
	public static final class Words {
		public String title;
		public String back;
		public String wear;
		public String worn;
		/** Your name. */
		public String name;
	}

	/** What the game draws in a card, in this area (in pixels). */
	public interface Drawing {
		void draw(float left, float top, float right, float bottom);
	}

	/** Something to wear, or an emote to play. */
	public static final class Item {
		private final Spot spot;
		private final String icon;
		private final Supplier<Sprites.Sprite> picture;
		private final BooleanSupplier worn;
		private Drawing drawing;
		private boolean says = true;
		/** Why it cannot be worn; null: it can. */
		private String locked;
		private float lit = -1.0F;
		private String cut;
		private String lockedCut;
		private float room;

		/**
		 * Shown by an icon, or by {@code picture} when there is one: it may change (the colour of the
		 * wings), or come later (null until then).
		 */
		public Item(final String name, final String icon, final Supplier<Sprites.Sprite> picture, final BooleanSupplier worn, final Runnable wear) {
			this.spot = new Spot(name, wear);
			this.spot.on = worn;
			this.icon = icon;
			this.picture = picture;
			this.worn = worn;
		}

		/** It is not for this account. */
		public Item locked(final String why) {
			this.locked = why;
			this.spot.action = null;
			this.spot.on = null;
			return this;
		}

		/** The game draws it. */
		public Item drawn(final Drawing drawing) {
			this.drawing = drawing;
			return this;
		}

		/** Its name alone, nothing about wearing it. */
		public Item silent() {
			this.says = false;
			return this;
		}
	}

	/** What is under a tab, from top to bottom. */
	public final class Rack {
		private final Spot tab;
		private final List<Option> rows = new ArrayList<>();

		private Rack(final String name, final int number) {
			this.tab = new Spot(name, () -> WardrobeView.this.go(number));
		}

		public Rack title(final String title) {
			this.rows.add(new Heading(title));
			return this;
		}

		public Rack items(final List<Item> items) {
			this.rows.add(new Cards(items));
			return this;
		}

		/** Small ones, without their names (under the mouse only). */
		public Rack small(final List<Item> items) {
			this.rows.add(new SmallCards(items));
			return this;
		}

		public Rack add(final Option option) {
			this.rows.add(option);
			return this;
		}
	}

	private static final float WIDE = 214.0F;
	private static final float LOOK = 158.0F;
	private static final float FOOT = 76.0F;
	private static final float SMALL_WIDE = 104.0F;
	private static final float SMALL_HIGH = 132.0F;
	/** The size of the pictures, in a card and in a small one. */
	public static final float PICTURE = 128.0F;
	public static final float SMALL_PICTURE = 96.0F;
	private static final int BLUE_TOP = 0xFF22397A;
	private static final int BLUE_BOTTOM = 0xFF3B5AA3;

	private static final Type CARD_NAME = bold(19.5F, -0.02F);
	private static final Type STATE = medium(16.0F, -0.01F);
	private static final Type HEADING = bold(24.0F, -0.025F);
	private static final Type CHIP_NAME = bold(22.0F, -0.02F);

	private final Picture lit = new Picture(Target.PICTURES + 9, (argb, w, h, scale) -> light(argb, w, h, scale, false));
	private final Picture night = new Picture(Target.PICTURES + 10, WardrobeView::night);
	public final Sprites sprites;
	/** For the small cards: they come one by one, the others are not made again each time. */
	public final Sprites small;

	private Words words = new Words();
	private final List<Rack> racks = new ArrayList<>();
	private final Spot backSpot = new Spot("", null);
	private int rack;
	private float changedAt = -100.0F;
	private final Pill pill = new Pill();
	private final Roll roll = new Roll();
	/** When you come out of the clouds. */
	private float out = -1.0F;

	private float leftW;
	private float sceneX;
	private float sceneY;
	private float sceneW;
	private float sceneH;

	/** {@code source}: where the pictures of the game come from. */
	public WardrobeView(final Sprites.Source source) {
		this.sprites = new Sprites(source, Target.PICTURES + 11);
		this.small = new Sprites(source, Target.PICTURES + 12);
	}

	// ── what is in it ──

	/** Empties it, to be filled again; the tab stays. */
	public void clear(final Words words, final Runnable back, final Runnable changed) {
		this.words = words;
		this.changed = changed;
		this.racks.clear();
		this.backSpot.label = words.back;
		this.backSpot.tip = words.back;
		this.backSpot.action = back;
	}

	/** The next tab, to be filled. */
	public Rack rack(final String name) {
		Rack rack = new Rack(name, this.racks.size());
		this.racks.add(rack);
		return rack;
	}

	/** It is filled for the first time: it opens. */
	@Override
	public void enter() {
		super.enter();
		this.out = -1.0F;
		this.refresh();
	}

	/** It was filled again, or what it has changed. */
	public void refresh() {
		this.rack = Math.min(this.rack, this.racks.size() - 1);
		this.spots.clear();
		this.spots.add(this.backSpot);
		for (Rack one : this.racks) {
			this.spots.add(one.tab);
		}
		for (Option row : this.racks.get(this.rack).rows) {
			this.spots.addAll(row.spots);
		}
		this.changed.run();
	}

	/** Shows this tab. */
	public void go(final int rack) {
		if (rack != this.rack) {
			this.rack = rack;
			this.changedAt = this.time;
			this.roll.top();
		}
		this.refresh();
	}

	@Override
	public void scroll(final float ticks) {
		this.roll.wheel(ticks * 120.0F, this.time);
	}

	// ── a frame ──

	public void draw(final Canvas canvas, final Host host, final float time, final float mouseX, final float mouseY) {
		this.start(canvas, 1560.0F, 912.0F, 0.0F, time, mouseX, mouseY);
		this.sceneW = Math.round(Ease.clamp(this.panelW * 0.345F, 380.0F, 540.0F));
		this.sceneX = this.panelX + this.panelW - 24.0F - this.sceneW;
		this.sceneY = this.panelY + 24.0F;
		this.sceneH = this.panelH - 48.0F;
		this.leftW = this.sceneX - 32.0F - this.innerX;
		this.place(canvas);
		this.hover();
		// all black: the corners of the scene are
		this.panel(canvas, BLACK);
		// the big one first: the others take longer
		this.night.ask(canvas, this.sceneW, this.sceneH);
		this.head(canvas);
		float under = Ease.out((time - this.changedAt) / 0.22F);
		canvas.push();
		canvas.window(this.top + 72.0F, this.bottom, Math.min(10.0F, this.roll.at), Ease.clamp(this.roll.most - this.roll.at, 0.0F, 44.0F));
		canvas.fade(under);
		canvas.move(0.0F, (1.0F - under) * 10.0F);
		List<Option> rows = this.racks.get(this.rack).rows;
		for (int i = 0; i < rows.size(); i++) {
			rows.get(i).draw(canvas, time, this.passed);
		}
		canvas.pop();
		bar(canvas, this.roll, this.sceneX - 10.0F, this.top + 72.0F, this.bottom, time);
		this.scene(canvas, host);
		this.keyboard(canvas);
		this.end(canvas);
	}

	private void place(final Canvas canvas) {
		this.backSpot.at(this.innerX, this.panelY + 30.0F, 56.0F, 56.0F);
		float names = 0.0F;
		for (int i = 0; i < this.racks.size(); i++) {
			names += canvas.width(TAB_ON, this.racks.get(i).tab.label);
		}
		float pad = Ease.clamp((this.leftW - names - (this.racks.size() - 1) * 4.0F) / (this.racks.size() * 2.0F), 8.0F, 22.0F);
		float x = this.innerX;
		for (int i = 0; i < this.racks.size(); i++) {
			Spot tab = this.racks.get(i).tab;
			float wide = canvas.width(TAB_ON, tab.label) + pad * 2.0F;
			tab.at(x, this.top, wide, 56.0F);
			x += wide + 4.0F;
		}
		float from = this.top + 72.0F;
		float at = from + 6.0F - this.roll.at;
		List<Option> rows = this.racks.get(this.rack).rows;
		for (int i = 0; i < rows.size(); i++) {
			Option row = rows.get(i);
			float high = row.place(canvas, this.innerX, at, this.leftW, 0.0F);
			for (int k = 0; k < row.spots.size(); k++) {
				Spot spot = row.spots.get(k);
				if (spot.focused) {
					// the keyboard goes there: the list follows
					float y = spot.y + this.roll.at - from;
					this.roll.aim = Ease.clamp(this.roll.aim, y + spot.h + 40.0F - (this.bottom - from), y - 12.0F);
				}
				this.put(spot, spot.x, spot.y, spot.w, spot.h, from);
			}
			at += high + GAP;
		}
		this.roll.follow(at + this.roll.at - GAP + 28.0F - this.bottom, this.passed, canvas.scale());
	}

	private void head(final Canvas canvas) {
		this.heading(canvas, this.backSpot, this.words.title);
		Spot on = this.racks.get(this.rack).tab;
		this.pill.draw(canvas, this.innerX, on, 16.0F, this.passed);
		for (int i = 0; i < this.racks.size(); i++) {
			Spot tab = this.racks.get(i).tab;
			canvas.centered(tab == on ? TAB_ON : TAB, tab.label, tab.x + tab.w / 2.0F, tab.y + 28.0F,
				Ease.blend(Ease.blend(MUTED, TEXT, tab.glow), INK, tab == on ? this.pill.under(this.innerX, tab) : 0.0F));
		}
	}

	/** You, on the right: a window on the night, your feet in the clouds. */
	private void scene(final Canvas canvas, final Host host) {
		float x = this.sceneX;
		float y = this.sceneY;
		float w = this.sceneW;
		float h = this.sceneH;
		float size = w / 540.0F;
		float end = y + h;
		Clouds clouds = Clouds.get();
		canvas.push();
		canvas.clip(x, y, w, h);
		this.night.draw(canvas, x, y, w, h, WHITE);
		clouds.bank(canvas, Clouds.LEFT, x + 10.0F * size, end + 34.0F * size, 0.52F * size, this.time + 1.0F, 0.0F, 0.0F, Clouds.NIGHT, -1.0F);
		clouds.bank(canvas, Clouds.RIGHT, x + w - 20.0F * size, end + 8.0F * size, 0.56F * size, this.time + 2.4F, 0.0F, 0.0F, Clouds.NIGHT, -1.0F);
		canvas.pop();
		if (canvas.alpha() > 0.9F) {
			if (this.out < 0.0F) {
				this.out = this.time;
			}
			// from under the clouds, as on the main menu
			float down = (1.0F - Ease.spring(this.time - this.out)) * h;
			canvas.flush();
			host.player(canvas.pixelX(x), canvas.pixelY(y), canvas.pixelX(x + w), canvas.pixelY(end), canvas.pixelY(end - 92.0F * size), down * canvas.pixels());
		}
		canvas.push();
		canvas.clip(x, y, w, h);
		clouds.bank(canvas, Clouds.FRONT, x + w * 0.5F, end + 96.0F * size, 0.56F * size, this.time, 0.0F, 0.0F, Clouds.DAY, -1.0F);
		canvas.pop();
		canvas.around(x, y, w, h, 28.0F, BLACK);

		float nameW = 12.0F + 40.0F + 14.0F + canvas.width(CHIP_NAME, this.words.name) + 24.0F;
		float chipX = x + (w - nameW) / 2.0F;
		float chipY = end - 20.0F - 64.0F;
		canvas.round(chipX, chipY, nameW, 64.0F, 17.0F, INK);
		canvas.text(CHIP_NAME, this.words.name, chipX + 66.0F, chipY + 32.0F, TEXT);
		if (canvas.alpha() > 0.9F) {
			canvas.flush();
			host.face(canvas.pixelX(chipX + 12.0F), canvas.pixelY(chipY + 12.0F), 40.0F * canvas.pixels());
			canvas.around(chipX + 12.0F, chipY + 12.0F, 40.0F, 40.0F, 9.0F, INK);
		}
	}

	private static void night(final int[] argb, final int width, final int height, final float scale) {
		MenuView.night(argb, width, height, scale);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				argb[y * width + x] = argb[y * width + x] & 0xFFFFFF | round(x, y, width, height, 28.0F * scale, true);
			}
		}
	}

	// ── the rows ──

	/** A few words above what follows. */
	private static final class Heading extends Option {
		private final String title;

		Heading(final String title) {
			this.title = title;
		}

		@Override
		float lay(final Canvas canvas, final float names) {
			return 44.0F;
		}

		@Override
		void paint(final Canvas canvas, final float time, final float passed) {
			canvas.text(HEADING, this.title, this.x + 2.0F, this.y + 26.0F, TEXT);
		}
	}

	/** The things to wear, side by side. */
	private final class Cards extends Option {
		private final List<Item> items;
		private int columns;
		private float wide;

		Cards(final List<Item> items) {
			this.items = items;
			for (Item item : items) {
				this.spots.add(item.spot);
			}
		}

		private float left(final int i) {
			return this.x + i % this.columns * (this.wide + GAP);
		}

		private float above(final int i) {
			return this.y + i / this.columns * (LOOK + FOOT + GAP);
		}

		@Override
		float lay(final Canvas canvas, final float names) {
			this.columns = Math.max(2, (int)((this.w + GAP) / (WIDE + GAP) + 0.02F));
			this.wide = (this.w - GAP * (this.columns - 1)) / this.columns;
			for (int i = 0; i < this.items.size(); i++) {
				this.items.get(i).spot.at(this.left(i), this.above(i), this.wide, LOOK + FOOT);
			}
			return (this.items.size() + this.columns - 1) / this.columns * (LOOK + FOOT + GAP) - GAP;
		}

		private boolean seen(final int i) {
			return this.above(i) < WardrobeView.this.bottom && this.above(i) + LOOK + FOOT > WardrobeView.this.top;
		}

		@Override
		void paint(final Canvas canvas, final float time, final float passed) {
			// each time all of them: what is in the same texture goes at once
			for (int i = 0; i < this.items.size(); i++) {
				Item item = this.items.get(i);
				follow(item, passed);
				if (this.seen(i)) {
					canvas.round(this.left(i), this.above(i), this.wide, LOOK + FOOT, ROUND, Ease.blend(CARD, OVER, item.locked == null ? item.spot.glow : 0.0F));
					if (item.lit < 1.0F) {
						grey(canvas, this.left(i), this.above(i), this.wide, LOOK);
					}
				}
			}
			WardrobeView.this.lit.ask(canvas, this.wide, LOOK);
			for (int i = 0; i < this.items.size(); i++) {
				if (this.seen(i) && this.items.get(i).lit > 0.0F) {
					WardrobeView.this.lit.draw(canvas, this.left(i), this.above(i), this.wide, LOOK, Ease.fade(WHITE, this.items.get(i).lit));
				}
			}
			for (int i = 0; i < this.items.size(); i++) {
				Item item = this.items.get(i);
				if (this.seen(i) && item.picture != null) {
					Sprites.Sprite picture = item.picture.get();
					if (picture != null) {
						WardrobeView.this.sprites.draw(canvas, picture, 1, this.left(i) + this.wide / 2.0F, this.above(i) + LOOK / 2.0F, item.locked == null ? 1.0F : 0.0F);
					}
				}
			}
			for (int i = 0; i < this.items.size(); i++) {
				Item item = this.items.get(i);
				if (!this.seen(i)) {
					continue;
				}
				float x = this.left(i);
				float y = this.above(i);
				if (item.drawing != null) {
					if (canvas.alpha() > 0.9F) {
						canvas.flush();
						item.drawing.draw(canvas.pixelX(x), canvas.pixelY(y), canvas.pixelX(x + this.wide), canvas.pixelY(y + LOOK));
					}
				} else if (item.picture == null) {
					canvas.icon(item.icon, x + this.wide / 2.0F, y + LOOK / 2.0F, 52.0F, 1.7F, Ease.blend(PALE, WHITE, Math.max(item.lit, item.spot.glow * 0.6F)));
				}
				if (item.locked != null) {
					canvas.icon("lock", x + this.wide - 30.0F, y + 30.0F, 21.0F, 2.0F, MUTED);
				} else if (item.lit > 0.0F && item.says) {
					canvas.disc(x + this.wide - 30.0F, y + 30.0F, 15.0F * item.lit, WHITE);
					canvas.icon("check", x + this.wide - 30.0F, y + 30.5F, 17.0F, 3.0F, Ease.fade(INK, item.lit));
				}
				if (item.room != this.wide) {
					item.room = this.wide;
					item.cut = canvas.cut(CARD_NAME, item.spot.label, this.wide - 32.0F);
					item.lockedCut = item.locked == null ? null : canvas.cut(STATE, item.locked, this.wide - 32.0F);
					// what does not fit is said under the mouse
					item.spot.tip = item.locked != null && !item.lockedCut.equals(item.locked) ? item.spot.label + ": " + item.locked
						: item.cut.equals(item.spot.label) ? null : item.spot.label;
				}
				float middle = y + LOOK + FOOT / 2.0F;
				canvas.text(CARD_NAME, item.cut, x + 16.0F, item.says ? middle - 12.0F : middle, item.locked == null ? TEXT : MUTED);
				if (item.says) {
					String state = item.locked != null ? item.lockedCut : item.worn.getAsBoolean() ? WardrobeView.this.words.worn : WardrobeView.this.words.wear;
					canvas.text(STATE, state, x + 16.0F, middle + 14.0F, item.locked != null ? DIM : Ease.blend(DIM, TEXT, Math.max(item.lit * 0.8F, item.spot.glow)));
				}
			}
		}
	}

	private static void follow(final Item item, final float passed) {
		float to = item.worn.getAsBoolean() ? 1.0F : 0.0F;
		item.lit = item.lit < 0.0F ? to : Ease.mix(item.lit, to, Ease.follow(passed, 18.0F));
		item.lit = item.lit > 0.995F ? 1.0F : item.lit < 0.005F ? 0.0F : item.lit;
	}

	/** A lot of things alike: their pictures alone. */
	private final class SmallCards extends Option {
		private final List<Item> items;
		private int columns;
		private float wide;

		SmallCards(final List<Item> items) {
			this.items = items;
			for (Item item : items) {
				item.spot.tip = item.spot.label;
				this.spots.add(item.spot);
			}
		}

		@Override
		float lay(final Canvas canvas, final float names) {
			this.columns = Math.max(3, (int)((this.w + 12.0F) / (SMALL_WIDE + 12.0F) + 0.02F));
			this.wide = (this.w - 12.0F * (this.columns - 1)) / this.columns;
			for (int i = 0; i < this.items.size(); i++) {
				this.items.get(i).spot.at(this.x + i % this.columns * (this.wide + 12.0F), this.y + i / this.columns * (SMALL_HIGH + 12.0F), this.wide, SMALL_HIGH);
			}
			return (this.items.size() + this.columns - 1) / this.columns * (SMALL_HIGH + 12.0F) - 12.0F;
		}

		@Override
		void paint(final Canvas canvas, final float time, final float passed) {
			for (int i = 0; i < this.items.size(); i++) {
				Item item = this.items.get(i);
				follow(item, passed);
				float x = this.x + i % this.columns * (this.wide + 12.0F);
				float y = this.y + i / this.columns * (SMALL_HIGH + 12.0F);
				canvas.round(x, y, this.wide, SMALL_HIGH, 18.0F, Ease.blend(Ease.blend(GREY_TOP, OVER, item.spot.glow), BLUE_TOP, item.lit),
					Ease.blend(Ease.blend(GREY_BOTTOM, 0xFF2A2A30, item.spot.glow), BLUE_BOTTOM, item.lit));
				if (item.picture == null) {
					canvas.icon(item.icon, x + this.wide / 2.0F, y + SMALL_HIGH / 2.0F, 38.0F, 1.9F, Ease.blend(PALE, WHITE, Math.max(item.lit, item.spot.glow * 0.6F)));
				}
				if (item.lit > 0.0F) {
					canvas.disc(x + this.wide - 20.0F, y + 20.0F, 12.0F * item.lit, WHITE);
					canvas.icon("check", x + this.wide - 20.0F, y + 20.5F, 14.0F, 3.2F, Ease.fade(INK, item.lit));
				}
			}
			for (int i = 0; i < this.items.size(); i++) {
				Item item = this.items.get(i);
				Sprites.Sprite picture = item.picture == null ? null : item.picture.get();
				if (picture != null) {
					WardrobeView.this.small.draw(canvas, picture, 1, this.x + i % this.columns * (this.wide + 12.0F) + this.wide / 2.0F,
						this.y + i / this.columns * (SMALL_HIGH + 12.0F) + SMALL_HIGH / 2.0F, 1.0F);
				}
			}
		}
	}
}
