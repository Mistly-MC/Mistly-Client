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
		//? if >=26.3 {
		long window = net.minecraft.client.Minecraft.getInstance().getWindow().handle();
		org.lwjgl.sdl.SDL_Surface first = null;
		for (ByteBuffer icon : icons) {
			int side = AppIcon.side(icon);
			org.lwjgl.sdl.SDL_Surface surface = org.lwjgl.sdl.SDLSurface.SDL_CreateSurfaceFrom(side, side, org.lwjgl.sdl.SDLPixels.SDL_PIXELFORMAT_RGBA32, icon, side * 4);
			if (surface == null) {
				continue;
			}
			if (first == null) {
				first = surface;
			} else {
				// the first one keeps it: ours can go
				org.lwjgl.sdl.SDLSurface.SDL_AddSurfaceAlternateImage(first, surface);
				org.lwjgl.sdl.SDLSurface.SDL_DestroySurface(surface);
			}
		}
		if (first != null) {
			org.lwjgl.sdl.SDLVideo.SDL_SetWindowIcon(window, first);
			org.lwjgl.sdl.SDLSurface.SDL_DestroySurface(first);
		}
		//?} else {
		/*// a window has no icon on macOS
		if (System.getProperty("os.name", "").startsWith("Mac")) {
			return;
		}
		org.lwjgl.glfw.GLFWImage.Buffer images = org.lwjgl.glfw.GLFWImage.create(icons.length);
		for (int i = 0; i < icons.length; i++) {
			int side = AppIcon.side(icons[i]);
			images.position(i).width(side).height(side).pixels(icons[i]);
		}
		org.lwjgl.glfw.GLFW.glfwSetWindowIcon(org.lwjgl.glfw.GLFW.glfwGetCurrentContext(), images.position(0));
		*///?}
	}
}
