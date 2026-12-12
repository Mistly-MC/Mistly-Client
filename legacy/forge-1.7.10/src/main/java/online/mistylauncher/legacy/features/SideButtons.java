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

import java.lang.reflect.Method;
import org.lwjgl.LWJGLUtil;
import org.lwjgl.input.Mouse;

/**
 * The mouse's side buttons (4 and 5) on Windows. The game's LWJGL tells which one was pressed
 * from the keys Windows says held with it: with Shift, Ctrl or another mouse button held, button 4
 * came as button 5 (its release came right), so a key put on button 4 did nothing while sneaking,
 * sprinting or clicking. A side button pressed is asked to Windows then.
 */
public final class SideButtons {
	private static final int BUTTON_4 = 3;
	private static final int BUTTON_5 = 4;
	private static final int VK_XBUTTON1 = 0x05;
	private static final int VK_XBUTTON2 = 0x06;

	/** LWJGL's GetAsyncKeyState (null: not on Windows, or not found). */
	private static final Method ASYNC_KEY_STATE = asyncKeyState();
	/** The last event read, and the button it was found to be (the same event read again). */
	private static long lastEvent = -1L;
	private static int lastButton = -1;

	private SideButtons() {
	}

	/** The current mouse event's button, button 4 told apart from button 5. */
	public static int eventButton() {
		int button = Mouse.getEventButton();
		// LWJGL is only wrong on pressing button 5 (with something held): the others are right
		if (button != BUTTON_5 || !Mouse.getEventButtonState() || ASYNC_KEY_STATE == null) {
			return button;
		}
		long event = Mouse.getEventNanoseconds();
		if (event != lastEvent) {
			lastEvent = event;
			lastButton = button;
			// held now, or pressed since last asked (a quick click, already let go)
			boolean first = pressed(VK_XBUTTON1);
			boolean second = pressed(VK_XBUTTON2);
			if (first && !second) {
				lastButton = BUTTON_4;
			}
		}
		return lastButton;
	}

	/** Once a tick: forgets the presses Windows remembers, so that only new ones count. */
	public static void tick() {
		if (ASYNC_KEY_STATE != null) {
			pressed(VK_XBUTTON1);
			pressed(VK_XBUTTON2);
		}
	}

	private static boolean pressed(final int key) {
		try {
			return ((Short)ASYNC_KEY_STATE.invoke(null, key) & 0x8001) != 0;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	private static Method asyncKeyState() {
		if (LWJGLUtil.getPlatform() != LWJGLUtil.PLATFORM_WINDOWS) {
			return null;
		}
		try {
			Method method = Class.forName("org.lwjgl.opengl.WindowsKeyboard").getDeclaredMethod("GetAsyncKeyState", int.class);
			method.setAccessible(true);
			return method;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}
}
