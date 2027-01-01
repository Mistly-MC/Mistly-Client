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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A place the player wants to find again: where it is, and what it is shown with. */
public final class Waypoint {
	public static final List<Integer> COLORS = Collections.unmodifiableList(Arrays.asList(0xFF5B9DFF, 0xFF4ADE80, 0xFFFBBF24, 0xFFF87171, 0xFFC084FC, 0xFFF472B6, 0xFFFAFAFA));
	public static final List<String> ICONS = Collections.unmodifiableList(Arrays.asList("home", "flag", "star", "gem", "skull"));
	/** No block is further. */
	private static final int EDGE = 30_000_000;
	private static final int LONGEST = 40;

	public String name;
	public int x;
	public int y;
	public int z;
	/** As the game calls it: "minecraft:the_nether". */
	public String dimension;
	public int color;
	public String icon;
	public boolean shown = true;
	/** Where the player last died: there is only one, and the game puts it. */
	public boolean death;
	/** 0 to 1: how much of its name is shown in the world (the view says it). */
	public float open;
	private int metres = -1;
	private String said;

	public Waypoint(final String name, final int x, final int y, final int z, final String dimension, final int color, final String icon) {
		this.name = name;
		this.x = x;
		this.y = y;
		this.z = z;
		this.dimension = dimension;
		this.color = color;
		this.icon = icon;
	}

	/** From the middle of its block to there, in blocks. */
	public double from(final double atX, final double atY, final double atZ) {
		double toX = this.x + 0.5 - atX;
		double toY = this.y - atY;
		double toZ = this.z + 0.5 - atZ;
		return Math.sqrt(toX * toX + toY * toY + toZ * toZ);
	}

	/** This many blocks, written: the same text as long as it is the same number. */
	public String said(final double blocks) {
		int metres = (int)Math.round(blocks);
		if (metres != this.metres) {
			this.metres = metres;
			this.said = metres < 10_000 ? metres + " m" : metres / 1000 + " km";
		}
		return this.said;
	}

	JsonObject json() {
		JsonObject json = new JsonObject();
		json.addProperty("name", this.name);
		json.addProperty("x", this.x);
		json.addProperty("y", this.y);
		json.addProperty("z", this.z);
		json.addProperty("dimension", this.dimension);
		json.addProperty("color", String.format(Locale.ROOT, "#%06X", this.color & 0xFFFFFF));
		json.addProperty("icon", this.icon);
		if (!this.shown) {
			json.addProperty("hidden", true);
		}
		if (this.death) {
			json.addProperty("death", true);
		}
		return json;
	}

	/** Null: this is not one. */
	static Waypoint read(final JsonElement from) {
		try {
			JsonObject json = from.getAsJsonObject();
			String name = json.get("name").getAsString();
			int color = 0xFF000000 | Integer.parseInt(json.get("color").getAsString().substring(1), 16);
			String icon = json.get("icon").getAsString();
			Waypoint point = new Waypoint(name.length() > LONGEST ? name.substring(0, LONGEST) : name, within(json, "x"), within(json, "y"), within(json, "z"),
				json.get("dimension").getAsString(), COLORS.contains(color) ? color : COLORS.get(0), ICONS.contains(icon) ? icon : ICONS.get(1));
			point.shown = !json.has("hidden") || !json.get("hidden").getAsBoolean();
			point.death = json.has("death") && json.get("death").getAsBoolean();
			return point;
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static int within(final JsonObject json, final String key) {
		return Math.max(-EDGE, Math.min(EDGE, json.get(key).getAsInt()));
	}
}
