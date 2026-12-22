//  ███╗   ███╗██╗███████╗████████╗██╗     ██╗   ██╗
//  ████╗ ████║██║██╔════╝╚══██╔══╝██║     ╚██╗ ██╔╝
//  ██╔████╔██║██║███████╗   ██║   ██║      ╚████╔╝
//  ██║╚██╔╝██║██║╚════██║   ██║   ██║       ╚██╔╝
//  ██║ ╚═╝ ██║██║███████║   ██║   ███████╗   ██║
//  ╚═╝     ╚═╝╚══════╝   ╚═╝   ╚══════╝   ╚═╝
//
//  Mistly Client · https://mistly.cc
//  Code : https://github.com/Mistly-MC/Mistly-Client
//  Discord : https://discord.mistly.cc
//  Contact : hi@mistly.cc
//  Misty License 1.0 : free to use, modify and share, not to sell (LICENSE.txt)

package online.mistylauncher.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Extras;
import online.mistylauncher.client.cosmetics.MinimeSkin;
import online.mistylauncher.client.cosmetics.Outfit;

/**
 * The outfit, shared with the launcher and the Misty site. The launcher writes {@code client.json}
 * in its data folder and gives that folder to the game with {@code -Dmisty.launcher.dir}; the
 * wardrobe of the game writes it too ({@code "from": "game"}). The file is read again when it
 * changes, so what is equipped in one shows up in the other, even in the middle of a game.
 *
 * <p>It holds the whole outfit, in the Misty site's words: {@code cosmetic} (back), {@code hat},
 * {@code wings} and {@code wingsTint}, {@code pet}, {@code petSide} and {@code petSkin}. Plus
 * {@code at}, when the Misty site saved it, and {@code pending}, chosen but not saved there yet:
 * the network saves it ({@code MistyNetwork}), and loads the one chosen on another PC.
 * The wings and the Minime are kept in {@link MistyConfig} too, for a game started without the launcher.
 */
public final class LauncherLink {
	private static final int CHECK_EVERY_TICKS = 40;

	private static volatile Outfit outfit = Outfit.NONE;
	/** When the Misty site saved this outfit (milliseconds), 0: never. */
	private static volatile long at;
	/** Chosen here or in the launcher, not saved on the Misty site yet. */
	private static volatile boolean pending;
	private static FileTime lastModified;
	private static int ticks;

	private LauncherLink() {
	}

	/** Outfit chosen in the launcher (or in the wardrobe of the game): back and hat. */
	public static Outfit outfit() {
		return outfit;
	}

	/** What is worn on the back. */
	public static Cosmetic cosmetic() {
		return outfit.back();
	}

	public static long at() {
		return at;
	}

	public static boolean pending() {
		return pending;
	}

	/** Equips a cosmetic on the back or the head from the wardrobe: worn at once, shared with the launcher and the site. */
	public static void equip(final Cosmetic.Slot slot, final Cosmetic chosen) {
		outfit = outfit.with(slot, chosen);
		changed();
	}

	/** The outfit changed in the game (the wings, the Minime are in {@link MistyConfig}): shared with the launcher and the site. */
	public static void changed() {
		pending = true;
		write();
	}

	/**
	 * The Misty site saved the outfit {@code sent} ({@link #body()} when it was sent), at
	 * {@code savedAt}. Changed again since: still to be saved.
	 */
	public static void saved(final long savedAt, final String sent) {
		at = savedAt;
		pending = !body().toString().equals(sent);
		write();
	}

	/** The outfit saved on the Misty site (chosen on another PC): worn now, here and in the launcher. */
	public static void apply(final JsonObject saved) {
		outfit = Outfit.of(text(saved, "cosmetic"), text(saved, "hat"));
		MistyConfig config = MistyClient.config();
		if (extras(saved, config)) {
			config.save();
		}
		at = saved.has("at") ? saved.get("at").getAsLong() : 0L;
		pending = false;
		write();
	}

	/** The whole outfit, as the Misty site takes it. */
	public static JsonObject body() {
		MistyConfig config = MistyClient.config();
		JsonObject json = new JsonObject();
		json.addProperty("cosmetic", outfit.back().id());
		json.addProperty("hat", outfit.hat().id());
		json.addProperty("wings", config.wings ? Extras.wingsChosen() : "");
		json.addProperty("wingsTint", Extras.tint(config.wingsTint));
		json.addProperty("pet", config.minime ? Cosmetic.MINIME.id() : "");
		json.addProperty("petSide", config.minimeRight ? "right" : "left");
		json.addProperty("petSkin", MinimeSkin.clean(config.minimeSkin));
		return json;
	}

	/** The wings and the Minime of a saved outfit into the settings; true: something changed. */
	private static boolean extras(final JsonObject json, final MistyConfig config) {
		Cosmetic chosen = Cosmetic.of(text(json, "wings"));
		boolean wings = chosen.slot() == Cosmetic.Slot.WINGS;
		String tint = Extras.tint(text(json, "wingsTint"));
		boolean minime = text(json, "pet").equals(Cosmetic.MINIME.id());
		boolean right = text(json, "petSide").equals("right");
		String skin = MinimeSkin.clean(text(json, "petSkin"));
		boolean changed = wings != config.wings || wings && !chosen.id().equals(config.wingsId) || !tint.equals(config.wingsTint) || minime != config.minime || right != config.minimeRight
			|| !skin.equals(config.minimeSkin);
		config.wings = wings;
		if (wings) {
			config.wingsId = chosen.id();
		}
		config.wingsTint = tint;
		config.minime = minime;
		config.minimeRight = right;
		config.minimeSkin = skin;
		return changed;
	}

	private static String text(final JsonObject json, final String key) {
		JsonElement value = json.get(key);
		return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
	}

	/** Writes {@code client.json}, keeping what the launcher put there for itself (the tag…). */
	private static void write() {
		String dir = System.getProperty("misty.launcher.dir");
		if (dir == null || dir.isBlank()) {
			return;
		}
		try {
			Path file = Path.of(dir, "client.json");
			JsonObject json = new JsonObject();
			if (Files.isRegularFile(file)) {
				try {
					json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
				} catch (IOException | RuntimeException e) {
					json = new JsonObject();
				}
			}
			for (var entry : body().entrySet()) {
				json.add(entry.getKey(), entry.getValue());
			}
			json.addProperty("at", at);
			json.addProperty("pending", pending);
			json.addProperty("from", "game");
			Path temporary = Path.of(dir, "client.json.tmp");
			Files.writeString(temporary, json.toString(), StandardCharsets.UTF_8);
			Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
			lastModified = Files.getLastModifiedTime(file);
		} catch (IOException | RuntimeException e) {
			// not written: worn for this session only
		}
	}

	public static void tick() {
		if (++ticks >= CHECK_EVERY_TICKS) {
			ticks = 0;
			refresh();
		}
	}

	public static void refresh() {
		String dir = System.getProperty("misty.launcher.dir");
		if (dir == null || dir.isBlank()) {
			return;
		}
		try {
			Path file = Path.of(dir, "client.json");
			if (!Files.isRegularFile(file)) {
				outfit = Outfit.NONE;
				lastModified = null;
				return;
			}
			FileTime modified = Files.getLastModifiedTime(file);
			if (modified.equals(lastModified)) {
				return;
			}
			lastModified = modified;
			JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			outfit = Outfit.of(text(json, "cosmetic"), text(json, "hat"));
			// an older launcher writes only the back and the hat: the wings and the Minime stay as they are
			if (json.has("wings") || json.has("pet")) {
				MistyConfig config = MistyClient.config();
				if (extras(json, config)) {
					config.save();
				}
			}
			at = json.has("at") ? json.get("at").getAsLong() : 0L;
			pending = json.has("pending") && json.get("pending").getAsBoolean();
		} catch (IOException | RuntimeException e) {
			// half-written or unreadable file: keep what we had, the next check reads it again
			lastModified = null;
		}
	}
}
