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
import java.util.function.Consumer;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/** What Mistly adds in the corner of a menu of the game: its buttons, and the Mistly players who are on the same server. */
public final class CornerView extends View {
	/** A player of the same server. */
	public static final class Player {
		public final String id;
		private final String name;
		private final boolean friend;
		/** They were asked to be a friend. */
		private final boolean asked;

		public Player(final String id, final String name, final boolean friend, final boolean asked) {
			this.id = id;
			this.name = name;
			this.friend = friend;
			this.asked = asked;
		}
	}

	private static final class Button {
		final Spot spot;
		final String icon;
		final BooleanSupplier dot;

		Button(final String icon, final Spot spot, final BooleanSupplier dot) {
			this.icon = icon;
			this.spot = spot;
			this.dot = dot;
		}
	}

	/** At most this many players: the others are on the site's list only. */
	public static final int MOST = 8;
	private static final float MARGIN = 16.0F;
	private static final float HEAD = 72.0F;
	private static final float SIZE = 48.0F;
	private static final float CAPTION = 40.0F;
	private static final float ROW = 54.0F;

	private static final Type TITLE = bold(22.0F, -0.02F);
	private static final Type SMALL = medium(16.0F, -0.01F);
	private static final Type NAME = bold(18.0F, -0.015F);

	private final List<Button> buttons = new ArrayList<>();
	private final Spot[] rows = new Spot[MOST];
	private final Spot[] adds = new Spot[MOST];
	private List<Player> players = new ArrayList<>();
	private String title;
	private String caption = "";
	private String add = "";
	private String friend = "";
	private String asked = "";
	private boolean left;
	private float opened;
	private float x;
	private float y;
	private float w;
	private float h;

	/** Empties it, to be filled again; {@code title}: null for the buttons alone. */
	public void clear(final String title, final boolean left) {
		this.title = title;
		this.left = left;
		this.spots.clear();
		this.buttons.clear();
		this.players = new ArrayList<>();
		this.opened = -1.0F;
	}

	/** {@code dot}: something is new there; null: never. */
	public void button(final String icon, final String label, final BooleanSupplier dot, final Runnable action) {
		Spot spot = new Spot(label, action);
		spot.tip = label;
		this.buttons.add(new Button(icon, spot, dot));
		this.spots.add(spot);
	}

	/** The places of the players, there from the start: their list comes later. */
	public void players(final String add, final String friend, final String asked, final Consumer<Player> open, final Consumer<Player> ask) {
		this.add = add;
		this.friend = friend;
		this.asked = asked;
		for (int i = 0; i < MOST; i++) {
			int row = i;
			this.adds[i] = new Spot(add, () -> this.with(row, ask));
			this.rows[i] = new Spot("", () -> this.with(row, open));
			this.adds[i].shown = false;
			this.rows[i].shown = false;
			this.spots.add(this.adds[i]);
			this.spots.add(this.rows[i]);
		}
	}

	private void with(final int row, final Consumer<Player> action) {
		if (row < this.players.size()) {
			action.accept(this.players.get(row));
		}
	}

	/** Who is there now; {@code caption}: said above them. */
	public void players(final List<Player> players, final String caption) {
		this.players = players.size() > MOST ? players.subList(0, MOST) : players;
		this.caption = caption;
	}

	public void draw(final Canvas canvas, final Panel.Faces faces, final float time, final float mouseX, final float mouseY) {
		this.frame(time, mouseX, mouseY);
		if (this.opened < 0.0F) {
			this.opened = time;
		}
		int count = this.players.size();
		float titleW = this.title == null ? 0.0F : canvas.width(TITLE, this.title) + 34.0F;
		this.w = Math.max(count > 0 ? 340.0F : 0.0F, 12.0F + SIZE + 14.0F + titleW + this.buttons.size() * (SIZE + 8.0F) - 8.0F + 12.0F);
		this.h = HEAD + (count > 0 ? CAPTION + count * ROW + 10.0F : 0.0F);
		this.x = this.left ? MARGIN : canvas.width() - MARGIN - this.w;
		this.y = MARGIN;
		float right = this.x + this.w - 12.0F;
		for (int i = this.buttons.size() - 1; i >= 0; i--) {
			this.buttons.get(i).spot.at(right - SIZE, this.y + 12.0F, SIZE, SIZE);
			right -= SIZE + 8.0F;
		}
		for (int i = 0; i < MOST && this.rows[i] != null; i++) {
			boolean there = i < count;
			this.rows[i].shown = there;
			this.adds[i].shown = there;
			if (there) {
				Player player = this.players.get(i);
				float y = this.y + HEAD + CAPTION + i * ROW;
				this.rows[i].label = player.name;
				this.rows[i].at(this.x + 8.0F, y, this.w - 16.0F, ROW - 4.0F);
				this.adds[i].tip = player.friend ? this.friend : player.asked ? this.asked : this.add;
				this.adds[i].at(this.x + this.w - 8.0F - 46.0F, y + 6.0F, 38.0F, 38.0F);
			}
		}
		this.hover();

		float in = Ease.out((time - this.opened) / 0.25F);
		canvas.push();
		canvas.fade(in);
		canvas.move(0.0F, (in - 1.0F) * 18.0F);
		canvas.round(this.x, this.y, this.w, this.h, 24.0F, 0xE6000000);
		canvas.brand(this.x + 12.0F, this.y + 12.0F, 48, 1.0F);
		if (this.title != null) {
			canvas.text(TITLE, this.title, this.x + 74.0F, this.y + HEAD / 2.0F, TEXT);
		}
		for (int i = 0; i < this.buttons.size(); i++) {
			Button button = this.buttons.get(i);
			Spot spot = button.spot;
			canvas.round(spot.x, spot.y, SIZE, SIZE, 15.0F, Ease.blend(BUTTON, BUTTON_OVER, spot.glow));
			canvas.icon(button.icon, spot.x + SIZE / 2.0F, spot.y + SIZE / 2.0F, 23.0F, 2.0F, TEXT);
			if (button.dot != null && button.dot.getAsBoolean()) {
				canvas.disc(spot.x + SIZE - 6.0F, spot.y + 6.0F, 9.0F, BLACK);
				canvas.disc(spot.x + SIZE - 6.0F, spot.y + 6.0F, 6.0F, ALERT);
			}
		}
		if (count > 0) {
			canvas.rect(this.x + 16.0F, this.y + HEAD, this.w - 32.0F, 1.0F, 0x1AFFFFFF);
			canvas.text(SMALL, this.caption, this.x + 20.0F, this.y + HEAD + 22.0F, MUTED);
			for (int i = 0; i < count; i++) {
				this.player(canvas, faces, this.players.get(i), this.rows[i], this.adds[i]);
			}
		}
		for (int i = 0; i < this.spots.size(); i++) {
			Spot spot = this.spots.get(i);
			if (spot.focused && spot.shown) {
				canvas.ring(spot.x - 3.0F, spot.y - 3.0F, spot.w + 6.0F, spot.h + 6.0F, 17.0F, 2.0F, WHITE);
			}
		}
		canvas.pop();
		this.tip(canvas);
	}

	private void player(final Canvas canvas, final Panel.Faces faces, final Player player, final Spot row, final Spot add) {
		float middle = row.y + row.h / 2.0F;
		int under = Ease.blend(BLACK, CARD_OVER, row.glow);
		if (row.glow > 0.01F) {
			canvas.round(row.x, row.y, row.w, row.h, 15.0F, under);
		}
		canvas.text(NAME, canvas.cut(NAME, player.name, row.w - 62.0F - 56.0F), row.x + 58.0F, middle, TEXT);
		boolean open = !player.friend && !player.asked;
		if (open) {
			canvas.round(add.x, add.y, add.w, add.h, 12.0F, Ease.blend(TEXT, WHITE, add.glow));
		}
		canvas.icon(open ? "plus" : "check", add.x + add.w / 2.0F, add.y + add.h / 2.0F, 20.0F, 2.2F, open ? INK : player.friend ? OK : DIM);
		Panel.head(canvas, faces, player.id, player.name, row.x + 10.0F, middle - 17.0F, 34.0F, under, 0.0F, canvas.height());
	}
}
