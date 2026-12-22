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

package online.mistylauncher.client.ui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.TextComponent;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.features.ServerJoin;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.net.MistyPlayers;
import org.jspecify.annotations.Nullable;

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
	private MistyNetwork.@Nullable Profile profile;
	private boolean loading = true;
	private boolean asking;

	public ProfileScreen(final String uuid, final String name, final @Nullable Screen parent) {
		super(new TextComponent(name), parent);
		this.uuid = uuid;
		this.name = name;
		this.load();
	}

	private void load() {
		MistyNetwork.profile(this.uuid, found -> {
			this.profile = found;
			this.loading = false;
			this.rebuild();
		});
	}

	private void rebuild() {
		if (this.minecraft != null && Versions.screen() == this) {
			this.init(this.minecraft, this.width, this.height);
		}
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
		return MistyPlayers.isSelf(Heads.id(this.uuid));
	}

	@Override
	protected void init() {
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		MistyNetwork.Profile p = this.profile;
		if (p != null && "game".equals(p.status()) && !p.server().isEmpty()) {
			boolean here = ServerJoin.here(p.server());
			int joinW = 70;
			MistyButton join = new MistyButton(x + inner - joinW - 8, this.playingY() + (PLAYING_H - ROW) / 2, joinW, ROW,
				new TextComponent(I18n.get(here ? "misty.profile.here" : "misty.profile.join")), () -> ServerJoin.join(p.server())).primary();
			join.active = !here;
			this.addButton(join);
		}
		int y = this.frameY() + this.frameH() - PAD - ROW - GAP - ROW;
		if (p != null && !this.self()) {
			int half = (inner - GAP) / 2;
			String label = I18n.get(this.asking ? "misty.profile.sending" : p.friend() ? "misty.profile.friends"
				: "sent".equals(p.pending()) ? "misty.profile.sent" : "received".equals(p.pending()) ? "misty.profile.accept" : "misty.profile.add");
			MistyButton add = new MistyButton(x, y, p.friend() ? half : inner, ROW, new TextComponent(label), this::addFriend);
			add.active = !this.asking && !p.friend() && !"sent".equals(p.pending());
			this.addButton(add);
			if (p.friend()) {
				this.addButton(new MistyButton(x + half + GAP, y, inner - half - GAP, ROW, new TextComponent(I18n.get("misty.profile.message")),
					() -> Versions.setScreen(new ConversationsScreen(this.uuid, this))));
			}
		}
		this.addButton(new MistyButton(x, y + ROW + GAP, inner, ROW, new TextComponent(I18n.get("gui.done")), this::onClose).primary());
	}

	private void addFriend() {
		this.asking = true;
		this.rebuild();
		MistyNetwork.requestFriend(this.uuid, status -> {
			this.asking = false;
			this.load();
		});
	}

	@Override
	public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY, final float a) {
		super.renderBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(graphics, fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		graphics.fillGradient(fx + 1, fy + 1, fx + fw - 1, fy + BANNER, 0xFF4F7BE0, 0xFF1C2E5C);
		Ui.card(graphics, fx + PAD, this.playingY(), fw - 2 * PAD, PLAYING_H, 0xFF111A30, Ui.BORDER);
	}

	@Override
	public void render(final int mouseX, final int mouseY, final float a) { GuiGraphics graphics = new GuiGraphics();
		super.render(mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int x = fx + PAD;
		MistyNetwork.Profile p = this.profile;
		String status = p == null ? "" : p.status();
		String shown = p != null && !p.name().isEmpty() ? p.name() : this.name;
		int hy = fy + BANNER - HEAD / 2;
		graphics.fill(x - 3, hy - 3, x + HEAD + 3, hy + HEAD + 3, 0xFF0B1120);
		Heads.draw(graphics, this.uuid, shown, x, hy, HEAD);
		int dot = "game".equals(status) ? 0xFF43B581 : "launcher".equals(status) ? 0xFF9CC0FF : 0xFF747F8D;
		graphics.fill(x + HEAD - 7, hy + HEAD - 7, x + HEAD + 3, hy + HEAD + 3, 0xFF0B1120);
		graphics.fill(x + HEAD - 5, hy + HEAD - 5, x + HEAD + 1, hy + HEAD + 1, dot);
		int y = fy + BANNER + HEAD / 2 + 8;
		graphics.drawString(this.font, shown, x, y, Ui.TEXT, false);
		if (p != null && p.staff()) {
			graphics.drawString(this.font, "\u2714", x + this.font.width(shown) + 4, y, Ui.ACCENT, false);
		}
		y += 12;
		String line = this.loading ? I18n.get("misty.profile.loading")
			: p == null ? I18n.get("misty.profile.failed")
			: "game".equals(status) ? I18n.get("misty.profile.game", duration(p.since()))
			: "launcher".equals(status) ? I18n.get("misty.profile.launcher")
			: I18n.get("misty.profile.offline");
		graphics.drawString(this.font, line, x, y, "game".equals(status) ? 0xFF43B581 : Ui.MUTED, false);
		int py = this.playingY();
		graphics.drawString(this.font, I18n.get("misty.profile.playing"), x, py - 11, Ui.DIM, false);
		String playing;
		int color = Ui.MUTED;
		if (p == null || !"game".equals(status)) {
			playing = I18n.get("misty.profile.notPlaying");
			color = Ui.DIM;
		} else if (!p.server().isEmpty()) {
			playing = p.server();
			color = Ui.TEXT;
		} else {
			playing = I18n.get(switch (p.activity()) {
				case "menu" -> "misty.profile.menu";
				case "singleplayer" -> "misty.profile.singleplayer";
				case "lan" -> "misty.profile.lan";
				case "hidden" -> "misty.profile.hidden";
				case "server" -> "misty.profile.friendsOnly";
				default -> p.friend() || this.self() ? "misty.profile.solo" : "misty.profile.friendsOnly";
			});
		}
		int textW = this.frameW() - 2 * PAD - 16 - (p != null && !p.server().isEmpty() ? 78 : 0);
		graphics.drawString(this.font, this.font.substrByWidth(playing, textW), x + 8, py + (PLAYING_H - 8) / 2, color, false);
		if (p != null && !this.self()) {
			int n = p.mutual().size();
			graphics.drawString(this.font, n == 0 ? I18n.get("misty.profile.noMutual") : I18n.get("misty.profile.mutual", n), x, py + PLAYING_H + 8, Ui.MUTED, false);
		}
	}

	private static String duration(final long seconds) {
		long minutes = Math.max(1, seconds / 60);
		return minutes < 60 ? minutes + " min" : minutes / 60 + " h " + String.format(java.util.Locale.ROOT, "%02d", minutes % 60);
	}
}
