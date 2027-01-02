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

import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.client.draw.Pixels;

/** The game's own pictures (items, blocks, effects), as the player's resource packs have them, for Mistly's interface. */
public final class Pictures {
	/** The names of today, as this version has them. */
	private static final Map<String, String> OLD = new HashMap<String, String>();
	/** The effects have no pictures of their own here: they are 18 pixels wide, side by side in the inventory's. */
	private static final ResourceLocation EFFECTS = new ResourceLocation("textures/gui/container/inventory.png");
	private static final int EFFECT = 18;
	private static final int EFFECTS_TOP = 198;

	static {
		OLD.put("block/tnt_side", "blocks/tnt_side");
		OLD.put("item/clock_00", "items/clock");
		OLD.put("item/compass_00", "items/compass");
		OLD.put("item/cooked_chicken", "items/chicken_cooked");
		OLD.put("item/filled_map", "items/map_filled");
		OLD.put("item/fishing_rod", "items/fishing_rod_uncast");
		OLD.put("item/golden_helmet", "items/gold_helmet");
		OLD.put("item/music_disc_cat", "items/record_cat");
		OLD.put("item/music_disc_chirp", "items/record_chirp");
		OLD.put("item/potion", "items/potion_bottle_drinkable");
		OLD.put("item/totem_of_undying", "items/totem");
	}

	private Pictures() {
	}

	/** {@code name}: its path among the textures of today's versions ("item/diamond"). Not on the game's thread. */
	public static Pixels open(final String name) throws IOException {
		if (name.startsWith("mob_effect/")) {
			return effect(name.endsWith("/speed") ? 0 : 4);
		}
		String old = OLD.get(name);
		return read(new ResourceLocation("textures/" + (old != null ? old : name.replace("item/", "items/").replace("block/", "blocks/")) + ".png"));
	}

	private static Pixels effect(final int index) throws IOException {
		Pixels all = read(EFFECTS);
		// a pack may have them bigger
		int times = Math.max(1, all.width / 256);
		int size = EFFECT * times;
		int left = index % 8 * size;
		int top = (EFFECTS_TOP + index / 8 * EFFECT) * times;
		int[] argb = new int[size * size];
		for (int y = 0; y < size; y++) {
			System.arraycopy(all.argb, (top + y) * all.width + left, argb, y * size, size);
		}
		return new Pixels(size, size, argb);
	}

	/** One of the game's or of Mistly's, by its file. Not on the game's thread. */
	public static Pixels read(final ResourceLocation file) throws IOException {
		try (InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(file).getInputStream()) {
			BufferedImage image = ImageIO.read(in);
			if (image == null) {
				throw new FileNotFoundException(file.toString());
			}
			return copy(image);
		}
	}

	public static Pixels copy(final BufferedImage image) {
		int width = image.getWidth();
		int height = image.getHeight();
		return new Pixels(width, height, image.getRGB(0, 0, width, height, null, 0, width));
	}
}
