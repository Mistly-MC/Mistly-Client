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

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * Finds the stutters nobody can make happen again: a frame that takes too long, in a world, is
 * written in the log with what the game was doing then (where the render thread was, a few times
 * while it was stuck) and how long Java's garbage collector ran meanwhile. A player who sees the
 * game freeze for a moment sends the log; it tells whether it was the mod, the game or Java.
 *
 * <p>A thread of its own looks at the frames every few milliseconds: it costs nothing to the game.
 * At most one stutter every {@link #QUIET_MS} is written, and {@link #MAX_REPORTS} in a session.
 */
public final class Stutters {
	/** A frame longer than this is a stutter (the game limits a window left alone to 10 frames a second: 100 ms). */
	private static final long SLOW_NS = 200_000_000L;
	/** The render thread is looked at again while it stays stuck. */
	private static final long SAMPLE_EVERY_NS = 250_000_000L;
	private static final int MAX_SAMPLES = 4;
	private static final int STACK_DEPTH = 40;
	/** After joining a world (or another level), the chunks arriving make long frames: not counted. */
	private static final long SETTLE_NS = 15_000_000_000L;
	private static final long QUIET_MS = 30_000L;
	private static final int MAX_REPORTS = 25;
	private static final long WATCH_EVERY_MS = 20L;

	private static volatile @Nullable Thread renderThread;
	/** When the last frame ended (System.nanoTime), 0: not watched (no world, a loading screen). */
	private static volatile long lastFrame;
	private static @Nullable Object level;
	private static long levelSince;
	private static volatile boolean started;

	private Stutters() {
	}

	/** A frame has been drawn (the render thread). */
	public static void frame(final Minecraft minecraft) {
		long now = System.nanoTime();
		if (!started) {
			started = true;
			renderThread = Thread.currentThread();
			Thread watcher = new Thread(Stutters::watch, "Mistly stutter watch");
			watcher.setDaemon(true);
			watcher.setPriority(Thread.MIN_PRIORITY);
			watcher.start();
		}
		if (minecraft.level != level) {
			level = minecraft.level;
			levelSince = now;
		}
		boolean watched = minecraft.level != null && online.mistylauncher.client.compat.Versions.overlay() == null && now - levelSince > SETTLE_NS;
		lastFrame = watched ? now : 0L;
	}

	private static void watch() {
		int reports = 0;
		long reportedAt = 0L;
		long stuckFrame = 0L;
		long gcAtStart = 0L;
		long seenFrame = 0L;
		long gcAtFrame = 0L;
		long nextSample = 0L;
		List<StackTraceElement[]> samples = new ArrayList<>();
		while (reports < MAX_REPORTS) {
			try {
				Thread.sleep(WATCH_EVERY_MS);
			} catch (InterruptedException e) {
				return;
			}
			Thread render = renderThread;
			long frame = lastFrame;
			long now = System.nanoTime();
			if (frame != seenFrame) {
				// a new frame: the collector's time from here, should this one be late
				seenFrame = frame;
				gcAtFrame = gcMillis();
			}
			if (stuckFrame != 0L && frame != stuckFrame) {
				// the stuck frame is over: how long it took, written if it may be
				long tookMs = ((frame == 0L ? now : frame) - stuckFrame) / 1_000_000L;
				long gcMs = gcMillis() - gcAtStart;
				long nowMs = System.currentTimeMillis();
				if (nowMs - reportedAt >= QUIET_MS) {
					reportedAt = nowMs;
					reports++;
					report(tookMs, gcMs, samples);
				}
				stuckFrame = 0L;
				samples.clear();
			}
			if (render == null || frame == 0L || now - frame < SLOW_NS) {
				continue;
			}
			if (stuckFrame == 0L) {
				stuckFrame = frame;
				gcAtStart = gcAtFrame;
				nextSample = now;
			}
			if (now >= nextSample && samples.size() < MAX_SAMPLES) {
				samples.add(render.getStackTrace());
				nextSample = now + SAMPLE_EVERY_NS;
			}
		}
	}

	private static void report(final long tookMs, final long gcMs, final List<StackTraceElement[]> samples) {
		StringBuilder text = new StringBuilder();
		text.append("Stutter: a frame took ").append(tookMs).append(" ms (Java's garbage collector: ").append(gcMs)
			.append(" ms of it). Send this to the Mistly team if the game froze.");
		StackTraceElement[] previous = null;
		for (int i = 0; i < samples.size(); i++) {
			StackTraceElement[] stack = samples.get(i);
			text.append("\n  The render thread, ").append(i == 0 ? "once the frame was late" : "still stuck").append(':');
			if (previous != null && java.util.Arrays.equals(previous, stack)) {
				text.append(" the same place");
				continue;
			}
			for (int j = 0; j < Math.min(STACK_DEPTH, stack.length); j++) {
				text.append("\n    at ").append(stack[j]);
			}
			if (stack.length > STACK_DEPTH) {
				text.append("\n    ... ").append(stack.length - STACK_DEPTH).append(" more");
			}
			previous = stack;
		}
		MistyClient.LOG.warn(text.toString());
	}

	/** How long the garbage collectors have run since the start, in milliseconds. */
	private static long gcMillis() {
		long total = 0L;
		for (GarbageCollectorMXBean collector : ManagementFactory.getGarbageCollectorMXBeans()) {
			long time = collector.getCollectionTime();
			if (time > 0) {
				total += time;
			}
		}
		return total;
	}
}
