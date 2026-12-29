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

package online.mistylauncher.legacy.features;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.minecraft.client.settings.KeyBinding;
import online.mistylauncher.client.keys.KeyPlaces;
import online.mistylauncher.legacy.mixin.KeyBindingAccessor;

/**
 * The keys in options.txt. Every version of the game reads the same file, and those since 1.13 take
 * the number of a key for its place on the keyboard, not for its letter: "forward" on the Z of an
 * AZERTY keyboard became its W there. The file has the places here too, and a line that says so: a
 * file without it, from before or from the game alone, has letters.
 */
public final class KeyFile {
	private static final String MARK = "mistlyKeys:places";
	/** What the versions since 1.13 write: this one cannot read it, and keeps the first keys, which are places. */
	private static final String NAMED = ":key.";

	/** The keys are places still, as in the file: the keyboard is read once the window is there. */
	private static boolean raw;
	private static boolean marked;
	private static boolean mark;
	private static int[] before;

	private KeyFile() {
	}

	public static void loading(final File file, final KeyBinding[] keys) {
		marked = hasPlaces(file);
		if (marked && !raw && KeyPlaces.known()) {
			// those that are not in the file stay as they are: places, like the others
			toPlaces(keys);
		}
	}

	public static void loaded() {
		raw = marked;
	}

	private static boolean hasPlaces(final File file) {
		if (!file.isFile()) {
			return true;
		}
		try {
			for (String line : new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).split("\\r?\\n")) {
				if (line.equals(MARK) || line.startsWith("key_") && line.contains(NAMED)) {
					return true;
				}
			}
		} catch (IOException e) {
			// the game cannot read it either
		}
		return false;
	}

	/** The keyboard is known: places become keys. False: they were keys already. */
	public static boolean settle(final KeyBinding[] keys) {
		if (!raw) {
			return false;
		}
		raw = false;
		for (KeyBinding key : keys) {
			key.setKeyCode(KeyPlaces.key(((KeyBindingAccessor)key).misty$first(), key.getKeyCode()));
		}
		return true;
	}

	public static void saving(final KeyBinding[] keys) {
		mark = raw || KeyPlaces.known();
		if (raw || !mark) {
			return;
		}
		before = new int[keys.length];
		for (int i = 0; i < keys.length; i++) {
			before[i] = keys[i].getKeyCode();
		}
		toPlaces(keys);
	}

	/** Written, or not: the keys are as before. */
	public static void saved(final KeyBinding[] keys) {
		if (before != null) {
			for (int i = 0; i < keys.length; i++) {
				keys[i].setKeyCode(before[i]);
			}
			before = null;
		}
	}

	/** Once the file is written, and only then. */
	public static void mark(final File file) {
		if (!mark) {
			return;
		}
		try (FileWriter writer = new FileWriter(file, true)) {
			writer.write(MARK + System.lineSeparator());
		} catch (IOException e) {
			// the game could not write it either
		}
	}

	private static void toPlaces(final KeyBinding[] keys) {
		for (KeyBinding key : keys) {
			key.setKeyCode(KeyPlaces.place(((KeyBindingAccessor)key).misty$first(), key.getKeyCode()));
		}
	}
}
