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

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import online.mistylauncher.client.draw.Pixels;

/** The game's own pictures (items, blocks, effects), as the player's resource packs have them, for Mistly's interface. */
public final class Pictures {
	private Pictures() {
	}

	/** {@code name}: its path among the textures ("item/diamond"). Not on the game's thread. */
	public static Pixels open(final String name) throws IOException {
		return read(Identifier.withDefaultNamespace("textures/" + name + ".png"));
	}

	/** One of the game's or of Mistly's, by its file. Not on the game's thread. */
	public static Pixels read(final Identifier file) throws IOException {
		//? if >=1.19 {
		try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(file).open(); NativeImage image = NativeImage.read(in)) {
		//?} else {
		/*try (InputStream in = Minecraft.getInstance().getResourceManager().getResource(file).getInputStream(); NativeImage image = NativeImage.read(in)) {
		*///?}
			return copy(image);
		}
	}

	public static Pixels copy(final NativeImage image) {
		int width = image.getWidth();
		int height = image.getHeight();
		int[] argb = new int[width * height];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				argb[y * width + x] = Versions.getPixel(image, x, y);
			}
		}
		return new Pixels(width, height, argb);
	}
}
