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

package online.mistylauncher.legacy.compat;

import com.sun.jna.NativeLibrary;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Locale;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Cursor;
import org.lwjgl.input.Mouse;

/**
 * The mouse as a hand over what one can click and as a bar over what one can write in, as in the
 * versions since 1.21.9. What is drawn under the mouse asks for it, in each frame; a frame where
 * nothing asks gives the arrow back. LWJGL 2 only takes pictures: the system's own cursor is put in
 * place of an empty one, so it has the size and the look the player chose.
 */
public final class Pointer {
	public static final int ARROW = 0;
	public static final int HAND = 1;
	public static final int TEXT = 2;
	public static final int SIDES = 3;
	/** Their numbers in Windows (IDC_HAND…) and in X11 (XC_hand2…). */
	private static final int[] WINDOWS = {0, 32649, 32513, 32644};
	private static final int[] X11 = {0, 60, 152, 108};

	private static final Cursor[] CURSORS = new Cursor[WINDOWS.length];
	private static int asked;
	private static int shown;
	/** The system would not: the arrow, for good. */
	private static boolean off;

	private Pointer() {
	}

	public static void ask(final int kind) {
		asked = kind;
	}

	/** The frame is drawn. */
	public static void frame() {
		int kind = asked;
		asked = ARROW;
		if (kind == shown || off) {
			return;
		}
		try {
			if (kind != ARROW && CURSORS[kind] == null) {
				CURSORS[kind] = open(kind);
			}
			Mouse.setNativeCursor(CURSORS[kind]);
			shown = kind;
		} catch (Exception | LinkageError e) {
			off = true;
		}
	}

	private static Cursor open(final int kind) throws Exception {
		String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		boolean windows = system.contains("win") && !system.contains("darwin");
		if (!windows && !system.contains("linux")) {
			throw new UnsupportedOperationException(system);
		}
		int size = Math.max(1, Cursor.getMinCursorSize());
		Cursor cursor = new Cursor(size, size, 0, 0, 1, BufferUtils.createIntBuffer(size * size), null);
		Field elements = Cursor.class.getDeclaredField("cursors");
		elements.setAccessible(true);
		Object element = ((Object[])elements.get(cursor))[0];
		Field handle = element.getClass().getDeclaredField("cursorHandle");
		handle.setAccessible(true);
		if (windows) {
			long found = (Long)NativeLibrary.getInstance("user32").getFunction("LoadCursorW").invoke(Long.class, new Object[] {null, com.sun.jna.Pointer.createConstant(WINDOWS[kind])});
			ByteBuffer place = ((ByteBuffer)handle.get(element)).duplicate().order(ByteOrder.nativeOrder());
			if ((int)found == 0) {
				throw new IllegalStateException("no cursor");
			}
			// a handle is as wide as an address
			if (place.capacity() >= 8) {
				place.putLong(0, found);
			} else {
				place.putInt(0, (int)found);
			}
		} else {
			Method display = Class.forName("org.lwjgl.opengl.LinuxDisplay").getDeclaredMethod("getDisplay");
			display.setAccessible(true);
			com.sun.jna.Pointer on = com.sun.jna.Pointer.createConstant((Long)display.invoke(null));
			handle.set(element, NativeLibrary.getInstance("X11").getFunction("XCreateFontCursor").invoke(Long.class, new Object[] {on, X11[kind]}));
		}
		return cursor;
	}
}
