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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * What {@link GridView} has, on a side of the screen: the list of the modules, those that are on
 * first, and next to it the settings of the chosen one. The game stays in sight, with a frame around
 * the module where the player has it; when the panel would hide it, it goes to the other side.
 */
final class SideView {
	private static final float WIDE = 940.0F;
	private static final float EDGE = 24.0F;
	/** The list, and what is around the card of the settings. */
	private static final float LIST = 386.0F;
	private static final float AROUND = 16.0F;
	private static final float PAD = 28.0F;
	private static final float LINE = 58.0F;
	private static final float HEADING = 42.0F;
	private static final float BUTTONS = 56.0F;

	private static final Type HEAD = View.medium(18.0F, 0.0F);
	private static final Type LABEL = View.medium(20.0F, -0.01F);
	private static final Type LABEL_ON = View.bold(20.0F, -0.015F);
	private static final Type CHIP = View.medium(18.0F, -0.01F);
	private static final Type CHIP_ON = View.bold(18.0F, -0.01F);

	/** The icons of those that have another picture on the grid. */
	private static final Map<String, String> ICONS = new HashMap<>();

	static {
		String[] icons = {
			"fps", "gauge", "keystrokes", "keyboard", "cps", "mouse", "coords", "pin", "ping", "signal", "armor", "shield", "effects", "particles", "minimap", "map",
			"totems", "heart", "music", "music", "combo", "swords", "reach", "reach", "potions", "flask", "saturation", "food", "ram", "memory", "clock", "clock",
			"server", "server", "kills", "sword", "chat", "message", "leaderboard", "list", "autoGG", "message", "crystalOptimizer", "glint", "tntCountdown", "tnt",
			"pillarsTimer", "clock", "networkBars", "signal", "sprint", "sprint", "armorAlert", "shield", "cooldowns", "clock", "session", "trophy", "lyrics", "music", "bossbar", "skull",
		};
		for (int i = 0; i < icons.length; i += 2) {
			ICONS.put(icons[i], icons[i + 1]);
		}
	}

	private final GridView grid;
	/** Those that were on, then those that were off, when the list was made: one that is switched stays where it is. */
	private final List<Tile> on = new ArrayList<>();
	private final List<Tile> off = new ArrayList<>();
	final Panel.Roll roll = new Panel.Roll();
	private final Panel.Pill pill = new Panel.Pill();
	private final Spot presets = new Spot("", null);
	private final Spot feats = new Spot("", null);
	private final Spot move = new Spot("", null);
	private final Spot reset = new Spot("", null);
	private final Spot opens = new Spot("", null);
	/** The module on the screen of the game: a click moves it. */
	private final Spot there = new Spot("", null);
	/** The tab of the list, while the presets or the achievements are next to it. */
	private int tab;
	/** The module that was chosen last. */
	private String chosen = "";

	private final float[] box = new float[5];
	private boolean found;
	/** Where it is looked for: the panel moves only when another one is chosen. */
	private Tile looked;
	private boolean left;
	/** From the right of the screen (0) to the left (1). */
	private float slid;

	// where things are, in this window
	private float x;
	private float y;
	private float h;
	private float listTop;
	private float listBottom;
	private float cardX;
	private float cardW;
	private float from;
	private float pictureY;
	private float pictureH;
	private List<String> title;
	private List<String> about;
	private Tile wrapped;

	SideView(final GridView grid) {
		this.grid = grid;
		this.presets.action = () -> this.turn(grid.slotsTab);
		this.feats.action = () -> this.turn(grid.featsTab);
	}

	// ── what one does ──

	/** Opens on the module that was chosen last. */
	void enter() {
		this.tab = Math.min(this.tab, this.grid.slotsTab - 1);
		this.grid.tab = this.tab;
		this.presets.label = this.grid.tabs.get(this.grid.slotsTab).label;
		this.feats.label = this.grid.tabs.get(this.grid.featsTab).label;
		this.feats.tip = this.feats.label;
		this.move.label = this.grid.words.move;
		this.reset.label = this.grid.words.reset;
		this.there.label = this.grid.words.move;
		this.pill.lost();
		this.looked = null;
		this.filter();
		this.choose();
	}

	private void choose() {
		Tile next = this.grid.tiles.get(0);
		for (Tile one : this.grid.tiles) {
			next = one.id.equals(this.chosen) ? one : next;
		}
		next.row.action.run();
	}

	/** Another tab of the list, or what is next to it. */
	void go(final int tab) {
		if (tab >= this.grid.slotsTab) {
			this.grid.close();
			this.grid.tab = tab;
			this.grid.roll.top();
		} else {
			this.tab = tab;
			this.roll.top();
			this.filter();
			if (this.grid.paged) {
				this.grid.tab = tab;
			}
		}
		this.grid.renew();
	}

	/** The presets or the achievements, and back. */
	private void turn(final int tab) {
		if (this.grid.tab == tab) {
			this.choose();
		} else {
			this.go(tab);
		}
	}

	boolean onList() {
		return this.grid.mouseX >= this.x && this.grid.mouseX < this.cardX;
	}

	void filter() {
		String wanted = GridView.plain(this.grid.search.text).trim();
		this.on.clear();
		this.off.clear();
		// not under this tab: what the others have
		for (int all = 0; all < 2 && this.on.isEmpty() && this.off.isEmpty(); all++) {
			for (Tile one : this.grid.tiles) {
				if ((this.tab == 0 || one.tab == this.tab || all == 1) && one.words.contains(wanted)) {
					(one.on.getAsBoolean() ? this.on : this.off).add(one);
				}
			}
			if (wanted.isEmpty()) {
				break;
			}
		}
		this.roll.aim = Math.min(this.roll.aim, this.roll.most);
	}

	/** The places to click, in the order of the keyboard. */
	void spots(final List<Spot> spots) {
		GridView grid = this.grid;
		if (grid.paged) {
			grid.tab = this.tab;
			this.chosen = grid.tile.id;
		}
		spots.add(grid.search);
		spots.addAll(grid.tabs.subList(0, grid.slotsTab));
		for (Tile one : grid.tiles) {
			one.row.shown = false;
			one.spot.shown = false;
		}
		this.lines(spots, this.on);
		this.lines(spots, this.off);
		spots.add(this.presets);
		spots.add(this.feats);
		spots.add(grid.look);
		spots.add(grid.shut);
		if (!grid.paged) {
			grid.kept(spots);
		} else {
			spots.add(grid.flipSpot);
			for (Option option : grid.page.under) {
				spots.addAll(option.spots);
			}
			spots.addAll(grid.page.tabs);
			for (Option option : grid.page.shown()) {
				spots.addAll(option.spots);
			}
			Tile tile = grid.tile;
			if (tile.move != null) {
				this.move.action = tile.move;
				this.there.action = tile.move;
				this.reset.action = () -> {
					tile.reset.run();
					// its settings are others
					grid.open(tile, tile.make());
				};
				spots.add(this.move);
				spots.add(this.reset);
				spots.add(this.there);
			} else if (tile.opens()) {
				this.opens.label = tile.gear.label;
				this.opens.action = tile.gear.action;
				spots.add(this.opens);
			}
		}
		spots.add(grid.account);
		spots.add(grid.network);
	}

	private void lines(final List<Spot> spots, final List<Tile> tiles) {
		for (Tile one : tiles) {
			spots.add(one.spot);
			spots.add(one.row);
		}
	}

	// ── a frame ──

	void draw(final Canvas canvas, final GridView.Host host, final float time, final float mouseX, final float mouseY) {
		GridView grid = this.grid;
		grid.start(canvas, WIDE, canvas.height(), 0.0F, time, mouseX, mouseY);
		this.find(canvas);
		this.place(canvas);
		grid.hover();
		for (int i = 0; i < grid.tiles.size(); i++) {
			Tile one = grid.tiles.get(i);
			one.lit = Ease.mix(one.lit, one.on.getAsBoolean() ? 1.0F : 0.0F, Ease.follow(grid.passed, 18.0F));
			one.lit = one.lit > 0.995F ? 1.0F : one.lit < 0.005F ? 0.0F : one.lit;
		}
		float in = grid.in();
		canvas.push();
		canvas.fade(in);
		this.frame(canvas);
		this.foot(canvas, host);
		canvas.move((1.0F - in) * (this.left ? -60.0F : 60.0F), 0.0F);
		canvas.round(this.x, this.y, grid.panelW, this.h, 36.0F, grid.blurred ? Look.panel() : Look.clear());
		this.list(canvas);
		canvas.round(this.cardX, this.y + AROUND, this.cardW, this.h - AROUND * 2.0F, 24.0F, View.CARD);
		if (grid.paged) {
			this.settings(canvas);
		} else {
			this.kept(canvas);
		}
		grid.keyboard(canvas);
		canvas.pop();
		grid.tip(canvas);
	}

	/** Where the module is on the screen, and on which side the panel does not hide it. */
	private void find(final Canvas canvas) {
		GridView grid = this.grid;
		Tile tile = grid.paged ? grid.tile : null;
		this.found = tile != null && tile.move != null && grid.hud != null && tile.on.getAsBoolean() && grid.hud.find(tile.id, this.box);
		if (this.found && this.looked != tile) {
			float right = this.hidden(canvas.width() - EDGE - grid.panelW);
			float left = this.hidden(EDGE);
			if ((this.left ? left : right) > this.box[2] * 0.2F) {
				this.left = left < right;
			}
		}
		if (this.found || tile == null || tile.move == null) {
			this.looked = tile;
		}
		float to = this.left ? 1.0F : 0.0F;
		this.slid = Ease.still || grid.in() < 0.05F || Math.abs(this.slid - to) < 0.001F ? to : Ease.mix(this.slid, to, Ease.follow(grid.passed, 13.0F));
	}

	/** How much of its width a panel that starts there hides. */
	private float hidden(final float from) {
		return Math.max(0.0F, Math.min(this.box[0] + this.box[2], from + this.grid.panelW) - Math.max(this.box[0], from));
	}

	private void place(final Canvas canvas) {
		GridView grid = this.grid;
		this.h = canvas.height() - EDGE * 2.0F;
		this.y = EDGE;
		this.x = Math.round(Ease.mix(canvas.width() - EDGE - grid.panelW, EDGE, this.slid));
		this.cardX = this.x + EDGE + LIST + AROUND;
		this.cardW = this.x + grid.panelW - AROUND - this.cardX;
		grid.panelX = this.x;
		grid.panelY = this.y;
		grid.panelH = this.h;
		grid.tipLeft = this.x + 10.0F;
		grid.tipRight = this.x + grid.panelW - 10.0F;

		// the list
		float left = this.x + EDGE;
		grid.search.at(left, this.y + EDGE, LIST, 56.0F);
		float names = 0.0F;
		int count = grid.slotsTab;
		for (int i = 0; i < count; i++) {
			names += canvas.width(CHIP_ON, grid.tabs.get(i).label);
		}
		float pad = Ease.clamp((LIST - names) / count, 8.0F, 34.0F);
		float at = left;
		for (int i = 0; i < count; i++) {
			Spot one = grid.tabs.get(i);
			float wide = canvas.width(CHIP_ON, one.label) + pad;
			one.at(at, grid.search.y + 70.0F, wide, 42.0F);
			at += wide;
		}
		this.listTop = grid.search.y + 122.0F;
		float foot = this.y + this.h - EDGE - 52.0F;
		this.listBottom = foot - 14.0F;
		grid.shut.at(left + LIST - 52.0F, foot, 52.0F, 52.0F);
		grid.look.at(grid.shut.x - 60.0F, foot, 52.0F, 52.0F);
		this.feats.at(grid.look.x - 60.0F, foot, 52.0F, 52.0F);
		this.presets.at(left, foot, this.feats.x - 8.0F - left, 52.0F);
		at = this.lay(this.on, this.listTop - this.roll.at, left);
		at = this.lay(this.off, at, left);
		this.roll.follow(at + this.roll.at - this.listBottom + 8.0F, grid.passed, canvas.scale());

		// next to it
		grid.innerX = this.cardX + PAD;
		grid.innerW = this.cardW - PAD * 2.0F;
		if (grid.paged) {
			this.placeSettings(canvas);
		} else {
			grid.top = this.y + AROUND + 84.0F;
			grid.bottom = this.y + this.h - AROUND - 6.0F;
			grid.columns = 1;
			grid.tileW = grid.innerW;
			grid.placeGrid(canvas);
		}

		// under the game, on the other side
		float footY = canvas.height() - EDGE - 56.0F;
		grid.account.w = 53.0F + 13.0F + canvas.width(GridView.FOOT_NAME, grid.account.label) + 18.0F;
		grid.network.w = 36.0F + canvas.width(GridView.FOOT_NAME, grid.network.label) + 13.0F + canvas.width(GridView.FOOT_TEXT, grid.friends.get()) + 22.0F;
		float footX = this.left ? canvas.width() - EDGE - grid.account.w - grid.network.w : EDGE;
		grid.account.at(footX, footY, grid.account.w, 56.0F);
		grid.network.at(footX + grid.account.w, footY, grid.network.w, 56.0F);
		boolean room = grid.account.w + grid.network.w + EDGE * 3.0F + grid.panelW < canvas.width();
		grid.account.shown = room;
		grid.network.shown = room;
	}

	/** The lines of these modules, under their heading. Returns where the next thing goes. */
	private float lay(final List<Tile> tiles, final float from, final float left) {
		if (tiles.isEmpty()) {
			return from;
		}
		float at = from + HEADING;
		for (int i = 0; i < tiles.size(); i++) {
			Tile one = tiles.get(i);
			if (one.row.focused || one.spot.focused) {
				// the keyboard goes there: the list follows
				float place = at + this.roll.at - this.listTop;
				this.roll.aim = Ease.clamp(this.roll.aim, place + LINE + 20.0F - (this.listBottom - this.listTop), place - HEADING);
			}
			this.put(one.row, left, at, LIST, LINE - 2.0F);
			this.put(one.spot, left + LIST - 70.0F, at, 70.0F, LINE - 2.0F);
			at += LINE;
		}
		return at + 6.0F;
	}

	private void put(final Spot spot, final float x, final float y, final float w, final float h) {
		float high = Ease.clamp(y, this.listTop, this.listBottom);
		spot.shown = true;
		spot.at(x, high, w, Math.max(0.0F, Math.min(y + h, this.listBottom) - high));
	}

	private void placeSettings(final Canvas canvas) {
		GridView grid = this.grid;
		Tile tile = grid.tile;
		Page page = grid.page;
		float left = grid.innerX;
		float w = grid.innerW;
		if (this.wrapped != tile) {
			this.wrapped = tile;
			this.title = canvas.wrap(Panel.TITLE, tile.title, w - 76.0F);
			this.about = tile.tip == null ? new ArrayList<>() : canvas.wrap(Panel.TEXT_LINE, tile.tip, w);
		}
		float top = this.y + AROUND + 30.0F;
		grid.flipSpot.at(left + w - 58.0F, top, 58.0F, 48.0F);
		float at = top + this.title.size() * 42.0F + 14.0F + this.about.size() * 27.0F;
		at += this.about.isEmpty() ? 0.0F : 10.0F;
		boolean picture = page.scene != null || page.held != null;
		this.pictureY = at;
		this.pictureH = picture ? Math.round(w * (page.held != null ? 0.46F : 0.5F)) : 0.0F;
		at += picture ? this.pictureH + 8.0F : 0.0F;
		for (int i = 0; i < page.under.size(); i++) {
			Option option = page.under.get(i);
			option.flat = true;
			at += option.place(canvas, left, at, w, 0.0F);
		}
		if (!page.tabs.isEmpty()) {
			float names = 0.0F;
			for (int i = 0; i < page.tabs.size(); i++) {
				names += canvas.width(Panel.CHIP_ON, page.tabs.get(i).label);
			}
			float pad = (w - 8.0F - names) / page.tabs.size();
			float x = left + 4.0F;
			at += 6.0F;
			for (int i = 0; i < page.tabs.size(); i++) {
				Spot one = page.tabs.get(i);
				float wide = canvas.width(Panel.CHIP_ON, one.label) + pad;
				one.at(x, at + 4.0F, wide, 48.0F);
				x += wide;
			}
			at += 64.0F;
		}
		boolean buttons = tile.move != null || tile.opens();
		float end = this.y + this.h - AROUND - PAD;
		grid.top = at;
		grid.bottom = buttons ? end - BUTTONS - 14.0F : end + 12.0F;
		this.from = at;
		if (tile.move != null) {
			float wide = Panel.buttonW(canvas, "reset", this.reset.label);
			this.reset.at(left + w - wide, end - BUTTONS, wide, BUTTONS);
			this.move.at(left, end - BUTTONS, w - wide - 10.0F, BUTTONS);
			this.move.enabled = this.found;
			this.there.shown = this.found;
			this.there.at(this.box[0], this.box[1], this.box[2], this.box[3]);
		} else if (tile.opens()) {
			this.opens.at(left, end - BUTTONS, w, BUTTONS);
		}

		List<Option> options = page.shown();
		float names = 0.0F;
		for (int i = 0; i < options.size(); i++) {
			names = Math.max(names, Math.min(options.get(i).name(canvas), w * 0.4F));
		}
		float scroll = grid.pageRoll.at;
		at = this.from - scroll;
		for (int i = 0; i < options.size(); i++) {
			Option option = options.get(i);
			option.flat = true;
			float high = option.place(canvas, left, at, w, names);
			for (int k = 0; k < option.spots.size(); k++) {
				Spot spot = option.spots.get(k);
				if (spot.focused) {
					grid.pageRoll.aim = Ease.clamp(grid.pageRoll.aim, at + scroll - this.from + high + 30.0F - (grid.bottom - this.from), at + scroll - this.from);
				}
				grid.put(spot, spot.x, spot.y, spot.w, spot.h, this.from);
			}
			at += high + (option instanceof Option.Buttons ? Option.GAP : 0.0F);
		}
		grid.pageRoll.follow(at + scroll + 6.0F - grid.bottom, grid.passed, canvas.scale());
	}

	// ── over the game ──

	/** Around the module, on the screen of the game: its name and how big it is. */
	private void frame(final Canvas canvas) {
		if (!this.found) {
			return;
		}
		float x = this.box[0] - 4.0F;
		float y = this.box[1] - 4.0F;
		float w = this.box[2] + 8.0F;
		float h = this.box[3] + 8.0F;
		canvas.ring(x, y, w, h, 8.0F, 2.5F, this.there.glow > 0.0F ? View.WHITE : 0xE6FFFFFF);
		for (int i = 0; i < 4; i++) {
			canvas.disc(x + 1.0F + (i % 2) * (w - 2.0F), y + 1.0F + (i / 2) * (h - 2.0F), 8.0F, View.WHITE);
		}
		String name = this.grid.tile.name;
		String scale = Math.round(this.box[4] * 100.0F) + " %";
		float nameW = canvas.width(CHIP_ON, name);
		float wide = nameW + 10.0F + canvas.width(CHIP, scale) + 32.0F;
		// next to it, on the side where there is more room; under or over it when it is as wide as the screen
		float from = this.left ? this.x + this.grid.panelW : 0.0F;
		float to = this.left ? canvas.width() : this.x;
		boolean after = x + w + 14.0F + wide < to;
		boolean before = x - 14.0F - wide > from;
		float at = after ? x + w + 14.0F : before ? x - 14.0F - wide : Ease.clamp(x, from + 10.0F, Math.max(from + 10.0F, to - wide - 10.0F));
		float middle = after || before ? y + Math.min(24.0F, h / 2.0F) : y > 70.0F ? y - 34.0F : y + h + 34.0F;
		middle = Math.max(28.0F, middle);
		canvas.round(at, middle - 23.0F, wide, 46.0F, 15.0F, View.BLACK);
		canvas.text(CHIP_ON, name, at + 16.0F, middle, View.TEXT);
		canvas.text(CHIP, scale, at + 26.0F + nameW, middle, View.MUTED);
	}

	private void foot(final Canvas canvas, final GridView.Host host) {
		GridView grid = this.grid;
		if (!grid.account.shown) {
			return;
		}
		float x = grid.account.x;
		float y = grid.account.y;
		float middle = y + 28.0F;
		canvas.round(x, y, grid.account.w + grid.network.w, 56.0F, 18.0F, View.BLACK);
		canvas.text(GridView.FOOT_NAME, grid.account.label, x + 60.0F, middle, Ease.blend(View.TEXT, View.WHITE, grid.account.glow));
		x = grid.network.x + 13.0F;
		canvas.disc(x, middle, 5.0F, grid.online.getAsBoolean() ? View.OK : View.DIM);
		x += 17.0F;
		canvas.text(GridView.FOOT_NAME, grid.network.label, x, middle, View.TEXT);
		canvas.text(GridView.FOOT_TEXT, grid.friends.get(), x + canvas.width(GridView.FOOT_NAME, grid.network.label) + 13.0F, middle, Ease.blend(View.MUTED, View.TEXT, grid.network.glow));
		if (canvas.alpha() > 0.9F) {
			canvas.flush();
			host.face(canvas.pixelX(grid.account.x + 10.0F), canvas.pixelY(y + 10.0F), 36.0F * canvas.pixels());
			canvas.around(grid.account.x + 10.0F, y + 10.0F, 36.0F, 36.0F, 9.0F, View.BLACK);
		}
	}

	// ── the list ──

	private void list(final Canvas canvas) {
		GridView grid = this.grid;
		Field search = grid.search;
		canvas.round(search.x, search.y, search.w, 56.0F, 16.0F, Ease.blend(View.CARD, View.CARD_OVER, search.writing ? 1.0F : search.glow));
		canvas.icon("search", search.x + 29.0F, search.y + 28.0F, 21.0F, 2.0F, View.DIM);
		search.draw(canvas, GridView.SEARCH, search.x + 52.0F, search.y + 28.0F, search.w - 68.0F, grid.words.search, grid.time);
		Spot chosen = grid.tabs.get(this.tab);
		this.pill.draw(canvas, this.x, chosen, 13.0F, grid.passed);
		for (int i = 0; i < grid.slotsTab; i++) {
			Spot one = grid.tabs.get(i);
			boolean on = i == this.tab;
			canvas.centered(on ? CHIP_ON : CHIP, one.label, one.x + one.w / 2.0F, one.y + 21.0F,
				Ease.blend(Ease.blend(View.MUTED, View.TEXT, one.glow), View.INK, on ? this.pill.under(this.x, one) : 0.0F));
		}

		canvas.push();
		canvas.window(this.listTop, this.listBottom, Math.min(10.0F, this.roll.at), Ease.clamp(this.roll.most - this.roll.at, 0.0F, 40.0F));
		float at = this.lines(canvas, this.on, grid.words.lit, this.listTop - this.roll.at);
		this.lines(canvas, this.off, grid.words.unlit, at);
		canvas.pop();
		if (this.on.isEmpty() && this.off.isEmpty()) {
			canvas.centered(LABEL, grid.words.nothing, this.x + EDGE + LIST / 2.0F, this.listTop + 80.0F, View.MUTED);
		}
		Panel.bar(canvas, this.roll, this.x + EDGE + LIST + 11.0F, this.listTop, this.listBottom, grid.time);

		boolean slots = grid.onSlots();
		Spot spot = this.presets;
		canvas.round(spot.x, spot.y, spot.w, spot.h, 16.0F, slots ? View.WHITE : Ease.blend(View.BUTTON, View.BUTTON_OVER, spot.glow));
		int color = slots ? View.INK : View.TEXT;
		canvas.icon("save", spot.x + 28.0F, spot.y + 26.0F, 21.0F, 2.0F, color);
		canvas.text(LABEL_ON, canvas.cut(LABEL_ON, spot.label, spot.w - 64.0F), spot.x + 49.0F, spot.y + 26.0F, color);
		button(canvas, this.feats, "trophy", grid.onFeats());
		button(canvas, grid.look, "gear", grid.paged && grid.tile.id.equals("look"));
		button(canvas, grid.shut, "close", false);
	}

	private static void button(final Canvas canvas, final Spot spot, final String icon, final boolean on) {
		canvas.round(spot.x, spot.y, spot.w, spot.h, 16.0F, on ? View.WHITE : Ease.blend(View.BUTTON, View.BUTTON_OVER, spot.glow));
		canvas.icon(icon, spot.x + spot.w / 2.0F, spot.y + spot.h / 2.0F, 22.0F, 2.0F, on ? View.INK : View.TEXT);
	}

	private float lines(final Canvas canvas, final List<Tile> tiles, final String heading, final float from) {
		if (tiles.isEmpty()) {
			return from;
		}
		float left = this.x + EDGE;
		canvas.text(HEAD, heading, left + 14.0F, from + 20.0F, View.DIM);
		for (int i = 0; i < tiles.size(); i++) {
			float y = from + HEADING + i * LINE;
			if (y + LINE < this.listTop || y > this.listBottom) {
				continue;
			}
			Tile one = tiles.get(i);
			boolean on = this.grid.paged && one == this.grid.tile;
			float glow = Math.max(one.row.glow, one.spot.glow);
			if (on) {
				canvas.round(left, y, LIST, LINE - 2.0F, 16.0F, Look.top(), Look.bottom());
			} else if (glow > 0.01F) {
				canvas.round(left, y, LIST, LINE - 2.0F, 16.0F, Ease.fade(View.BUTTON, glow));
			}
			float middle = y + (LINE - 2.0F) / 2.0F;
			int color = on ? View.WHITE : Ease.blend(View.MUTED, View.TEXT, Math.max(one.lit, glow));
			String icon = ICONS.get(one.id);
			canvas.icon(icon != null ? icon : one.preview.icon != null ? one.preview.icon : "mods", left + 25.0F, middle, 21.0F, 2.0F, color);
			canvas.text(on ? LABEL_ON : LABEL, one.name, left + 50.0F, middle, color);
			Option.toggle(canvas, left + LIST - 60.0F, middle, one.lit);
		}
		return from + HEADING + tiles.size() * LINE + 6.0F;
	}

	// ── next to it ──

	private void settings(final Canvas canvas) {
		GridView grid = this.grid;
		Tile tile = grid.tile;
		Page page = grid.page;
		float left = grid.innerX;
		float w = grid.innerW;
		float at = this.y + AROUND + 30.0F;
		for (int i = 0; i < this.title.size(); i++) {
			canvas.text(Panel.TITLE, this.title.get(i), left, at + 24.0F + i * 42.0F, View.TEXT);
		}
		Option.toggle(canvas, left + w - 48.0F, at + 24.0F, tile.lit);
		at += this.title.size() * 42.0F + 14.0F;
		for (int i = 0; i < this.about.size(); i++) {
			canvas.text(Panel.TEXT_LINE, this.about.get(i), left, at + 13.0F + i * 27.0F, View.MUTED);
		}
		if (this.pictureH > 0.0F) {
			grid.picture(canvas, left, this.pictureY, w, this.pictureH);
			canvas.around(left, this.pictureY, w, this.pictureH, Panel.ROUND, View.CARD);
		}
		for (int i = 0; i < page.under.size(); i++) {
			page.under.get(i).draw(canvas, grid.time, grid.passed);
		}
		if (!page.tabs.isEmpty()) {
			grid.tabs(canvas, left, page.tabs.get(0).y - 4.0F);
		}
		canvas.push();
		canvas.window(this.from - 4.0F, grid.bottom, Math.min(4.0F, grid.pageRoll.at), Ease.clamp(grid.pageRoll.most - grid.pageRoll.at, 0.0F, 30.0F));
		List<Option> options = page.shown();
		for (int i = 0; i < options.size(); i++) {
			options.get(i).draw(canvas, grid.time, grid.passed);
		}
		canvas.pop();
		Panel.bar(canvas, grid.pageRoll, this.cardX + this.cardW - 9.0F, this.from, grid.bottom, grid.time);
		if (tile.move != null) {
			Panel.button(canvas, this.move, "place", this.move.label, true);
			Panel.button(canvas, this.reset, "reset", this.reset.label, false);
		} else if (tile.opens()) {
			Panel.button(canvas, this.opens, "gear", this.opens.label, true);
		}
	}

	/** The presets, or the achievements. */
	private void kept(final Canvas canvas) {
		GridView grid = this.grid;
		float middle = this.y + AROUND + 48.0F;
		canvas.text(Panel.TITLE, grid.tabs.get(grid.tab).label, grid.innerX, middle, View.TEXT);
		if (grid.onFeats()) {
			canvas.ending(CHIP_ON, grid.feats.get(grid.family).count, grid.innerX + grid.innerW, middle, View.MUTED);
		}
		grid.grid(canvas);
	}
}
