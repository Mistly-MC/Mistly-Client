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

package online.mistylauncher.client.net;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.SessionSwap;
import org.jspecify.annotations.Nullable;

/**
 * The Microsoft accounts added to the launcher, to change account in game without a restart. The
 * launcher listens on 127.0.0.1 and gives the game its port and a secret in the environment
 * variable {@code MISTLY_COMPTES} ({@code <port>:<secret>}), only when it started the game with a
 * Microsoft account. The token of the chosen account comes from there and goes nowhere else: it
 * becomes the game's session, as if the launcher had started the game with it.
 */
public final class LauncherAccounts {
	private static final Duration TIMEOUT = Duration.ofSeconds(20);
	/** Never through a proxy: the launcher is on this PC. */
	private static final HttpClient HTTP = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).connectTimeout(Duration.ofSeconds(3)).build();

	/** An account of the launcher (uuid without dashes, as the launcher keeps it); offline: no Microsoft account. */
	public record Account(String uuid, String name, boolean offline) {
	}

	private LauncherAccounts() {
	}

	private static @Nullable String link() {
		String value = System.getenv("MISTLY_COMPTES");
		if (value == null || !value.matches("[0-9]{1,5}:[0-9a-f]{64}")) {
			return null;
		}
		return value;
	}

	/** The launcher started this game and the swap works on this version of Minecraft. */
	public static boolean available() {
		return SessionSwap.SUPPORTED && link() != null;
	}

	private static HttpRequest.Builder request(final String path) {
		String link = link();
		if (link == null) {
			throw new IllegalStateException("no launcher");
		}
		String[] parts = link.split(":", 2);
		return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + parts[0] + path))
			.timeout(TIMEOUT)
			.header("Authorization", "Bearer " + parts[1]);
	}

	/** The launcher's accounts, on the game thread (null: the launcher is closed or refused). */
	public static void list(final Consumer<@Nullable List<Account>> done) {
		Thread thread = new Thread(() -> {
			List<Account> accounts = null;
			try {
				HttpResponse<String> response = HTTP.send(request("/comptes").GET().build(), Limits.text(64 * 1024));
				if (response.statusCode() == 200) {
					accounts = new ArrayList<>();
					for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("comptes")) {
						JsonObject account = element.getAsJsonObject();
						String uuid = account.get("uuid").getAsString();
						String name = account.get("pseudo").getAsString();
						boolean offline = account.has("type") && "offline".equals(account.get("type").getAsString());
						if (uuid.matches("[0-9a-fA-F-]{32,36}") && name.matches("[A-Za-z0-9_]{1,16}")) {
							accounts.add(new Account(uuid, name, offline));
						}
					}
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			} catch (java.io.IOException | RuntimeException e) {
				MistyClient.LOG.debug("Mistly accounts: launcher not reached", e);
			}
			List<Account> read = accounts;
			Minecraft.getInstance().execute(() -> done.accept(read));
		}, "Mistly accounts");
		thread.setDaemon(true);
		thread.start();
	}

	/**
	 * Switches the game to {@code account}; {@code done} gets, on the game thread, null if it worked,
	 * otherwise the translation key of what went wrong.
	 */
	public static void use(final Account account, final Consumer<@Nullable String> done) {
		Thread thread = new Thread(() -> {
			JsonObject session = null;
			String error;
			try {
				HttpResponse<String> response = HTTP.send(request("/compte/" + account.uuid()).POST(HttpRequest.BodyPublishers.noBody()).build(),
					Limits.text(64 * 1024));
				error = switch (response.statusCode()) {
					case 200 -> null;
					// the launcher has this account but Microsoft refused to renew its token
					case 401 -> "misty.accounts.failed";
					case 404 -> "misty.accounts.gone";
					case 429 -> "misty.accounts.busy";
					default -> "misty.accounts.error";
				};
				if (error == null) {
					session = JsonParser.parseString(response.body()).getAsJsonObject();
				}
				MistyClient.LOG.info("Mistly accounts: launcher answered {}", response.statusCode());
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				error = "misty.accounts.unavailable";
			} catch (java.io.IOException | RuntimeException e) {
				MistyClient.LOG.warn("Mistly accounts: no session", e);
				error = "misty.accounts.unavailable";
			}
			JsonObject got = session;
			String failed = error;
			Minecraft.getInstance().execute(() -> done.accept(failed != null ? failed : apply(got) ? null : "misty.accounts.error"));
		}, "Mistly accounts");
		thread.setDaemon(true);
		thread.start();
	}

	private static boolean apply(final JsonObject session) {
		try {
			String name = session.get("pseudo").getAsString();
			String raw = session.get("uuid").getAsString().replace("-", "");
			if (!name.matches("[A-Za-z0-9_]{1,16}") || !raw.matches("[0-9a-fA-F]{32}")) {
				return false;
			}
			UUID id = UUID.fromString(raw.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
			String xuid = session.has("xuid") ? session.get("xuid").getAsString() : "";
			boolean offline = session.has("type") && "offline".equals(session.get("type").getAsString());
			online.mistylauncher.client.cosmetics.OfficialCapes.leave();
			if (!SessionSwap.swap(name, id, session.get("jeton").getAsString(), xuid, offline)) {
				return false;
			}
			// the Mistly network knew the other account: it signs in again with this one
			MistyNetwork.accountChanged();
			online.mistylauncher.client.cosmetics.OfficialCapes.load();
			MistyClient.LOG.info("Mistly: account changed to {}", name);
			return true;
		} catch (RuntimeException e) {
			MistyClient.LOG.warn("Mistly: account not changed", e);
			return false;
		}
	}
}
