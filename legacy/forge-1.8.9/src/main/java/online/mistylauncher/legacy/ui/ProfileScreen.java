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

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.ProfileView;
import online.mistylauncher.legacy.features.ServerJoin;
import online.mistylauncher.legacy.net.MistyNetwork;

/**
 * A player's Mistly profile ({@link ProfileView}): who they are, what they play on (a friend who
 * shares it, with a button to join them), your friends in common, and the friend request.
 */
public final class ProfileScreen extends ViewScreen {
	private static final ProfileView VIEW = new ProfileView();

	private final String uuid;
	private final String name;
	private MistyNetwork.Profile profile;
	private boolean loading = true;
	/** A friend request on its way (the button waits). */
	private boolean asking;

	public ProfileScreen(final String uuid, final String name, final GuiScreen parent) {
		super(parent, VIEW);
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
		VIEW.clear(this.uuid, this.name, text("gui.back"), this::back, this::changed);
		this.show();
		VIEW.enter();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, Heads::head, time, mouseX, mouseY);
	}

	private static String text(final String key, final Object... with) {
		return I18n.format(key, with);
	}

	private boolean self() {
		return Heads.id(this.uuid).equals(MistyNetwork.selfId());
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
		boolean playing = "game".equals(p.status);
		boolean launcher = "launcher".equals(p.status);
		boolean server = playing && !p.server.isEmpty();
		if (!p.name.isEmpty()) {
			VIEW.name = p.name;
		}
		VIEW.light = playing ? ProfileView.PLAYING : launcher ? ProfileView.LAUNCHER : ProfileView.AWAY;
		VIEW.state = playing ? text("misty.profile.game", duration(p.since)) : text(launcher ? "misty.profile.launcher" : "misty.profile.offline");
		VIEW.about = text("misty.profile.playing");
		VIEW.place = server;
		VIEW.playing = server ? p.server : text(playing ? this.where(p) : "misty.profile.notPlaying");
		if (p.staff) {
			VIEW.team(text("misty.wardrobe.locked.team"));
		}
		if (server) {
			boolean here = ServerJoin.here(p.server);
			VIEW.join(text(here ? "misty.profile.here" : "misty.profile.join"), here ? null : () -> ServerJoin.join(p.server));
		}
		if (this.self()) {
			return;
		}
		int common = p.mutual;
		VIEW.mutual = common == 0 ? text("misty.profile.noMutual") : text("misty.profile.mutual", common);
		if (p.friend) {
			VIEW.first("message", text("misty.profile.message"), () -> Minecraft.getMinecraft().displayGuiScreen(new ConversationsScreen(this.uuid, this)));
			VIEW.second("check", text("misty.profile.friends"), null);
		} else if (this.asking) {
			VIEW.first("user", text("misty.profile.sending"), null);
		} else if ("sent".equals(p.pending)) {
			VIEW.first("check", text("misty.profile.sent"), null);
		} else {
			VIEW.first("user", text("received".equals(p.pending) ? "misty.profile.accept" : "misty.profile.add"), this::addFriend);
		}
	}

	/** Where they are when there is no server to show: the menus, alone, on LAN, a hidden server. */
	private String where(final MistyNetwork.Profile p) {
		switch (p.activity) {
			case "menu":
			case "singleplayer":
			case "lan":
			case "hidden":
				return "misty.profile." + p.activity;
			case "server":
				return "misty.profile.friendsOnly";
			default:
				// a game too old to say
				return p.friend || this.self() ? "misty.profile.solo" : "misty.profile.friendsOnly";
		}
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
