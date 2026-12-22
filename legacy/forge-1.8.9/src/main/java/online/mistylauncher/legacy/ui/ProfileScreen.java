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

package online.mistylauncher.legacy.ui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.legacy.features.ServerJoin;
import online.mistylauncher.legacy.net.MistyNetwork;

/**
 * A Mistly player's profile, as a Discord card: their head over a banner, their name, whether
 * they play (and for how long), what they play on with a button to join them (shown to their
 * friends, when they share it), your friends in common, and add or write to them.
 */
public final class ProfileScreen extends MistyScreen {
	private static final int W = 250;
	private static final int BANNER = 44;
	private static final int HEAD = 40;
	private static final int PAD = 12;
	private static final int ROW = 18;
	private static final int GAP = 4;
	private static final int PLAYING_H = 46;

	private final String uuid;
	private final String name;
	private MistyNetwork.Profile profile;
	private boolean loading = true;
	private boolean asking;

	public ProfileScreen(final String uuid, final String name, final GuiScreen parent) {
		super(parent);
		this.uuid = uuid;
		this.name = name;
		this.load();
	}

	private void load() {
		MistyNetwork.profile(this.uuid, found -> {
			this.profile = found;
			this.loading = false;
			if (this.mc != null && this.mc.currentScreen == this) {
				this.rebuild();
			}
		});
	}

	@Override
	protected float veil() {
		return 0.6F;
	}

	private int frameW() {
		return Math.min(this.width - 20, W);
	}

	private int frameH() {
		return BANNER + HEAD / 2 + 8 + 12 + 12 + 16 + PLAYING_H + 8 + 12 + 10 + ROW + GAP + ROW + PAD;
	}

	private int frameX() {
		return (this.width - this.frameW()) / 2;
	}

	private int frameY() {
		return Math.max(4, (this.height - this.frameH()) / 2);
	}

	private int playingY() {
		return this.frameY() + BANNER + HEAD / 2 + 8 + 12 + 12 + 16;
	}

	private boolean self() {
		java.util.UUID me = MistyNetwork.selfId();
		return me != null && me.equals(Heads.id(this.uuid));
	}

	@Override
	public void initGui() {
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		final MistyNetwork.Profile p = this.profile;
		if (p != null && "game".equals(p.status) && !p.server.isEmpty()) {
			boolean here = ServerJoin.here(p.server);
			int joinW = 70;
			MistyButton join = this.add(new MistyButton(x + inner - joinW - 8, this.playingY() + (PLAYING_H - ROW) / 2, joinW, ROW,
				I18n.format(here ? "misty.profile.here" : "misty.profile.join"), () -> ServerJoin.join(p.server)).primary());
			join.enabled = !here;
		}
		int y = this.frameY() + this.frameH() - PAD - ROW - GAP - ROW;
		if (p != null && !this.self()) {
			int half = (inner - GAP) / 2;
			String label = I18n.format(this.asking ? "misty.profile.sending" : p.friend ? "misty.profile.friends"
				: "sent".equals(p.pending) ? "misty.profile.sent" : "received".equals(p.pending) ? "misty.profile.accept" : "misty.profile.add");
			MistyButton add = this.add(new MistyButton(x, y, p.friend ? half : inner, ROW, label, this::addFriend));
			add.enabled = !this.asking && !p.friend && !"sent".equals(p.pending);
			if (p.friend) {
				this.add(new MistyButton(x + half + GAP, y, inner - half - GAP, ROW, I18n.format("misty.profile.message"),
					() -> this.mc.displayGuiScreen(new ConversationsScreen(this.uuid, this))));
			}
		}
		this.add(new MistyButton(x, y + ROW + GAP, inner, ROW, I18n.format("gui.done"), () -> this.mc.displayGuiScreen(this.parent)).primary());
	}

	private void addFriend() {
		this.asking = true;
		this.rebuild();
		MistyNetwork.requestFriend(this.uuid, status -> {
			this.asking = false;
			this.load();
			this.rebuild();
		});
	}

	@Override
	protected void drawUnder(final int mouseX, final int mouseY) {
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		Ui.gradient(fx + 1, fy + 1, fx + fw - 1, fy + BANNER, 0xFF4F7BE0, 0xFF1C2E5C);
		Ui.card(fx + PAD, this.playingY(), fw - 2 * PAD, PLAYING_H, 0xFF111A30, Ui.BORDER);
	}

	@Override
	protected void drawOver(final int mouseX, final int mouseY) {
		int fx = this.frameX();
		int fy = this.frameY();
		int x = fx + PAD;
		MistyNetwork.Profile p = this.profile;
		String status = p == null ? "" : p.status;
		String shown = p != null && !p.name.isEmpty() ? p.name : this.name;
		// the head over the banner, in a ring, and the status dot
		int hy = fy + BANNER - HEAD / 2;
		Ui.fill(x - 3, hy - 3, x + HEAD + 3, hy + HEAD + 3, 0xFF0B1120);
		Heads.draw(this.uuid, shown, x, hy, HEAD);
		int dot = "game".equals(status) ? 0xFF43B581 : "launcher".equals(status) ? 0xFF9CC0FF : 0xFF747F8D;
		Ui.fill(x + HEAD - 7, hy + HEAD - 7, x + HEAD + 3, hy + HEAD + 3, 0xFF0B1120);
		Ui.fill(x + HEAD - 5, hy + HEAD - 5, x + HEAD + 1, hy + HEAD + 1, dot);
		int y = fy + BANNER + HEAD / 2 + 8;
		Ui.text(shown, x, y, Ui.TEXT);
		if (p != null && p.staff) {
			Ui.text("\u2714", x + Ui.width(shown) + 4, y, Ui.ACCENT);
		}
		y += 12;
		String line = this.loading ? I18n.format("misty.profile.loading")
			: p == null ? I18n.format("misty.profile.failed")
			: "game".equals(status) ? I18n.format("misty.profile.game", duration(p.since))
			: "launcher".equals(status) ? I18n.format("misty.profile.launcher")
			: I18n.format("misty.profile.offline");
		Ui.text(line, x, y, "game".equals(status) ? 0xFF43B581 : Ui.MUTED);
		int py = this.playingY();
		Ui.text(I18n.format("misty.profile.playing"), x, py - 11, Ui.DIM);
		String playing;
		int color = Ui.MUTED;
		if (p == null || !"game".equals(status)) {
			playing = I18n.format("misty.profile.notPlaying");
			color = Ui.DIM;
		} else if (!p.server.isEmpty()) {
			playing = p.server;
			color = Ui.TEXT;
		} else if ("menu".equals(p.activity)) {
			playing = I18n.format("misty.profile.menu");
		} else if ("singleplayer".equals(p.activity)) {
			playing = I18n.format("misty.profile.singleplayer");
		} else if ("lan".equals(p.activity)) {
			playing = I18n.format("misty.profile.lan");
		} else if ("hidden".equals(p.activity)) {
			playing = I18n.format("misty.profile.hidden");
		} else if ("server".equals(p.activity) || !p.friend && !this.self()) {
			playing = I18n.format("misty.profile.friendsOnly");
		} else {
			playing = I18n.format("misty.profile.solo");
		}
		int textW = this.frameW() - 2 * PAD - 16 - (p != null && !p.server.isEmpty() ? 78 : 0);
		Ui.text(Ui.font().trimStringToWidth(playing, textW), x + 8, py + (PLAYING_H - 8) / 2, color);
		if (p != null && !this.self()) {
			Ui.text(p.mutual == 0 ? I18n.format("misty.profile.noMutual") : I18n.format("misty.profile.mutual", p.mutual), x, py + PLAYING_H + 8, Ui.MUTED);
		}
	}

	/** "12 min", "2 h 05". */
	private static String duration(final long seconds) {
		long minutes = Math.max(1, seconds / 60);
		return minutes < 60 ? minutes + " min" : minutes / 60 + " h " + String.format(java.util.Locale.ROOT, "%02d", minutes % 60);
	}
}
