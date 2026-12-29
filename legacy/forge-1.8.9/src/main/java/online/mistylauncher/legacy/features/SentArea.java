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

import java.util.List;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.chunk.Chunk;

/**
 * The part of the world the server sent. Each time the view moves, OptiFine walks from your eyes
 * through the air to find what is in sight, as far as your render distance, even where the server
 * sent nothing: at 32, that is most of the walk. It stops here at the edge of what was sent.
 *
 * <p>Nothing in sight is lost: that part is taken as a rectangle, and a straight line between two
 * points of a rectangle never leaves it. From outside of it, the walk goes everywhere, as before.
 */
public final class SentArea {
	/** Chunks kept around what was sent: they are drawn as soon as they come. */
	private static final int MARGIN = 1;
	/** The chunks of the world, told by the first one that came ({@code ChunkProviderClientMixin}). */
	private static Object source;
	private static List<Chunk> chunks;
	private static boolean changed;
	private static int west, east, north, south;
	/** Whether the walk stops at the edge, for this frame. */
	private static boolean limited;

	private SentArea() {
	}

	/** A chunk came or left. */
	public static void changed(final Object provider, final List<Chunk> loaded) {
		source = provider;
		chunks = loaded;
		changed = true;
	}

	/** Before each walk. */
	public static void look(final Object provider, final Entity eyes) {
		limited = false;
		// a world whose chunks were never told: no edge
		if (provider != source || chunks == null) {
			return;
		}
		if (changed) {
			changed = false;
			measure();
		}
		int x = MathHelper.floor_double(eyes.posX);
		int z = MathHelper.floor_double(eyes.posZ);
		limited = x >= west && x < east && z >= north && z < south;
	}

	private static void measure() {
		int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
		for (int i = 0; i < chunks.size(); i++) {
			Chunk chunk = chunks.get(i);
			x0 = Math.min(x0, chunk.xPosition);
			x1 = Math.max(x1, chunk.xPosition);
			z0 = Math.min(z0, chunk.zPosition);
			z1 = Math.max(z1, chunk.zPosition);
		}
		if (x0 > x1) {
			west = east = north = south = 0;
			return;
		}
		west = x0 - MARGIN << 4;
		east = x1 + MARGIN + 1 << 4;
		north = z0 - MARGIN << 4;
		south = z1 + MARGIN + 1 << 4;
	}

	/** The next step of the walk, or null past the edge. */
	public static RenderChunk step(final RenderChunk next) {
		if (!limited || next == null) {
			return next;
		}
		BlockPos at = next.getPosition();
		return at.getX() >= west && at.getX() < east && at.getZ() >= north && at.getZ() < south ? next : null;
	}
}
