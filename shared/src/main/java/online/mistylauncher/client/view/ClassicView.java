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

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Clouds;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/**
 * The classic main menu, for those who want it plain: the logo and the buttons that play in the middle
 * of the game's own {@link Panorama}, the rest in small buttons along the edges. A button of each menu
 * goes to the other ({@link MenuView}).
 */
public final class ClassicView extends View {
	/** A button that is an icon alone. */
	private static final class Small extends Spot {
		final String icon;

		Small(final String icon, final String label, final Runnable action) {
			super(label, action);
			this.icon = icon;
			this.tip = label;
		}
	}

	private static final Type NAME = bold(38.0F, -0.035F);
	private static final Type BUTTON_TEXT = medium(22.0F, -0.01F);
	private static final Type CHIP = medium(20.0F, -0.01F);
	private static final Type CARD_NAME = bold(20.0F, -0.02F);
	private static final Type CARD_TEXT = regular(18.0F, 0.0F);
	private static final Type FOOT = regular(18.0F, 0.0F);

	/** The buttons: one sees the panorama through them. */
	private static final int GLASS = 0x1CFFFFFF;
	private static final int GLASS_OVER = 0x4DFFFFFF;
	private static final int EDGE = 0x33FFFFFF;
	private static final int EDGE_OVER = 0x99FFFFFF;
	/** The writings on the panorama itself. */
	private static final int PALE = 0x99FFFFFF;

	private static final float SIDE = 40.0F;
	private static final float SMALL = 54.0F;
	private static final float APART = 10.0F;
	private static final float BUTTON_WIDE = 440.0F;
	private static final float BUTTON_HIGH = 54.0F;
	private static final float LOGO = 148.0F;
	/** The logo of the loading, as wide as this one. */
	private static final float BRICKS = 0.2F;
	/** The middle of the small buttons at the top. */
	public static final float TOP_MIDDLE = SIDE + SMALL / 2.0F;

	private final LoadingView loading;
	private int buttons;
	/** The small ones: those of the bottom, then those of the top right corner. */
	private int row;
	private int corner;

	private Spot network;
	private Spot player;
	private Spot account;
	private Spot copyright;
	private String versions = "";
	private String warning;
	private Supplier<String> friends = () -> "";
	private BooleanSupplier online = () -> false;
	private BooleanSupplier unread = () -> false;
	private boolean accounts;

	/** When it opened. */
	private float opened = -100.0F;
	/** The logo of the loading goes to its place. */
	private boolean landing;
	private float logoY;

	public ClassicView(final LoadingView loading) {
		this.loading = loading;
	}

	// ── what is on it ──

	public void clear() {
		this.spots.clear();
		this.buttons = 0;
		this.row = 0;
		this.corner = 0;
	}

	/** The next button of the middle (before anything else is added); {@code why}: it is off, and why. */
	public Spot button(final String name, final String why, final Runnable action) {
		Spot button = this.add(new Spot(name, action));
		button.enabled = why == null;
		button.tip = why;
		this.buttons++;
		return button;
	}

	/** The next small button of the bottom (after those of the middle). */
	public Spot small(final String icon, final String label, final Runnable action) {
		this.row++;
		return this.add(new Small(icon, label, action));
	}

	/** The next small button of the top right corner (after those of the bottom). */
	public Spot corner(final String icon, final String label, final Runnable action) {
		this.corner++;
		return this.add(new Small(icon, label, action));
	}

	/** In the top left corner: you ({@code accounts}: the click opens the list of accounts), then your Mist ID. */
	public void you(final String name, final boolean accounts, final Runnable player, final Runnable account) {
		this.accounts = accounts;
		this.player = this.add(new Spot(name, player));
		this.account = this.add(new Spot("Mist ID", account));
		this.account.tip = this.account.label;
	}

	/** {@code friends} is the line under Mistly Network, next to a green dot while {@code online}. */
	public void network(final Supplier<String> friends, final BooleanSupplier online, final BooleanSupplier unread, final Runnable network) {
		this.friends = friends;
		this.online = online;
		this.unread = unread;
		this.network = this.add(new Spot("Mistly Network", network));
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
		this.opened = time;
		this.landing = true;
	}

	/** Opens it on its own: back from a world, or from the other menu. */
	public void enter(final float time) {
		if (time - this.opened > 2.0F) {
			this.opened = time;
			this.landing = false;
		}
	}

	/** Where the top left corner ends. */
	public float cornerRight() {
		return this.account.x + this.account.w;
	}

	// ── a frame ──

	/** Draws it. The mouse is in units; under 0, it is not for the menu (something is open over it). */
	public void draw(final Canvas canvas, final Panorama panorama, final MenuView.Host host, final float time, final float mouseX, final float mouseY) {
		this.frame(time, mouseX, mouseY);
		float since = time - this.opened;
		float width = canvas.width();
		float height = canvas.height();
		panorama.draw(canvas, time, host.ready());
		// darker where one reads
		canvas.gradient(0.0F, 0.0F, width, 240.0F, 0x59000000, 0x00000000);
		canvas.gradient(0.0F, height - 300.0F, width, 300.0F, 0x00000000, 0x8C000000);
		float night = 1.0F - Ease.smooth((since - (this.landing ? 0.1F : 0.0F)) / (this.landing ? 0.9F : 0.45F));
		if (night > 0.0F) {
			canvas.rect(0.0F, 0.0F, width, height, Ease.fade(BLACK, night));
		}
		this.place(canvas);
		this.hover();
		float middle = width / 2.0F;
		if (this.landing && since < 0.9F) {
			this.loading.surroundings(canvas, 1.0F - since / 0.5F, 1.0F - since / 0.25F);
			float way = Ease.smooth(since / 0.62F);
			canvas.push();
			canvas.fade(1.0F - (since - 0.5F) / 0.3F);
			Clouds.get().logo(canvas, middle, Ease.mix(LoadingView.logoY(canvas), this.logoY, way), Ease.mix(LoadingView.LOGO_SCALE, BRICKS, way), 1.0F, time);
			canvas.pop();
		}
		float logo = this.landing ? (since - 0.45F) / 0.35F : since / 0.4F;
		float in = Ease.out((since - (this.landing ? 0.55F : 0.05F)) / 0.6F);
		canvas.icon("mistly", middle, this.logoY, LOGO, 1.5F, Ease.fade(WHITE, Ease.smooth(logo)));
		if (in <= 0.0F) {
			return;
		}
		canvas.push();
		canvas.fade(in);
		canvas.push();
		canvas.move(0.0F, (1.0F - in) * 18.0F);
		canvas.centered(NAME, "Mistly Client", middle, this.logoY + 100.0F, TEXT);
		for (int i = 0; i < this.buttons; i++) {
			Spot button = this.spots.get(i);
			glass(canvas, button, 15.0F);
			canvas.centered(BUTTON_TEXT, button.label, middle, button.y + button.h / 2.0F, button.enabled ? TEXT : PALE);
		}
		canvas.pop();
		for (int i = this.buttons; i < this.buttons + this.row + this.corner; i++) {
			Small small = (Small)this.spots.get(i);
			glass(canvas, small, 15.0F);
			canvas.icon(small.icon, small.x + SMALL / 2.0F, small.y + SMALL / 2.0F, 25.0F, 2.0F, TEXT);
		}
		this.edges(canvas);
		this.pictures(canvas, host);
		canvas.pop();
		this.tip(canvas);
	}

	private static void glass(final Canvas canvas, final Spot spot, final float radius) {
		canvas.round(spot.x, spot.y, spot.w, spot.h, radius, Ease.blend(GLASS, GLASS_OVER, spot.glow));
		canvas.ring(spot.x, spot.y, spot.w, spot.h, radius, 1.0F, Ease.blend(EDGE, EDGE_OVER, spot.glow));
	}

	/** Where everything is, in a window of this size. */
	private void place(final Canvas canvas) {
		float width = canvas.width();
		float height = canvas.height();
		float under = this.buttons * (BUTTON_HIGH + 12.0F) - 12.0F;
		// the logo, the name and the buttons together, a little above the middle
		this.logoY = Math.round(height * 0.45F - (102.0F + under) / 2.0F);
		for (int i = 0; i < this.buttons; i++) {
			this.spots.get(i).at(Math.round((width - BUTTON_WIDE) / 2.0F), this.logoY + 150.0F + i * (BUTTON_HIGH + 12.0F), BUTTON_WIDE, BUTTON_HIGH);
		}
		float foot = height - 48.0F;
		float copyrightW = canvas.width(FOOT, this.copyright.label);
		this.copyright.at(width - SIDE - copyrightW, foot - 11.5F, copyrightW, 23.0F);
		float rowW = this.row * (SMALL + APART) - APART;
		float rowX = Math.round((width - rowW) / 2.0F);
		// on a narrow window, over the lines of the bottom
		float said = Math.max(canvas.width(FOOT, this.versions), this.warning == null ? 0.0F : 20.0F + canvas.width(CARD_TEXT, this.warning));
		boolean narrow = this.copyright.x < rowX + rowW + 20.0F || SIDE + said > rowX - 20.0F;
		float rowY = height - SIDE - SMALL - (!narrow ? 0.0F : this.warning == null ? 34.0F : 66.0F);
		int at = this.buttons;
		for (int i = 0; i < this.row; i++) {
			this.spots.get(at++).at(rowX + i * (SMALL + APART), rowY, SMALL, SMALL);
		}
		for (int i = 0; i < this.corner; i++) {
			this.spots.get(at++).at(width - SIDE - (this.corner - i) * (SMALL + APART) + APART, SIDE, SMALL, SMALL);
		}
		this.player.at(SIDE, SIDE, 12.0F + 30.0F + 12.0F + canvas.width(CHIP, this.player.label) + (this.accounts ? 46.0F : 18.0F), SMALL);
		this.account.at(this.player.x + this.player.w + APART, SIDE, SMALL, SMALL);
		float cardW = 72.0F + Math.max(canvas.width(CARD_NAME, this.network.label), 18.0F + canvas.width(CARD_TEXT, this.friends.get())) + 66.0F;
		float cardX = width - SIDE - cardW;
		float cardY = foot - 30.0F - 76.0F;
		this.network.at(cardX, cardX < rowX + rowW + 20.0F ? Math.min(cardY, rowY - 12.0F - 76.0F) : cardY, cardW, 76.0F);
	}

	/** You, Mistly Network, the versions and the copyright. */
	private void edges(final Canvas canvas) {
		glass(canvas, this.player, 15.0F);
		canvas.text(CHIP, this.player.label, this.player.x + 54.0F, TOP_MIDDLE, TEXT);
		if (this.accounts) {
			canvas.icon("accounts", this.player.x + this.player.w - 26.0F, TOP_MIDDLE, 20.0F, 2.0F, PALE);
		}
		glass(canvas, this.account, 15.0F);
		Spot card = this.network;
		glass(canvas, card, 18.0F);
		float middle = card.y + card.h / 2.0F;
		canvas.icon("signal", card.x + 37.0F, middle, 27.0F, 2.0F, TEXT);
		canvas.text(CARD_NAME, card.label, card.x + 72.0F, middle - 12.0F, TEXT);
		canvas.disc(card.x + 76.5F, middle + 13.0F, 4.5F, this.online.getAsBoolean() ? OK : PALE);
		canvas.text(CARD_TEXT, this.friends.get(), card.x + 90.0F, middle + 13.0F, PALE);
		canvas.icon("message", card.x + card.w - 34.0F, middle, 25.0F, 2.0F, PALE);
		if (this.unread.getAsBoolean()) {
			canvas.disc(card.x + card.w - 26.0F, middle - 8.0F, 7.0F, ALERT);
		}
		float foot = this.copyright.y + 11.5F;
		canvas.text(FOOT, this.versions, SIDE, foot, PALE);
		canvas.text(FOOT, this.copyright.label, this.copyright.x, foot, Ease.blend(PALE, WHITE, this.copyright.glow));
		if (this.warning != null) {
			canvas.disc(SIDE + 5.0F, foot - 32.0F, 5.0F, ALERT);
			canvas.text(CARD_TEXT, this.warning, SIDE + 20.0F, foot - 32.0F, ALERT);
		}
	}

	private void pictures(final Canvas canvas, final MenuView.Host host) {
		canvas.brand(this.account.x + (SMALL - 28.0F) / 2.0F, this.account.y + (SMALL - 28.0F) / 2.0F, 28, 1.0F);
		if (canvas.alpha() > 0.9F) {
			canvas.flush();
			host.face(canvas.pixelX(this.player.x + 12.0F), canvas.pixelY(this.player.y + 12.0F), 30.0F * canvas.pixels());
		}
	}
}
