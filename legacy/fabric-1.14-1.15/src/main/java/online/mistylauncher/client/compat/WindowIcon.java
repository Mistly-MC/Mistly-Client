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

import java.io.IOException;
import java.nio.ByteBuffer;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.draw.AppIcon;

/** Mistly's icon on the window of the game ({@link AppIcon}): the game gave it its own before any mod could run. */
public final class WindowIcon {
	private static boolean set;

	private WindowIcon() {
	}

	/** On the render thread, as soon as the game draws: once. */
	public static void set() {
		if (set) {
			return;
		}
		set = true;
		try {
			put(AppIcon.all());
		} catch (IOException | RuntimeException | LinkageError e) {
			MistyClient.LOG.warn("The window keeps the icon of the game", e);
		}
	}

	private static void put(final ByteBuffer[] icons) {
		// a window has no icon on macOS
		if (System.getProperty("os.name", "").startsWith("Mac")) {
			return;
		}
		try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
			org.lwjgl.glfw.GLFWImage.Buffer images = org.lwjgl.glfw.GLFWImage.mallocStack(icons.length, stack);
			for (int i = 0; i < icons.length; i++) {
				int side = AppIcon.side(icons[i]);
				images.position(i).width(side).height(side).pixels(icons[i]);
			}
			org.lwjgl.glfw.GLFW.glfwSetWindowIcon(org.lwjgl.glfw.GLFW.glfwGetCurrentContext(), images.position(0));
		}
	}
}
