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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import online.mistylauncher.client.keys.KeyPlaces;
import online.mistylauncher.client.view.Option;
import online.mistylauncher.client.view.Page;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.Keys;
import online.mistylauncher.legacy.features.KeyFile;
import online.mistylauncher.legacy.mixin.KeyBindingAccessor;
import org.lwjgl.input.Keyboard;

/**
 * Mistly's keys, on the page of the interface: a click on one, then the next key pressed takes its
 * place. They are the game's own, the same as in its controls.
 */
public final class KeyBinds {
	private static final class Row implements Option.Key {
		final KeyBinding key;
		private String said;
		private String clash;

		Row(final KeyBinding key) {
			this.key = key;
		}

		/** Reads it again: one of them changed. */
		void read() {
			this.said = this.key.getKeyCode() == 0 ? "—" : GameSettings.getKeyDisplayString(this.key.getKeyCode());
			this.clash = null;
			for (KeyBinding other : Minecraft.getMinecraft().gameSettings.keyBindings) {
				if (other != this.key && this.key.getKeyCode() != 0 && this.key.getKeyCode() == other.getKeyCode()) {
					this.clash = Tiles.text("misty.look.key.also", Tiles.text(other.getKeyDescription()));
					return;
				}
			}
		}

		@Override
		public String said() {
			return this.said;
		}

		@Override
		public String clash() {
			return this.clash;
		}

		@Override
		public boolean waits() {
			return waiting == this;
		}

		@Override
		public boolean moved() {
			return this.key.getKeyCode() != this.key.getKeyCodeDefault();
		}

		@Override
		public void ask() {
			waiting = this;
		}

		@Override
		public void reset() {
			put(this.key, this.key.getKeyCodeDefault());
		}
	}

	private static final List<Row> ROWS = new ArrayList<>();
	private static Row waiting;
	/** The keyboard in use is looked at once in this many ticks. */
	private static final int LOOK = 20;
	private static int ticks;

	private KeyBinds() {
	}

	/** Once the game has read its keys: one still where it was at first (R, B) goes where it is now. One the player chose stays. */
	public static void moveOld() {
		Config config = Config.get();
		if (config.keysMoved) {
			return;
		}
		moveOld(Keys.EMOTES, Keyboard.KEY_B);
		moveOld(Keys.REPLY, Keyboard.KEY_R);
		config.keysMoved = true;
		Config.save();
	}

	private static void moveOld(final KeyBinding key, final int old) {
		if (key.getKeyCode() == old) {
			put(key, key.getKeyCodeDefault());
		}
	}

	/**
	 * Each second: on another keyboard than the last time (AZERTY after QWERTY…), the keys that are where
	 * the game or a mod put them go to the letters that are at their places there. Those the player chose
	 * stay on their letter.
	 */
	public static void follow() {
		if (ticks++ % LOOK != 0) {
			return;
		}
		Config config = Config.get();
		int[] places = KeyPlaces.read();
		GameSettings settings = Minecraft.getMinecraft().gameSettings;
		if (KeyFile.settle(settings.keyBindings)) {
			// just read from the file: they are laid out for this keyboard now
			if (!Arrays.equals(places, config.keyPlaces)) {
				config.keyPlaces = places;
				Config.save();
			}
			settled();
			return;
		}
		int[] last = config.keyPlaces == null ? KeyPlaces.letters() : config.keyPlaces;
		if (Arrays.equals(places, last)) {
			return;
		}
		boolean moved = false;
		for (KeyBinding key : settings.keyBindings) {
			int first = ((KeyBindingAccessor)key).misty$first();
			int to = KeyPlaces.at(places, first);
			if (key.getKeyCode() == KeyPlaces.at(last, first) && key.getKeyCode() != to) {
				key.setKeyCode(to);
				moved = true;
			}
		}
		config.keyPlaces = places;
		Config.save();
		if (moved) {
			settled();
			settings.saveOptions();
		}
	}

	private static void settled() {
		// one held now would never be let go
		KeyBinding.unPressAllKeys();
		KeyBinding.resetKeyBindingArrayAndHash();
		for (Row row : ROWS) {
			row.read();
		}
		GridScreen.keyChanged();
	}

	/** A line for each of them. */
	static void fill(final Page page) {
		stop();
		ROWS.clear();
		for (KeyBinding key : Keys.ALL) {
			Row row = new Row(key);
			row.read();
			ROWS.add(row);
			page.add(Option.key(Tiles.text(key.getKeyDescription()), row, Tiles.text("misty.look.key.press"), Tiles.text("misty.look.key.tip"), Tiles.text("misty.look.key.reset")));
		}
	}

	private static void put(final KeyBinding key, final int on) {
		// saves it too
		Minecraft.getMinecraft().gameSettings.setOptionKeyBinding(key, on);
		KeyBinding.resetKeyBindingArrayAndHash();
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
	static boolean pressed(final char typed, final int key) {
		if (waiting == null) {
			return false;
		}
		// as the game does for the keys that have no number
		choose(key == Keyboard.KEY_ESCAPE ? Keyboard.KEY_NONE : key == 0 ? typed + 256 : key);
		return true;
	}

	private static void choose(final int on) {
		KeyBinding key = waiting.key;
		stop();
		put(key, on);
	}

	/** The mouse was: its other buttons can be a key too, the left one says that one changed one's mind. */
	static boolean clicked(final int button) {
		if (waiting == null) {
			return false;
		}
		if (button == 0) {
			stop();
		} else {
			choose(button - 100);
		}
		return true;
	}
}
