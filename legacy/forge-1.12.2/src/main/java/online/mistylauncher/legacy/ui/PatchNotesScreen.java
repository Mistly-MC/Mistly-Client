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

package online.mistylauncher.legacy.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.NotesView;
import online.mistylauncher.legacy.MistlyClient;

/**
 * The patch notes of Mistly Client ({@link NotesView}): the notes of its last releases on GitHub
 * (what each version brought), newest first. Read once per game session.
 */
public final class PatchNotesScreen extends ViewScreen {
	private static final NotesView VIEW = new NotesView();
	private static final String RELEASES = "https://api.github.com/repos/Mistly-MC/Mistly-Client/releases?per_page=15";

	/** One release: its version, its date (yyyy-mm-dd) and its notes, line by line. */
	private static final class Release {
		final String version;
		final String date;
		final List<String> notes;

		Release(final String version, final String date, final List<String> notes) {
			this.version = version;
			this.date = date;
			this.notes = notes;
		}
	}

	/** The releases read from GitHub (null: not yet, or not reachable). */
	private static volatile List<Release> releases;
	private static volatile boolean failed;
	private static volatile boolean loading;

	/** What the view shows: the releases, or that they failed. */
	private List<Release> shown;

	public PatchNotesScreen(final GuiScreen parent) {
		super(parent, VIEW);
		load();
	}

	@Override
	protected void fill() {
		NotesView.Words words = new NotesView.Words();
		words.title = I18n.format("misty.patchNotes.title");
		words.back = I18n.format("gui.back");
		words.installed = I18n.format("misty.patchNotes.installed");
		VIEW.clear(words, this::back, this::changed);
		this.shown = null;
		this.show();
		VIEW.enter();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		if (this.shown == null) {
			this.show();
		}
		VIEW.draw(canvas, time, mouseX, mouseY);
	}

	private void show() {
		List<Release> list = releases;
		if (list == null) {
			VIEW.instead = I18n.format(failed ? "misty.patchNotes.failed" : "misty.patchNotes.loading");
			return;
		}
		this.shown = list;
		VIEW.instead = null;
		String current = MistlyClient.version();
		List<NotesView.Release> rows = new ArrayList<>();
		for (Release release : list) {
			boolean installed = current.equals(release.version) || current.startsWith(release.version + "+");
			rows.add(new NotesView.Release(release.version, date(release.date), installed, release.notes));
		}
		VIEW.releases(rows);
	}

	private static String date(final String date) {
		try {
			return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale()).format(LocalDate.parse(date));
		} catch (RuntimeException e) {
			return date;
		}
	}

	/** Reads the releases in the background, once. */
	private static void load() {
		if (releases != null || loading) {
			return;
		}
		loading = true;
		failed = false;
		Thread thread = new Thread(() -> {
			try {
				releases = read();
			} catch (IOException | RuntimeException e) {
				failed = true;
			} finally {
				loading = false;
			}
		}, "Mistly patch notes");
		thread.setDaemon(true);
		thread.start();
	}

	private static List<Release> read() throws IOException {
		HttpURLConnection http = (HttpURLConnection)new URL(RELEASES).openConnection();
		http.setConnectTimeout(10_000);
		http.setReadTimeout(15_000);
		http.setRequestProperty("Accept", "application/vnd.github+json");
		http.setRequestProperty("User-Agent", "Mistly-Client");
		if (http.getResponseCode() != 200) {
			throw new IOException("HTTP " + http.getResponseCode());
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (InputStream in = http.getInputStream()) {
			byte[] buffer = new byte[8192];
			int n;
			while ((n = in.read(buffer)) > 0) {
				if (out.size() + n > 2 * 1024 * 1024) {
					throw new IOException("Answer too large");
				}
				out.write(buffer, 0, n);
			}
		}
		List<Release> read = new ArrayList<>();
		JsonArray list = new JsonParser().parse(new String(out.toByteArray(), StandardCharsets.UTF_8)).getAsJsonArray();
		for (JsonElement element : list) {
			JsonObject release = element.getAsJsonObject();
			if (release.get("draft").getAsBoolean() || release.get("prerelease").getAsBoolean()) {
				continue;
			}
			String date = release.has("published_at") && !release.get("published_at").isJsonNull() ? release.get("published_at").getAsString() : "";
			String body = release.has("body") && !release.get("body").isJsonNull() ? release.get("body").getAsString() : "";
			read.add(new Release(release.get("tag_name").getAsString(), date.length() >= 10 ? date.substring(0, 10) : date, notes(body)));
		}
		return read;
	}

	/** The notes' markdown as plain lines: "- **Kills** module" → "• Kills module", "### New" → "# New". */
	private static List<String> notes(final String body) {
		List<String> lines = new ArrayList<>();
		for (String line : body.replace("\r", "").split("\n")) {
			String text = line.trim().replace("**", "").replace("`", "");
			if (text.isEmpty() || text.startsWith("#") && text.replace("#", "").trim().isEmpty()) {
				continue;
			}
			if (text.startsWith("- ") || text.startsWith("* ")) {
				text = "• " + text.substring(2).trim();
			} else if (text.startsWith("#")) {
				text = text.replaceFirst("^#+\\s*", "# ");
			}
			lines.add(text);
		}
		return lines;
	}
}
