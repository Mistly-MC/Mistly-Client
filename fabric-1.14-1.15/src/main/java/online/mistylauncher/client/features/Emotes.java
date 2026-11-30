package online.mistylauncher.client.features;

import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import online.mistylauncher.client.compat.Versions;
import org.jspecify.annotations.Nullable;

/**
 * The Mistly emotes, the same as the launcher's (its wardrobe plays them on the player, from the
 * website's emotes.bbmodel): picked in game with the emote wheel ({@link EmoteWheelScreen}, held
 * key, B by default).
 *
 * <p>{@link #play} is where an emote starts: for now it only remembers which one and since when,
 * and says it on the action bar; the animation of the player (and showing it to the others) plugs
 * in there.
 */
public final class Emotes {
	/** An emote: its id (the launcher's and the website's name) and its colour on the wheel. */
	public record Emote(String id, int color) {
		public Component name() {
			return new net.minecraft.network.chat.TranslatableComponent("misty.emote." + this.id);
		}
	}

	/** In the order of the wheel, clockwise from the top. */
	public static final List<Emote> ALL = List.of(
		new Emote("wave", 0xFF9CC0FF),
		new Emote("clap", 0xFFFFC46B),
		new Emote("dance", 0xFFC9A8FF),
		new Emote("cheer", 0xFF7BE0A0),
		new Emote("facepalm", 0xFFFF9C9C),
		new Emote("hug", 0xFFFF9CB7));

	private static @Nullable KeyMapping key;
	private static @Nullable Emote current;
	private static long startedAt;

	private Emotes() {
	}

	public static void bind(final KeyMapping emoteKey) {
		key = emoteKey;
	}

	/** The key that opens the wheel (held: released over an emote, it plays it). */
	public static @Nullable KeyMapping key() {
		return key;
	}

	/** Each tick: the key opens the wheel in game (not in a menu). */
	public static void tick(final net.minecraft.client.Minecraft minecraft) {
		if (key == null) {
			return;
		}
		while (key.consumeClick()) {
			if (Versions.screen() == null && minecraft.player != null) {
				Versions.setScreen(new EmoteWheelScreen());
			}
		}
	}

	/** Starts an emote. */
	public static void play(final Emote emote) {
		current = emote;
		startedAt = Util.getMillis();
		Versions.overlayMessage(new net.minecraft.network.chat.TranslatableComponent("misty.emote.playing", emote.name()));
	}

	/** The emote played last (null: none yet). */
	public static @Nullable Emote current() {
		return current;
	}

	/** When it started (Util.getMillis()). */
	public static long startedAt() {
		return startedAt;
	}
}
