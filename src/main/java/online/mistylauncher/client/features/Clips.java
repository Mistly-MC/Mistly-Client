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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.config.MistyConfig;
import org.jspecify.annotations.Nullable;

/**
 * Clips, like Medal: while they are on, the game is recorded all the time (see ClipRecorder), and
 * the clip key (F8) saves the last seconds in an MP4, in {@code Videos/Mistly}. Behind the
 * switch's gear: how long a clip is, its quality, its frames a second and its sound (the game's by
 * default, the whole PC's, or none: see ClipAudio).
 */
public final class Clips {
	/** How long a clip can be, in seconds (the slider's ends and step). */
	public static final int MIN_SECONDS = 10;
	public static final int MAX_SECONDS = 120;
	public static final int STEP_SECONDS = 5;
	/** The qualities: lines high (0: the window's own). */
	public static final int[] QUALITIES = {720, 1080, 0};
	public static final int[] FRAME_RATES = {30, 60};

	private static @Nullable KeyMapping key;
	private static @Nullable ClipRecorder recorder;
	/** When the recording started (System.nanoTime), and the frames given since. */
	private static long startedAt;
	private static long frames;
	/** Since when the window has another size than the recording's (0: the same): a new recording after 2 s. */
	private static long resizedAt;
	private static final long RESIZE_NS = 2_000_000_000L;
	/** Something went wrong with this recording: not tried again until the clips are turned on again. */
	private static volatile boolean broken;
	/** The sound being started for the next recording (it takes a moment: not on the game's thread). */
	private static java.util.concurrent.@Nullable CompletableFuture<@Nullable ClipAudio> sound;
	/** When the current recording started (System.nanoTime). */
	private static long recordingSince;
	/** A recording with sound stopped at once: the next ones are made without, until the clips are turned on again. */
	private static volatile boolean soundBroken;
	private static final long SOUND_GRACE_NS = 5_000_000_000L;
	private static volatile boolean saving;
	/** Reading the frames slowed the game down (an integrated graphics card): stopped until turned on again. */
	private static volatile boolean slow;

	private Clips() {
	}

	public static void bind(final KeyMapping clipKey) {
		key = clipKey;
	}

	public static @Nullable KeyMapping key() {
		return key;
	}

	public static int seconds(final MistyConfig config) {
		int seconds = Math.round(config.clipSeconds / (float)STEP_SECONDS) * STEP_SECONDS;
		return Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, seconds));
	}

	public static int quality(final MistyConfig config) {
		for (int quality : QUALITIES) {
			if (quality == config.clipQuality) {
				return quality;
			}
		}
		return QUALITIES[0];
	}

	public static int fps(final MistyConfig config) {
		return config.clipFps >= 60 ? 60 : 30;
	}

	/** Where the clips are saved: the user's Videos folder (Videos/Mistly), else clips/ of the game. */
	public static Path folder() {
		Path videos = Paths.get(System.getProperty("user.home"), "Videos");
		if (Files.isDirectory(videos)) {
			return videos.resolve("Mistly");
		}
		return online.mistylauncher.client.compat.Platform.gameDir().resolve("clips");
	}

	/** Opens the clips' folder (made if missing) in the file explorer. */
	public static void openFolder() {
		Path folder = folder();
		try {
			Files.createDirectories(folder);
		} catch (IOException e) {
			MistyClient.LOG.warn("Clips: folder not made", e);
		}
		String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
		String opener = os.contains("win") ? "explorer.exe" : os.contains("mac") ? "open" : "xdg-open";
		try {
			new ProcessBuilder(opener, folder.toAbsolutePath().toString()).start();
		} catch (IOException e) {
			MistyClient.LOG.warn("Clips: folder not opened", e);
		}
	}

	/** What the gear's screen says about the recording. */
	public static Component status() {
		MistyConfig config = MistyClient.config();
		if (!config.clips) {
			return Component.translatable("misty.clips.status.off");
		}
		if (slow) {
			return Component.translatable("misty.clips.status.slow");
		}
		if (broken) {
			return Component.translatable("misty.clips.status.failed");
		}
		return switch (Ffmpeg.state()) {
			case UNKNOWN -> Component.translatable("misty.clips.status.off");
			case DOWNLOADING -> Component.translatable("misty.clips.status.download", Math.round(Ffmpeg.progress() * 100) + " %");
			case MISSING -> Component.translatable("misty.clips.status.missing");
			case READY -> !ClipRecorder.chosen() ? Component.translatable("misty.clips.status.download", "100 %")
				: Component.translatable("misty.clips.status.on", seconds(config));
		};
	}

	/** The clips turned on or off in the settings. */
	public static void changed() {
		broken = false;
		slow = false;
		soundBroken = false;
		if (!MistyClient.config().clips) {
			stop();
		} else if (Ffmpeg.state() == Ffmpeg.State.MISSING) {
			// looked for again: the download may work this time
			prepare();
		}
	}

	/** A setting behind the gear changed: the recording starts again with it. */
	public static void restart() {
		broken = false;
		soundBroken = false;
		stop();
	}

	// ── each tick: the key, FFmpeg ──

	public static void tick(final Minecraft minecraft) {
		MistyConfig config = MistyClient.config();
		if (config.clips && Ffmpeg.state() == Ffmpeg.State.UNKNOWN) {
			prepare();
		}
		if (key == null) {
			return;
		}
		while (key.consumeClick()) {
			save(minecraft);
		}
	}

	/** Finds (or downloads) FFmpeg, then tries the encoders, on their own thread. */
	private static void prepare() {
		Ffmpeg.prepare();
		Thread thread = new Thread(() -> {
			try {
				while (Ffmpeg.state() == Ffmpeg.State.DOWNLOADING) {
					Thread.sleep(250);
				}
				Path ffmpeg = Ffmpeg.path();
				if (ffmpeg != null) {
					ClipRecorder.choose(ffmpeg);
					if (!ClipRecorder.chosen()) {
						failed(new IOException("No encoder works with this FFmpeg"));
					}
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}, "Mistly clips encoder");
		thread.setDaemon(true);
		thread.start();
	}

	// ── each frame: the picture ──

	/** The frame is drawn (the game's thread, before it is shown): read it when the clip needs one. */
	public static void frame(final Minecraft minecraft) {
		MistyConfig config = MistyClient.config();
		if (!config.clips || broken || Ffmpeg.state() != Ffmpeg.State.READY || !ClipRecorder.chosen()) {
			return;
		}
		try {
			int[] size = ClipCapture.size(minecraft);
			ClipRecorder current = recorder;
			int fps = fps(config);
			boolean resized = current != null && (current.width != size[0] || current.height != size[1]);
			if (!resized) {
				resizedAt = 0L;
			} else if (resizedAt == 0L) {
				resizedAt = System.nanoTime();
			}
			if (resized && current.running() && current.fps == fps && System.nanoTime() - resizedAt < RESIZE_NS) {
				// a size for a moment (the window hidden, Alt-Tab): the last picture is kept meanwhile,
				// the clip of before is not lost
				long late = (System.nanoTime() - startedAt) * current.fps / 1_000_000_000L - frames;
				if (late >= 1 && late <= current.fps) {
					frames += late;
					current.drop((int)late);
				}
				return;
			}
			if (current != null && (!current.running() || resized || current.fps != fps)) {
				// the window changed size (or FFmpeg stopped): a new recording
				if (!current.running()) {
					MistyClient.LOG.warn("Clips: FFmpeg stopped, recording again");
					if (current.withSound() && System.nanoTime() - recordingSince < SOUND_GRACE_NS) {
						// it could not read the sound: the clips go on without it
						soundBroken = true;
						MistyClient.LOG.warn("Clips: FFmpeg stopped with the sound, recording without it");
					}
				}
				stop();
				current = null;
			}
			if (current == null) {
				if (size[0] < 16 || size[1] < 16) {
					return;
				}
				Path ffmpeg = Ffmpeg.path();
				if (ffmpeg == null) {
					return;
				}
				// the sound first, on its own thread: the recording starts once it is ready (or not there)
				if (sound == null) {
					ClipAudio.Mode mode = soundBroken ? ClipAudio.Mode.OFF : ClipAudio.Mode.of(config.clipAudio);
					sound = java.util.concurrent.CompletableFuture.supplyAsync(() -> ClipAudio.start(mode));
					return;
				}
				if (!sound.isDone()) {
					return;
				}
				ClipAudio audio = sound.join();
				sound = null;
				current = new ClipRecorder(ffmpeg, size[0], size[1], fps, quality(config), seconds(config), audio);
				recorder = current;
				recordingSince = System.nanoTime();
				startedAt = System.nanoTime();
				frames = 0;
			}
			ClipCapture.poll(current);
			long due = (System.nanoTime() - startedAt) * current.fps / 1_000_000_000L - frames;
			if (due < 1) {
				return;
			}
			if (due > current.fps) {
				// the game stopped drawing (a long load, the window hidden): no frozen seconds in the clip
				startedAt = System.nanoTime();
				frames = 0;
				due = 1;
			}
			frames += due;
			if (!ClipCapture.grab(minecraft, current, (int)due)) {
				current.drop((int)due);
			}
		} catch (IOException | RuntimeException | LinkageError e) {
			failed(e);
		}
	}

	/**
	 * Reading the frames takes the game too long (more than 10 % of each second): the clips stop
	 * until they are turned on again, and the player is told why.
	 */
	static void tooSlow(final double msPerFrame) {
		if (slow) {
			return;
		}
		slow = true;
		broken = true;
		MistyClient.LOG.warn("Clips: stopped, reading a frame takes {} ms: too slow on this PC",
			String.format(java.util.Locale.ROOT, "%.1f", msPerFrame));
		Minecraft.getInstance().execute(() -> {
			stop();
			online.mistylauncher.client.ui.Toasts.show(Component.translatable("misty.clips.slow.title"), Component.translatable("misty.clips.slow.message"));
		});
	}

	/** The recording failed: stopped, and not tried again until the clips are turned on again. */
	static void failed(final Throwable error) {
		if (!broken) {
			broken = true;
			MistyClient.LOG.warn("Clips: recording stopped", error);
			Minecraft.getInstance().execute(Clips::stop);
		}
	}

	public static void stop() {
		java.util.concurrent.CompletableFuture<@Nullable ClipAudio> starting = sound;
		sound = null;
		if (starting != null) {
			// a sound started for a recording that will not be: stopped once ready
			starting.thenAccept(audio -> {
				if (audio != null) {
					audio.stop();
				}
			});
		}
		ClipRecorder current = recorder;
		recorder = null;
		if (current != null) {
			current.stop();
		}
		try {
			ClipCapture.close();
		} catch (RuntimeException | LinkageError e) {
			MistyClient.LOG.debug("Clips: buffers not closed", e);
		}
	}

	// ── the clip key ──

	private static void save(final Minecraft minecraft) {
		MistyConfig config = MistyClient.config();
		ClipRecorder current = recorder;
		if (!config.clips || current == null) {
			Versions.overlayMessage(Component.translatable(config.clips ? "misty.clips.notReady" : "misty.clips.off"));
			return;
		}
		if (saving) {
			return;
		}
		saving = true;
		int seconds = seconds(config);
		Path file = folder().resolve("Mistly " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss")) + ".mp4");
		Versions.overlayMessage(Component.translatable("misty.clips.saving"));
		Thread thread = new Thread(() -> {
			Component message;
			try {
				int saved = current.save(seconds, file);
				MistyClient.LOG.info("Clips: saved {}", file);
				message = Component.translatable("misty.clips.saved", saved);
			} catch (IOException | RuntimeException e) {
				MistyClient.LOG.warn("Clips: not saved", e);
				message = Component.translatable("misty.clips.notSaved");
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				message = Component.translatable("misty.clips.notSaved");
			} finally {
				saving = false;
			}
			Component shown = message;
			minecraft.execute(() -> Versions.overlayMessage(shown));
		}, "Mistly clip");
		thread.setDaemon(true);
		thread.start();
	}
}
