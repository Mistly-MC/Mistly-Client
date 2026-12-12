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

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * Records the game all the time, like Medal: the frames (raw RGBA, bottom row first, as the
 * graphics card gives them) go to FFmpeg, which encodes them in segments of one second in a
 * folder of its own. Only the last ones are kept (a few more than the longest clip). Saving a
 * clip joins the last segments in an MP4, without encoding them again: instant.
 *
 * <p>Plain Java (no Minecraft): the frames come from ClipCapture.
 */
public final class ClipRecorder {
	/** Length of a segment (and the time between two key frames), in seconds. */
	private static final int SEGMENT = 1;
	/** Frames waiting for FFmpeg: more are dropped (the next one is then shown longer). */
	private static final int QUEUE = 3;

	/**
	 * The encoders tried, in order (the graphics card's first, then the processor's), with their
	 * options. Some ignore the key frames asked (AMD's in low latency): the test of choose() keeps
	 * only one that really starts a segment each second.
	 */
	private static final String[][] ENCODERS = {
		{"h264_nvenc", "-pix_fmt", "nv12", "-preset", "p3", "-tune", "ll", "-rc", "vbr", "-cq", "24", "-b:v", "0", "-forced-idr", "1"},
		{"h264_amf", "-pix_fmt", "nv12", "-usage", "lowlatency", "-quality", "speed", "-rc", "cqp", "-qp_i", "22", "-qp_p", "24", "-forced_idr", "1", "-header_insertion_mode", "idr"},
		{"h264_amf", "-pix_fmt", "nv12", "-usage", "transcoding", "-quality", "speed", "-rc", "cqp", "-qp_i", "22", "-qp_p", "24", "-forced_idr", "1"},
		{"h264_qsv", "-pix_fmt", "nv12", "-preset", "veryfast", "-global_quality", "24"},
		{"libx264", "-pix_fmt", "yuv420p", "-preset", "ultrafast", "-crf", "23"},
	};

	/** The encoder chosen for this computer, once tried (null before). */
	private static volatile String @Nullable [] encoder;

	private record Frame(byte[] data, int repeat) {
	}

	public final int width;
	public final int height;
	public final int fps;
	private final int frameBytes;
	private final Path dir;
	private final int keep;
	private final Process process;
	/** The sound FFmpeg also reads (null: a clip without sound). */
	private final @Nullable ClipAudio audio;
	private final ArrayBlockingQueue<Frame> queue = new ArrayBlockingQueue<>(QUEUE);
	private final ArrayBlockingQueue<byte[]> pool = new ArrayBlockingQueue<>(QUEUE + 2);
	/** Frames dropped since the last one sent: added to the next one, so the clip keeps time. */
	private final AtomicInteger lost = new AtomicInteger();
	/** Clips being saved: the old segments are not deleted meanwhile. */
	private final AtomicInteger saving = new AtomicInteger();
	private volatile boolean running = true;

	/**
	 * Starts FFmpeg for frames of this size, kept {@code seconds} seconds at most, encoded at
	 * {@code fps} frames a second and {@code quality} lines high (0: the frame's own).
	 */
	public ClipRecorder(final Path ffmpeg, final int width, final int height, final int fps, final int quality, final int seconds, final @Nullable ClipAudio audio) throws IOException {
		String[] chosen = encoder;
		if (chosen == null) {
			throw new IOException("No encoder chosen yet");
		}
		this.width = width;
		this.height = height;
		this.fps = fps;
		this.frameBytes = width * height * 4;
		this.keep = seconds / SEGMENT + 3;
		this.dir = Files.createTempDirectory("mistly-clips");
		int outH = quality > 0 ? Math.min(height, quality) : height;
		outH -= outH % 2;
		int outW = (int)Math.round((double)width * outH / height);
		outW -= outW % 2;
		List<String> command = new ArrayList<>(List.of(ffmpeg.toString(), "-hide_banner", "-loglevel", "error",
			"-f", "rawvideo", "-pix_fmt", "rgba", "-video_size", width + "x" + height, "-framerate", Integer.toString(fps), "-i", "pipe:0"));
		// the sound, a second input, encoded in AAC next to the picture
		if (audio != null) {
			command.addAll(audio.input());
			command.addAll(List.of("-map", "0:v", "-map", "1:a"));
		}
		command.addAll(List.of("-vf", "vflip,scale=" + outW + ":" + outH + ":flags=bilinear"));
		command.add("-c:v");
		command.addAll(Arrays.asList(chosen));
		if (audio != null) {
			command.addAll(List.of("-c:a", "aac", "-b:a", "160k", "-ac", "2"));
		}
		command.addAll(keyFrames(fps));
		command.add("%08d.ts");
		this.audio = audio;
		try {
			this.process = new ProcessBuilder(command).directory(this.dir.toFile())
				.redirectOutput(ProcessBuilder.Redirect.DISCARD)
				.redirectError(this.dir.resolve("ffmpeg.log").toFile())
				.start();
		} catch (IOException e) {
			if (audio != null) {
				audio.stop();
			}
			delete(this.dir);
			throw e;
		}
		Thread writer = new Thread(this::write, "Mistly clips");
		writer.setDaemon(true);
		writer.start();
		Thread cleaner = new Thread(this::clean, "Mistly clips cleaner");
		cleaner.setDaemon(true);
		cleaner.start();
		MistyClient.LOG.info("Clips: recording {}x{} as {}x{} at {} fps with {}, {}", width, height, outW, outH, fps, chosen[0], audio != null ? "with sound" : "without sound");
	}

	// ── the encoder ──

	/**
	 * Tries the encoders on this computer and keeps the first that works as the recording needs: 3
	 * seconds of a test picture, cut in segments of a second (so a key frame each second).
	 */
	public static void choose(final Path ffmpeg) {
		if (encoder != null) {
			return;
		}
		for (String[] candidate : ENCODERS) {
			Path dir = null;
			try {
				dir = Files.createTempDirectory("mistly-clips-test");
				List<String> command = new ArrayList<>(List.of(ffmpeg.toString(), "-hide_banner", "-loglevel", "error",
					"-f", "lavfi", "-i", "testsrc=s=640x360:r=30", "-t", "3", "-c:v"));
				command.addAll(Arrays.asList(candidate));
				command.addAll(keyFrames(30));
				command.add("%03d.ts");
				Process process = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true)
					.redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
				if (!process.waitFor(30, TimeUnit.SECONDS)) {
					process.destroyForcibly();
					continue;
				}
				int segments;
				try (var files = Files.list(dir)) {
					segments = (int)files.filter(file -> file.toString().endsWith(".ts")).count();
				}
				if (process.exitValue() == 0 && segments >= 3) {
					encoder = candidate;
					MistyClient.LOG.info("Clips: encoder {} {}", candidate[0], String.join(" ", candidate));
					return;
				}
				MistyClient.LOG.info("Clips: encoder {} not kept (exit {}, {} segments)", candidate[0], process.exitValue(), segments);
			} catch (IOException e) {
				MistyClient.LOG.debug("Clips: encoder {} not usable", candidate[0], e);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			} finally {
				delete(dir);
			}
		}
	}

	/** A key frame each segment, and the segments (MPEG-TS, numbered from 0). */
	private static List<String> keyFrames(final int fps) {
		return List.of("-g", Integer.toString(fps * SEGMENT), "-force_key_frames", "expr:gte(t,n_forced*" + SEGMENT + ")",
			"-f", "segment", "-segment_time", Integer.toString(SEGMENT), "-segment_format", "mpegts");
	}

	private static void delete(final @Nullable Path dir) {
		if (dir == null) {
			return;
		}
		try (var files = Files.list(dir)) {
			for (Path file : (Iterable<Path>)files::iterator) {
				Files.deleteIfExists(file);
			}
			Files.deleteIfExists(dir);
		} catch (IOException e) {
			MistyClient.LOG.debug("Clips: folder not deleted", e);
		}
	}

	public static boolean chosen() {
		return encoder != null;
	}

	// ── the frames ──

	public boolean running() {
		return this.running && this.process.isAlive();
	}

	/** An array for the next frame (width × height × 4 bytes), or null when FFmpeg is behind. */
	public byte @Nullable [] buffer() {
		byte[] data = this.pool.poll();
		if (data == null && this.queue.size() + this.pool.size() < QUEUE + 2) {
			data = new byte[this.frameBytes];
		}
		return data;
	}

	/** A frame (from buffer()), to show {@code repeat} times (the game drew fewer frames than the clip has). */
	public void submit(final byte[] data, final int repeat) {
		int times = repeat + this.lost.getAndSet(0);
		if (!this.queue.offer(new Frame(data, times))) {
			this.lost.addAndGet(times);
			this.pool.offer(data);
		}
	}

	/** A frame that could not be read: the next one is shown longer instead. */
	public void drop(final int repeat) {
		this.lost.addAndGet(repeat);
	}

	private void write() {
		try (OutputStream out = this.process.getOutputStream()) {
			while (this.running) {
				Frame frame = this.queue.poll(200, TimeUnit.MILLISECONDS);
				if (frame == null) {
					continue;
				}
				for (int i = 0; i < frame.repeat(); i++) {
					out.write(frame.data());
				}
				this.pool.offer(frame.data());
			}
		} catch (IOException e) {
			if (this.running) {
				MistyClient.LOG.warn("Clips: FFmpeg stopped ({})", this.dir.resolve("ffmpeg.log"), e);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		this.running = false;
	}

	// ── the segments ──

	private List<Path> segments() throws IOException {
		List<Path> found = new ArrayList<>();
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(this.dir, "*.ts")) {
			stream.forEach(found::add);
		}
		Collections.sort(found);
		return found;
	}

	/** Every second, the segments older than the longest clip are deleted. */
	private void clean() {
		while (this.running) {
			try {
				Thread.sleep(1000);
				if (this.saving.get() > 0) {
					continue;
				}
				List<Path> found = this.segments();
				for (int i = 0; i < found.size() - this.keep; i++) {
					Files.deleteIfExists(found.get(i));
				}
			} catch (IOException e) {
				// in use: deleted next time
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	/**
	 * Saves the last {@code seconds} seconds in {@code file} (an MP4), and says how many seconds it
	 * holds. Blocks while FFmpeg joins the segments (a second or so): not on the game's thread.
	 */
	public int save(final int seconds, final Path file) throws IOException, InterruptedException {
		this.saving.incrementAndGet();
		try {
			List<Path> found = this.segments();
			if (found.isEmpty()) {
				throw new IOException("Nothing recorded yet");
			}
			// the segment being written is the last one: it is taken too, up to where it is
			int count = Math.min(found.size(), seconds / SEGMENT + 1);
			List<Path> chosen = found.subList(found.size() - count, found.size());
			StringBuilder input = new StringBuilder("concat:");
			for (int i = 0; i < chosen.size(); i++) {
				input.append(i > 0 ? "|" : "").append(chosen.get(i).getFileName());
			}
			Files.createDirectories(file.getParent());
			Path ffmpeg = Ffmpeg.path();
			if (ffmpeg == null) {
				throw new IOException("FFmpeg not available");
			}
			Process join = new ProcessBuilder(ffmpeg.toString(), "-hide_banner", "-loglevel", "error", "-y",
				"-i", input.toString(), "-c", "copy", "-bsf:a", "aac_adtstoasc", "-avoid_negative_ts", "make_zero", "-movflags", "+faststart", file.toAbsolutePath().toString())
				.directory(this.dir.toFile())
				.redirectErrorStream(true)
				.redirectOutput(this.dir.resolve("save.log").toFile())
				.start();
			if (!join.waitFor(60, TimeUnit.SECONDS)) {
				join.destroyForcibly();
				throw new IOException("FFmpeg took too long");
			}
			if (join.exitValue() != 0 || !Files.isRegularFile(file)) {
				throw new IOException("FFmpeg failed: " + Files.readString(this.dir.resolve("save.log")).strip());
			}
			return Math.min(seconds, count * SEGMENT);
		} finally {
			this.saving.decrementAndGet();
		}
	}

	/** Stops FFmpeg and deletes the segments. */
	public void stop() {
		this.running = false;
		try {
			this.process.getOutputStream().close();
		} catch (IOException e) {
			// already closed
		}
		try {
			if (!this.process.waitFor(3, TimeUnit.SECONDS)) {
				this.process.destroyForcibly();
			}
		} catch (InterruptedException e) {
			this.process.destroyForcibly();
			Thread.currentThread().interrupt();
		}
		if (this.audio != null) {
			this.audio.stop();
		}
		delete(this.dir);
	}

	/** Whether this recording has its sound (a recording that stops at once with it is tried again without). */
	public boolean withSound() {
		return this.audio != null;
	}
}
