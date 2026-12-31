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

package online.mistylauncher.client.draw;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Mistly's icon for the window of the game and the taskbar, in place of Minecraft's. */
public final class AppIcon {
	/** What Windows and Linux pick from: the title bar, the taskbar, Alt + Tab, on a big screen too. */
	private static final int[] SIZES = {16, 24, 32, 48, 64, 128};

	private AppIcon() {
	}

	/** The icon in each size (it is square: a side is {@link #side}), red, green, blue then alpha. */
	public static ByteBuffer[] all() throws IOException {
		Pixels icon = Pixels.read("/assets/misty/icon.png");
		ByteBuffer[] all = new ByteBuffer[SIZES.length];
		for (int i = 0; i < SIZES.length; i++) {
			int size = SIZES[i];
			int[] argb = new int[size * size];
			icon.shrink(argb, size, 0, 0, size, size);
			ByteBuffer bytes = ByteBuffer.allocateDirect(argb.length * 4).order(ByteOrder.nativeOrder());
			for (int color : argb) {
				bytes.put((byte)(color >> 16)).put((byte)(color >> 8)).put((byte)color).put((byte)(color >>> 24));
			}
			bytes.flip();
			all[i] = bytes;
		}
		return all;
	}

	public static int side(final ByteBuffer icon) {
		return (int)Math.round(Math.sqrt(icon.remaining() / 4));
	}
}
