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

import java.nio.IntBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Cursor;
import org.lwjgl.input.Mouse;

/**
 * The mouse as a hand over what one can click and as a bar over what one can write in, as in the
 * versions since 1.21.9. What is drawn under the mouse asks for it, in each frame; a frame where
 * nothing asks gives the arrow back. LWJGL 2 only takes pictures, and 1.7.10 has no JNA to ask the
 * system for its own, as 1.8.9 and 1.12.2 do: these are drawn here.
 */
public final class Pointer {
	public static final int ARROW = 0;
	public static final int HAND = 1;
	public static final int TEXT = 2;
	public static final int SIDES = 3;
	/** '#' is black, '.' is white. */
	private static final String[][] SHAPES = {
		{},
		{
			"     ##           ",
			"    #..#          ",
			"    #..#          ",
			"    #..#          ",
			"    #..#          ",
			"    #..###        ",
			"    #..#..###     ",
			"    #..#..#..##   ",
			"    #..#..#..#.#  ",
			"### #..#..#..#..# ",
			"#..##........#..# ",
			"#...#...........# ",
			" #..#...........# ",
			"  #.#...........# ",
			"  #.............# ",
			"   #............# ",
			"   #...........#  ",
			"    #..........#  ",
			"    #..........#  ",
			"     #........#   ",
			"     #........#   ",
			"     ##########   ",
		},
		{
			"### ###",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"   #   ",
			"### ###",
		},
		{
			"    #           #    ",
			"   ##           ##   ",
			"  #.#           #.#  ",
			" #..#############..# ",
			"#...................#",
			" #..#############..# ",
			"  #.#           #.#  ",
			"   ##           ##   ",
			"    #           #    ",
		},
	};
	/** The point of each that clicks. */
	private static final int[][] TIPS = {{0, 0}, {5, 0}, {3, 8}, {10, 4}};

	private static final Cursor[] CURSORS = new Cursor[SHAPES.length];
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
		} catch (Exception e) {
			off = true;
		} catch (LinkageError e) {
			off = true;
		}
	}

	private static Cursor open(final int kind) throws Exception {
		int size = Math.max(32, Cursor.getMinCursorSize());
		String[] shape = SHAPES[kind];
		IntBuffer pixels = BufferUtils.createIntBuffer(size * size);
		for (int y = 0; y < shape.length; y++) {
			for (int x = 0; x < shape[y].length(); x++) {
				char c = shape[y].charAt(x);
				if (c != ' ') {
					// from the bottom up
					pixels.put((size - 1 - y) * size + x, c == '#' ? 0xFF000000 : 0xFFFFFFFF);
				}
			}
		}
		return new Cursor(size, size, TIPS[kind][0], size - 1 - TIPS[kind][1], 1, pixels, null);
	}
}
