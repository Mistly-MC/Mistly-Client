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

package online.mistylauncher.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.net.Limits;
import online.mistylauncher.client.view.NotesView;
import org.jspecify.annotations.Nullable;

/**
 * The patch notes of Mistly Client ({@link NotesView}): the notes of its last releases on GitHub
 * (what each version brought), newest first. Read once per game session.
 */
public final class PatchNotesScreen extends ViewScreen {
	private static final NotesView VIEW = new NotesView();
	private static final String RELEASES = "https://api.github.com/repos/Mistly-MC/Mistly-Client/releases?per_page=15";

	/** One release: its version, its date (yyyy-mm-dd) and its notes, line by line. */
	private record Release(String version, String date, List<String> notes) {
	}

	/** The releases read from GitHub (null: not yet, or not reachable). */
	private static volatile @Nullable List<Release> releases;
	private static volatile boolean failed;
	private static volatile boolean loading;

	/** What the view shows: the releases, or that they failed. */
	private @Nullable List<Release> shown;

	public PatchNotesScreen(final @Nullable Screen parent) {
		super(new net.minecraft.network.chat.TranslatableComponent("misty.patchNotes.title"), parent, VIEW);
		load();
	}

	@Override
	protected void fill() {
		NotesView.Words words = new NotesView.Words();
		words.title = text("misty.patchNotes.title");
		words.back = text("gui.back");
		words.installed = text("misty.patchNotes.installed");
		VIEW.clear(words, this::onClose, this::changed);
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

	private static String text(final String key) {
		return new net.minecraft.network.chat.TranslatableComponent(key).getString();
	}

	private void show() {
		List<Release> list = releases;
		if (list == null) {
			VIEW.instead = text(failed ? "misty.patchNotes.failed" : "misty.patchNotes.loading");
			return;
		}
		this.shown = list;
		VIEW.instead = null;
		String current = MistyClient.version();
		List<NotesView.Release> rows = new ArrayList<>();
		for (Release release : list) {
			boolean installed = current.equals(release.version()) || current.startsWith(release.version() + "+");
			rows.add(new NotesView.Release(release.version(), date(release.date()), installed, release.notes()));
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
		HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
		HttpRequest request = HttpRequest.newBuilder(URI.create(RELEASES)).timeout(Duration.ofSeconds(15))
			.header("Accept", "application/vnd.github+json").header("User-Agent", "Mistly-Client").GET().build();
		http.sendAsync(request, Limits.text(2 * 1024 * 1024)).whenComplete((response, error) -> {
			try {
				if (error != null || response.statusCode() != 200 || response.body() == null) {
					failed = true;
					return;
				}
				List<Release> read = new ArrayList<>();
				JsonArray list = new JsonParser().parse(response.body()).getAsJsonArray();
				for (JsonElement element : list) {
					JsonObject release = element.getAsJsonObject();
					if (release.get("draft").getAsBoolean() || release.get("prerelease").getAsBoolean()) {
						continue;
					}
					String date = release.has("published_at") && !release.get("published_at").isJsonNull() ? release.get("published_at").getAsString() : "";
					String body = release.has("body") && !release.get("body").isJsonNull() ? release.get("body").getAsString() : "";
					read.add(new Release(release.get("tag_name").getAsString(), date.length() >= 10 ? date.substring(0, 10) : date, notes(body)));
				}
				releases = read;
			} catch (RuntimeException e) {
				MistyClient.LOG.warn("Patch notes not readable", e);
				failed = true;
			} finally {
				loading = false;
			}
		});
	}

	/** The notes' markdown as plain lines: "- **Kills** module" → "• Kills module", "### New" → "# New". */
	private static List<String> notes(final String body) {
		List<String> lines = new ArrayList<>();
		for (String line : body.replace("\r", "").split("\n")) {
			String text = line.strip().replace("**", "").replace("`", "");
			if (text.isEmpty() || text.startsWith("#") && text.replace("#", "").isBlank()) {
				continue;
			}
			if (text.startsWith("- ") || text.startsWith("* ")) {
				text = "• " + text.substring(2).strip();
			} else if (text.startsWith("#")) {
				text = text.replaceFirst("^#+\\s*", "# ");
			}
			lines.add(text);
		}
		return lines;
	}
}
