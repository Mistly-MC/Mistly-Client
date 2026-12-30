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

package online.mistylauncher.client.compat;

//? if <1.21.9 {
/*import org.lwjgl.glfw.GLFW;

// The mouse as a hand over what one can click and as a bar over what one can write in: the game does
// it itself since 1.21.9, this is for the versions before. What is drawn under the mouse asks for it,
// in each frame; a frame where nothing asks gives the arrow back.
public final class Pointer {
	public static final int ARROW = 0;
	public static final int HAND = 1;
	public static final int TEXT = 2;
	public static final int SIDES = 3;
	private static final int[] SHAPES = {0, GLFW.GLFW_HAND_CURSOR, GLFW.GLFW_IBEAM_CURSOR, GLFW.GLFW_HRESIZE_CURSOR};

	private static final long[] CURSORS = new long[SHAPES.length];
	private static int asked;
	private static int shown;

	private Pointer() {
	}

	public static void ask(final int kind) {
		asked = kind;
	}

	// the frame is drawn
	public static void frame() {
		int kind = asked;
		asked = ARROW;
		if (kind == shown) {
			return;
		}
		shown = kind;
		if (kind != ARROW && CURSORS[kind] == 0L) {
			CURSORS[kind] = GLFW.glfwCreateStandardCursor(SHAPES[kind]);
		}
		// one the system does not have is 0: the arrow
		GLFW.glfwSetCursor(GLFW.glfwGetCurrentContext(), CURSORS[kind]);
	}
}
*///?} else {
/** The game does it itself. */
final class Pointer {
}
//?}
