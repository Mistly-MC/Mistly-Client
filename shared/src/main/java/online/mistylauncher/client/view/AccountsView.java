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
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;

/** The accounts of the launcher: the one in play, and the others to go to. */
public final class AccountsView extends Panel {
	/** Its own words, in the player's language. */
	public static final class Words {
		public String title;
		public String back;
		/** On the account in play. */
		public String playing;
	}

	public static final class Account {
		private final String id;
		private final String name;
		/** Where it is from: Microsoft, or offline. */
		private final String kind;
		private final boolean current;
		private final Spot row;

		/** {@code use} goes to it; null: it is the one in play. */
		public Account(final String id, final String name, final String kind, final Runnable use) {
			this.id = id;
			this.name = name;
			this.kind = kind;
			this.current = use == null;
			this.row = new Spot(name, use);
		}
	}

	private static final float ROW_HIGH = 84.0F;
	private static final float BETWEEN = 10.0F;
	private static final float FACE = 48.0F;

	/** Under the title: who one is now. */
	public String now = "";
	/** Under the accounts: what goes on, or what went wrong. */
	public String status = "";
	/** The colour of {@link #status}. */
	public int color = MUTED;

	private Words words = new Words();
	private final Spot backSpot = new Spot("", null);
	private List<Account> accounts = new ArrayList<>();
	private final Roll roll = new Roll();
	private String said;
	private List<String> lines = new ArrayList<>();
	/** The panel's height: it follows what is in it. */
	private float high;

	public void clear(final Words words, final Runnable back, final Runnable changed) {
		this.words = words;
		this.changed = changed;
		this.backSpot.label = words.back;
		this.backSpot.tip = words.back;
		this.backSpot.action = back;
		this.roll.top();
		this.high = 0.0F;
		this.accounts(new ArrayList<>());
	}

	public void accounts(final List<Account> accounts) {
		this.accounts = accounts;
		this.spots.clear();
		this.spots.add(this.backSpot);
		for (Account account : accounts) {
			this.spots.add(account.row);
		}
		this.changed.run();
	}

	/** While it goes to another one, nothing else can be asked. */
	public void wait(final boolean wait) {
		for (Account account : this.accounts) {
			account.row.enabled = !wait;
		}
	}

	@Override
	public void scroll(final float ticks) {
		this.roll.wheel(ticks * 90.0F, this.time);
	}

	public void draw(final Canvas canvas, final Faces faces, final float time, final float mouseX, final float mouseY) {
		if (!this.status.equals(this.said)) {
			this.said = this.status;
			this.lines = this.status.isEmpty() ? new ArrayList<>() : canvas.wrap(TEXT_LINE, this.status, 640.0F - SIDE * 2.0F);
		}
		float list = this.accounts.isEmpty() ? 0.0F : this.accounts.size() * (ROW_HIGH + BETWEEN) - BETWEEN + 16.0F;
		float foot = SIDE + (this.lines.isEmpty() ? 0.0F : this.lines.size() * 28.0F + 12.0F);
		float whole = HEAD + 16.0F + list + foot;
		this.high = this.high == 0.0F || this.in() < 0.5F ? whole : Ease.mix(this.high, whole, Ease.follow(this.passed, 16.0F));
		this.start(canvas, 640.0F, this.high, foot, time, mouseX, mouseY);
		this.top += 16.0F;
		this.backSpot.at(this.innerX, this.panelY + 34.0F, 56.0F, 56.0F);
		this.roll.follow(list - (this.bottom - this.top), this.passed, canvas.scale());
		for (int i = 0; i < this.accounts.size(); i++) {
			Spot row = this.accounts.get(i).row;
			float y = i * (ROW_HIGH + BETWEEN);
			if (row.focused) {
				this.roll.aim = Ease.clamp(this.roll.aim, y + ROW_HIGH + 20.0F - (this.bottom - this.top), y);
			}
			this.put(row, this.innerX, this.top + y - this.roll.at, this.innerW, ROW_HIGH, this.top);
		}
		this.hover();

		this.panel(canvas, BLACK);
		iconButton(canvas, this.backSpot, "back");
		canvas.text(ROW, this.words.title, this.innerX + 76.0F, this.panelY + 49.0F, TEXT);
		canvas.text(SMALL, this.now, this.innerX + 76.0F, this.panelY + 76.0F, MUTED);
		canvas.push();
		canvas.window(this.top, this.bottom, Math.min(10.0F, this.roll.at), Ease.clamp(this.roll.most - this.roll.at, 0.0F, 30.0F));
		for (int i = 0; i < this.accounts.size(); i++) {
			this.account(canvas, faces, this.accounts.get(i), this.top + i * (ROW_HIGH + BETWEEN) - this.roll.at);
		}
		canvas.pop();
		bar(canvas, this.roll, this.panelX + this.panelW - 12.0F, this.top, this.bottom, this.time);
		for (int i = 0; i < this.lines.size(); i++) {
			canvas.text(TEXT_LINE, this.lines.get(i), this.innerX, this.bottom + 26.0F + i * 28.0F, this.color);
		}
		this.keyboard(canvas);
		this.end(canvas);
	}

	private void account(final Canvas canvas, final Faces faces, final Account account, final float y) {
		if (y > this.bottom || y + ROW_HIGH < this.top) {
			return;
		}
		int under = account.current ? CARD : Ease.blend(CARD, CARD_OVER, account.row.enabled ? account.row.glow : 0.0F);
		float middle = y + ROW_HIGH / 2.0F;
		canvas.round(this.innerX, y, this.innerW, ROW_HIGH, ROUND, under);
		float x = this.innerX + 18.0F + FACE + 16.0F;
		canvas.text(NAME, account.name, x, middle - 13.0F, account.row.enabled ? TEXT : MUTED);
		canvas.text(SMALL, account.kind, x, middle + 14.0F, MUTED);
		float right = this.innerX + this.innerW - 18.0F;
		if (account.current) {
			float w = canvas.width(SMALL_ON, this.words.playing) + 32.0F;
			canvas.round(right - w, middle - 19.0F, w, 38.0F, 19.0F, TEXT);
			canvas.text(SMALL_ON, this.words.playing, right - w + 16.0F, middle, INK);
		} else {
			canvas.icon("right", right - 15.0F, middle, 23.0F, 2.0F, Ease.blend(DIM, TEXT, account.row.glow));
		}
		head(canvas, faces, account.id, account.name, this.innerX + 18.0F, middle - FACE / 2.0F, FACE, under, this.top, this.bottom);
	}
}
