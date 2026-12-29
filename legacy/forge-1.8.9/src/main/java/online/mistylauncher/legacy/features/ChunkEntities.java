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

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * OptiFine looks for entities only in the chunks that have some: it finds out with a field of the
 * chunk, which it searches on a chunk of no world. Phosphor, which comes with it in our pack, makes
 * that chunk fail: OptiFine then goes through every part of the view twice per frame, thousands of
 * them at a long render distance, even those the server never sent. In a lobby, that was 4 tenths of
 * the frame. Here it is given the field it did not find.
 */
public final class ChunkEntities {
	/** OptiFine lists the chunks by their entities: the list must follow them ({@code ChunkMixin}). */
	private static boolean listed;

	private ChunkEntities() {
	}

	/** Once, as the game starts. Without OptiFine, or with another one, nothing changes. */
	public static void repair() {
		try {
			Field used = Class.forName("net.optifine.util.ChunkUtils").getDeclaredField("fieldHasEntities");
			used.setAccessible(true);
			Object found = used.get(null);
			if (!(Boolean)found.getClass().getMethod("exists").invoke(found)) {
				Field field = ReflectionHelper.findField(Chunk.class, "hasEntities", "field_76644_m");
				used.set(null, found.getClass().getConstructor(Field.class).newInstance(field));
			}
			listed = true;
		} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
			// no OptiFine, or not this one: the game's own way
			listed = false;
		}
	}

	/** The first entity of a chunk: OptiFine makes its list again only when the view moves. */
	public static void first() {
		if (listed) {
			Minecraft.getMinecraft().renderGlobal.setDisplayListEntitiesDirty();
		}
	}
}
