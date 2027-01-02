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
import com.google.gson.JsonPrimitive;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A place the player wants to find again: where it is, and what it is shown with. */
public final class Waypoint {
	public static final List<Integer> COLORS = Collections.unmodifiableList(Arrays.asList(0xFF5B9DFF, 0xFF4ADE80, 0xFFFBBF24, 0xFFF87171, 0xFFC084FC, 0xFFF472B6, 0xFF2DD4BF, 0xFFFAFAFA));
	/** What one is shown with at first, and the last death: items of the game. */
	public static final String COMPASS = "minecraft:compass";
	static final String SKULL = "minecraft:skeleton_skull";
	/** So many blocks can be coloured for one. */
	public static final int MOST_BLOCKS = 256;
	/** No block is further. */
	private static final int EDGE = 30_000_000;
	private static final int HIGH = 2047;
	private static final int LONGEST = 40;

	public String name;
	public int x;
	public int y;
	public int z;
	/** As the game calls it: "minecraft:the_nether". */
	public String dimension;
	public int color;
	/** An item of the game, as it calls it; "minecraft:wool#14" before 1.13, when the number after it said which one. */
	public String icon;
	public boolean shown = true;
	/** Where the player last died: there is only one, and the game puts it. */
	public boolean death;
	/** 0 to 1: how much of its name is shown in the world (the view says it). */
	public float open;
	/** The blocks shown in its colour, in the order they were chosen: {@link #at}. */
	private long[] blocks = new long[0];
	private int painted;
	/** Another number each time these blocks are others. */
	int version;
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
			this.said = far(metres);
		}
		return this.said;
	}

	/** "999 m", "1 km", "1.1 km", "12 km": from a kilometre on, one digit after the point up to 10. */
	static String far(final int metres) {
		if (metres < 1000) {
			return metres + " m";
		}
		int tenths = metres / 100;
		return (metres >= 10_000 || tenths % 10 == 0 ? String.valueOf(metres / 1000) : tenths / 10 + "." + tenths % 10) + " km";
	}

	// ── its blocks ──

	/** A block in one number: its height in the 12 lowest bits, then 26 for each of the others. */
	public static long at(final int x, final int y, final int z) {
		return (long)x << 38 | (z & 0x3FFFFFFL) << 12 | y & 0xFFFL;
	}

	static int x(final long block) {
		return (int)(block >> 38);
	}

	static int y(final long block) {
		return (int)(block << 52 >> 52);
	}

	static int z(final long block) {
		return (int)(block << 26 >> 38);
	}

	/** How many blocks are in its colour. */
	public int painted() {
		return this.painted;
	}

	long block(final int number) {
		return this.blocks[number];
	}

	private int find(final long block) {
		for (int i = 0; i < this.painted; i++) {
			if (this.blocks[i] == block) {
				return i;
			}
		}
		return -1;
	}

	boolean has(final long block) {
		return this.find(block) >= 0;
	}

	/** This block is in its colour; false: it was, or there are too many. */
	public boolean paint(final int x, final int y, final int z) {
		long block = at(x, y, z);
		if (this.painted >= MOST_BLOCKS || this.has(block)) {
			return false;
		}
		if (this.painted == this.blocks.length) {
			this.blocks = Arrays.copyOf(this.blocks, Math.max(16, this.painted * 2));
		}
		this.blocks[this.painted++] = block;
		this.version++;
		return true;
	}

	/** It no longer is; false: it was not. */
	public boolean wipe(final int x, final int y, final int z) {
		int at = this.find(at(x, y, z));
		if (at < 0) {
			return false;
		}
		this.painted--;
		System.arraycopy(this.blocks, at + 1, this.blocks, at, this.painted - at);
		this.version++;
		return true;
	}

	// ── its file ──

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
		if (this.painted > 0) {
			JsonArray blocks = new JsonArray();
			for (int i = 0; i < this.painted; i++) {
				blocks.add(new JsonPrimitive(x(this.blocks[i])));
				blocks.add(new JsonPrimitive(y(this.blocks[i])));
				blocks.add(new JsonPrimitive(z(this.blocks[i])));
			}
			json.add("blocks", blocks);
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
				json.get("dimension").getAsString(), COLORS.contains(color) ? color : COLORS.get(0), ItemNames.read(icon));
			point.shown = !json.has("hidden") || !json.get("hidden").getAsBoolean();
			point.death = json.has("death") && json.get("death").getAsBoolean();
			if (json.has("blocks") && json.get("blocks").isJsonArray()) {
				JsonArray blocks = json.getAsJsonArray("blocks");
				for (int i = 0; i + 2 < blocks.size(); i += 3) {
					point.paint(within(blocks.get(i), EDGE), within(blocks.get(i + 1), HIGH), within(blocks.get(i + 2), EDGE));
				}
			}
			return point;
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static int within(final JsonObject json, final String key) {
		return within(json.get(key), EDGE);
	}

	private static int within(final JsonElement number, final int most) {
		return Math.max(-most, Math.min(most, number.getAsInt()));
	}
}
