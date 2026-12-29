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

package online.mistylauncher.client.keys;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Locale;

/**
 * Where the letters are on the keyboard, for the versions before 1.13. Their LWJGL names a key by its
 * letter, while today's names it by its place: W, A, S, D are in a cross on a QWERTY keyboard, and all
 * over an AZERTY one. The keys the game puts on a letter by itself go to the letter that is at that
 * place: Z, Q, S, D there, as in the versions since.
 */
public final class KeyPlaces {
	/** LWJGL's codes of the letters: also what their places on a QWERTY keyboard send (Q to P, A to L, Z to M). */
	private static final int[] LETTERS = {
		16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 30, 31, 32, 33, 34, 35, 36, 37, 38, 44, 45, 46, 47, 48, 49, 50
	};
	/** Windows' MapVirtualKey: from a place to its key. */
	private static final int PLACE_TO_KEY = 1;
	/** X11 counts the places 8 further. */
	private static final int X11_PLACES = 8;

	/** Past the last place of a sign (the slash, 53). */
	private static final int END = 54;

	private static int[] now = LETTERS;
	/** The key at each place, letters and signs: every key has one place, so one leads back to the other. */
	private static int[] keys = everyKey(null);
	private static boolean known;
	private static boolean unknown;
	private static Method key;
	private static Method code;
	private static Object display;

	private KeyPlaces() {
	}

	/** What is at the places of the letters: the code of each. */
	public static int[] letters() {
		return LETTERS.clone();
	}

	/** The key at the place this one has on a QWERTY keyboard; one that is no letter is itself. */
	public static int at(final int letter) {
		return at(now, letter);
	}

	/** The same, on the keyboard {@code places} was read from. */
	public static int at(final int[] places, final int letter) {
		int index = Arrays.binarySearch(LETTERS, letter);
		return index < 0 || places == null || places.length != LETTERS.length ? letter : places[index];
	}

	/**
	 * Reads the keyboard in use again, on the game's thread once its window is there: the player may
	 * change it at any time. As it was when it cannot be known.
	 */
	public static int[] read() {
		if (!unknown) {
			try {
				int[] read = new int[LETTERS.length];
				for (int i = 0; i < read.length; i++) {
					int found = found(LETTERS[i]);
					read[i] = found == 0 ? LETTERS[i] : found;
				}
				int[] all = new int[END];
				for (int place = 0; place < END; place++) {
					all[place] = sign(place) ? found(place) : 0;
				}
				now = read;
				keys = everyKey(all);
			} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
				unknown = true;
				System.err.println("[Mistly Client] the keyboard's layout cannot be read, the keys stay on their letters: " + e);
			}
		}
		known = true;
		return now.clone();
	}

	/** Whether the keyboard was read, or cannot be: before that, a letter has no place yet. */
	public static boolean known() {
		return known;
	}

	/** The key an action has, as the place that the versions since 1.13 read in the options. {@code first}: its first key. */
	public static int place(final int first, final int key) {
		if (key == at(first)) {
			return first;
		}
		for (int place = 0; place < END; place++) {
			if (keys[place] == key) {
				return place;
			}
		}
		return key;
	}

	/** The way back: the key that is at this place. */
	public static int key(final int first, final int place) {
		return place == first ? at(first) : place >= 0 && place < END ? keys[place] : place;
	}

	/** Digits, letters and signs: not Escape, Backspace, Tab, Enter, Control nor Shift. */
	private static boolean sign(final int place) {
		return place > 1 && place < END && place != 14 && place != 15 && place != 28 && place != 29 && place != 42;
	}

	private static int[] everyKey(final int[] found) {
		int[] all = new int[END];
		boolean[] taken = new boolean[END];
		boolean[] done = new boolean[END];
		for (int place = 0; place < END; place++) {
			int key = found == null || !sign(place) ? place : found[place];
			if (key > 0 && key < END && !taken[key] && (key == place || sign(key))) {
				all[place] = key;
				taken[key] = true;
				done[place] = true;
			}
		}
		// a place whose key has no name here: its own if nothing took it, or one that is left
		for (int turn = 0; turn < 2; turn++) {
			for (int place = 0; place < END; place++) {
				for (int key = turn == 0 ? place : 0; !done[place] && key < (turn == 0 ? place + 1 : END); key++) {
					if (!taken[key]) {
						all[place] = key;
						taken[key] = true;
						done[place] = true;
					}
				}
			}
		}
		return all;
	}

	/** LWJGL's code of what is at this place, 0: it has none. */
	private static int found(final int place) throws ReflectiveOperationException {
		if (key == null) {
			open();
		}
		if (key == null) {
			return place;
		}
		Object found = display == null ? key.invoke(null, place, PLACE_TO_KEY) : key.invoke(null, display, place + X11_PLACES);
		return ((Number)code.invoke(null, found)).intValue();
	}

	/** What LWJGL itself asks the system with, when a key is pressed. */
	private static void open() throws ReflectiveOperationException {
		String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		if (system.contains("win")) {
			code = method("WindowsKeycodes", "mapVirtualKeyToLWJGLCode", int.class);
			key = method("WindowsKeyboard", "MapVirtualKey", int.class, int.class);
		} else if (system.contains("linux")) {
			display = method("LinuxDisplay", "getDisplay").invoke(null);
			code = method("LinuxKeycodes", "mapKeySymToLWJGLKeyCode", long.class);
			key = method("LinuxKeyboard", "keycodeToKeySym", long.class, int.class);
		} else {
			// on macOS, LWJGL names the keys by their place already
			unknown = true;
		}
	}

	private static Method method(final String type, final String name, final Class<?>... with) throws ReflectiveOperationException {
		Method method = Class.forName("org.lwjgl.opengl." + type).getDeclaredMethod(name, with);
		method.setAccessible(true);
		return method;
	}
}
