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

import java.io.IOException;
import online.mistylauncher.client.draw.AppIcon;
import org.lwjgl.opengl.Display;

/** Mistly's icon on the window of the game ({@link AppIcon}): the game gave it its own before any mod could run. */
public final class WindowIcon {
	private WindowIcon() {
	}

	public static void set() {
		try {
			Display.setIcon(AppIcon.all());
		} catch (IOException | RuntimeException | LinkageError e) {
			System.err.println("[Mistly Client] the window keeps the icon of the game: " + e);
		}
	}
}
