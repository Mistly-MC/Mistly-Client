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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.net.Chat;
import online.mistylauncher.client.net.MistyNetwork;
import online.mistylauncher.client.view.View;
import online.mistylauncher.client.view.WorldView;
import online.mistylauncher.client.world.HostedWorld;
import online.mistylauncher.client.world.WorldAddress;
import org.jspecify.annotations.Nullable;

/** One's world, open to other players ({@link WorldView}): opened, closed, and who comes in it. */
public final class WorldScreen extends ViewScreen {
	private static final WorldView VIEW = new WorldView();
	/** With the host. */
	private static final int PLACES = 9;
	private static final float SAID_FOR = 2.0F;

	/** What was shown at the last frame: it is filled again when that changes. */
	private @Nullable Object shown;
	private float copiedAt = -100.0F;

	public WorldScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.world.title"), parent, VIEW);
	}

	@Override
	protected void fill() {
		VIEW.page(false);
		this.show();
		VIEW.enter();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		if (!this.state().equals(this.shown)) {
			this.show();
		}
		VIEW.draw(canvas, Heads::head, time, mouseX, mouseY);
	}

	private static String text(final String key, final Object... with) {
		return Component.translatable(key, with).getString();
	}

	private boolean copied() {
		return View.clock() - this.copiedAt < SAID_FOR;
	}

	private Object state() {
		return List.of(HostedWorld.state(), HostedWorld.access(), HostedWorld.guests(), VIEW.inviting, this.copied(), VIEW.inviting ? friends() : 0);
	}

	private record Line(UUID id, String name, boolean invited) {
	}

	private static List<Line> friends() {
		List<Line> lines = new ArrayList<>();
		for (Chat.Friend friend : MistyNetwork.friends()) {
			UUID id = id(friend.uuid());
			if (id != null) {
				lines.add(new Line(id, friend.name(), HostedWorld.invited(id)));
			}
		}
		return lines;
	}

	private static @Nullable UUID id(final String uuid) {
		String hex = uuid.replace("-", "");
		return hex.matches("[0-9a-f]{32}") ? new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16), 16)) : null;
	}

	private void show() {
		if (VIEW.owner != this) {
			return;
		}
		HostedWorld.State state = HostedWorld.state();
		if (state != HostedWorld.State.OPEN && VIEW.inviting) {
			VIEW.page(false);
		}
		this.shown = this.state();
		VIEW.clear(this::changed, text("gui.back"), VIEW.inviting ? () -> this.page(false) : this::onClose);
		if (VIEW.inviting) {
			this.showFriends();
		} else {
			this.showWorld(state);
		}
		VIEW.filled();
	}

	private void page(final boolean inviting) {
		VIEW.page(inviting);
		this.show();
	}

	private void showWorld(final HostedWorld.State state) {
		boolean open = state == HostedWorld.State.OPEN;
		boolean opening = state == HostedWorld.State.OPENING;
		List<HostedWorld.Guest> guests = HostedWorld.guests();
		VIEW.title = text(open ? "misty.world.isOpen" : "misty.world.title");
		VIEW.light = open ? View.OK : state == HostedWorld.State.FAILED ? View.ALERT : View.DIM;
		VIEW.state = open ? text("misty.world.players", guests.size() + 1, PLACES)
			: text(opening ? "misty.world.opening" : state == HostedWorld.State.FAILED ? why(HostedWorld.failure()) : "misty.world.isClosed");
		String address = HostedWorld.address();
		VIEW.name = address.substring(0, address.length() - WorldAddress.SUFFIX.length());
		VIEW.domain = WorldAddress.SUFFIX;
		VIEW.who = text("misty.world.who");
		VIEW.empty = text(open ? "misty.world.nobody" : "misty.world.about");
		VIEW.copy(text(this.copied() ? "misty.world.copied" : "misty.world.copy"), () -> {
			Minecraft.getInstance().keyboardHandler.setClipboard(address);
			this.copiedAt = View.clock();
		});
		for (HostedWorld.Access access : HostedWorld.Access.values()) {
			String key = switch (access) {
				case FRIENDS -> "misty.world.friends";
				case MISTLY -> "misty.world.everyone";
				case INVITED -> "misty.world.invited";
			};
			VIEW.tab(text(key), access == HostedWorld.access(), () -> HostedWorld.access(access));
		}
		for (HostedWorld.Guest guest : guests) {
			VIEW.player(new WorldView.Player(guest.id().toString(), guest.name(), text("misty.world.exclude"), () -> HostedWorld.exclude(guest)));
		}
		if (open) {
			VIEW.first(text("misty.world.invite"), () -> this.page(true));
			VIEW.second(text("misty.world.close"), HostedWorld::close);
		} else if (opening) {
			VIEW.first(text("misty.world.close"), HostedWorld::close);
		} else {
			VIEW.first(text("misty.world.openIt"), HostedWorld::open);
		}
	}

	private static String why(final int status) {
		return switch (status) {
			case 401 -> "misty.world.signIn";
			case 403 -> "misty.world.refused";
			case 409 -> "misty.world.elsewhere";
			default -> "misty.world.unreachable";
		};
	}

	private void showFriends() {
		VIEW.title = text("misty.world.invite");
		VIEW.empty = text("misty.world.noFriends");
		for (Line friend : friends()) {
			VIEW.player(new WorldView.Player(friend.id().toString(), friend.name(), text(friend.invited() ? "misty.world.asked" : "misty.world.ask"),
				friend.invited() ? null : () -> this.invite(friend)));
		}
	}

	/** The friend can come in, and has the address in their conversation with you. */
	private void invite(final Line friend) {
		HostedWorld.invite(friend.id());
		String address = HostedWorld.address();
		MistyNetwork.sendMessage(friend.id().toString(), text("misty.world.message", address), (sent, wait) -> {
			if (sent != MistyNetwork.Sent.SENT) {
				online.mistylauncher.client.MistyClient.LOG.info("Mistly world: the invitation was not sent ({})", sent);
			}
		});
	}
}
