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

	private static int[] now = LETTERS;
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
				now = read;
			} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
				unknown = true;
				System.err.println("[Mistly Client] the keyboard's layout cannot be read, the keys stay on their letters: " + e);
			}
		}
		return now.clone();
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
