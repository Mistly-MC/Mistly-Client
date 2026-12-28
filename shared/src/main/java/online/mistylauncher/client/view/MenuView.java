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
import online.mistylauncher.client.draw.Picture;
import online.mistylauncher.client.draw.Target;
import online.mistylauncher.client.draw.Type;

/**
 * The main menu: the entries on the left on black, and you on the right, huge, waist-deep in
 * Mistly's clouds. After the loading, the bricks of the logo dive into those clouds and you come out.
 */
public final class MenuView extends View {
	/** What only the game can draw, or knows. */
	public interface Host {
		/** You can be drawn: not while the game still loads, when a mod shows the menu that early. */
		default boolean ready() {
			return true;
		}

		/**
		 * You, seen from the front: the belt at this place in pixels, {@code pixel} pixels for one of
		 * the skin's. Angles are in radians; {@code wave} is the seconds since you started waving
		 * (under 0: not waving).
		 */
		void player(float centerX, float beltY, float pixel, float bodyYaw, float headYaw, float headPitch, float wave);

		/** Your face, at this place in pixels. */
		void face(float x, float y, float size);
	}

	/** An entry of the menu: an icon, its name, and where it leads, said when it is chosen. */
	private static final class Entry extends Spot {
		final String icon;
		final String hint;

		Entry(final String icon, final String name, final String hint, final Runnable action) {
			super(name, action);
			this.icon = icon;
			this.hint = hint;
		}
	}

	private static final class Tool extends Spot {
		final String icon;

		Tool(final String icon, final String label, final Runnable action) {
			super(label, action);
			this.icon = icon;
		}
	}

	private static final Type BRAND = bold(30.0F, -0.03F);
	private static final Type NAV = bold(46.0F, -0.04F);
	private static final Type NAV_LOW = bold(40.0F, -0.04F);
	private static final Type HINT = medium(22.0F, -0.01F);
	private static final Type CARD_NAME = bold(23.0F, -0.02F);
	private static final Type CARD_TEXT = regular(20.0F, 0.0F);
	private static final Type FOOT = regular(18.0F, 0.0F);
	private static final int HINT_COLOR = 0xFF52525B;
	private static final int CARD_ICON = 0xFF26262B;
	/** The buttons on the clouds. */
	private static final int CHIP_OVER = 0xFF26262B;

	/** How long you are waving, and when after you came out. */
	public static final float WAVE = 2.0F;
	private static final float WAVE_AT = 0.55F;
	/** The middle of the small buttons of the top right corner. */
	public static final float TOOLS_MIDDLE = 86.0F;

	private final Picture night = new Picture(Target.PICTURES + 1, MenuView::night);
	private final LoadingView loading;
	private int navs;
	private int chosen;
	private float pill;

	private Spot network;
	private Spot account;
	private String manage = "";
	private Spot player;
	private Spot wardrobe;
	private Spot copyright;
	private String versions = "";
	private String warning;
	private Supplier<String> friends = () -> "";
	private BooleanSupplier online = () -> false;
	private BooleanSupplier unread = () -> false;
	private boolean accounts;
	private int tools;

	/** When it opened. */
	private float opened = -100.0F;
	/** When you could not be drawn yet, for the last time. */
	private float absent = -100.0F;
	/** The logo of the loading dives into it. */
	private boolean diving;
	private float lookX;
	private float lookY;
	private float aimX;
	private float aimY;
	/** The small buttons of the top right corner start here. */
	private float toolsLeft;
	/** On a narrow window: Mist ID's card is its icon alone. */
	private boolean compact;
	/** The versions and the copyright on two lines, when one would run into the clouds. */
	private boolean stacked;

	public MenuView(final LoadingView loading) {
		this.loading = loading;
	}

	// ── what is on it ──

	public void clear() {
		this.spots.clear();
		this.navs = 0;
		this.tools = 0;
	}

	/** The next entry on the left (before anything else is added); {@code why}: it is off, and why. */
	public Spot entry(final String icon, final String name, final String hint, final String why, final Runnable action) {
		Entry entry = this.add(new Entry(icon, name, hint, action));
		entry.enabled = why == null;
		entry.tip = why;
		this.navs++;
		this.chosen = Math.min(this.chosen, this.navs - 1);
		return entry;
	}

	/** The cards: {@code friends} is the line under Mistly Network, next to a green dot while {@code online}. */
	public void cards(final Supplier<String> friends, final BooleanSupplier online, final BooleanSupplier unread, final Runnable network, final String id, final Runnable account) {
		this.friends = friends;
		this.online = online;
		this.unread = unread;
		this.network = this.add(new Spot("Mistly Network", network));
		this.account = this.add(new Spot("Mist ID", account));
		this.manage = id;
	}

	/** You, on the clouds; {@code accounts}: the click opens the list of accounts. */
	public void you(final String name, final boolean accounts, final Runnable player, final String wardrobe, final Runnable openWardrobe) {
		this.accounts = accounts;
		this.player = this.add(new Spot(name, player));
		this.wardrobe = this.add(new Spot(wardrobe, openWardrobe));
	}

	/** The next small button of the top right corner, from the left. */
	public Spot tool(final String icon, final String label, final Runnable action) {
		Spot tool = this.add(new Tool(icon, label, action));
		tool.tip = label;
		this.tools++;
		return tool;
	}

	/** {@code credits}: what the copyright line opens, null: nothing; {@code warning}: in red above the cards, null: none. */
	public void foot(final String versions, final String copyright, final Runnable credits, final String warning) {
		this.versions = versions;
		this.copyright = this.add(new Spot(copyright, credits));
		this.copyright.enabled = credits != null;
		this.warning = warning;
	}

	// ── its arrival ──

	/** Opens it with the logo of the loading diving in its clouds. */
	public void dive(final float time) {
		this.opened = Ease.still ? time - 10.0F : time;
		this.diving = !Ease.still;
	}

	/** Opens it on its own (back from a world); while the logo dives, nothing changes. */
	public void enter(final float time) {
		if (time - this.opened > 4.0F) {
			this.opened = Ease.still ? time - 10.0F : time;
			this.diving = false;
		}
	}

	/** Already there: back from one of its screens. */
	public boolean settled(final float time) {
		return time - this.opened > 4.0F;
	}

	/** Where the small buttons of the top right corner start, 54 high around {@link #TOOLS_MIDDLE}. */
	public float toolsLeft() {
		return this.toolsLeft;
	}

	// ── a frame ──

	/** Draws it. The mouse is in units; under 0, it is not for the menu (something is open over it). */
	public void draw(final Canvas canvas, final Host host, final float time, final float mouseX, final float mouseY) {
		this.frame(time, mouseX, mouseY);
		float since = time - this.opened;
		float width = canvas.width();
		float height = canvas.height();
		Clouds clouds = Clouds.get();

		// the night, a window on the right: narrower and lower when the game's is
		float panelX = Math.round(width * 0.4875F);
		float panelY = Ease.clamp(168.0F - (1080.0F - height) * 0.1F, 136.0F, 168.0F);
		float panelW = width - 40.0F - panelX;
		float panelH = height - 40.0F - panelY;
		float beltY = height - 80.0F;
		float size = Math.min(panelW / 944.0F, (beltY - 88.0F * Math.min(1.0F, height / 1080.0F)) / 912.0F);
		float playerX = panelX + panelW * 0.4555F;

		// the head and the clouds follow the mouse, a little late
		if (mouseX >= 0.0F) {
			this.aimX = Ease.clamp((mouseX - playerX) / 1000.0F, -1.4F, 0.55F);
			this.aimY = Ease.clamp((mouseY - height * 0.278F) / 900.0F, -0.35F, 1.0F);
		}
		this.lookX = Ease.mix(this.lookX, this.aimX, Ease.follow(this.passed, 9.0F));
		this.lookY = Ease.mix(this.lookY, this.aimY, Ease.follow(this.passed, 9.0F));
		float slideX = -this.lookX * 14.0F * size;
		float slideY = -this.lookY * 8.0F * size;
		float rise = 1.0F - Ease.out((since - 0.08F) / 0.8F);

		canvas.rect(0.0F, 0.0F, width, height, BLACK);
		if (this.diving && since < 0.5F) {
			this.loading.surroundings(canvas, 1.0F - since / 0.5F, 1.0F - since / 0.25F);
		}
		float in = Ease.out(since / 0.7F);
		canvas.push();
		canvas.zoom(panelX + panelW / 2.0F, panelY + panelH / 2.0F, Ease.mix(0.96F, 1.0F, in));
		canvas.move(0.0F, (1.0F - in) * 46.0F);
		canvas.fade(since / 0.3F);
		canvas.clip(panelX, panelY, panelW, panelH);
		this.night.draw(canvas, panelX, panelY, panelW, panelH, WHITE);
		float bottom = panelY + panelH;
		clouds.bank(canvas, Clouds.LEFT, panelX + (40.0F - rise * 80.0F) * size, bottom + (rise * 120.0F - 112.0F) * size, 0.78F * size, time + 1.0F, slideX * 0.35F, slideY * 0.35F, Clouds.NIGHT, -1.0F);
		clouds.bank(canvas, Clouds.RIGHT, panelX + panelW + (rise * 90.0F - 64.0F) * size, bottom + (rise * 120.0F - 182.0F) * size, 0.86F * size, time + 2.4F, slideX * 0.35F, slideY * 0.35F, Clouds.NIGHT, -1.0F);
		canvas.gradient(panelX, bottom - 420.0F * size, panelW, 420.0F * size, 0x0096B2F5, 0x8C96B2F5);
		canvas.around(panelX, panelY, panelW, panelH, 44.0F, BLACK);
		canvas.pop();

		// you come out of the clouds, wave while looking at us, then look at what the mouse does
		if (!host.ready()) {
			this.absent = time;
		}
		float out = Math.min(since - (this.diving ? 0.74F : 0.1F), time - this.absent);
		if (out > 0.0F) {
			float facing = 1.0F - Ease.clamp((out - 2.1F) / 0.5F);
			float body = -0.30F + this.lookX * 0.06F;
			float headYaw = Ease.mix(Ease.clamp(this.lookX * 0.34F, -0.6F, 0.5F), -body * 0.75F, facing);
			float headPitch = Ease.mix(Ease.clamp(this.lookY * 0.32F, -0.16F, 0.24F), -0.02F, facing);
			float wave = Ease.still ? WAVE : out - WAVE_AT;
			canvas.flush();
			host.player(canvas.pixelX(playerX) - slideX * 0.3F * canvas.scale(), canvas.pixelY(beltY) + (1.0F - Ease.spring(out)) * 930.0F * size * canvas.scale(), 44.5F * size * canvas.scale(),
				body, headYaw, headPitch, wave < WAVE ? wave : -1.0F);
		}

		if (this.diving && since < 1.3F) {
			clouds.dive(canvas, LoadingView.logoX(canvas), LoadingView.logoY(canvas), LoadingView.LOGO_SCALE, panelX + 74.0F * size, panelX + 894.0F * size, height - 10.0F, since);
		}
		// one bank of clouds, and others behind it as far as a wide window goes
		float seaX = panelX + 504.0F * size;
		float seaY = height + 26.0F * size + rise * 260.0F;
		float fallen = this.diving ? since : -1.0F;
		for (int more = (int)Math.ceil((width - seaX - 600.0F * size) / (1060.0F * size)); more > 0; more--) {
			clouds.bank(canvas, Clouds.FRONT, seaX + more * 1060.0F * size, seaY + 14.0F * size, 0.88F * size, time + more * 1.7F, slideX, slideY, Clouds.DAY, fallen);
		}
		clouds.bank(canvas, Clouds.FRONT, seaX, seaY, 0.88F * size, time, slideX, slideY, Clouds.DAY, fallen);

		float nav = since - (this.diving ? 0.4F : 0.05F);
		float rest = Ease.out((since - (this.diving ? 0.7F : 0.15F)) / 0.7F);
		this.place(canvas, panelX);
		this.hover();
		this.entries(canvas, nav);
		if (rest > 0.0F) {
			canvas.push();
			canvas.fade(rest);
			canvas.move(0.0F, (1.0F - rest) * -20.0F);
			canvas.brand(92.0F, 62.0F, 48, 1.0F);
			canvas.text(BRAND, "Mistly Client", 158.0F, 86.0F, TEXT);
			this.corner(canvas);
			canvas.pop();
			canvas.push();
			canvas.fade(rest);
			canvas.move(0.0F, (1.0F - rest) * 26.0F);
			this.cards(canvas);
			this.chips(canvas, host);
			canvas.pop();
			this.tip(canvas);
		}
	}

	/** Where everything is, in a window of this size. */
	private void place(final Canvas canvas, final float panelX) {
		float width = canvas.width();
		float height = canvas.height();
		float cardsY = height - 98.0F - 92.0F;
		float row = Math.min(88.0F, Math.round((cardsY - 110.0F - 48.0F - (this.warning != null ? 30.0F : 0.0F)) / Math.max(1, this.navs)));
		float top = Math.round(116.0F + (cardsY - 110.0F - this.navs * row) / 2.0F);
		float navW = Math.min(640.0F, panelX - 64.0F - 56.0F);
		for (int i = 0; i < this.navs; i++) {
			this.spots.get(i).at(64.0F, top + i * row, navW, row);
		}
		float text = Math.max(canvas.width(CARD_NAME, this.network.label), 20.0F + canvas.width(CARD_TEXT, this.friends.get()));
		this.network.at(64.0F, cardsY, 92.0F + text + 40.0F + 28.0F + 24.0F, 92.0F);
		float accountX = this.network.x + this.network.w + 14.0F;
		float accountW = 92.0F + Math.max(canvas.width(CARD_NAME, this.account.label), canvas.width(CARD_TEXT, this.manage)) + 24.0F;
		// a little over the clouds is fine, over your belt is not
		this.compact = accountX + accountW > panelX + 60.0F;
		this.account.at(accountX, cardsY, this.compact ? 92.0F : accountW, 92.0F);
		this.account.tip = this.compact ? this.manage : null;
		// on a narrow window, you go up under the small buttons: the cards need the room
		float wardrobeW = 24.0F + 25.0F + 14.0F + canvas.width(CARD_NAME, this.wardrobe.label) + 24.0F;
		float playerW = 12.0F + 40.0F + 14.0F + canvas.width(CARD_NAME, this.player.label) + 24.0F + (this.accounts ? 35.0F : 0.0F);
		float chipsX = width - 76.0F - wardrobeW - 10.0F - playerW;
		boolean narrow = chipsX < this.account.x + this.account.w + 14.0F;
		float chipsY = narrow ? 126.0F : height - 72.0F - 64.0F;
		if (narrow) {
			chipsX += 36.0F;
		}
		this.player.at(chipsX, chipsY, playerW, 64.0F);
		this.wardrobe.at(chipsX + playerW + 10.0F, chipsY, wardrobeW, 64.0F);
		this.toolsLeft = width - 40.0F - this.tools * 62.0F + 8.0F;
		for (int i = 0, tool = 0; i < this.spots.size(); i++) {
			if (this.spots.get(i) instanceof Tool) {
				this.spots.get(i).at(this.toolsLeft + tool++ * 62.0F, TOOLS_MIDDLE - 27.0F, 54.0F, 54.0F);
			}
		}
		float after = 68.0F + canvas.width(FOOT, this.versions) + 34.0F;
		float copyrightW = canvas.width(FOOT, this.copyright.label);
		this.stacked = after + copyrightW > panelX - 20.0F;
		this.copyright.at(this.stacked ? 68.0F : after, height - (this.stacked ? 54.0F : 67.0F), copyrightW, 23.0F);
	}

	private void entries(final Canvas canvas, final float since) {
		if (since <= 0.0F) {
			return;
		}
		for (int i = 0; i < this.navs; i++) {
			if (this.spots.get(i).over) {
				this.chosen = i;
			}
		}
		Spot first = this.spots.get(0);
		float row = first.h;
		this.pill = Ease.mix(this.pill, this.chosen, Ease.follow(this.passed, 20.0F));
		float in = Ease.out(since / 0.6F);
		canvas.push();
		canvas.fade(since / 0.3F);
		float wide = first.w * Ease.mix(0.9F, 1.0F, in);
		canvas.move(0.0F, this.pill * row);
		canvas.round(first.x + (first.w - wide) / 2.0F, first.y, wide, row, 24.0F, WHITE);
		canvas.pop();
		Type type = row < 80.0F ? NAV_LOW : NAV;
		for (int i = 0; i < this.navs; i++) {
			Entry entry = (Entry)this.spots.get(i);
			float slide = Ease.out((since - 0.02F - i * 0.05F) / 0.6F);
			float on = Ease.clamp(1.0F - Math.abs(this.pill - i));
			int color = Ease.blend(entry.enabled ? MUTED : 0xFF45454C, INK, on);
			float middle = entry.y + row / 2.0F;
			canvas.push();
			canvas.fade(slide);
			canvas.move((1.0F - slide) * -46.0F, 0.0F);
			canvas.icon(entry.icon, entry.x + 48.0F, middle, 36.0F, 2.1F, color);
			canvas.text(type, entry.label, entry.x + 92.0F, middle, color);
			float room = entry.w - 92.0F - canvas.width(type, entry.label) - 32.0F - 24.0F;
			if (on > 0.0F && canvas.width(HINT, entry.hint) <= room) {
				canvas.ending(HINT, entry.hint, entry.x + entry.w - 32.0F, middle, Ease.fade(HINT_COLOR, on));
			}
			canvas.pop();
		}
	}

	private void corner(final Canvas canvas) {
		for (int i = 0; i < this.spots.size(); i++) {
			if (this.spots.get(i) instanceof Tool) {
				Tool tool = (Tool)this.spots.get(i);
				canvas.round(tool.x, tool.y, tool.w, tool.h, 16.0F, Ease.blend(BUTTON, BUTTON_OVER, tool.glow));
				canvas.icon(tool.icon, tool.x + 27.0F, tool.y + 27.0F, 25.0F, 2.0F, TEXT);
			}
		}
	}

	private void cards(final Canvas canvas) {
		Spot card = this.network;
		int fill = Ease.blend(CARD, CARD_OVER, card.glow);
		canvas.round(card.x, card.y, card.w, card.h, 22.0F, fill);
		canvas.round(card.x + 18.0F, card.y + 18.0F, 56.0F, 56.0F, 14.0F, CARD_ICON);
		canvas.icon("signal", card.x + 46.0F, card.y + 46.0F, 27.0F, 2.0F, TEXT);
		canvas.text(CARD_NAME, card.label, card.x + 92.0F, card.y + 33.0F, TEXT);
		canvas.disc(card.x + 97.0F, card.y + 60.0F, 5.0F, this.online.getAsBoolean() ? OK : DIM);
		canvas.text(CARD_TEXT, this.friends.get(), card.x + 112.0F, card.y + 60.0F, MUTED);
		float bubbleX = card.x + card.w - 24.0F - 14.0F;
		canvas.icon("message", bubbleX, card.y + 46.0F, 28.0F, 2.0F, MUTED);
		if (this.unread.getAsBoolean()) {
			canvas.disc(bubbleX + 8.0F, card.y + 38.0F, 10.0F, fill);
			canvas.disc(bubbleX + 8.0F, card.y + 38.0F, 7.0F, ALERT);
		}
		card = this.account;
		canvas.round(card.x, card.y, card.w, card.h, 22.0F, Ease.blend(CARD, CARD_OVER, card.glow));
		if (!this.compact) {
			canvas.text(CARD_NAME, card.label, card.x + 92.0F, card.y + 33.0F, TEXT);
			canvas.text(CARD_TEXT, this.manage, card.x + 92.0F, card.y + 60.0F, MUTED);
		}
		float foot = this.copyright.y + 11.5F;
		canvas.text(FOOT, this.versions, 68.0F, this.stacked ? foot - 24.0F : foot, DIM);
		canvas.text(FOOT, this.copyright.label, this.copyright.x, foot, Ease.blend(DIM, TEXT, this.copyright.glow));
		if (this.warning != null) {
			canvas.disc(74.0F, card.y - 28.0F, 5.0F, ALERT);
			canvas.text(CARD_TEXT, this.warning, 90.0F, card.y - 28.0F, ALERT);
		}
		canvas.brand(card.x + 18.0F, card.y + 18.0F, 56, 1.0F);
	}

	private void chips(final Canvas canvas, final Host host) {
		Spot chip = this.wardrobe;
		canvas.round(chip.x, chip.y, chip.w, chip.h, 17.0F, Ease.blend(INK, CHIP_OVER, chip.glow));
		canvas.icon("wardrobe", chip.x + 36.5F, chip.y + 32.0F, 25.0F, 2.0F, TEXT);
		canvas.text(CARD_NAME, chip.label, chip.x + 63.0F, chip.y + 32.0F, TEXT);
		chip = this.player;
		int fill = Ease.blend(INK, CHIP_OVER, chip.glow);
		canvas.round(chip.x, chip.y, chip.w, chip.h, 17.0F, fill);
		canvas.text(CARD_NAME, chip.label, chip.x + 66.0F, chip.y + 32.0F, TEXT);
		if (this.accounts) {
			canvas.icon("accounts", chip.x + chip.w - 34.5F, chip.y + 32.0F, 21.0F, 2.0F, MUTED);
		}
		if (canvas.alpha() > 0.9F) {
			canvas.flush();
			host.face(canvas.pixelX(chip.x + 12.0F), canvas.pixelY(chip.y + 12.0F), 40.0F * canvas.pixels());
			canvas.around(chip.x + 12.0F, chip.y + 12.0F, 40.0F, 40.0F, 9.0F, fill);
		}
	}

	/** The sky behind you: night blue, a light behind the head, a few stars. */
	static void night(final int[] argb, final int width, final int height, final float scale) {
		for (int y = 0; y < height; y++) {
			float down = (y + 0.5F) / height;
			boolean high = down < 0.52F;
			float part = high ? down / 0.52F : (down - 0.52F) / 0.48F;
			float red = Ease.mix(high ? 10.0F : 20.0F, high ? 20.0F : 42.0F, part);
			float green = Ease.mix(high ? 18.0F : 38.0F, high ? 38.0F : 70.0F, part);
			float blue = Ease.mix(high ? 38.0F : 80.0F, high ? 80.0F : 145.0F, part);
			float dy = (down - 0.26F) * 872.0F / 560.0F;
			for (int x = 0; x < width; x++) {
				float dx = ((x + 0.5F) / width - 0.5F) * 944.0F / 760.0F;
				float light = 0.42F * Math.max(0.0F, 1.0F - (float)Math.sqrt(dx * dx + dy * dy) / 0.72F);
				int at = y * width + x;
				argb[at] = 0xFF000000 | Picture.grain(Ease.mix(red, 111.0F, light), at * 3) << 16
					| Picture.grain(Ease.mix(green, 156.0F, light), at * 3 + 1) << 8 | Picture.grain(Ease.mix(blue, 255.0F, light), at * 3 + 2);
			}
		}
		int size = Math.max(1, Math.round(4.0F * scale));
		long random = 7L;
		for (int star = 0; star < 34; star++) {
			float[] draws = new float[3];
			for (int i = 0; i < 3; i++) {
				random = random * 16807L % 2147483647L;
				draws[i] = random / 2147483647.0F;
			}
			int left = (int)(draws[0] * (width - size) / size) * size;
			int top = (int)(Math.pow(draws[1], 1.5) * 0.6 * height / size) * size;
			float alpha = 0.15F + draws[2] * 0.6F;
			for (int y = top; y < Math.min(height, top + size); y++) {
				for (int x = left; x < Math.min(width, left + size); x++) {
					argb[y * width + x] = Ease.blend(argb[y * width + x], 0xFFDBE7FF, alpha);
				}
			}
		}
	}
}
