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

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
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
	/** The card's "playing" box. */
	private static final int PLAYING_H = 46;

	private final String uuid;
	private final String name;
	private MistyNetwork.@Nullable Profile profile;
	private boolean loading = true;
	/** A friend request on its way (the button waits). */
	private boolean asking;

	public ProfileScreen(final String uuid, final String name, final @Nullable Screen parent) {
		super(Component.literal(name), parent);
		this.uuid = uuid;
		this.name = name;
		this.load();
	}

	private void load() {
		MistyNetwork.profile(this.uuid, found -> {
			this.profile = found;
			this.loading = false;
			if (Versions.screen() == this) {
				this.rebuildWidgets();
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

	/** Top of the "playing" box. */
	private int playingY() {
		return this.frameY() + BANNER + HEAD / 2 + 8 + 12 + 12 + 16;
	}

	private boolean self() {
		return MistyPlayers.isSelf(id(this.uuid));
	}

	private static java.util.UUID id(final String uuid) {
		try {
			String hex = uuid.replace("-", "");
			return new java.util.UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16, 32), 16));
		} catch (RuntimeException e) {
			return new java.util.UUID(0L, 0L);
		}
	}

	@Override
	protected void init() {
		int x = this.frameX() + PAD;
		int inner = this.frameW() - 2 * PAD;
		MistyNetwork.Profile p = this.profile;
		// join: on the box of what they play on
		if (p != null && "game".equals(p.status()) && !p.server().isEmpty()) {
			boolean here = ServerJoin.here(p.server());
			int joinW = 70;
			MistyButton join = new MistyButton(x + inner - joinW - 8, this.playingY() + (PLAYING_H - ROW) / 2, joinW, ROW,
				Component.translatable(here ? "misty.profile.here" : "misty.profile.join"), () -> ServerJoin.join(p.server())).primary();
			join.active = !here;
			this.addRenderableWidget(join);
		}
		int y = this.frameY() + this.frameH() - PAD - ROW - GAP - ROW;
		if (p != null && !this.self()) {
			int half = (inner - GAP) / 2;
			Component label = Component.translatable(this.asking ? "misty.profile.sending" : p.friend() ? "misty.profile.friends"
				: "sent".equals(p.pending()) ? "misty.profile.sent" : "received".equals(p.pending()) ? "misty.profile.accept" : "misty.profile.add");
			MistyButton add = new MistyButton(x, y, p.friend() ? half : inner, ROW, label, this::addFriend);
			add.active = !this.asking && !p.friend() && !"sent".equals(p.pending());
			this.addRenderableWidget(add);
			if (p.friend()) {
				this.addRenderableWidget(new MistyButton(x + half + GAP, y, inner - half - GAP, ROW, Component.translatable("misty.profile.message"),
					() -> Versions.setScreen(new ConversationsScreen(this.uuid, this))));
			}
		}
		this.addRenderableWidget(new MistyButton(x, y + ROW + GAP, inner, ROW, CommonComponents.GUI_DONE, this::onClose).primary());
	}

	private void addFriend() {
		this.asking = true;
		this.rebuildWidgets();
		MistyNetwork.requestFriend(this.uuid, status -> {
			this.asking = false;
			// the profile again: "friends" once accepted, "sent" otherwise
			this.load();
			if (Versions.screen() == this) {
				this.rebuildWidgets();
			}
		});
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int fw = this.frameW();
		Ui.card(graphics, fx, fy, fw, this.frameH(), 0xF00B1120, 0x33FFFFFF);
		// the banner, in the Mistly blue, lighter at the top
		for (int i = 0; i < BANNER - 1; i++) {
			float k = i / (float)BANNER;
			graphics.fill(fx + 1, fy + 1 + i, fx + fw - 1, fy + 2 + i, mix(0xFF4F7BE0, 0xFF1C2E5C, k));
		}
		// the box of what they play on
		Ui.card(graphics, fx + PAD, this.playingY(), fw - 2 * PAD, PLAYING_H, 0xFF111A30, Ui.BORDER);
	}

	private static int mix(final int from, final int to, final float k) {
		int r = (int)(((from >> 16) & 0xFF) * (1 - k) + ((to >> 16) & 0xFF) * k);
		int g = (int)(((from >> 8) & 0xFF) * (1 - k) + ((to >> 8) & 0xFF) * k);
		int b = (int)((from & 0xFF) * (1 - k) + (to & 0xFF) * k);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int fx = this.frameX();
		int fy = this.frameY();
		int x = fx + PAD;
		MistyNetwork.Profile p = this.profile;
		String status = p == null ? "" : p.status();
		// the head over the banner, in a ring, and the status dot
		int hx = x;
		int hy = fy + BANNER - HEAD / 2;
		graphics.fill(hx - 3, hy - 3, hx + HEAD + 3, hy + HEAD + 3, 0xFF0B1120);
		Heads.draw(graphics, this.uuid, p != null && !p.name().isEmpty() ? p.name() : this.name, hx, hy, HEAD);
		int dot = "game".equals(status) ? 0xFF43B581 : "launcher".equals(status) ? 0xFF9CC0FF : 0xFF747F8D;
		graphics.fill(hx + HEAD - 7, hy + HEAD - 7, hx + HEAD + 3, hy + HEAD + 3, 0xFF0B1120);
		graphics.fill(hx + HEAD - 5, hy + HEAD - 5, hx + HEAD + 1, hy + HEAD + 1, dot);
		// the name, and the Mistly team's check
		int y = fy + BANNER + HEAD / 2 + 8;
		String shown = p != null && !p.name().isEmpty() ? p.name() : this.name;
		graphics.text(this.font, Component.literal(shown), x, y, Ui.TEXT, false);
		if (p != null && p.staff()) {
			graphics.text(this.font, Component.literal("✔"), x + this.font.width(shown) + 4, y, Ui.ACCENT, false);
		}
		y += 12;
		Component line = this.loading ? Component.translatable("misty.profile.loading")
			: p == null ? Component.translatable("misty.profile.failed")
			: "game".equals(status) ? Component.translatable("misty.profile.game", duration(p.since()))
			: "launcher".equals(status) ? Component.translatable("misty.profile.launcher")
			: Component.translatable("misty.profile.offline");
		graphics.text(this.font, line, x, y, "game".equals(status) ? 0xFF43B581 : Ui.MUTED, false);
		// what they play on
		int py = this.playingY();
		graphics.text(this.font, Component.translatable("misty.profile.playing"), x, py - 11, Ui.DIM, false);
		Component playing;
		int color = Ui.TEXT;
		if (p == null || !"game".equals(status)) {
			playing = Component.translatable("misty.profile.notPlaying");
			color = Ui.DIM;
		} else if (!p.server().isEmpty()) {
			playing = Component.literal(p.server());
		} else {
			// where they are without a server to show: the menus, alone, on LAN, a hidden server
			color = Ui.MUTED;
			playing = switch (p.activity()) {
				case "menu" -> Component.translatable("misty.profile.menu");
				case "singleplayer" -> Component.translatable("misty.profile.singleplayer");
				case "lan" -> Component.translatable("misty.profile.lan");
				case "hidden" -> Component.translatable("misty.profile.hidden");
				case "server" -> Component.translatable("misty.profile.friendsOnly");
				// a game too old to say
				default -> Component.translatable(p.friend() || this.self() ? "misty.profile.solo" : "misty.profile.friendsOnly");
			};
		}
		int textW = this.frameW() - 2 * PAD - 16 - (p != null && !p.server().isEmpty() ? 78 : 0);
		int ty = py + (PLAYING_H - 9) / 2;
		for (net.minecraft.util.FormattedCharSequence part : this.font.split(playing, textW)) {
			graphics.text(this.font, part, x + 8, ty, color, false);
			break;
		}
		// friends in common
		if (p != null && !this.self()) {
			int my = py + PLAYING_H + 8;
			int n = p.mutual().size();
			graphics.text(this.font, n == 0 ? Component.translatable("misty.profile.noMutual") : Component.translatable("misty.profile.mutual", n), x, my, Ui.MUTED, false);
		}
	}

	/** "12 min", "2 h 05". */
	private static String duration(final long seconds) {
		long minutes = Math.max(1, seconds / 60);
		return minutes < 60 ? minutes + " min" : minutes / 60 + " h " + String.format(java.util.Locale.ROOT, "%02d", minutes % 60);
	}
}
