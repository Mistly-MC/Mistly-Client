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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * The sound of the clips: the game's own (the default), the whole PC's, or none.
 *
 * <p>On Windows, {@code mistly-audio.exe} (built from {@code audio/} and shipped in the jar) captures
 * the sound of the game's process (Windows 10 2004 or later) or of the speakers, and writes it to a
 * named pipe that FFmpeg reads as its second input. Elsewhere, the whole PC's sound comes from
 * PulseAudio's monitor (PipeWire too), and the game's alone is not available.
 *
 * <p>Plain Java (no Minecraft).
 */
public final class ClipAudio {
	/** What the clips hear (the setting's value). */
	public enum Mode {
		/** Only Minecraft (default). */
		GAME,
		/** Everything the PC plays (Discord, music…). */
		ALL,
		OFF;

		public static Mode of(final @Nullable String value) {
			for (Mode mode : values()) {
				if (mode.name().equalsIgnoreCase(value)) {
					return mode;
				}
			}
			return GAME;
		}
	}

	private static final String RESOURCE = "/mistly/mistly-audio.exe";
	private static final AtomicInteger COUNT = new AtomicInteger();

	private final @Nullable Process helper;
	private final List<String> input;

	private ClipAudio(final @Nullable Process helper, final List<String> input) {
		this.helper = helper;
		this.input = input;
	}

	/** FFmpeg's options for the sound input (its second, after the picture). */
	public List<String> input() {
		return this.input;
	}

	/**
	 * Starts listening, or null when there is nothing to hear: turned off, or not possible here (an
	 * older Windows, no helper in the jar). The clips are then recorded without sound.
	 */
	public static @Nullable ClipAudio start(final Mode mode) {
		if (mode == Mode.OFF) {
			return null;
		}
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		if (!os.contains("win")) {
			if (mode == Mode.ALL && os.contains("linux")) {
				// the speakers' monitor of PulseAudio (and of PipeWire's Pulse server)
				return new ClipAudio(null, List.of("-f", "pulse", "-i", "@DEFAULT_MONITOR@"));
			}
			MistyClient.LOG.info("Clips: no sound ({} is not available on this system)", mode);
			return null;
		}
		Path exe = helper();
		if (exe == null) {
			return null;
		}
		String pipe = "\\\\.\\pipe\\mistly-audio-" + ProcessHandle.current().pid() + "-" + COUNT.incrementAndGet();
		List<String> command = mode == Mode.GAME
			? List.of(exe.toString(), "--pipe", pipe, "--pid", Long.toString(ProcessHandle.current().pid()))
			: List.of(exe.toString(), "--pipe", pipe, "--system");
		Process process = null;
		try {
			process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
			BufferedReader out = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
			String line = CompletableFuture.supplyAsync(() -> {
				try {
					return out.readLine();
				} catch (IOException e) {
					return null;
				}
			}).get(5, TimeUnit.SECONDS);
			// "READY s16le 48000 2": the pipe is there, and what it carries
			String[] ready = line != null ? line.trim().split(" ") : new String[0];
			if (ready.length != 4 || !ready[0].equals("READY")) {
				MistyClient.LOG.info("Clips: no sound ({})", line);
				process.destroy();
				return null;
			}
			MistyClient.LOG.info("Clips: sound of {} ({} {} Hz, {} channels)", mode == Mode.GAME ? "the game" : "the PC", ready[1], ready[2], ready[3]);
			return new ClipAudio(process, List.of("-f", ready[1], "-ar", ready[2], "-ac", ready[3], "-i", pipe));
		} catch (Exception e) {
			MistyClient.LOG.info("Clips: no sound", e);
			if (process != null) {
				process.destroyForcibly();
			}
			if (e instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			return null;
		}
	}

	/** Stops listening (closing its input stops the helper; it also stops when FFmpeg closes the pipe). */
	public void stop() {
		Process process = this.helper;
		if (process == null) {
			return;
		}
		try {
			process.getOutputStream().close();
		} catch (IOException e) {
			// already closed
		}
		try {
			if (!process.waitFor(2, TimeUnit.SECONDS)) {
				process.destroyForcibly();
			}
		} catch (InterruptedException e) {
			process.destroyForcibly();
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * The helper, copied out of the jar the first time into
	 * {@code %LOCALAPPDATA%\Mistly\audio\<its hash>} (shared by every instance; a new build goes in
	 * a folder of its own). Null when this jar has none.
	 */
	private static @Nullable Path helper() {
		try (InputStream in = ClipAudio.class.getResourceAsStream(RESOURCE)) {
			if (in == null) {
				MistyClient.LOG.info("Clips: no sound (no mistly-audio in this build)");
				return null;
			}
			byte[] bytes = in.readAllBytes();
			String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).substring(0, 16);
			String local = System.getenv("LOCALAPPDATA");
			Path base = local != null ? Paths.get(local) : Paths.get(System.getProperty("user.home"), "AppData", "Local");
			Path exe = base.resolve("Mistly").resolve("audio").resolve(hash).resolve("mistly-audio.exe");
			// copied again unless it is exactly ours: what runs is always what the jar holds
			if (!Files.isRegularFile(exe) || !java.util.Arrays.equals(Files.readAllBytes(exe), bytes)) {
				Files.createDirectories(exe.getParent());
				Path part = exe.resolveSibling("mistly-audio.exe.part");
				Files.write(part, bytes);
				Files.move(part, exe, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			}
			return exe;
		} catch (IOException | java.security.NoSuchAlgorithmException e) {
			MistyClient.LOG.info("Clips: no sound (helper not copied)", e);
			return null;
		}
	}
}
