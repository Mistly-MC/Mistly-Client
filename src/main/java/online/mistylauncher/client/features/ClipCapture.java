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

package online.mistylauncher.client.features;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
//? if <1.21.5 {
/*import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
*///?}

/**
 * Reads the frames of the game for the clips, without waiting for the graphics card: a frame
 * asked now arrives a frame or two later, in ClipRecorder.
 *
 * <p>The image read is the game's main target once the frame is drawn (the world, the HUD, the
 * chat, the screens), at its full size; FFmpeg makes it smaller. Since 1.21.5 through the game's
 * own graphics device (OpenGL, or Vulkan since 26.2), as its screenshots do; before, with OpenGL
 * pixel buffers.
 */
public final class ClipCapture {
	/** Frames read at the same time at most. */
	private static final int SLOTS = 3;

	private ClipCapture() {
	}

	/** The main target's size: {width, height}. */
	public static int[] size(final Minecraft minecraft) {
		RenderTarget target = target(minecraft);
		return new int[] {target.width, target.height};
	}

	private static RenderTarget target(final Minecraft minecraft) {
		//? if >=26.2 {
		return minecraft.gameRenderer.mainRenderTarget();
		//?} else {
		/*return minecraft.getMainRenderTarget();
		*///?}
	}

	//? if >=1.21.5 {
	private static final class Slot {
		//? if >=26.3 {
		com.mojang.renderpearl.api.buffers.GpuBuffer buffer;
		//?} else {
		/*com.mojang.blaze3d.buffers.GpuBuffer buffer;
		*///?}
		long size;
		volatile boolean busy;
	}

	private static final Slot[] SLOTS_IN_USE = new Slot[SLOTS];
	/** The buffers' use: GpuBuffer's USAGE_MAP_READ | USAGE_HINT_CLIENT_STORAGE | USAGE_COPY_DST. */
	private static final int USAGE = 1 | 4 | 8;
	/** What reading the frames costs the render thread, over the last frames read (see {@link #measure}). */
	private static long readNs;
	private static int reads;
	private static boolean logged;
	/** Frames read between two looks at the cost (5 s at 30 frames a second). */
	private static final int MEASURED_READS = 150;
	/** The clips may take this much of each second of the render thread, at most: 10 %. */
	private static final double MAX_MS_PER_SECOND = 100.0;

	/**
	 * Asks the frame just drawn, shown {@code repeat} times in the clip; false when every slot is
	 * still waiting for the card (the frame is then not read).
	 */
	public static boolean grab(final Minecraft minecraft, final ClipRecorder recorder, final int repeat) {
		RenderTarget target = target(minecraft);
		var texture = target.getColorTexture();
		if (texture == null || target.width != recorder.width || target.height != recorder.height) {
			return false;
		}
		long size = (long)target.width * target.height * 4L;
		Slot slot = null;
		for (int i = 0; i < SLOTS; i++) {
			if (SLOTS_IN_USE[i] == null) {
				SLOTS_IN_USE[i] = new Slot();
			}
			if (!SLOTS_IN_USE[i].busy) {
				slot = SLOTS_IN_USE[i];
				break;
			}
		}
		if (slot == null) {
			return false;
		}
		var device = com.mojang.blaze3d.systems.RenderSystem.getDevice();
		if (slot.buffer == null || slot.size != size) {
			if (slot.buffer != null) {
				slot.buffer.close();
			}
			// 13: read by the processor (1), kept in the processor's memory (4) and copied into (8).
			// Without 4 (the screenshots' 9), the driver may keep it where the processor reads it
			// very slowly (Intel and AMD graphics in the processor): read 30 times a second on the
			// render thread, it took the game from 120 frames a second to 30.
			//? if >=1.21.11 {
			slot.buffer = device.createBuffer(() -> "Mistly clip frame", USAGE, size);
			//?} else {
			/*slot.buffer = device.createBuffer(() -> "Mistly clip frame", USAGE, (int)size);
			*///?}
			slot.size = size;
		}
		Slot taken = slot;
		taken.busy = true;
		var buffer = taken.buffer;
		//? if >=26.4 {
		/*// the copy no longer takes a callback: a task run once the GPU is past it
		device.createCommandEncoder().copyTextureToBuffer(texture, buffer, 0L, 0);
		com.mojang.blaze3d.systems.RenderSystem.queueFencedTask(() -> read(recorder, buffer, repeat, taken));
		*///?} else if >=1.21.11 {
		device.createCommandEncoder().copyTextureToBuffer(texture, buffer, 0L, () -> read(recorder, buffer, repeat, taken), 0);
		//?} else {
		/*device.createCommandEncoder().copyTextureToBuffer(texture, buffer, 0, () -> read(recorder, buffer, repeat, taken), 0);
		*///?}
		return true;
	}

	//? if >=26.3 {
	private static void read(final ClipRecorder recorder, final com.mojang.renderpearl.api.buffers.GpuBuffer buffer, final int repeat, final Slot slot) {
	//?} else {
	/*private static void read(final ClipRecorder recorder, final com.mojang.blaze3d.buffers.GpuBuffer buffer, final int repeat, final Slot slot) {
	*///?}
		try {
			byte[] data = recorder.buffer();
			if (data == null) {
				recorder.drop(repeat);
				return;
			}
			//? if >=26.2 {
			long start = System.nanoTime();
			try (var view = buffer.map(true, false)) {
			//?} else {
			/*long start = System.nanoTime();
			try (var view = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().mapBuffer(buffer, true, false)) {
			*///?}
				view.data().get(0, data, 0, data.length);
			}
			measure(System.nanoTime() - start, data.length, recorder.fps);
			recorder.submit(data, repeat);
		} catch (RuntimeException e) {
			recorder.drop(repeat);
			Clips.failed(e);
		} finally {
			slot.busy = false;
		}
	}

	/**
	 * Every {@link #MEASURED_READS} frames: how long reading a frame takes the render thread. Written
	 * once in the log (a player whose game is slow with the clips sends the log: it tells whether it
	 * is this); too long, and the clips stop (see Clips.tooSlow) rather than slow the game down.
	 */
	private static void measure(final long ns, final int bytes, final int fps) {
		readNs += ns;
		if (++reads < MEASURED_READS) {
			return;
		}
		double ms = readNs / 1e6 / reads;
		readNs = 0L;
		reads = 0;
		if (!logged) {
			logged = true;
			online.mistylauncher.client.MistyClient.LOG.info("Clips: a frame of {} KB read in {} ms on average", bytes / 1024,
				String.format(java.util.Locale.ROOT, "%.2f", ms));
		}
		if (ms * fps > MAX_MS_PER_SECOND) {
			Clips.tooSlow(ms);
		}
	}

	/** The frames asked arrive by themselves (the device calls back): nothing to do each frame. */
	public static void poll(final ClipRecorder recorder) {
	}

	/** The slots' buffers are given back (the clips turned off). */
	public static void close() {
		for (int i = 0; i < SLOTS; i++) {
			Slot slot = SLOTS_IN_USE[i];
			if (slot != null && !slot.busy && slot.buffer != null) {
				slot.buffer.close();
				slot.buffer = null;
			}
		}
	}
	//?} else {
	/*private static final int[] PBOS = new int[SLOTS];
	private static final long[] FENCES = new long[SLOTS];
	private static final long[] SIZES = new long[SLOTS];
	private static final int[] REPEATS = new int[SLOTS];

	// Asks the frame just drawn, shown repeat times in the clip; false when every slot is still waiting for the card
	public static boolean grab(final Minecraft minecraft, final ClipRecorder recorder, final int repeat) {
		RenderTarget target = target(minecraft);
		if (target.width != recorder.width || target.height != recorder.height) {
			return false;
		}
		int free = -1;
		for (int i = 0; i < SLOTS; i++) {
			if (FENCES[i] == 0L) {
				free = i;
				break;
			}
		}
		if (free < 0) {
			return false;
		}
		long size = (long)target.width * target.height * 4L;
		int readBefore = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
		int packBefore = GL11.glGetInteger(GL21.GL_PIXEL_PACK_BUFFER_BINDING);
		try {
			if (PBOS[free] == 0) {
				PBOS[free] = GL15.glGenBuffers();
			}
			GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
			GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, PBOS[free]);
			if (SIZES[free] != size) {
				GL15.glBufferData(GL21.GL_PIXEL_PACK_BUFFER, size, GL15.GL_STREAM_READ);
				SIZES[free] = size;
			}
			GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
			GL11.glReadPixels(0, 0, target.width, target.height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, 0L);
			FENCES[free] = GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
			REPEATS[free] = repeat;
		} finally {
			GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, packBefore);
			GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readBefore);
		}
		return true;
	}

	// Each frame: the frames the card has finished reading go to the recorder
	public static void poll(final ClipRecorder recorder) {
		for (int i = 0; i < SLOTS; i++) {
			long fence = FENCES[i];
			if (fence == 0L) {
				continue;
			}
			int status = GL32.glClientWaitSync(fence, 0, 0L);
			if (status != GL32.GL_ALREADY_SIGNALED && status != GL32.GL_CONDITION_SATISFIED) {
				continue;
			}
			GL32.glDeleteSync(fence);
			FENCES[i] = 0L;
			byte[] data = recorder.buffer();
			if (data == null || SIZES[i] != data.length) {
				recorder.drop(REPEATS[i]);
				continue;
			}
			int packBefore = GL11.glGetInteger(GL21.GL_PIXEL_PACK_BUFFER_BINDING);
			try {
				GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, PBOS[i]);
				java.nio.ByteBuffer mapped = GL30.glMapBufferRange(GL21.GL_PIXEL_PACK_BUFFER, 0L, SIZES[i], GL30.GL_MAP_READ_BIT);
				if (mapped == null) {
					recorder.drop(REPEATS[i]);
					continue;
				}
				mapped.get(0, data, 0, data.length);
				GL15.glUnmapBuffer(GL21.GL_PIXEL_PACK_BUFFER);
				recorder.submit(data, REPEATS[i]);
			} finally {
				GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, packBefore);
			}
		}
	}

	// The pixel buffers are given back (the clips turned off)
	public static void close() {
		for (int i = 0; i < SLOTS; i++) {
			if (FENCES[i] != 0L) {
				GL32.glDeleteSync(FENCES[i]);
				FENCES[i] = 0L;
			}
			if (PBOS[i] != 0) {
				GL15.glDeleteBuffers(PBOS[i]);
				PBOS[i] = 0;
				SIZES[i] = 0L;
			}
		}
	}
	*///?}
}
