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
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * FFmpeg, which encodes the clips (see ClipRecorder). On Windows it is downloaded once, the first
 * time the clips are turned on: the "essentials" build of gyan.dev (on GitHub), its archive checked
 * against the SHA-256 below, then only {@code ffmpeg.exe} kept, in
 * {@code %LOCALAPPDATA%\Mistly\ffmpeg\<version>} (shared by every instance). Elsewhere, the
 * ffmpeg of the system (in the PATH) is used.
 */
public final class Ffmpeg {
	private static final String VERSION = "9.1";
	private static final String URL = "https://github.com/GyanD/codexffmpeg/releases/download/" + VERSION + "/ffmpeg-" + VERSION + "-essentials_build.zip";
	private static final String SHA256 = "b9bbbb3acece000cbeec994f856649354e52c773807841e78908374b24d658fd";
	/** The archive is about 100 MB: anything much larger is not it, and is not written to the disk. */
	private static final long MAX_BYTES = 300L * 1024 * 1024;

	/** Where FFmpeg is. */
	public enum State {
		/** Not looked for yet. */
		UNKNOWN,
		/** Being downloaded (see progress()). */
		DOWNLOADING,
		READY,
		/** Not found, or the download failed: the clips cannot be recorded. */
		MISSING
	}

	private static volatile State state = State.UNKNOWN;
	private static volatile @Nullable Path path;
	/** Download progress, 0 to 1. */
	private static volatile float progress;

	private Ffmpeg() {
	}

	public static State state() {
		return state;
	}

	public static float progress() {
		return progress;
	}

	/** Its path, once READY. */
	public static @Nullable Path path() {
		return path;
	}

	private static boolean windows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}

	private static Path dir() {
		String local = System.getenv("LOCALAPPDATA");
		Path base = local != null ? Paths.get(local) : Paths.get(System.getProperty("user.home"), "AppData", "Local");
		return base.resolve("Mistly").resolve("ffmpeg").resolve(VERSION);
	}

	/**
	 * Looks for FFmpeg once (and downloads it on Windows when it is not there yet), on its own
	 * thread: state() says when it is ready. Looked for again after a failure.
	 */
	public static synchronized void prepare() {
		if (state == State.READY || state == State.DOWNLOADING) {
			return;
		}
		state = State.DOWNLOADING;
		progress = 0.0F;
		Thread thread = new Thread(() -> {
			try {
				Path found = find();
				if (found == null && windows()) {
					found = download();
				}
				path = found;
				state = found != null ? State.READY : State.MISSING;
			} catch (Exception e) {
				MistyClient.LOG.warn("FFmpeg not available, the clips are not recorded", e);
				state = State.MISSING;
			}
		}, "Mistly FFmpeg");
		thread.setDaemon(true);
		thread.start();
	}

	/** FFmpeg already downloaded, or the system's. */
	private static @Nullable Path find() {
		if (windows()) {
			Path exe = dir().resolve("ffmpeg.exe");
			if (Files.isRegularFile(exe)) {
				return exe;
			}
			return null;
		}
		try {
			Process process = new ProcessBuilder("ffmpeg", "-hide_banner", "-version").redirectErrorStream(true).start();
			process.getInputStream().transferTo(OutputStream.nullOutputStream());
			if (process.waitFor(10, TimeUnit.SECONDS) && process.exitValue() == 0) {
				return Paths.get("ffmpeg");
			}
		} catch (IOException e) {
			// not installed
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		return null;
	}

	private static Path download() throws IOException, InterruptedException, java.security.NoSuchAlgorithmException {
		Path dir = dir();
		Files.createDirectories(dir);
		Path zip = dir.resolve("ffmpeg.zip.part");
		HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(15)).build();
		HttpResponse<InputStream> response = http.send(HttpRequest.newBuilder(URI.create(URL)).GET().build(), HttpResponse.BodyHandlers.ofInputStream());
		if (response.statusCode() != 200) {
			response.body().close();
			throw new IOException("HTTP " + response.statusCode());
		}
		long total = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
		if (total > MAX_BYTES) {
			response.body().close();
			throw new IOException("FFmpeg archive too large");
		}
		MessageDigest sha = MessageDigest.getInstance("SHA-256");
		try {
			try (InputStream in = response.body(); OutputStream out = Files.newOutputStream(zip)) {
				byte[] buffer = new byte[1 << 16];
				long done = 0;
				int read;
				while ((read = in.read(buffer)) > 0) {
					done += read;
					if (done > MAX_BYTES) {
						throw new IOException("FFmpeg archive too large");
					}
					out.write(buffer, 0, read);
					sha.update(buffer, 0, read);
					if (total > 0) {
						progress = Math.min(0.99F, (float)done / total);
					}
				}
			}
		} catch (IOException e) {
			Files.deleteIfExists(zip);
			throw e;
		}
		try {
			if (!HexFormat.of().formatHex(sha.digest()).equals(SHA256)) {
				throw new IOException("FFmpeg archive does not match its checksum");
			}
			Path exe = dir.resolve("ffmpeg.exe");
			Path part = dir.resolve("ffmpeg.exe.part");
			try (ZipInputStream in = new ZipInputStream(Files.newInputStream(zip))) {
				ZipEntry entry;
				while ((entry = in.getNextEntry()) != null) {
					if (entry.getName().endsWith("/bin/ffmpeg.exe")) {
						Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
						Files.move(part, exe, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
						progress = 1.0F;
						return exe;
					}
				}
			}
			throw new IOException("ffmpeg.exe not in the archive");
		} finally {
			Files.deleteIfExists(zip);
		}
	}
}
