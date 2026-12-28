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
import online.mistylauncher.client.draw.Type;

/**
 * The classic main menu: laid out as the game's own (the logo, the buttons that play one under the
 * other, then the options and the way out between two small ones), over Mistly's night
 * {@link Landscape}, with the white button of the other menu ({@link MenuView}), which goes from one to
 * the next. What is Mistly's own is in the top corners. A button of each menu leads to the other.
 */
public final class ClassicView extends View {
	/** How a button of the middle is placed: alone on its line, one of two halves, or small at the ends of the last line. */
	private static final int WHOLE = 0;
	private static final int HALF = 1;
	private static final int END = 2;

	private static final class Button extends Spot {
		final int kind;
		/** Null: its name is written. */
		final String icon;

		Button(final int kind, final String icon, final String label, final Runnable action) {
			super(label, action);
			this.kind = kind;
			this.icon = icon;
			this.tip = icon == null ? null : label;
		}
	}

	private static final Type NAME = bold(46.0F, -0.04F);
	private static final Type BUTTON_TEXT = bold(25.0F, -0.02F);
	private static final Type CHIP = bold(20.0F, -0.015F);
	private static final Type FOOT = regular(18.0F, 0.0F);

	/** A button: one sees the landscape go by through it. */
	private static final int GLASS = 0xA8000000;
	private static final int CHIP_BACK = 0xF2000000;
	private static final int CHIP_OVER = 0xF22A2A30;
	private static final int OFF = 0xFF5E6470;
	/** What is written on the landscape itself. */
	private static final int PALE = 0xFFA9B8DC;

	private static final float SIDE = 40.0F;
	private static final float SMALL = 54.0F;
	private static final float APART = 10.0F;
	private static final float WIDE = 560.0F;
	private static final float HIGH = 64.0F;
	private static final float ROUND = 20.0F;
	/** Between the buttons that play and the last line. */
	private static final float BREAK = 18.0F;
	/** The middle of the small buttons at the top. */
	public static final float TOP_MIDDLE = SIDE + SMALL / 2.0F;
	/** The logo, next to the one of the loading. */
	private static final float LOGO = 0.36F;

	private final LoadingView loading;
	private final Landscape landscape = new Landscape();
	private final List<Button> buttons = new ArrayList<>();
	private final List<Button> corner = new ArrayList<>();

	private Spot network;
	private Spot player;
	private Spot wardrobe;
	private Spot account;
	private Spot copyright;
	private String versions = "";
	private String warning;
	private Supplier<String> friends = () -> "";
	private BooleanSupplier online = () -> false;
	private BooleanSupplier unread = () -> false;
	private boolean accounts;

	/** How fast the landscape goes by, 0 to 1: the game has an option for its own panorama. */
	public float speed = 1.0F;
	/** How long it has gone by at full speed, and when it was last drawn. */
	private float gone;
	private float seen;
	/** When it opened. */
	private float opened = -100.0F;
	/** The logo of the loading goes to its place. */
	private boolean landing;
	private float logoY;
	private float logo;
	private float nameY;
	/** The button the mouse or the keyboard was last on. */
	private int chosen;
	/** The white one, on its way to it: from the first button's corner; no width, it is not there yet. */
	private float whiteX;
	private float whiteY;
	private float whiteW;

	public ClassicView(final LoadingView loading) {
		this.loading = loading;
	}

	// ── what is on it ──

	public void clear() {
		this.spots.clear();
		this.buttons.clear();
		this.corner.clear();
	}

	/** The next button of the middle, alone on its line; {@code why}: it is off, and why. */
	public Spot button(final String name, final String why, final Runnable action) {
		Button button = this.put(this.buttons, new Button(WHOLE, null, name, action));
		button.enabled = why == null;
		button.tip = why;
		return button;
	}

	/** The next half of a line. */
	public Spot half(final String name, final Runnable action) {
		return this.put(this.buttons, new Button(HALF, null, name, action));
	}

	/** One of the two small buttons at the ends of the last line: the first is on the left. */
	public Spot end(final String icon, final String name, final Runnable action) {
		return this.put(this.buttons, new Button(END, icon, name, action));
	}

	/** The next small button of the top right corner, from the left. */
	public Spot corner(final String icon, final String name, final Runnable action) {
		return this.put(this.corner, new Button(END, icon, name, action));
	}

	private Button put(final List<Button> where, final Button button) {
		where.add(button);
		return this.add(button);
	}

	/** In the top left corner: you ({@code accounts}: the click opens the list of accounts), your wardrobe, then your Mist ID. */
	public void you(final String name, final boolean accounts, final Runnable player, final String wardrobe, final Runnable openWardrobe, final Runnable account) {
		this.accounts = accounts;
		this.player = this.add(new Spot(name, player));
		this.wardrobe = this.add(new Spot(wardrobe, openWardrobe));
		this.wardrobe.tip = wardrobe;
		this.account = this.add(new Spot("Mist ID", account));
		this.account.tip = this.account.label;
	}

	/** Next to the top right corner; {@code friends}: how many are there, after a green light while {@code online}. */
	public void network(final Supplier<String> friends, final BooleanSupplier online, final BooleanSupplier unread, final Runnable network) {
		this.friends = friends;
		this.online = online;
		this.unread = unread;
		this.network = this.add(new Spot("Mistly Network", network));
		this.network.tip = this.network.label;
	}

	/** {@code credits}: what the copyright line opens, null: nothing; {@code warning}: in red above the versions, null: none. */
	public void foot(final String versions, final String copyright, final Runnable credits, final String warning) {
		this.versions = versions;
		this.copyright = this.add(new Spot(copyright, credits));
		this.copyright.enabled = credits != null;
		this.warning = warning;
	}

	// ── its arrival ──

	/** Opens it with the logo of the loading going to its place. */
	public void land(final float time) {
		this.opened = Ease.still ? time - 10.0F : time;
		this.landing = !Ease.still;
	}

	/** Opens it on its own: back from a world, or from the other menu. */
	public void enter(final float time) {
		if (time - this.opened > 2.0F) {
			this.opened = Ease.still ? time - 10.0F : time;
			this.landing = false;
		}
	}

	/** Where the top left corner ends. */
	public float cornerRight() {
		return this.account.x + this.account.w;
	}

	// ── a frame ──

	/** The landscape alone, for what the game shows over it; the same one goes on in the menu. */
	public void behind(final Canvas canvas, final float time) {
		this.gone += Ease.still ? 0.0F : (time - this.seen) * this.speed;
		this.seen = time;
		this.landscape.draw(canvas, this.gone);
	}

	/** Draws it. The mouse is in units; under 0, it is not for the menu (something is open over it). */
	public void draw(final Canvas canvas, final MenuView.Host host, final float time, final float mouseX, final float mouseY) {
		this.frame(time, mouseX, mouseY);
		float since = time - this.opened;
		float width = canvas.width();
		float height = canvas.height();
		this.place(canvas);
		this.behind(canvas, time);
		float night = 1.0F - Ease.smooth((since - (this.landing ? 0.1F : 0.0F)) / (this.landing ? 0.9F : 0.45F));
		if (night > 0.0F) {
			canvas.rect(0.0F, 0.0F, width, height, Ease.fade(BLACK, night));
		}
		this.hover();
		float middle = width / 2.0F;
		if (this.landing && since < 0.5F) {
			this.loading.surroundings(canvas, 1.0F - since / 0.5F, 1.0F - since / 0.25F);
		}
		// the same logo all along: the loading leaves it in the middle of the window
		float way = this.landing ? Ease.smooth(since / 0.62F) : 1.0F;
		canvas.push();
		canvas.fade(this.landing ? 1.0F : since / 0.35F);
		Clouds.get().logo(canvas, middle, Ease.mix(LoadingView.logoY(canvas), this.logoY, way), Ease.mix(LoadingView.LOGO_SCALE, this.logo, way), 1.0F, time);
		canvas.pop();
		float from = since - (this.landing ? 0.45F : 0.05F);
		float in = Ease.out(from / 0.6F);
		if (in <= 0.0F) {
			return;
		}
		canvas.push();
		canvas.fade(in);
		canvas.centered(NAME, "Mistly Client", middle, this.nameY, TEXT);
		this.stack(canvas, from);
		for (int i = 0; i < this.corner.size(); i++) {
			Button button = this.corner.get(i);
			chip(canvas, button);
			canvas.icon(button.icon, button.x + SMALL / 2.0F, button.y + SMALL / 2.0F, 25.0F, 2.0F, TEXT);
		}
		this.edges(canvas);
		this.pictures(canvas, host);
		canvas.pop();
		this.tip(canvas);
	}

	/** The buttons of the middle: the white one is under the last the mouse was on, and what it covers turns black. */
	private void stack(final Canvas canvas, final float from) {
		Button first = this.buttons.get(0);
		for (int i = 0; i < this.buttons.size(); i++) {
			this.chosen = this.buttons.get(i).over ? i : this.chosen;
		}
		if (this.chosen >= this.buttons.size() || !this.buttons.get(this.chosen).enabled) {
			this.chosen = 0;
		}
		Button on = this.buttons.get(this.chosen);
		float part = this.whiteW == 0.0F ? 1.0F : Ease.follow(this.passed, 22.0F);
		this.whiteX = Ease.mix(this.whiteX, on.x - first.x, part);
		this.whiteY = Ease.mix(this.whiteY, on.y - first.y, part);
		this.whiteW = Ease.mix(this.whiteW, on.w, part);
		for (int i = 0; i < this.buttons.size(); i++) {
			Button button = this.buttons.get(i);
			canvas.push();
			canvas.move(0.0F, rise(button.y - first.y, from));
			canvas.round(button.x, button.y, button.w, button.h, ROUND, GLASS);
			canvas.pop();
		}
		canvas.push();
		canvas.move(this.whiteX, this.whiteY + rise(this.whiteY, from));
		canvas.round(first.x, first.y, this.whiteW, HIGH, ROUND, WHITE);
		canvas.pop();
		for (int i = 0; i < this.buttons.size(); i++) {
			Button button = this.buttons.get(i);
			float across = Math.min(first.x + this.whiteX + this.whiteW, button.x + button.w) - Math.max(first.x + this.whiteX, button.x);
			float down = HIGH - Math.abs(first.y + this.whiteY - button.y);
			int color = Ease.blend(button.enabled ? TEXT : OFF, INK, Ease.clamp(across / button.w) * Ease.clamp(down / HIGH));
			canvas.push();
			canvas.move(0.0F, rise(button.y - first.y, from));
			if (button.icon == null) {
				canvas.centered(BUTTON_TEXT, button.label, button.x + button.w / 2.0F, button.y + HIGH / 2.0F, color);
			} else {
				canvas.icon(button.icon, button.x + HIGH / 2.0F, button.y + HIGH / 2.0F, 28.0F, 2.0F, color);
			}
			canvas.pop();
		}
	}

	/** How far under its place a line still is, {@code from} seconds after the first one started: they come one after the other. */
	private static float rise(final float under, final float from) {
		return (1.0F - Ease.out((from - under * 0.0005F) / 0.55F)) * 26.0F;
	}

	/** Behind what is in the corners. */
	private static void chip(final Canvas canvas, final Spot spot) {
		canvas.round(spot.x, spot.y, spot.w, spot.h, 17.0F, Ease.blend(CHIP_BACK, CHIP_OVER, spot.glow));
	}

	/** Where everything is, in a window of this size. */
	private void place(final Canvas canvas) {
		float width = canvas.width();
		float height = canvas.height();
		int lines = 0;
		int halves = 0;
		for (int i = 0; i < this.buttons.size(); i++) {
			int kind = this.buttons.get(i).kind;
			halves += kind == HALF ? 1 : 0;
			lines += kind == WHOLE || kind == HALF && (halves & 1) == 1 ? 1 : 0;
		}
		float stack = lines * (HIGH + APART) - APART + BREAK;
		// a low window: a smaller logo, for the buttons to keep their size
		float size = Ease.clamp((height - stack - 210.0F) / 300.0F, 0.45F, 1.0F);
		this.logo = LOGO * size;
		float above = 268.0F * size;
		float top = Math.round((height - stack - above) * 0.46F + above);
		this.logoY = top - 172.0F * size;
		this.nameY = top - 60.0F * size;
		float x = Math.round((width - WIDE) / 2.0F);
		int line = -1;
		int half = 0;
		boolean left = true;
		for (int i = 0; i < this.buttons.size(); i++) {
			Button button = this.buttons.get(i);
			if (button.kind == END) {
				float y = top + (lines - 1) * (HIGH + APART) + BREAK;
				button.at(left ? x - APART - HIGH : x + WIDE + APART, y, HIGH, HIGH);
				left = false;
				continue;
			}
			boolean second = button.kind == HALF && (half++ & 1) == 1;
			line += second ? 0 : 1;
			float y = top + line * (HIGH + APART) + (line == lines - 1 ? BREAK : 0.0F);
			float w = button.kind == WHOLE ? WIDE : (WIDE - APART) / 2.0F;
			button.at(second ? x + WIDE - w : x, y, w, HIGH);
		}
		this.landscape.calm(x, this.nameY - 30.0F, x + WIDE, top + stack);
		for (int i = 0; i < this.corner.size(); i++) {
			this.corner.get(i).at(width - SIDE - (this.corner.size() - i) * (SMALL + APART) + APART, SIDE, SMALL, SMALL);
		}
		this.player.at(SIDE, SIDE, 12.0F + 30.0F + 12.0F + canvas.width(CHIP, this.player.label) + (this.accounts ? 46.0F : 18.0F), SMALL);
		this.wardrobe.at(this.player.x + this.player.w + APART, SIDE, SMALL, SMALL);
		this.account.at(this.wardrobe.x + SMALL + APART, SIDE, SMALL, SMALL);
		float networkW = 42.0F + canvas.width(CHIP, this.friends.get()) + 60.0F;
		this.network.at(this.corner.get(0).x - APART - networkW, SIDE, networkW, SMALL);
		float copyrightW = canvas.width(FOOT, this.copyright.label);
		this.copyright.at(width - SIDE - copyrightW, height - 48.0F - 11.5F, copyrightW, 23.0F);
	}

	/** You, Mistly Network, the versions and the copyright. */
	private void edges(final Canvas canvas) {
		chip(canvas, this.player);
		float middle = SIDE + SMALL / 2.0F;
		canvas.text(CHIP, this.player.label, this.player.x + 54.0F, middle, TEXT);
		if (this.accounts) {
			canvas.icon("accounts", this.player.x + this.player.w - 26.0F, middle, 20.0F, 2.0F, MUTED);
		}
		chip(canvas, this.wardrobe);
		canvas.icon("wardrobe", this.wardrobe.x + SMALL / 2.0F, middle, 25.0F, 2.0F, TEXT);
		chip(canvas, this.account);
		Spot card = this.network;
		chip(canvas, card);
		canvas.disc(card.x + 25.0F, middle, 5.0F, this.online.getAsBoolean() ? OK : DIM);
		canvas.text(CHIP, this.friends.get(), card.x + 42.0F, middle, TEXT);
		canvas.icon("message", card.x + card.w - 32.0F, middle, 24.0F, 2.0F, TEXT);
		if (this.unread.getAsBoolean()) {
			canvas.disc(card.x + card.w - 23.0F, middle - 9.0F, 7.0F, ALERT);
		}
		float foot = this.copyright.y + 11.5F;
		canvas.text(FOOT, this.versions, SIDE, foot, PALE);
		canvas.text(FOOT, this.copyright.label, this.copyright.x, foot, Ease.blend(PALE, WHITE, this.copyright.glow));
		if (this.warning != null) {
			canvas.disc(SIDE + 5.0F, foot - 32.0F, 5.0F, ALERT);
			canvas.text(FOOT, this.warning, SIDE + 20.0F, foot - 32.0F, ALERT);
		}
	}

	private void pictures(final Canvas canvas, final MenuView.Host host) {
		canvas.brand(this.account.x + (SMALL - 28.0F) / 2.0F, SIDE + (SMALL - 28.0F) / 2.0F, 28, 1.0F);
		if (canvas.alpha() > 0.9F) {
			canvas.flush();
			host.face(canvas.pixelX(this.player.x + 12.0F), canvas.pixelY(SIDE + SMALL / 2.0F - 15.0F), 30.0F * canvas.pixels());
		}
	}
}
