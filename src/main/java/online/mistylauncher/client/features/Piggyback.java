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


package online.mistylauncher.client.features;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.net.MistyPlayers;
import online.mistylauncher.client.view.NoticeView;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The piggyback, an emote for two Mistly players, only in their games (the server knows nothing
 * of it): you pick it on the wheel next to another Mistly player, who gets a small popup to
 * accept (Y) or not (N). Accepted, every Mistly player around sees you on their back, through the
 * Mistly network (the rider plays "piggyback" with the other player, the carrier "carry" with the
 * rider).
 *
 * <p>Only drawn: the mod never moves the rider (a player moved by a mod, up stairs or off the
 * ground, is what an anticheat takes for flying or a bot). The rider walks with the carrier
 * themselves; sneaking ends it for either, and so does walking too far apart, or leaving. Drawn
 * from 1.21.2 only (the game draws players from a render state there; before, it is not offered).
 */
public final class Piggyback {
	/** The rider's emote (on the wheel), and the carrier's answer. */
	public static final String RIDE = "piggyback";
	public static final String CARRY = "carry";

	/** How near the other player must be to ask (blocks). */
	private static final double ASK_RANGE = 3.0;
	/** Further apart than this, the piggyback ends (the rider stopped following, a teleport). */
	private static final double KEEP_RANGE = 8.0;
	/** The rider can be drawn on the carrier's back in this version. */
	//? if >=1.21.2 {
	public static final boolean DRAWN = true;
	//?} else {
	/*public static final boolean DRAWN = false;
	*///?}
	/** An unanswered ask ends after this long (ms). */
	private static final long ASK_TIMEOUT = 20_000L;
	/** The network says the emotes each second: the rider has this long to show up (ms). */
	private static final long GRACE = 4_000L;
	/** Where the rider is drawn, behind the carrier (blocks), where the game draws the offset (1.21.2+). */
	private static final double DRAWN_BEHIND = 0.28;

	private static @Nullable KeyMapping acceptKey;
	private static @Nullable KeyMapping declineKey;
	/** When you asked (or accepted), System.currentTimeMillis(). */
	private static long since;
	/** You ride (the other player accepted). */
	private static boolean riding;
	/** Who asks to ride on your back (the popup), null: nobody. */
	private static final NoticeView NOTICE = new NoticeView();
	private static @Nullable UUID asking;
	private static Component askingName = Component.empty();
	/** The asks you said no to (player → when it started), not shown again. */
	private static final Map<UUID, Long> DECLINED = new HashMap<>();

	private Piggyback() {
	}

	public static void bind(final KeyMapping accept, final KeyMapping decline) {
		acceptKey = accept;
		declineKey = decline;
	}

	/** The key that accepts, as it is written on it; null: none. */
	public static @Nullable String acceptKeyName() {
		return acceptKey == null || acceptKey.isUnbound() ? null : Versions.keyName(acceptKey);
	}

	/** An emote for two (moved by this class, not stopped by walking). */
	public static boolean forTwo(final String id) {
		return RIDE.equals(id) || CARRY.equals(id);
	}

	/** A player's emote: yours from {@link Emotes}, the others' from the network. */
	private static MistyPlayers.@Nullable Emote emoteOf(final UUID player) {
		return MistyPlayers.isSelf(player) ? Emotes.mine() : MistyPlayers.emote(player);
	}

	/** The other player a player rides on or carries, once both are in it (null: not in a piggyback). */
	public static @Nullable UUID partner(final UUID player) {
		MistyPlayers.Emote emote = emoteOf(player);
		if (emote == null || !forTwo(emote.id()) || emote.with() == null) {
			return null;
		}
		MistyPlayers.Emote other = emoteOf(emote.with());
		String answer = RIDE.equals(emote.id()) ? CARRY : RIDE;
		return other != null && answer.equals(other.id()) && player.equals(other.with()) ? emote.with() : null;
	}

	/** Both players are in the piggyback (the asking alone is not shown). */
	public static boolean together(final UUID player) {
		return partner(player) != null;
	}

	/** This player rides on another one's back (and both are in it). */
	public static boolean rides(final UUID player) {
		MistyPlayers.Emote emote = emoteOf(player);
		return emote != null && RIDE.equals(emote.id()) && together(player);
	}

	/** The wheel's piggyback: asks the nearest Mistly player next to you. */
	static void ask(final Minecraft minecraft) {
		if (minecraft.player == null || minecraft.level == null) {
			return;
		}
		if (!DRAWN) {
			Versions.overlayMessage(Component.translatable("misty.piggyback.version"));
			return;
		}
		Player nearest = null;
		double best = ASK_RANGE * ASK_RANGE;
		for (Player other : minecraft.level.players()) {
			if (other == minecraft.player || !MistyPlayers.isMisty(other.getUUID()) || MistyPlayers.isSelf(other.getUUID())) {
				continue;
			}
			double d = other.distanceToSqr(minecraft.player);
			if (d <= best) {
				best = d;
				nearest = other;
			}
		}
		if (nearest == null) {
			Versions.overlayMessage(Component.translatable("misty.piggyback.nobody"));
			return;
		}
		Emotes.play(Emotes.find(RIDE), nearest.getUUID());
		since = System.currentTimeMillis();
		riding = false;
		Versions.overlayMessage(Component.translatable("misty.piggyback.asked", nearest.getName()));
	}

	/** Each tick: the keys of the popup, the asks you get, and the rider kept on the carrier's back. */
	static void tick(final Minecraft minecraft) {
		boolean accept = false;
		boolean decline = false;
		if (acceptKey != null) {
			while (acceptKey.consumeClick()) {
				accept = true;
			}
		}
		if (declineKey != null) {
			while (declineKey.consumeClick()) {
				decline = true;
			}
		}
		Player self = minecraft.player;
		if (self == null || minecraft.level == null) {
			asking = null;
			riding = false;
			return;
		}
		MistyPlayers.Emote mine = Emotes.mine();
		long now = System.currentTimeMillis();
		if (mine != null && RIDE.equals(mine.id()) && mine.with() != null) {
			ride(minecraft, self, mine.with(), now);
		} else if (mine != null && CARRY.equals(mine.id()) && mine.with() != null) {
			carry(minecraft, self, mine.with(), now);
		} else {
			riding = false;
		}
		// the asks: the nearest Mistly player who asks you, while you are free
		UUID from = null;
		Player fromPlayer = null;
		if (mine == null || !forTwo(mine.id())) {
			for (Player other : minecraft.level.players()) {
				MistyPlayers.Emote theirs = other == self ? null : MistyPlayers.emote(other.getUUID());
				if (theirs == null || !RIDE.equals(theirs.id()) || !MistyPlayers.isSelf(theirs.with() == null ? new UUID(0, 0) : theirs.with())
					|| other.distanceToSqr(self) > KEEP_RANGE * KEEP_RANGE) {
					continue;
				}
				Long no = DECLINED.get(other.getUUID());
				if (no != null && no == theirs.startedAt()) {
					continue;
				}
				from = other.getUUID();
				fromPlayer = other;
				break;
			}
		}
		asking = from;
		askingName = fromPlayer != null ? fromPlayer.getName() : Component.empty();
		if (asking != null && accept) {
			Emotes.play(Emotes.CARRY, asking);
			since = now;
			Versions.overlayMessage(Component.translatable("misty.piggyback.carrying", askingName));
			asking = null;
		} else if (asking != null && decline) {
			MistyPlayers.Emote theirs = MistyPlayers.emote(asking);
			DECLINED.put(asking, theirs != null ? theirs.startedAt() : 0L);
			asking = null;
		} else if (accept || decline) {
			// nobody asks for a piggyback: the keys answer the invitation that is shown
			online.mistylauncher.client.ui.Toasts.answer(accept);
		}
		DECLINED.keySet().removeIf(id -> MistyPlayers.emote(id) == null);
	}

	/** You asked, or you ride: kept behind the carrier once they accepted. */
	private static void ride(final Minecraft minecraft, final Player self, final UUID carrier, final long now) {
		Player other = minecraft.level.getPlayerByUUID(carrier);
		if (other == null || other.distanceToSqr(self) > KEEP_RANGE * KEEP_RANGE) {
			end(riding ? "misty.piggyback.ended" : "misty.piggyback.gone");
			return;
		}
		if (together(self.getUUID())) {
			// only drawn on the back: you are never moved (you walk with them yourself)
			if (!riding) {
				Versions.overlayMessage(Component.translatable("misty.piggyback.riding", other.getName()));
			}
			riding = true;
		} else if (riding) {
			end("misty.piggyback.ended");
		} else if (now - since > ASK_TIMEOUT) {
			end("misty.piggyback.declined");
		}
	}

	/** You carry: it ends when the rider gets down (or never shows up). */
	private static void carry(final Minecraft minecraft, final Player self, final UUID rider, final long now) {
		Player other = minecraft.level.getPlayerByUUID(rider);
		if (other == null || other.distanceToSqr(self) > KEEP_RANGE * KEEP_RANGE) {
			end("misty.piggyback.ended");
			return;
		}
		if (!together(self.getUUID()) && now - since > GRACE) {
			end("misty.piggyback.ended");
		}
	}

	private static void end(final String message) {
		riding = false;
		Emotes.stop();
		Versions.overlayMessage(Component.translatable(message));
	}

	/** A point behind a player turned this way (degrees), on the ground. */
	private static Vec3 behind(final float bodyYaw, final double distance) {
		double angle = Math.toRadians(bodyYaw);
		return new Vec3(Math.sin(angle) * distance, 0.0, -Math.cos(angle) * distance);
	}

	/**
	 * Where a rider is drawn, from where the game draws it: on the carrier's back (each frame, from
	 * both players' places in this frame, so the two never drift apart), null: not a rider.
	 */
	public static @Nullable Vec3 drawnOffset(final Player rider, final float partialTicks) {
		if (!rides(rider.getUUID()) || Minecraft.getInstance().level == null) {
			return null;
		}
		UUID carrierId = partner(rider.getUUID());
		Player carrier = carrierId == null ? null : Minecraft.getInstance().level.getPlayerByUUID(carrierId);
		if (carrier == null) {
			return null;
		}
		Vec3 at = carrier.getPosition(partialTicks).add(behind(carrierBody(carrier, partialTicks), DRAWN_BEHIND));
		return at.subtract(rider.getPosition(partialTicks));
	}

	/** The carrier's body yaw in this frame (the rider is drawn turned the same way). */
	public static float carrierBody(final Player carrier, final float partialTicks) {
		return carrier.yBodyRotO + net.minecraft.util.Mth.wrapDegrees(carrier.yBodyRot - carrier.yBodyRotO) * partialTicks;
	}

	/** The carrier of a rider, in this world (null: none). */
	public static @Nullable Player carrierOf(final Player rider) {
		UUID id = partner(rider.getUUID());
		return id == null || Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getPlayerByUUID(id);
	}

	/** The popup of an ask, at the top of the screen: who asks, and the keys to answer. */
	public static void render(final GuiGraphicsExtractor graphics, final Minecraft minecraft) {
		if (asking == null || Versions.guiHidden()) {
			NOTICE.gone();
			return;
		}
		Component title = Component.translatable("misty.piggyback.request", askingName);
		Component keys = Component.translatable("misty.piggyback.keys",
			acceptKey != null ? Versions.keyName(acceptKey) : "—",
			declineKey != null ? Versions.keyName(declineKey) : "—");
		NOTICE.draw(Painter.begin(graphics), "users", title.getString(), keys.getString(), 56.0F, View.clock());
		Painter.end();
	}
}
