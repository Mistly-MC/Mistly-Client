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

package online.mistylauncher.client.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * The settings and the presets, the same in every version and every modpack: they are in the launcher's
 * folder ({@code -Dmisty.launcher.dir}), in {@code client-settings}. Each game keeps its own copy too, in
 * its {@code config} folder, for when it is started without the launcher.
 *
 * <p>The versions do not all have the same settings (1.8.9 has no clips): what is written here goes over
 * what is there, and what this version does not know stays. The same when two games are open: each one
 * only writes what was changed in it.
 */
public final class SharedSettings {
	private static final String NAME = "misty-client.json";
	private static final String PRESETS = "mistly-presets";
	private static final int SLOTS = 5;
	/** What goes with the game's own options, which are not shared: where its keys are. */
	private static final List<String> OWN = Arrays.asList("keysMoved", "keyPlaces");
	/** What a preset does not change: the look of the screens (the "keep" of the settings). */
	private static final List<String> KEPT = Arrays.asList("keysMoved", "keyPlaces", "animations", "interfaceSize", "sideMenu", "interfaceColor", "squareCorners", "panelOpacity");

	private static File shared;
	private static boolean looked;
	/** Writes the settings out of the game's way: it takes some milliseconds. One after the other. */
	private static final ThreadPoolExecutor WRITER = new ThreadPoolExecutor(1, 1, 2, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(), task -> new Thread(task, "Mistly settings"));

	static {
		WRITER.allowCoreThreadTimeOut(true);
		// closing the game right after a change
		Runtime.getRuntime().addShutdownHook(new Thread(SharedSettings::finish, "Mistly settings, last"));
	}

	/** The settings as this game last read or wrote them: what is not as there was changed here. */
	private static JsonObject last;

	private SharedSettings() {
	}

	/** Waits for what is being written. */
	private static void finish() {
		try {
			WRITER.submit(() -> { }).get(5, TimeUnit.SECONDS);
		} catch (InterruptedException | ExecutionException | TimeoutException | RuntimeException e) {
			System.err.println("[Mistly Client] settings still being written: " + e);
		}
	}

	/** The launcher's folder for them, null without the launcher. {@code config}: the folder of this game. */
	private static synchronized File shared(final File config) {
		if (!looked) {
			looked = true;
			String dir = System.getProperty("misty.launcher.dir");
			File launcher = dir == null || dir.trim().isEmpty() ? null : new File(dir);
			if (launcher != null && launcher.isDirectory()) {
				shared = new File(launcher, "client-settings");
				if (!new File(shared, NAME).isFile()) {
					try {
						first(launcher, config);
					} catch (IOException e) {
						System.err.println("[Mistly Client] settings not shared yet: " + e);
					}
				}
			}
		}
		return shared;
	}

	/** What all the versions share: the launcher's folder for that, or the one of this game without the launcher. */
	public static synchronized File folder(final File config) {
		File folder = shared(config);
		return folder == null ? config : folder;
	}

	/** Where the presets are. */
	public static File presets(final File config) {
		return new File(folder(config), PRESETS);
	}

	// ── the first time ──

	/** Each game had its own: the settings last changed become those of all, and so does each preset. */
	private static void first(final File launcher, final File config) throws IOException {
		List<File> folders = new ArrayList<File>();
		folders.add(config);
		folders.add(new File(launcher, "game/config"));
		File[] instances = new File(launcher, "instances").listFiles();
		if (instances != null) {
			for (File instance : instances) {
				folders.add(new File(instance, "config"));
			}
		}
		File newest = null;
		for (File folder : folders) {
			File file = new File(folder, NAME);
			if (file.isFile() && (newest == null || file.lastModified() > newest.lastModified()) && read(file) != null) {
				newest = file;
			}
		}
		for (int slot = 1; slot <= SLOTS; slot++) {
			File chosen = null;
			for (File folder : folders) {
				File file = new File(folder, PRESETS + "/preset-" + slot + ".json");
				// one of the player's goes before the ready-made one, which has a name
				if (file.isFile() && (chosen == null || named(chosen) && !named(file) || named(chosen) == named(file) && file.lastModified() > chosen.lastModified())) {
					chosen = file;
				}
			}
			if (chosen != null) {
				copy(chosen);
				if (named(chosen)) {
					copy(name(chosen));
				}
			}
		}
		for (File folder : folders) {
			File starter = new File(folder, PRESETS + "/starter");
			if (starter.isFile() && !new File(shared, PRESETS + "/starter").exists()) {
				copy(starter);
			}
		}
		// last: once it is there, this is done
		if (newest != null) {
			JsonObject settings = read(newest);
			for (String own : OWN) {
				settings.remove(own);
			}
			write(new File(shared, NAME), settings);
		}
	}

	private static File name(final File preset) {
		return new File(preset.getParentFile(), preset.getName().replace(".json", ".name"));
	}

	private static boolean named(final File preset) {
		return name(preset).isFile();
	}

	private static void copy(final File preset) throws IOException {
		File to = new File(shared, PRESETS + "/" + preset.getName());
		Files.createDirectories(to.getParentFile().toPath());
		Files.copy(preset.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
	}

	// ── reading and writing ──

	/** The settings to start with, null when there are none yet. */
	public static JsonObject load(final File config) {
		finish();
		return stored(config);
	}

	private static JsonObject stored(final File config) {
		JsonObject here = read(new File(config, NAME));
		File folder = shared(config);
		JsonObject settings = folder == null ? null : read(new File(folder, NAME));
		if (settings == null) {
			return here;
		}
		for (String own : OWN) {
			settings.remove(own);
			if (here != null && here.has(own)) {
				settings.add(own, here.get(own));
			}
		}
		return settings;
	}

	/** What the game made of them: what is no longer so at the next {@link #save} was changed here. */
	public static void loaded(final JsonObject settings) {
		WRITER.execute(() -> last = settings);
	}

	/** Keeps the settings of this game, here and for the others. {@code settings}: all of them, the empty ones too. */
	public static void save(final File config, final JsonObject settings) {
		WRITER.execute(() -> {
			try {
				keep(config, settings);
			} catch (IOException | RuntimeException e) {
				System.err.println("[Mistly Client] settings not saved: " + e);
			}
		});
	}

	private static void keep(final File config, final JsonObject settings) throws IOException {
		File here = new File(config, NAME);
		write(here, over(read(here), settings, null));
		File folder = shared(config);
		if (folder != null) {
			File file = new File(folder, NAME);
			JsonObject all = over(read(file), settings, last);
			for (String own : OWN) {
				all.remove(own);
			}
			write(file, all);
		}
		last = settings;
	}

	/** Keeps the settings in use in a preset, with those this version does not know. */
	public static void savePreset(final File config, final File preset, final JsonObject settings) throws IOException {
		write(preset, over(load(config), settings, null));
	}

	/** A preset is put in use: what this version does not know of it is for the others. */
	public static void loadPreset(final File config, final File preset) throws IOException {
		finish();
		JsonObject settings = read(preset);
		if (settings == null) {
			return;
		}
		for (String kept : KEPT) {
			settings.remove(kept);
		}
		File folder = shared(config);
		File file = new File(folder == null ? config : folder, NAME);
		write(file, over(read(file), settings, null));
		// the game saves it whole after this
		WRITER.execute(() -> last = null);
	}

	/** {@code settings} over {@code old}; with {@code before}, only what is no longer as it was. */
	private static JsonObject over(final JsonObject old, final JsonObject settings, final JsonObject before) {
		JsonObject all = old == null ? new JsonObject() : old;
		lay(all, settings, before, 0);
		return all;
	}

	private static void lay(final JsonObject all, final JsonObject settings, final JsonObject before, final int depth) {
		for (Map.Entry<String, JsonElement> entry : settings.entrySet()) {
			String key = entry.getKey();
			JsonElement value = entry.getValue();
			JsonElement was = before == null ? null : before.get(key);
			if (value.equals(was) && all.has(key)) {
				continue;
			}
			// each module, and each thing it has; its options are one thing
			if ((depth == 0 ? key.equals("modules") : depth == 1) && value.isJsonObject() && all.has(key) && all.get(key).isJsonObject()) {
				lay(all.getAsJsonObject(key), value.getAsJsonObject(), was != null && was.isJsonObject() ? was.getAsJsonObject() : null, depth + 1);
			} else if (value.isJsonNull()) {
				all.remove(key);
			} else {
				all.add(key, value);
			}
		}
	}

	/** Writes a file of its own, out of the game's way. */
	public static void store(final File file, final JsonObject json) {
		WRITER.execute(() -> {
			try {
				write(file, json);
			} catch (IOException | RuntimeException e) {
				System.err.println("[Mistly Client] " + file.getName() + " not saved: " + e);
			}
		});
	}

	/** Null: missing or damaged. */
	public static JsonObject read(final File file) {
		if (!file.isFile()) {
			return null;
		}
		try {
			Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8);
			try {
				JsonElement read = new JsonParser().parse(reader);
				return read.isJsonObject() ? read.getAsJsonObject() : null;
			} finally {
				reader.close();
			}
		} catch (IOException | RuntimeException e) {
			System.err.println("[Mistly Client] unreadable settings in " + file.getName() + ": " + e);
			return null;
		}
	}

	private static void write(final File file, final JsonObject settings) throws IOException {
		Files.createDirectories(file.getParentFile().toPath());
		File temporary = new File(file.getParentFile(), file.getName() + ".tmp");
		Files.write(temporary.toPath(), new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(settings).getBytes(StandardCharsets.UTF_8));
		Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
	}
}
