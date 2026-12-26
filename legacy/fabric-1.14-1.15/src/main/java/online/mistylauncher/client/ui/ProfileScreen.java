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

import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.features.ServerJoin;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.net.MistyPlayers;
import online.mistylauncher.client.view.ProfileView;
import org.jspecify.annotations.Nullable;

/**
 * A player's Mistly profile ({@link ProfileView}): who they are, what they play on (a friend who
 * shares it, with a button to join them), your friends in common, and the friend request.
 */
public final class ProfileScreen extends ViewScreen {
	private static final ProfileView VIEW = new ProfileView();

	private final String uuid;
	private final String name;
	private MistyNetwork.@Nullable Profile profile;
	private boolean loading = true;
	/** A friend request on its way (the button waits). */
	private boolean asking;

	public ProfileScreen(final String uuid, final String name, final @Nullable Screen parent) {
		super(new net.minecraft.network.chat.TextComponent(name), parent, VIEW);
		this.uuid = uuid;
		this.name = name;
		this.load();
	}

	private void load() {
		MistyNetwork.profile(this.uuid, found -> {
			this.profile = found;
			this.loading = false;
			this.show();
		});
	}

	@Override
	protected void fill() {
		VIEW.clear(this.uuid, this.name, text("gui.back"), this::onClose, this::changed);
		this.show();
		VIEW.enter();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, Heads::head, time, mouseX, mouseY);
	}

	private static String text(final String key, final Object... with) {
		return new net.minecraft.network.chat.TranslatableComponent(key, with).getString();
	}

	private boolean self() {
		return MistyPlayers.isSelf(id(this.uuid));
	}

	private static UUID id(final String uuid) {
		try {
			String hex = uuid.replace("-", "");
			return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16, 32), 16));
		} catch (RuntimeException e) {
			return new UUID(0L, 0L);
		}
	}

	/** Puts in the view what is known now. */
	private void show() {
		if (VIEW.owner != this) {
			return;
		}
		VIEW.actions();
		MistyNetwork.Profile p = this.profile;
		if (p == null) {
			VIEW.state = text(this.loading ? "misty.profile.loading" : "misty.profile.failed");
			VIEW.playing = this.loading ? null : "";
			return;
		}
		boolean playing = "game".equals(p.status());
		boolean launcher = "launcher".equals(p.status());
		boolean server = playing && !p.server().isEmpty();
		if (!p.name().isEmpty()) {
			VIEW.name = p.name();
		}
		VIEW.light = playing ? ProfileView.PLAYING : launcher ? ProfileView.LAUNCHER : ProfileView.AWAY;
		VIEW.state = playing ? text("misty.profile.game", duration(p.since())) : text(launcher ? "misty.profile.launcher" : "misty.profile.offline");
		VIEW.about = text("misty.profile.playing");
		VIEW.place = server;
		VIEW.playing = server ? p.server() : text(playing ? this.where(p) : "misty.profile.notPlaying");
		if (p.staff()) {
			VIEW.team(text("misty.wardrobe.locked.team"));
		}
		if (server) {
			boolean here = ServerJoin.here(p.server());
			VIEW.join(text(here ? "misty.profile.here" : "misty.profile.join"), here ? null : () -> ServerJoin.join(p.server()));
		}
		if (this.self()) {
			return;
		}
		int common = p.mutual().size();
		VIEW.mutual = common == 0 ? text("misty.profile.noMutual") : text("misty.profile.mutual", common);
		if (p.friend()) {
			VIEW.first("message", text("misty.profile.message"), () -> Versions.setScreen(new ConversationsScreen(this.uuid, this)));
			VIEW.second("check", text("misty.profile.friends"), null);
		} else if (this.asking) {
			VIEW.first("user", text("misty.profile.sending"), null);
		} else if ("sent".equals(p.pending())) {
			VIEW.first("check", text("misty.profile.sent"), null);
		} else {
			VIEW.first("user", text("received".equals(p.pending()) ? "misty.profile.accept" : "misty.profile.add"), this::addFriend);
		}
	}

	/** Where they are when there is no server to show: the menus, alone, on LAN, a hidden server. */
	private String where(final MistyNetwork.Profile p) {
		return switch (p.activity()) {
			case "menu" -> "misty.profile.menu";
			case "singleplayer" -> "misty.profile.singleplayer";
			case "lan" -> "misty.profile.lan";
			case "hidden" -> "misty.profile.hidden";
			case "server" -> "misty.profile.friendsOnly";
			// a game too old to say
			default -> p.friend() || this.self() ? "misty.profile.solo" : "misty.profile.friendsOnly";
		};
	}

	private void addFriend() {
		this.asking = true;
		this.show();
		MistyNetwork.requestFriend(this.uuid, status -> {
			this.asking = false;
			this.show();
			// the profile again: "friends" once accepted, "sent" otherwise
			this.load();
		});
	}

	/** "12 min", "2 h 05". */
	private static String duration(final long seconds) {
		long minutes = Math.max(1, seconds / 60);
		return minutes < 60 ? minutes + " min" : minutes / 60 + " h " + String.format(Locale.ROOT, "%02d", minutes % 60);
	}
}
