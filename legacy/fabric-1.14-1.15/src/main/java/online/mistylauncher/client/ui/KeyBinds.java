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

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.view.Option;
import online.mistylauncher.client.view.Page;
import org.jspecify.annotations.Nullable;

/**
 * Mistly's keys, on the page of the interface: a click on one, then the next key pressed takes its
 * place. They are the game's own, the same as in its controls.
 */
public final class KeyBinds {
	private static final class Row implements Option.Key {
		final KeyMapping key;
		private String said;
		private @Nullable String clash;

		Row(final KeyMapping key) {
			this.key = key;
		}

		/** Reads it again: one of them changed. */
		void read() {
			this.said = this.key.isUnbound() ? "—" : Versions.keyName(this.key);
			this.clash = null;
			for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
				if (other != this.key && !this.key.isUnbound() && this.key.same(other)) {
					this.clash = Tiles.text("misty.look.key.also", Tiles.text(other.getName()));
					return;
				}
			}
		}

		@Override
		public String said() {
			return this.said;
		}

		@Override
		public @Nullable String clash() {
			return this.clash;
		}

		@Override
		public boolean waits() {
			return waiting == this;
		}

		@Override
		public boolean moved() {
			return !this.key.isDefault();
		}

		@Override
		public void ask() {
			waiting = this;
		}

		@Override
		public void reset() {
			put(this.key, this.key.getDefaultKey());
		}
	}

	/** The keys that others often use, where Mistly's were at first: the emotes, the conversations, the answers to a piggyback. */
	private static final Map<String, String> OLD = Map.of("key.misty.emotes", "key.keyboard.b", "key.misty.reply", "key.keyboard.r",
		"key.misty.piggyback_yes", "key.keyboard.y", "key.misty.piggyback_no", "key.keyboard.n");

	private static final List<Row> ROWS = new ArrayList<>();
	private static @Nullable Row waiting;

	private KeyBinds() {
	}

	private static boolean ours(final KeyMapping key) {
		return key.getName().startsWith("key.misty.");
	}

	/** At the start of the game, once: a key still where it was at first goes where it is now. One the player chose stays. */
	public static void moveOld(final Minecraft minecraft) {
		if (MistyClient.config().keysMoved) {
			return;
		}
		boolean moved = false;
		for (KeyMapping key : minecraft.options.keyMappings) {
			if (key.saveString().equals(OLD.get(key.getName()))) {
				key.setKey(key.getDefaultKey());
				moved = true;
			}
		}
		if (moved) {
			KeyMapping.resetMapping();
			minecraft.options.save();
		}
		MistyClient.config().keysMoved = true;
		MistyClient.config().save();
	}

	/** A line for each of them. */
	static void fill(final Page page) {
		stop();
		ROWS.clear();
		for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
			if (ours(key)) {
				Row row = new Row(key);
				row.read();
				ROWS.add(row);
				page.add(Option.key(Tiles.text(key.getName()), row, Tiles.text("misty.look.key.press"), Tiles.text("misty.look.key.tip"), Tiles.text("misty.look.key.reset")));
			}
		}
	}

	private static void put(final KeyMapping key, final InputConstants.Key on) {
		key.setKey(on);
		KeyMapping.resetMapping();
		Minecraft.getInstance().options.save();
		for (Row row : ROWS) {
			row.read();
		}
		GridScreen.keyChanged();
	}

	/** Nothing waits for a key any more. */
	static void stop() {
		waiting = null;
	}

	/** A key was pressed: false, none was waited for. Escape: it is on no key, as in the game's controls. */
	static boolean pressed(final InputConstants.Key on, final boolean escape) {
		Row row = waiting;
		if (row == null) {
			return false;
		}
		stop();
		put(row.key, escape ? InputConstants.UNKNOWN : on);
		return true;
	}

	/** The mouse was: its other buttons can be a key too, the left one says that one changed one's mind. */
	static boolean clicked(final int button, final boolean left) {
		if (left && waiting != null) {
			stop();
			return true;
		}
		return waiting != null && pressed(InputConstants.Type.MOUSE.getOrCreate(button), false);
	}
}
