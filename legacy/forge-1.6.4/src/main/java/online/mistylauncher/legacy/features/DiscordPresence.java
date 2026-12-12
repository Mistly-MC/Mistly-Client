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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Discord status (Rich Presence) while the Mistly launcher is closed.
 *
 * <p>The launcher shows "Playing as &lt;name&gt;" itself while it runs. Once it is closed, the game
 * takes over with the status the launcher would show (same Discord application, texts, logo and
 * head: "Minecraft &lt;version&gt; · &lt;loader&gt;", with the profile's name when it is one), only if the
 * launcher's "Discord Rich Presence" option is on: {@code rich_presence} in its {@code reglages.json}
 * (in the folder given by {@code -Dmisty.launcher.dir}), or the {@code richpresence} key of the
 * {@code data.txt} of launchers older than that file. When the launcher is opened again, the game
 * lets it have the status back.
 *
 * <p>Never without the launcher: a game not started by it (the mod shared with players who don't
 * use it), or whose launcher settings can't be read, shows no status at all.
 *
 * <p>Discord is reached through its local pipe ({@code \\.\pipe\discord-ipc-N}, Windows only, like
 * the launcher). Everything runs on its own thread: Discord can be slow or closed.
 */
public final class DiscordPresence {
	private static final String APP_ID = "1536551827640680528";
	private static final String LOGO = "https://misty-launcher.online/assets/icone.png";
	/** The launcher's executable (the fixed one and each installed version have this name). */
	private static final String LAUNCHER_EXE = "Misty.exe";
	private static final long CHECK_EVERY_MS = 15_000;

	private static boolean started;

	private DiscordPresence() {
	}

	/**
	 * Starts watching, once: {@code name} is the player's, {@code minecraft} the game's version,
	 * {@code loader} "Fabric" or "Forge", {@code gameDir} the game's folder (a launcher profile's own
	 * folder holds its instance.json).
	 */
	public static synchronized void start(final String name, final String minecraft, final String loader, final File gameDir) {
		String dir = System.getProperty("misty.launcher.dir");
		// not started by the Mistly launcher, or not Windows: nothing to take over
		if (started || dir == null || dir.trim().isEmpty() || !System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
			return;
		}
		started = true;
		String mode = mode(loader, new File(gameDir, "instance.json"));
		File launcher = new File(dir);
		Thread thread = new Thread(() -> loop(launcher, name, minecraft, mode), "Misty Discord");
		thread.setDaemon(true);
		thread.start();
	}

	private static void loop(final File launcher, final String name, final String minecraft, final String mode) {
		// the time shown: since the game started
		long since = ManagementFactory.getRuntimeMXBean().getStartTime() / 1000;
		RandomAccessFile pipe = null;
		while (true) {
			try {
				boolean wanted = enabled(launcher) && !launcherRunning();
				if (!wanted && pipe != null) {
					// option turned off, or the launcher is back: its status, not ours
					close(pipe);
					pipe = null;
				} else if (wanted && pipe == null) {
					pipe = connect();
					if (pipe != null) {
						send(pipe, 1, activity(language(launcher), name, minecraft, mode, since));
					}
				}
			} catch (IOException | RuntimeException e) {
				// Discord closed meanwhile: connect again at the next check
				close(pipe);
				pipe = null;
			}
			try {
				Thread.sleep(CHECK_EVERY_MS);
			} catch (InterruptedException e) {
				close(pipe);
				return;
			}
		}
	}

	/** The launcher's settings (reglages.json), null when they can't be read. */
	private static String settings(final File launcher) {
		try {
			return new String(Files.readAllBytes(new File(launcher, "reglages.json").toPath()), StandardCharsets.UTF_8);
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	/**
	 * The launcher's "Discord Rich Presence" option: {@code rich_presence} of reglages.json (missing:
	 * on, the launcher's default), else {@code richpresence} of an older launcher's data.txt. Off
	 * when neither file is there: no status without the launcher saying so.
	 */
	static boolean enabled(final File launcher) {
		String json = settings(launcher);
		if (json != null) {
			Matcher matcher = Pattern.compile("\"rich_presence\"\\s*:\\s*(true|false)").matcher(json);
			return !matcher.find() || "true".equals(matcher.group(1));
		}
		File data = new File(launcher, "data.txt");
		return data.isFile() && !"false".equalsIgnoreCase(setting(data, "richpresence").trim());
	}

	/** The launcher's language ("fr", "en"...), "" when not chosen. */
	private static String language(final File launcher) {
		String json = settings(launcher);
		if (json != null) {
			String language = jsonString(json, "langue");
			return language == null ? "" : language;
		}
		return setting(new File(launcher, "data.txt"), "langue");
	}

	/** A key of an older launcher's data.txt ("key=value" lines, the last one counts), "" if missing. */
	private static String setting(final File data, final String key) {
		String value = "";
		try {
			List<String> lines = Files.readAllLines(data.toPath(), StandardCharsets.UTF_8);
			for (String line : lines) {
				if (line.startsWith(key + "=")) {
					value = line.substring(key.length() + 1);
				}
			}
		} catch (IOException | RuntimeException e) {
			// no settings: the defaults
		}
		return value;
	}

	private static boolean launcherRunning() throws IOException {
		Process process = new ProcessBuilder("tasklist", "/FI", "IMAGENAME eq " + LAUNCHER_EXE, "/FO", "CSV", "/NH").redirectErrorStream(true).start();
		String output;
		try (InputStream in = process.getInputStream()) {
			output = new String(readAll(in), StandardCharsets.UTF_8);
		}
		return output.toLowerCase(Locale.ROOT).contains("\"" + LAUNCHER_EXE.toLowerCase(Locale.ROOT) + "\"");
	}

	private static RandomAccessFile connect() {
		for (int i = 0; i < 10; i++) {
			RandomAccessFile pipe = null;
			try {
				pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
				send(pipe, 0, "{\"v\":1,\"client_id\":\"" + APP_ID + "\"}");
				return pipe;
			} catch (IOException | RuntimeException e) {
				close(pipe);
			}
		}
		return null;
	}

	private static String activity(final String language, final String name, final String minecraft, final String mode, final long since) {
		String launcher = System.getProperty("minecraft.launcher.version", "");
		String head = "https://mc-heads.net/avatar/" + name + "/128";
		return "{\"cmd\":\"SET_ACTIVITY\",\"nonce\":\"" + UUID.randomUUID() + "\",\"args\":{\"pid\":" + pid() + ",\"activity\":{"
			+ "\"details\":" + json(playingAs(language).replace("{0}", name)) + ","
			+ "\"state\":" + json("Minecraft " + minecraft + " · " + mode) + ","
			+ "\"timestamps\":{\"start\":" + since + "},"
			+ "\"assets\":{\"large_image\":" + json(LOGO) + ",\"large_text\":" + json(("Mistly " + launcher).trim())
			+ ",\"small_image\":" + json(head) + ",\"small_text\":" + json(name) + "}}}}";
	}

	/** "Playing as {0}" in the launcher's language (Discord_JoueEnTantQue of its lang/*.json). */
	private static String playingAs(final String language) {
		switch (language.trim()) {
			case "fr":
				return "Joue en tant que {0}";
			case "es":
				return "Jugando como {0}";
			case "it":
				return "Gioca come {0}";
			case "pt":
				return "A jogar como {0}";
			case "ru":
				return "Играет как {0}";
			default:
				return "Playing as {0}";
		}
	}

	/** What the launcher shows after the version: the loader, then the profile's name for a profile ("Fabric · My pack"). */
	private static String mode(final String loader, final File instance) {
		try {
			String json = new String(Files.readAllBytes(instance.toPath()), StandardCharsets.UTF_8);
			String profile = jsonString(json, "Nom");
			String profileLoader = jsonString(json, "Loader");
			if (profile != null) {
				return (profileLoader != null ? profileLoader : loader) + " · " + profile;
			}
		} catch (IOException | RuntimeException e) {
			// no profile: the game launched from the launcher's home
		}
		return loader;
	}

	/** A string value of a flat JSON object, null if missing. */
	private static String jsonString(final String json, final String key) {
		Matcher matcher = Pattern.compile("\"" + key + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
		if (!matcher.find()) {
			return null;
		}
		String raw = matcher.group(1);
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < raw.length(); i++) {
			char c = raw.charAt(i);
			if (c != '\\' || i + 1 >= raw.length()) {
				out.append(c);
				continue;
			}
			char next = raw.charAt(++i);
			switch (next) {
				case 'u':
					out.append((char)Integer.parseInt(raw.substring(i + 1, i + 5), 16));
					i += 4;
					break;
				case 'n':
					out.append('\n');
					break;
				case 't':
					out.append('\t');
					break;
				default:
					out.append(next);
			}
		}
		return out.toString();
	}

	private static long pid() {
		String jvm = ManagementFactory.getRuntimeMXBean().getName();
		try {
			return Long.parseLong(jvm.substring(0, jvm.indexOf('@')));
		} catch (RuntimeException e) {
			return 0;
		}
	}

	/** One message to Discord (opcode, length, JSON), then its answer read and dropped. */
	private static void send(final RandomAccessFile pipe, final int opcode, final String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		pipe.write(littleEndian(opcode));
		pipe.write(littleEndian(bytes.length));
		pipe.write(bytes);
		byte[] header = new byte[8];
		pipe.readFully(header);
		int length = (header[4] & 0xFF) | (header[5] & 0xFF) << 8 | (header[6] & 0xFF) << 16 | (header[7] & 0xFF) << 24;
		if (length < 0 || length > 1 << 20) {
			throw new IOException("bad Discord answer");
		}
		pipe.readFully(new byte[length]);
		// opcode 2: Discord closed the connection (wrong application...)
		if (header[0] == 2) {
			throw new IOException("closed by Discord");
		}
	}

	private static byte[] littleEndian(final int value) {
		return new byte[] {(byte)value, (byte)(value >> 8), (byte)(value >> 16), (byte)(value >> 24)};
	}

	private static String json(final String text) {
		StringBuilder out = new StringBuilder("\"");
		for (char c : text.toCharArray()) {
			switch (c) {
				case '"':
					out.append("\\\"");
					break;
				case '\\':
					out.append("\\\\");
					break;
				default:
					if (c < 0x20) {
						out.append(String.format("\\u%04x", (int)c));
					} else {
						out.append(c);
					}
			}
		}
		return out.append('"').toString();
	}

	private static byte[] readAll(final InputStream in) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buffer = new byte[4096];
		int read;
		while ((read = in.read(buffer)) > 0) {
			out.write(buffer, 0, read);
		}
		return out.toByteArray();
	}

	private static void close(final RandomAccessFile pipe) {
		if (pipe != null) {
			try {
				pipe.close();
			} catch (IOException e) {
				// already closed
			}
		}
	}
}
