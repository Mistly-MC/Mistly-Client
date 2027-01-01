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

package online.mistylauncher.client.map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import online.mistylauncher.client.settings.SharedSettings;

/**
 * The waypoints of the world one is in. Those of a solo world are in its own folder: they go where it is
 * copied. Those of a server are with the settings all the versions and modpacks share. Game thread only.
 */
public final class Waypoints {
	public static final String OVERWORLD = "minecraft:overworld";
	public static final String NETHER = "minecraft:the_nether";
	public static final String END = "minecraft:the_end";
	private static final String NAME = "mistly-waypoints.json";
	private static final int MOST = 200;

	private static final List<Waypoint> POINTS = new ArrayList<>();
	private static final List<Waypoint> SEEN = Collections.unmodifiableList(POINTS);
	/** Null: out of a world. */
	private static File file;
	private static boolean changed;

	private Waypoints() {
	}

	public static List<Waypoint> all() {
		return SEEN;
	}

	/** One is in a world. */
	public static boolean there() {
		return file != null;
	}

	/** In each tick: the world one is in, by {@link #solo} or {@link #server}; null: none. */
	public static void enter(final File world) {
		if (world == null ? file == null : world.equals(file)) {
			return;
		}
		save();
		POINTS.clear();
		file = world;
		JsonObject json = world == null ? null : SharedSettings.read(world);
		if (json != null && json.has("points") && json.get("points").isJsonArray()) {
			for (JsonElement one : json.getAsJsonArray("points")) {
				Waypoint point = Waypoint.read(one);
				if (point != null && POINTS.size() < MOST) {
					POINTS.add(point);
				}
			}
		}
	}

	/** Where they are for a solo world: in the folder it is saved in. */
	public static File solo(final File save) {
		return new File(save, NAME);
	}

	/** Where they are for a server. {@code config}: the settings' folder of this game; the address may be null (Realms). */
	public static File server(final File config, final String address) {
		return new File(SharedSettings.folder(config), "waypoints/" + name(address) + ".json");
	}

	/** An address as the name of a file. */
	static String name(final String address) {
		String host = address == null || address.trim().isEmpty() ? "other" : address.trim().toLowerCase(Locale.ROOT);
		// a world open to the local network has another port each time
		if (host.matches("(localhost|127\\.|10\\.|192\\.168\\.|172\\.(1[6-9]|2[0-9]|3[01])\\.).*")) {
			host = host.replaceFirst(":\\d+$", "");
		}
		if (host.endsWith(":25565")) {
			host = host.substring(0, host.length() - 6);
		}
		String safe = host.replaceAll("[^a-z0-9._-]", "_");
		if (!safe.equals(host) || safe.startsWith(".") || safe.length() > 80) {
			// two addresses never share a file
			safe = "s" + safe.substring(0, Math.min(60, safe.length())) + "-" + Integer.toHexString(host.hashCode());
		}
		return safe;
	}

	/** The dimensions had numbers before 1.16. */
	public static String dimension(final int number) {
		return number == 0 ? OVERWORLD : number == -1 ? NETHER : number == 1 ? END : "dim:" + number;
	}

	/** One more, there; null when there are too many. {@code name}: a number goes at its "%s". */
	public static Waypoint add(final String name, final int x, final int y, final int z, final String dimension) {
		if (file == null || POINTS.size() >= MOST) {
			return null;
		}
		int number = 1;
		// one of them is free, unless the text has no "%s" (a resource pack can change it)
		while (number <= POINTS.size() && named(name.replace("%s", Integer.toString(number)))) {
			number++;
		}
		Waypoint point = new Waypoint(name.replace("%s", Integer.toString(number)), x, y, z, dimension, Waypoint.COLORS.get((number - 1) % Waypoint.COLORS.size()), Waypoint.COMPASS);
		POINTS.add(point);
		changed();
		save();
		return point;
	}

	private static boolean named(final String name) {
		for (Waypoint point : POINTS) {
			if (point.name.equals(name)) {
				return true;
			}
		}
		return false;
	}

	/** The player died there: in place of the time before. */
	public static void died(final String name, final int x, final int y, final int z, final String dimension) {
		if (file == null) {
			return;
		}
		Waypoint point = null;
		for (Waypoint one : POINTS) {
			point = one.death ? one : point;
		}
		if (point == null) {
			if (POINTS.size() >= MOST) {
				return;
			}
			point = new Waypoint(name, x, y, z, dimension, Waypoint.COLORS.get(3), Waypoint.SKULL);
			point.death = true;
			POINTS.add(point);
		}
		point.x = x;
		point.y = y;
		point.z = z;
		point.dimension = dimension;
		point.shown = true;
		changed();
		save();
	}

	public static void remove(final Waypoint point) {
		POINTS.remove(point);
		changed();
		save();
	}

	/** One of them is no longer as it was. */
	public static void changed() {
		changed = true;
	}

	/** Writes them, when there is something to write. */
	public static void save() {
		if (!changed || file == null) {
			return;
		}
		changed = false;
		JsonArray points = new JsonArray();
		for (Waypoint point : POINTS) {
			points.add(point.json());
		}
		JsonObject json = new JsonObject();
		json.add("points", points);
		SharedSettings.store(file, json);
	}
}
