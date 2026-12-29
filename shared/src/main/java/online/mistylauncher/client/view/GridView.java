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

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.draw.Type;

/**
 * Everything Mistly adds to the game, on a grid: a tile for each module, with what it looks like and
 * its switch; the gear of a tile opens its settings in the same panel. The last tabs are the presets
 * and the achievements. The player may prefer all of it on a side of the screen: {@link SideView}.
 */
public final class GridView extends Panel {
	/** What only the game can draw. */
	public interface Host {
		/** Your face, at this place in pixels. */
		void face(float x, float y, float size);
	}

	/** The module of the HUD whose settings are on the side: the player sees it where it is. */
	public interface Hud {
		/** Where it is, in units (x, y, width, height), and its scale; false: it is not a module of the HUD, or it is off. */
		boolean find(String id, float[] box);
	}

	/** Its own words, in the player's language. */
	public static final class Words {
		public String search;
		public String place;
		/** The settings of the interface and the keys. */
		public String look;
		public String nothing;
		/** With %s in place of the module's name. */
		public String settings;
		public String back;
		/** Next to the switch of a page, for a tile that does not say it better ({@link Tile#shown}). */
		public String on;
		public String load;
		public String loaded;
		public String save;
		public String saved;
		public String empty;
		public String overwrite;
		public String sure;
		/** The key that closes the grid, and what it says after it. */
		public String key;
		public String close;
		/** The button that closes it. */
		public String shut;
		/** Over those that are on and those that are off, on the side. */
		public String lit;
		public String unlit;
		public String move;
		public String reset;
	}

	/** Where the presets are kept, by number from 1. Read when their tab is shown and when one was just saved. */
	public interface Shelf {
		String name(int number);

		/** When it was saved; null: it is empty. */
		String date(int number);

		/** Puts its settings in use; false: they could not be read. */
		boolean load(int number);

		/** Keeps the settings in use there. */
		void save(int number);
	}

	/** A place to keep all the settings: a preset. */
	static final class Slot {
		final String number;
		String name;
		String date;
		/** Loads it, or saves the first time. */
		final Spot button = new Spot("", null);
		/** Saves over what it has, once it is confirmed. */
		final Spot over = new Spot("", null);
		float asked = -100.0F;
		float done = -100.0F;
		String doneText;

		Slot(final int number) {
			this.number = Integer.toString(number);
		}

		void read(final Shelf shelf, final int at, final Words words) {
			this.name = shelf.name(at);
			this.date = shelf.date(at);
			this.button.label = this.name + ", " + (this.date == null ? words.save : words.load);
			this.over.label = this.name + ", " + words.overwrite;
			this.over.tip = words.overwrite;
		}
	}

	/** An achievement. */
	public static final class Feat {
		private final String title;
		private final String text;
		private final String state;
		private final boolean done;
		private final boolean challenge;
		private final Spot spot;
		private final String words;
		private List<String> lines;
		private String name;
		private float room;

		/** {@code state}: where it was got, or why it cannot be here (null: nothing to say); {@code more}: under the mouse. */
		public Feat(final String title, final String text, final String state, final boolean done, final boolean challenge, final String more) {
			this.title = title;
			this.text = text;
			this.state = state;
			this.done = done;
			this.challenge = challenge;
			this.words = plain(title + ' ' + text);
			this.spot = new Spot(title, null);
			this.spot.tip = more;
			this.spot.tipAfter = 0.5F;
		}
	}

	/** A family of achievements, with what is said above them. */
	public static final class Feats {
		final String count;
		private final float part;
		private final List<Feat> all;
		private final Spot chip;
		private int line;

		/** {@code part}: how many are got, from 0 to 1, said by {@code count}. */
		public Feats(final String name, final String count, final float part, final List<Feat> all) {
			this.count = count;
			this.part = part;
			this.all = all;
			this.chip = new Spot(name, null);
		}
	}

	private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");

	private static final float FOOT = 84.0F;
	/** About how wide a tile is. */
	private static final float WIDE = 285.0F;
	private static final float LOOK = 138.0F;
	private static final float NAME_ROW = 62.0F;
	private static final float SLOT_ROW = 82.0F;
	private static final float FEAT = 148.0F;

	static final Type SEARCH = medium(21.0F, 0.0F);
	private static final Type NUMBER = bold(52.0F, -0.03F);
	private static final Type BODY = regular(18.0F, -0.01F);
	static final Type FOOT_NAME = bold(20.0F, -0.015F);
	static final Type FOOT_TEXT = regular(20.0F, 0.0F);
	private static final Type KEY = medium(18.0F, 0.0F);

	private final Picture lit = new Picture(Target.PICTURES + 2, (argb, w, h, scale) -> light(argb, w, h, scale, false));
	private final Picture bigLit = new Picture(Target.PICTURES + 3, (argb, w, h, scale) -> light(argb, w, h, scale, false));
	private final Picture featLit = new Picture(Target.PICTURES + 4, (argb, w, h, scale) -> light(argb, w, h, scale, true));
	/** A picture of the game, behind the crosshair and what one holds. */
	private final Picture game = new Picture(Target.PICTURES + 5, GridView::game);
	/** The pictures of the modules' previews, on the tiles and on the pages. */
	public final Sprites sprites;
	/** What is behind is blurred by the game: a little of it is seen through the panel. Sharp, it would mix with the texts. */
	public boolean blurred;
	/** It is on a side of the screen, not in the middle. */
	public boolean side;
	/** Null: nothing of the game can be shown yet. */
	public Hud hud;
	private final SideView beside = new SideView(this);

	Words words = new Words();

	// ── what is on it ──

	final List<Spot> tabs = new ArrayList<>();
	final List<Tile> tiles = new ArrayList<>();
	private final List<Slot> slots = new ArrayList<>();
	private Shelf shelf;
	final List<Feats> feats = new ArrayList<>();
	int slotsTab = -1;
	int featsTab = -1;
	private Supplier<List<Feats>> makeFeats;
	/** Where the achievements are kept. */
	private String kept = "";
	final Field search = new Field("", "", 40, text -> this.searched());
	private Spot place = new Spot("", null);
	Spot look = new Spot("", null);
	Spot shut = new Spot("", null);
	Spot account = new Spot("", null);
	Spot network = new Spot("", null);
	private final Spot backSpot = new Spot("", this::leavePage);
	final Spot flipSpot = new Spot("", null);
	String id = "";
	Supplier<String> friends = () -> "";
	BooleanSupplier online = () -> false;

	// ── where one is ──

	int tab;
	int family;
	private final Pill pill = new Pill();
	private final List<Tile> found = new ArrayList<>();
	private final List<Feat> foundFeats = new ArrayList<>();
	Tile tile;
	Page page;
	boolean paged;
	/** The page was opened from another screen, not from the grid: leaves for it. */
	private Runnable out;
	/** From the grid (0) to a page (1). */
	private float turn;
	private float tabbed = -100.0F;
	final Roll roll = new Roll();
	final Roll pageRoll = new Roll();
	private List<String> about;
	private float aboutRoom;

	// ── where things are, in this window ──

	int columns;
	float tileW;
	private boolean smallPlace;
	/** On how many lines the families of the achievements are. */
	private int chips = 1;

	public GridView(final Sprites.Source source) {
		this.sprites = new Sprites(source, Target.PICTURES + 6, Target.PICTURES + 7);
		this.search.whole = true;
	}

	/** Without accents nor capitals. */
	static String plain(final String text) {
		return ACCENTS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
	}

	// ── filled by the screen of the game, when it opens ──

	/** Empties it, to be filled again. The tab and how far it was scrolled stay. */
	public void clear(final Words words, final Runnable changed) {
		this.words = words;
		this.changed = changed;
		this.tabs.clear();
		this.tiles.clear();
		this.slots.clear();
		this.feats.clear();
		this.slotsTab = -1;
		this.featsTab = -1;
		this.search.label = words.search;
		this.backSpot.label = words.back;
		this.backSpot.tip = words.back;
	}

	/** The next tab; the first one has all the tiles. Returns its number. */
	public int tab(final String name) {
		int number = this.tabs.size();
		this.tabs.add(new Spot(name, () -> {
			// all of what this tab has, not only what was searched
			this.search.text = "";
			this.go(number);
		}));
		return number;
	}

	public void tile(final int tab, final Tile tile) {
		tile.tab = tab;
		tile.row.action = () -> {
			if (this.tile != tile || !this.paged) {
				this.open(tile, tile.make());
			}
		};
		tile.gear(this, this.words.settings.replace("%s", tile.title));
		this.tiles.add(tile);
	}

	/** The presets, under this tab. */
	public void slots(final int tab, final int count, final Shelf shelf) {
		this.slotsTab = tab;
		this.shelf = shelf;
		for (int i = 1; i <= count; i++) {
			int number = i;
			Slot slot = new Slot(number);
			slot.button.action = () -> {
				if (slot.date == null || this.asked(slot)) {
					shelf.save(number);
					slot.read(shelf, number, this.words);
					slot.asked = -100.0F;
					slot.done = this.time;
					slot.doneText = this.words.saved;
				} else if (shelf.load(number)) {
					slot.done = this.time;
					slot.doneText = this.words.loaded;
				}
			};
			slot.over.action = () -> slot.asked = this.asked(slot) ? -100.0F : this.time;
			this.slots.add(slot);
		}
	}

	/** The next click on its button saves over it. */
	private boolean asked(final Slot slot) {
		return this.time - slot.asked < 4.0F;
	}

	/** The achievements, under this tab: {@code make} is asked for them when it is first shown. */
	public void feats(final int tab, final Supplier<List<Feats>> make) {
		this.featsTab = tab;
		this.makeFeats = make;
	}

	/** One was just got, or the site gave its list: they are made again. */
	public void newFeats() {
		this.feats.clear();
		if (this.onFeats()) {
			this.rebuild();
		}
	}

	/** Where they are kept, in a few words. */
	public void kept(final String kept) {
		this.kept = kept;
	}

	private void fillFeats() {
		this.feats.addAll(this.makeFeats.get());
		for (int i = 0; i < this.feats.size(); i++) {
			int number = i;
			this.feats.get(i).chip.action = () -> {
				this.family = number;
				this.roll.top();
				this.rebuild();
			};
		}
		this.family = Math.min(this.family, this.feats.size() - 1);
	}

	/** The key that closes it is another one now. */
	public void key(final String name) {
		this.words.key = name;
	}

	/** The cross at the end of the header closes the grid. */
	public void shut(final Runnable close) {
		this.shut = new Spot(this.words.shut, close);
		this.shut.tip = this.words.shut;
	}

	/** The round button before the cross opens the settings of this tile. */
	public void look(final String id) {
		this.look = new Spot(this.words.look, () -> {
			if (!this.paged || !this.tile.id.equals(id)) {
				this.open(id, null);
			}
		});
		this.look.tip = this.words.look;
	}

	public void actions(final Runnable place, final String name, final String id, final Runnable account, final Supplier<String> friends, final BooleanSupplier online, final Runnable network) {
		this.place = new Spot(this.words.place, place);
		this.account = new Spot(name, account);
		this.id = id;
		this.network = new Spot("Mistly Network", network);
		this.friends = friends;
		this.online = online;
	}

	// ── what one does ──

	/** It is filled: opens it, on the tab it was left on; no page nor search. */
	@Override
	public void enter() {
		super.enter();
		this.tab = Math.min(this.tab, this.tabs.size() - 1);
		this.paged = false;
		this.page = null;
		this.out = null;
		this.turn = 0.0F;
		this.search.text = "";
		if (this.side) {
			this.beside.enter();
		} else {
			this.rebuild();
		}
	}

	/** Its places are others: they are made again. */
	void renew() {
		this.rebuild();
	}

	private void go(final int tab) {
		if (this.side) {
			this.beside.go(tab);
			return;
		}
		this.close();
		if (tab != this.tab) {
			this.tab = tab;
			this.tabbed = this.time;
			this.roll.top();
		}
		this.rebuild();
	}

	boolean onSlots() {
		return this.tab == this.slotsTab;
	}

	/** The achievements are the ones shown. */
	public boolean onFeats() {
		return this.tab == this.featsTab;
	}

	/** Goes straight to a tab. */
	public void show(final int tab) {
		this.go(tab);
	}

	void open(final Tile tile, final Page page) {
		this.close();
		this.tile = tile;
		this.page = page;
		this.paged = true;
		this.pageRoll.top();
		this.about = null;
		page.pill.lost();
		for (int i = 0; i < page.tabs.size(); i++) {
			int number = i;
			page.tabs.get(i).action = () -> {
				page.at = number;
				this.pageRoll.top();
				this.rebuild();
			};
		}
		this.flipSpot.label = tile.title;
		this.flipSpot.action = tile.flip;
		this.flipSpot.on = tile.on;
		this.rebuild();
	}

	/** Opens the settings of this module, if it has some; {@code out}: where one goes back from them, null for the grid. */
	public void open(final String id, final Runnable out) {
		for (Tile one : this.tiles) {
			if (one.id.equals(id) && (this.side || one.gear != null)) {
				(this.side ? one.row : one.gear).action.run();
				this.out = out;
			}
		}
	}

	/** Leaves the page for the grid; false: there was none, or it was not opened from the grid. */
	@Override
	public boolean back() {
		return !this.side && this.out == null && this.toGrid();
	}

	private boolean toGrid() {
		if (!this.paged) {
			return false;
		}
		this.close();
		this.rebuild();
		return true;
	}

	private void leavePage() {
		if (!this.back() && this.out != null) {
			this.out.run();
		}
	}

	void close() {
		this.leave();
		this.paged = false;
		this.out = null;
	}

	/** The screen of the game goes, for good or for another one: what was changed on the page is done. */
	@Override
	public void leave() {
		if (this.paged && this.page.closed != null) {
			this.page.closed.run();
		}
	}

	/** The search box, where what is typed goes. */
	public Field search() {
		return this.search;
	}

	private void searched() {
		this.roll.aim = 0.0F;
		if (this.side) {
			this.beside.filter();
			this.renew();
		} else if (this.onSlots() && !this.search.text.isEmpty()) {
			this.go(0);
		} else if (!this.toGrid()) {
			this.filter();
		}
	}

	@Override
	public void scroll(final float ticks) {
		if (this.side && this.beside.onList()) {
			this.beside.roll.wheel(ticks * 116.0F, this.time);
		} else if (this.paged) {
			this.pageRoll.wheel(ticks * 96.0F, this.time);
		} else {
			this.roll.wheel(ticks * 120.0F, this.time);
		}
	}

	/** Makes the list of the places to click: those of the grid, or those of the page. */
	private void rebuild() {
		if (this.onFeats() && this.feats.isEmpty()) {
			this.fillFeats();
		}
		if (this.onSlots()) {
			for (int i = 0; i < this.slots.size(); i++) {
				this.slots.get(i).read(this.shelf, i + 1, this.words);
			}
		}
		this.spots.clear();
		if (this.side) {
			this.beside.spots(this.spots);
			this.changed.run();
			return;
		}
		this.spots.addAll(this.tabs);
		this.spots.add(this.search);
		this.spots.add(this.place);
		this.spots.add(this.look);
		this.spots.add(this.shut);
		if (this.paged) {
			this.spots.add(this.backSpot);
			this.spots.add(this.flipSpot);
			for (Option option : this.page.under) {
				this.spots.addAll(option.spots);
			}
			this.spots.addAll(this.page.tabs);
			for (Option option : this.page.shown()) {
				this.spots.addAll(option.spots);
			}
		} else if (this.onSlots() || this.onFeats()) {
			this.kept(this.spots);
		} else {
			for (Tile one : this.tiles) {
				if (one.gear != null) {
					this.spots.add(one.gear);
				}
				this.spots.add(one.spot);
			}
		}
		this.spots.add(this.account);
		this.spots.add(this.network);
		this.filter();
		this.changed.run();
	}

	/** Those of the presets, or of the achievements. */
	void kept(final List<Spot> spots) {
		if (this.onSlots()) {
			for (Slot slot : this.slots) {
				spots.add(slot.over);
				spots.add(slot.button);
			}
			return;
		}
		for (Feats one : this.feats) {
			spots.add(one.chip);
		}
		for (Feat feat : this.feats.get(this.family).all) {
			spots.add(feat.spot);
		}
		if (this.side) {
			// the search is for the modules
			this.foundFeats.clear();
			this.foundFeats.addAll(this.feats.get(this.family).all);
		}
	}

	private void filter() {
		String wanted = plain(this.search.text).trim();
		this.found.clear();
		this.foundFeats.clear();
		if (this.onFeats()) {
			for (Feat feat : this.feats.get(this.family).all) {
				feat.spot.shown = false;
				if (feat.words.contains(wanted)) {
					this.foundFeats.add(feat);
				}
			}
			return;
		}
		for (Tile one : this.tiles) {
			one.spot.shown = false;
			if (one.gear != null) {
				one.gear.shown = false;
			}
			if ((this.tab == 0 || one.tab == this.tab) && one.words.contains(wanted)) {
				this.found.add(one);
			}
		}
		if (this.found.isEmpty() && !wanted.isEmpty()) {
			// not under this tab: what the others have
			for (Tile one : this.tiles) {
				if (one.words.contains(wanted)) {
					this.found.add(one);
				}
			}
		}
	}

	// ── a frame ──

	/** Draws it. The mouse is in units. */
	public void draw(final Canvas canvas, final Host host, final float time, final float mouseX, final float mouseY) {
		if (this.side) {
			this.beside.draw(canvas, host, time, mouseX, mouseY);
			return;
		}
		this.start(canvas, 1560.0F, 912.0F, FOOT, time, mouseX, mouseY);
		this.columns = Math.max(2, (int)((this.innerW + GAP) / (WIDE + GAP) + 0.02F));
		this.tileW = (this.innerW - GAP * (this.columns - 1)) / this.columns;
		float speed = Ease.step(this.passed, 0.28F);
		this.turn = Ease.clamp(this.turn + (this.paged ? speed : -speed));
		if (!this.paged && this.turn == 0.0F) {
			this.page = null;
		}
		this.placeHead(canvas);
		if (this.page != null) {
			this.placePage(canvas);
		}
		if (!this.paged) {
			this.placeGrid(canvas);
		}
		this.hover();

		this.panel(canvas, this.blurred ? Look.panel() : BLACK);
		float turned = Ease.smooth(this.turn);
		if (turned < 1.0F) {
			canvas.push();
			canvas.fade(1.0F - turned);
			canvas.move(-40.0F * turned, 0.0F);
			float under = Ease.out((time - this.tabbed) / 0.22F);
			canvas.fade(under);
			canvas.move(0.0F, (1.0F - under) * 10.0F);
			this.grid(canvas);
			canvas.pop();
		}
		if (turned > 0.0F && this.page != null) {
			canvas.push();
			canvas.fade(turned);
			canvas.move(40.0F * (1.0F - turned), 0.0F);
			this.page(canvas);
			canvas.pop();
		}
		this.head(canvas);
		this.foot(canvas, host);
		this.end(canvas);
	}

	// ── the header and the footer ──

	private void placeHead(final Canvas canvas) {
		float y = this.panelY + 30.0F;
		float placeW = 85.0F + canvas.width(BUTTON_TEXT, this.place.label);
		float searchW = 300.0F;
		float names = 0.0F;
		for (int i = 0; i < this.tabs.size(); i++) {
			names += canvas.width(TAB_ON, this.tabs.get(i).label);
		}
		float pad = 22.0F;
		float room = this.innerW - 74.0F - names - (this.tabs.size() - 1) * 4.0F - 22.0F - (56.0F + 10.0F) * 2.0F;
		// long names or a narrow window: the button keeps its icon, the search gets smaller, then the tabs get closer
		float tabsPad = this.tabs.size() * pad * 2.0F;
		this.smallPlace = room - tabsPad < searchW + 22.0F + placeW;
		if (this.smallPlace) {
			placeW = 56.0F;
			searchW = Ease.clamp(room - tabsPad - 22.0F - placeW, 190.0F, 300.0F);
			pad = Ease.clamp((room - searchW - 22.0F - placeW) / (this.tabs.size() * 2.0F), 8.0F, 22.0F);
		}
		float x = this.innerX + 74.0F;
		for (int i = 0; i < this.tabs.size(); i++) {
			Spot one = this.tabs.get(i);
			float wide = canvas.width(TAB_ON, one.label) + pad * 2.0F;
			one.at(x, y, wide, 56.0F);
			x += wide + 4.0F;
		}
		this.shut.at(this.innerX + this.innerW - 56.0F, y, 56.0F, 56.0F);
		this.look.at(this.shut.x - 66.0F, y, 56.0F, 56.0F);
		this.place.at(this.look.x - 10.0F - placeW, y, placeW, 56.0F);
		this.place.tip = this.smallPlace ? this.place.label : null;
		this.search.at(this.place.x - 22.0F - searchW, y, searchW, 56.0F);

		y = this.panelY + this.panelH - FOOT;
		this.account.at(this.innerX - 12.0F, y + 14.0F, 40.0F + 13.0F + canvas.width(FOOT_NAME, this.account.label) + 13.0F + canvas.width(FOOT_TEXT, this.id) + 24.0F, 56.0F);
		this.network.at(this.account.x + this.account.w + 12.0F, y + 14.0F,
			23.0F + canvas.width(FOOT_NAME, this.network.label) + 13.0F + canvas.width(FOOT_TEXT, this.friends.get()) + 24.0F, 56.0F);
	}

	private void head(final Canvas canvas) {
		Spot on = this.tabs.get(this.tab);
		this.pill.draw(canvas, this.panelX, on, 16.0F, this.passed);
		for (int i = 0; i < this.tabs.size(); i++) {
			Spot one = this.tabs.get(i);
			float under = this.pill.under(this.panelX, one);
			canvas.centered(i == this.tab ? TAB_ON : TAB, one.label, one.x + one.w / 2.0F, one.y + 28.0F, Ease.blend(Ease.blend(MUTED, TEXT, one.glow), INK, i == this.tab ? under : 0.0F));
		}
		canvas.round(this.search.x, this.search.y, this.search.w, 56.0F, 16.0F, Ease.blend(CARD, CARD_OVER, this.search.writing ? 1.0F : this.search.glow));
		canvas.icon("search", this.search.x + 31.5F, this.search.y + 28.0F, 23.0F, 2.0F, DIM);
		this.search.draw(canvas, SEARCH, this.search.x + 57.0F, this.search.y + 28.0F, this.search.w - 73.0F, this.words.search, this.time);
		canvas.round(this.place.x, this.place.y, this.place.w, 56.0F, 16.0F, Ease.blend(BUTTON, BUTTON_OVER, this.place.glow));
		canvas.icon("place", this.place.x + (this.smallPlace ? 28.0F : 36.0F), this.place.y + 28.0F, 24.0F, 2.0F, TEXT);
		if (!this.smallPlace) {
			canvas.text(BUTTON_TEXT, this.place.label, this.place.x + 61.0F, this.place.y + 28.0F, TEXT);
		}
		iconButton(canvas, this.look, "gear");
		iconButton(canvas, this.shut, "close");
		this.keyboard(canvas);
	}

	private void foot(final Canvas canvas, final Host host) {
		float y = this.panelY + this.panelH - FOOT;
		float middle = y + 42.0F;
		canvas.rect(this.panelX, y, this.panelW, 1.0F, LINE);
		int fill = 0xFF000000;
		if (this.account.glow > 0.01F) {
			canvas.round(this.account.x, this.account.y, this.account.w, 56.0F, 16.0F, Ease.fade(BUTTON, this.account.glow));
			fill = Ease.blend(BLACK, BUTTON, this.account.glow);
		}
		if (this.network.glow > 0.01F) {
			canvas.round(this.network.x, this.network.y, this.network.w, 56.0F, 16.0F, Ease.fade(BUTTON, this.network.glow));
		}
		float x = this.innerX + 53.0F;
		canvas.text(FOOT_NAME, this.account.label, x, middle, TEXT);
		canvas.text(FOOT_TEXT, this.id, x + canvas.width(FOOT_NAME, this.account.label) + 13.0F, middle, MUTED);
		x = this.network.x + 17.0F;
		canvas.disc(x, middle, 5.0F, this.online.getAsBoolean() ? OK : DIM);
		x += 18.0F;
		canvas.text(FOOT_NAME, this.network.label, x, middle, TEXT);
		canvas.text(FOOT_TEXT, this.friends.get(), x + canvas.width(FOOT_NAME, this.network.label) + 13.0F, middle, MUTED);
		float right = this.innerX + this.innerW;
		float closeW = canvas.width(FOOT_TEXT, this.words.close);
		float keyW = canvas.width(KEY, this.words.key) + 24.0F;
		if (right - closeW - 13.0F - keyW > this.network.x + this.network.w + 12.0F) {
			canvas.text(FOOT_TEXT, this.words.close, right - closeW, middle, DIM);
			canvas.round(right - closeW - 13.0F - keyW, middle - 17.5F, keyW, 35.0F, 9.0F, BUTTON);
			canvas.centered(KEY, this.words.key, right - closeW - 13.0F - keyW / 2.0F, middle, MUTED);
		}
		canvas.brand(this.innerX, this.panelY + 32.0F, 52, 1.0F);
		if (canvas.alpha() > 0.9F) {
			canvas.flush();
			host.face(canvas.pixelX(this.innerX), canvas.pixelY(middle - 20.0F), 40.0F * canvas.pixels());
			canvas.around(this.innerX, middle - 20.0F, 40.0F, 40.0F, 9.0F, fill);
		}
	}

	// ── the grid ──

	private float rowH() {
		return this.onSlots() ? LOOK + SLOT_ROW : this.onFeats() ? FEAT : LOOK + NAME_ROW;
	}

	private int count() {
		return this.onSlots() ? this.slots.size() : this.onFeats() ? this.foundFeats.size() : this.found.size();
	}

	/** Under the top of the area: the families of the achievements are above theirs. */
	private float above() {
		return this.onFeats() ? 6.0F + this.chips * 56.0F - 8.0F + GAP : 6.0F;
	}

	private float tileX(final int i) {
		return this.innerX + i % this.columns * (this.tileW + GAP);
	}

	private float tileY(final int i) {
		return this.top + this.above() + i / this.columns * (this.rowH() + GAP) - this.roll.at;
	}

	/** The first one to draw, and the one after the last. */
	private int first() {
		return Math.max(0, (int)((this.roll.at - this.above()) / (this.rowH() + GAP))) * this.columns;
	}

	private int last() {
		return Math.min(this.count(), ((int)((this.roll.at - this.above() + this.bottom - this.top) / (this.rowH() + GAP)) + 1) * this.columns);
	}

	void placeGrid(final Canvas canvas) {
		int rows = (this.count() + this.columns - 1) / this.columns;
		float all = this.above() + rows * (this.rowH() + GAP) - GAP + 24.0F;
		if (!this.onSlots() && !this.onFeats()) {
			for (int i = 0; i < this.found.size(); i++) {
				Tile one = this.found.get(i);
				if (one.spot.focused || one.gear != null && one.gear.focused) {
					// the keyboard goes there: the grid follows
					float y = this.above() + i / this.columns * (this.rowH() + GAP);
					this.roll.aim = Ease.clamp(this.roll.aim, y + this.rowH() + 50.0F - (this.bottom - this.top), y - 12.0F);
				}
			}
		}
		this.roll.follow(all - (this.bottom - this.top), this.passed, canvas.scale());

		if (this.onSlots()) {
			for (int i = 0; i < this.slots.size(); i++) {
				Slot slot = this.slots.get(i);
				float x = this.tileX(i);
				float y = this.tileY(i);
				float wide = canvas.width(SMALL_ON, this.word(slot)) + 28.0F;
				this.put(slot.button, x + this.tileW - 16.0F - wide, y + LOOK + (SLOT_ROW - 40.0F) / 2.0F, wide, 40.0F, this.top);
				if (slot.date != null) {
					this.put(slot.over, x + this.tileW - 52.0F, y + 10.0F, 42.0F, 42.0F, this.top);
				} else {
					slot.over.shown = false;
				}
			}
			return;
		}
		if (this.onFeats()) {
			float x = this.innerX;
			int line = 0;
			for (int i = 0; i < this.feats.size(); i++) {
				Feats one = this.feats.get(i);
				float wide = canvas.width(CHIP_ON, one.chip.label) + 36.0F;
				if (this.side && x > this.innerX && x + wide > this.innerX + this.innerW) {
					x = this.innerX;
					line++;
				}
				one.line = line;
				this.put(one.chip, x, this.top + 6.0F + line * 56.0F - this.roll.at, wide, 48.0F, this.top);
				x += wide + 8.0F;
			}
			this.chips = line + 1;
			for (int i = 0; i < this.foundFeats.size(); i++) {
				this.put(this.foundFeats.get(i).spot, this.tileX(i), this.tileY(i), this.tileW, FEAT, this.top);
			}
			return;
		}
		for (int i = 0; i < this.found.size(); i++) {
			Tile one = this.found.get(i);
			float x = this.tileX(i);
			float y = this.tileY(i);
			this.put(one.spot, x, y, this.tileW, LOOK + NAME_ROW, this.top);
			if (one.gear != null) {
				this.put(one.gear, x + this.tileW - 52.0F, y + 10.0F, 42.0F, 42.0F, this.top);
			}
		}
	}

	/** What the button of a preset says now. */
	private String word(final Slot slot) {
		if (this.time - slot.done < 2.0F) {
			return slot.doneText;
		}
		return slot.date == null ? this.words.save : this.asked(slot) ? this.words.sure : this.words.load;
	}

	void grid(final Canvas canvas) {
		canvas.push();
		// what goes on above or below fades out there
		canvas.window(this.top, this.bottom, Math.min(10.0F, this.roll.at), Ease.clamp(this.roll.most - this.roll.at, 0.0F, 44.0F));
		if (this.onSlots()) {
			this.slots(canvas);
		} else if (this.onFeats()) {
			this.feats(canvas);
		} else {
			this.tiles(canvas);
		}
		canvas.pop();
		if (this.count() == 0) {
			canvas.centered(EMPTY, this.words.nothing, this.innerX + this.innerW / 2.0F, this.top + 140.0F, MUTED);
		}
		bar(canvas, this.roll, this.panelX + this.panelW - 15.0F, this.top, this.bottom, this.time);
	}

	private void tiles(final Canvas canvas) {
		int first = this.first();
		int last = this.last();
		float middle = this.tileW / 2.0F;
		// each time all the tiles: what is in the same texture goes at once
		for (int i = first; i < last; i++) {
			Tile one = this.found.get(i);
			one.lit = Ease.mix(one.lit, one.on.getAsBoolean() ? 1.0F : 0.0F, Ease.follow(this.passed, 18.0F));
			one.lit = one.lit > 0.995F ? 1.0F : one.lit < 0.005F ? 0.0F : one.lit;
			canvas.round(this.tileX(i), this.tileY(i), this.tileW, LOOK + NAME_ROW, ROUND, Ease.blend(CARD, OVER, glow(one)));
			if (one.lit < 1.0F) {
				grey(canvas, this.tileX(i), this.tileY(i), this.tileW, LOOK);
			}
		}
		this.lit.ask(canvas, this.tileW, LOOK);
		for (int i = first; i < last; i++) {
			this.lit.draw(canvas, this.tileX(i), this.tileY(i), this.tileW, LOOK, Ease.fade(WHITE, this.found.get(i).lit));
		}
		for (int i = first; i < last; i++) {
			Tile one = this.found.get(i);
			float x = this.tileX(i);
			float y = this.tileY(i);
			one.preview.write(canvas, this.sprites, x + middle, y + LOOK / 2.0F, 1, Ease.blend(PALE, WHITE, one.lit), one.lit);
			if (one.room != this.tileW) {
				one.room = this.tileW;
				one.cut = canvas.cut(NAME, one.name, this.tileW - 20.0F - 16.0F - 48.0F - 12.0F);
			}
			canvas.text(NAME, one.cut, x + 20.0F, y + LOOK + 31.0F, Ease.blend(MUTED, TEXT, one.lit));
			Option.toggle(canvas, x + this.tileW - 64.0F, y + LOOK + 31.0F, one.lit);
		}
		for (int i = first; i < last; i++) {
			Tile one = this.found.get(i);
			one.preview.paint(canvas, this.sprites, this.tileX(i) + middle, this.tileY(i) + LOOK / 2.0F, 1, one.lit);
		}
		for (int i = first; i < last; i++) {
			Tile one = this.found.get(i);
			if (one.gear != null && glow(one) > 0.01F) {
				corner(canvas, "gear", this.tileX(i) + this.tileW - 52.0F, this.tileY(i) + 10.0F, glow(one), one.gear.glow);
			}
		}
	}

	private static float glow(final Tile tile) {
		return tile.gear == null ? tile.spot.glow : Math.max(tile.spot.glow, tile.gear.glow);
	}

	private void slots(final Canvas canvas) {
		this.lit.ask(canvas, this.tileW, LOOK);
		for (int i = 0; i < this.slots.size(); i++) {
			canvas.round(this.tileX(i), this.tileY(i), this.tileW, LOOK + SLOT_ROW, ROUND, this.side ? BUTTON : CARD);
			if (this.slots.get(i).date == null) {
				grey(canvas, this.tileX(i), this.tileY(i), this.tileW, LOOK);
			}
		}
		for (int i = 0; i < this.slots.size(); i++) {
			if (this.slots.get(i).date != null) {
				this.lit.draw(canvas, this.tileX(i), this.tileY(i), this.tileW, LOOK, WHITE);
			}
		}
		for (int i = 0; i < this.slots.size(); i++) {
			Slot slot = this.slots.get(i);
			float x = this.tileX(i);
			float y = this.tileY(i);
			boolean full = slot.date != null;
			canvas.centered(NUMBER, slot.number, x + this.tileW / 2.0F, y + LOOK / 2.0F, full ? WHITE : PALE);
			float middle = y + LOOK + SLOT_ROW / 2.0F;
			canvas.text(NAME, full ? slot.name : this.words.empty, x + 20.0F, full ? middle - 12.0F : middle, full ? TEXT : MUTED);
			if (full) {
				canvas.text(SMALL, slot.date, x + 20.0F, middle + 14.0F, DIM);
			}
			String word = this.word(slot);
			boolean asks = word.equals(this.words.sure);
			float wide = canvas.width(SMALL_ON, word) + 28.0F;
			canvas.round(x + this.tileW - 16.0F - wide, middle - 20.0F, wide, 40.0F, 12.0F, asks ? WHITE : Ease.blend(BUTTON_OVER, 0xFF3A3A42, slot.button.glow));
			canvas.centered(SMALL_ON, word, x + this.tileW - 16.0F - wide / 2.0F, middle, asks ? INK : TEXT);
			if (full) {
				corner(canvas, "save", x + this.tileW - 52.0F, y + 10.0F, 1.0F, slot.over.glow);
			}
		}
	}

	private void feats(final Canvas canvas) {
		float y = this.top + 6.0F - this.roll.at;
		float high = this.chips * 56.0F - 8.0F;
		Feats now = this.feats.get(this.family);
		if (y + high > this.top) {
			for (int i = 0; i < this.feats.size(); i++) {
				Spot chip = this.feats.get(i).chip;
				float wide = canvas.width(CHIP_ON, chip.label) + 36.0F;
				boolean on = i == this.family;
				float at = y + this.feats.get(i).line * 56.0F;
				canvas.round(chip.x, at, wide, 48.0F, 14.0F, on ? WHITE : Ease.blend(this.side ? BUTTON : CARD, OVER, chip.glow));
				canvas.centered(on ? CHIP_ON : CHIP, chip.label, chip.x + wide / 2.0F, at + 24.0F, on ? INK : Ease.blend(MUTED, TEXT, chip.glow));
			}
			Spot end = this.feats.get(this.feats.size() - 1).chip;
			float right = this.innerX + this.innerW;
			// on the side, it is next to the title
			float room = this.side ? 0.0F : right - end.x - end.w - 30.0F;
			float countW = canvas.width(CHIP_ON, now.count);
			if (countW < room) {
				canvas.text(CHIP_ON, now.count, right - countW, y + 24.0F, TEXT);
				float left = right - countW - 18.0F - 150.0F;
				if (countW + 168.0F < room) {
					canvas.round(left, y + 21.0F, 150.0F, 6.0F, 3.0F, 0xFF33333A);
					if (now.part > 0.0F) {
						canvas.round(left, y + 21.0F, Math.max(6.0F, 150.0F * now.part), 6.0F, 3.0F, WHITE);
					}
				}
				float keptW = canvas.width(SMALL, this.kept);
				if (countW + 168.0F + 22.0F + keptW < room) {
					canvas.text(SMALL, this.kept, left - 22.0F - keptW, y + 24.0F, DIM);
				}
			}
		}
		int first = this.first();
		int last = this.last();
		this.featLit.ask(canvas, this.tileW, FEAT);
		for (int i = first; i < last; i++) {
			if (!this.foundFeats.get(i).done) {
				canvas.round(this.tileX(i), this.tileY(i), this.tileW, FEAT, ROUND, GREY_TOP, GREY_BOTTOM);
			}
		}
		for (int i = first; i < last; i++) {
			if (this.foundFeats.get(i).done) {
				this.featLit.draw(canvas, this.tileX(i), this.tileY(i), this.tileW, FEAT, WHITE);
			}
		}
		for (int i = first; i < last; i++) {
			Feat feat = this.foundFeats.get(i);
			if (feat.room != this.tileW) {
				feat.room = this.tileW;
				feat.name = canvas.cut(NAME, feat.title, this.tileW - 44.0F - (feat.challenge ? 30.0F : 0.0F));
				feat.lines = canvas.wrap(BODY, feat.text, this.tileW - 44.0F);
				if (feat.lines.size() > 2) {
					feat.lines.set(1, canvas.cut(BODY, feat.lines.get(1) + " " + feat.lines.get(2), this.tileW - 44.0F));
				}
			}
			float x = this.tileX(i) + 22.0F;
			float at = this.tileY(i) + 33.0F;
			canvas.text(NAME, feat.name, x, at, feat.done ? WHITE : MUTED);
			if (feat.challenge) {
				canvas.icon("trophy", this.tileX(i) + this.tileW - 32.0F, at, 21.0F, 2.0F, feat.done ? WHITE : DIM);
			}
			for (int line = 0; line < Math.min(2, feat.lines.size()); line++) {
				canvas.text(BODY, feat.lines.get(line), x, at + 29.0F + line * 24.8F, feat.done ? 0xBFFFFFFF : DIM);
			}
			if (feat.state != null) {
				canvas.text(SMALL, feat.state, x, this.tileY(i) + FEAT - 24.0F, feat.done ? 0xD9FFFFFF : DIM);
			}
		}
	}

	// ── a page ──

	private float leftW() {
		return Math.min(586.0F, Math.round(this.innerW * 0.41F));
	}

	private float pageTop() {
		return this.top + 90.0F;
	}

	/** The height of the big picture: less when what is under it needs the room, or to show both hands. */
	private float bigH(final float under) {
		float most = Math.min(372.0F, this.leftW() * (this.page.held != null ? 0.46F : 0.635F));
		return Ease.clamp(this.bottom - 24.0F - this.pageTop() - 76.0F - under, 150.0F, most);
	}

	private void placePage(final Canvas canvas) {
		float y = this.pageTop();
		float left = this.leftW();
		this.backSpot.at(this.innerX, this.top + 10.0F, 56.0F, 56.0F);
		float under = 0.0F;
		for (int i = 0; i < this.page.under.size(); i++) {
			under += this.page.under.get(i).place(canvas, this.innerX, y, left, 0.0F) + Option.GAP;
		}
		float at = y + this.bigH(under) + 76.0F + Option.GAP;
		for (int i = 0; i < this.page.under.size(); i++) {
			at += this.page.under.get(i).place(canvas, this.innerX, at, left, 0.0F) + Option.GAP;
		}
		this.flipSpot.at(this.innerX, y, left, this.bigH(under) + 76.0F);

		float x = this.innerX + left + 22.0F;
		float w = this.innerX + this.innerW - x;
		float from = y;
		if (!this.page.tabs.isEmpty()) {
			// as wide as the lines under them
			float names = 0.0F;
			for (int i = 0; i < this.page.tabs.size(); i++) {
				names += canvas.width(CHIP_ON, this.page.tabs.get(i).label);
			}
			float pad = (w - 8.0F - names) / this.page.tabs.size();
			float tabX = x + 4.0F;
			for (int i = 0; i < this.page.tabs.size(); i++) {
				Spot one = this.page.tabs.get(i);
				float wide = canvas.width(CHIP_ON, one.label) + pad;
				one.at(tabX, y + 4.0F, wide, 48.0F);
				tabX += wide;
			}
			from = y + 56.0F + Option.GAP;
		}
		List<Option> options = this.page.shown();
		float names = 0.0F;
		for (int i = 0; i < options.size(); i++) {
			names = Math.max(names, options.get(i).name(canvas));
		}
		names = names == 0.0F ? 0.0F : Ease.clamp(names, 140.0F, w * 0.45F);
		float scroll = this.pageRoll.at;
		at = from - scroll;
		for (int i = 0; i < options.size(); i++) {
			Option option = options.get(i);
			float high = option.place(canvas, x, at, w, names);
			for (int k = 0; k < option.spots.size(); k++) {
				Spot spot = option.spots.get(k);
				if (spot.focused) {
					this.pageRoll.aim = Ease.clamp(this.pageRoll.aim, at + scroll - from + high + 40.0F - (this.bottom - from), at + scroll - from);
				}
				this.put(spot, spot.x, spot.y, spot.w, spot.h, from);
			}
			at += high + Option.GAP;
		}
		this.pageRoll.follow(at + scroll - Option.GAP + 30.0F - this.bottom, this.passed, canvas.scale());
	}

	private void page(final Canvas canvas) {
		float x = this.innerX;
		float y = this.pageTop();
		float w = this.leftW();
		Tile one = this.tile;
		one.lit = Ease.mix(one.lit, one.on.getAsBoolean() ? 1.0F : 0.0F, Ease.follow(this.passed, 18.0F));
		iconButton(canvas, this.backSpot, "back");
		canvas.text(TITLE, one.title, x + 76.0F, this.top + 38.0F, TEXT);

		float big = this.flipSpot.h - 76.0F;
		canvas.round(x, y, w, big + 76.0F, ROUND, Ease.blend(CARD, OVER, this.flipSpot.glow));
		this.picture(canvas, x, y, w, big);
		canvas.text(ROW, one.shown == null ? this.words.on : one.shown, x + 24.0F, y + big + 38.0F, TEXT);
		Option.toggle(canvas, x + w - 72.0F, y + big + 38.0F, one.lit);

		float at = y + big + 76.0F + Option.GAP;
		for (int i = 0; i < this.page.under.size(); i++) {
			Option option = this.page.under.get(i);
			option.draw(canvas, this.time, this.passed);
			at = option.y + 56.0F + Option.GAP;
		}
		if (one.tip != null) {
			if (this.about == null || this.aboutRoom != w) {
				this.aboutRoom = w;
				this.about = canvas.wrap(TEXT_LINE, one.tip, w - 12.0F);
			}
			// as many lines as there is room for
			int lines = Math.min(this.about.size(), (int)((this.bottom - 20.0F - at) / 28.0F));
			for (int i = 0; i < lines; i++) {
				canvas.text(TEXT_LINE, this.about.get(i), x + 6.0F, at + 22.0F + i * 28.0F, DIM);
			}
		}

		float from = y;
		if (!this.page.tabs.isEmpty()) {
			this.tabs(canvas, x + w + 22.0F, y);
			from = y + 56.0F + Option.GAP;
		}
		canvas.push();
		canvas.window(from - 4.0F, this.bottom, Math.min(4.0F, this.pageRoll.at), Ease.clamp(this.pageRoll.most - this.pageRoll.at, 0.0F, 36.0F));
		List<Option> options = this.page.shown();
		for (int i = 0; i < options.size(); i++) {
			options.get(i).draw(canvas, this.time, this.passed);
		}
		canvas.pop();
		bar(canvas, this.pageRoll, this.panelX + this.panelW - 15.0F, from, this.bottom, this.time);
	}

	/** What the module looks like, or what the game draws of it: round at the top only. */
	void picture(final Canvas canvas, final float x, final float y, final float w, final float big) {
		int back = this.page.held != null ? Page.GAME : this.page.scene != null ? this.page.back.getAsInt() : -1;
		if (back == Page.GAME) {
			this.game.draw(canvas, x, y, w, big, WHITE);
		} else if (back >= 0) {
			canvas.push();
			canvas.clip(x, y, w, big);
			int plain = back == Page.DARK ? 0xFF15171C : 0xFFE9EDF2;
			canvas.round(x, y, w, big + ROUND + 2.0F, ROUND, plain);
			canvas.pop();
		} else {
			if (this.tile.lit < 1.0F) {
				grey(canvas, x, y, w, big);
			}
			this.bigLit.draw(canvas, x, y, w, big, Ease.fade(WHITE, this.tile.lit));
		}
		if (this.page.held != null) {
			this.page.held.draw(canvas, x, y, w, big, this.time, this.passed);
		} else if (this.page.scene == null) {
			canvas.push();
			canvas.clip(x, y, w, big);
			this.tile.preview.write(canvas, this.sprites, x + w / 2.0F, y + big / 2.0F, 2, Ease.blend(PALE, WHITE, this.tile.lit), this.tile.lit);
			this.tile.preview.paint(canvas, this.sprites, x + w / 2.0F, y + big / 2.0F, 2, this.tile.lit);
			canvas.pop();
		} else if (canvas.alpha() > 0.98F) {
			canvas.flush();
			this.page.scene.draw(canvas.pixelX(x), canvas.pixelY(y), canvas.pixelX(x + w), canvas.pixelY(y + big));
		}
	}

	void tabs(final Canvas canvas, final float x, final float y) {
		Page page = this.page;
		Spot on = page.tabs.get(page.at);
		canvas.round(x, y, this.innerX + this.innerW - x, 56.0F, 16.0F, this.side ? BUTTON : CARD);
		page.pill.draw(canvas, x, on, 13.0F, this.passed);
		for (int i = 0; i < page.tabs.size(); i++) {
			Spot one = page.tabs.get(i);
			canvas.centered(i == page.at ? CHIP_ON : CHIP, one.label, one.x + one.w / 2.0F, y + 28.0F, i == page.at ? INK : Ease.blend(MUTED, TEXT, one.glow));
		}
	}

	// ── the pictures ──

	private static void game(final int[] argb, final int width, final int height, final float scale) {
		Held.game(width, height).shrink(argb, width, 0, 0, width, height);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				argb[y * width + x] = argb[y * width + x] & 0xFFFFFF | round(x, y, width, height, ROUND * scale, false);
			}
		}
	}
}
