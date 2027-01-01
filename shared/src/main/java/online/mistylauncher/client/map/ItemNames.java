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

import java.util.HashMap;
import java.util.Map;

/**
 * The items a waypoint is shown with, from one version of the game to another: most of them kept their name,
 * those of 1.12 and before that had a number have a name each since 1.13. The points of a server are
 * shared by all the versions.
 */
public final class ItemNames {
	private static final String GAME = "minecraft:";
	/** The drawings of the first waypoints, and the items they became. */
	private static final Map<String, String> DRAWINGS = new HashMap<>();
	private static final Map<String, String> NEWER = new HashMap<>();
	private static final Map<String, String> OLDER = new HashMap<>();
	private static final String[] COLORS = {
		"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black",
	};
	private static final String[] WOODS = { "oak", "spruce", "birch", "jungle", "acacia", "dark_oak" };

	static {
		DRAWINGS.put("home", "minecraft:red_bed");
		DRAWINGS.put("flag", Waypoint.COMPASS);
		DRAWINGS.put("star", "minecraft:nether_star");
		DRAWINGS.put("gem", "minecraft:diamond");
		DRAWINGS.put("skull", Waypoint.SKULL);
		String[] pairs = {
			"skull", "skeleton_skull", "skull#1", "wither_skeleton_skull", "skull#2", "zombie_head", "skull#3", "player_head", "skull#4", "creeper_head", "skull#5", "dragon_head",
			"grass", "grass_block", "dirt#1", "coarse_dirt", "dirt#2", "podzol", "stone#1", "granite", "stone#3", "diorite", "stone#5", "andesite", "sand#1", "red_sand",
			"stonebrick", "stone_bricks", "stonebrick#1", "mossy_stone_bricks", "stonebrick#2", "cracked_stone_bricks", "stonebrick#3", "chiseled_stone_bricks",
			"brick_block", "bricks", "nether_brick", "nether_bricks", "netherbrick", "nether_brick", "quartz_ore", "nether_quartz_ore", "noteblock", "note_block", "web", "cobweb",
			"lit_pumpkin", "jack_o_lantern", "melon_block", "melon", "melon", "melon_slice", "speckled_melon", "glistering_melon_slice", "slime", "slime_block", "snow", "snow_block",
			"snow_layer", "snow", "hardened_clay", "terracotta", "waterlily", "lily_pad", "deadbush", "dead_bush", "tallgrass#1", "grass", "tallgrass#2", "fern",
			"yellow_flower", "dandelion", "red_flower", "poppy", "red_flower#1", "blue_orchid", "red_flower#2", "allium", "red_flower#3", "azure_bluet", "red_flower#8", "oxeye_daisy",
			"double_plant", "sunflower", "double_plant#1", "lilac", "double_plant#4", "rose_bush", "double_plant#5", "peony", "prismarine#1", "prismarine_bricks", "prismarine#2", "dark_prismarine",
			"wooden_door", "oak_door", "trapdoor", "oak_trapdoor", "fence", "oak_fence", "fence_gate", "oak_fence_gate", "wooden_button", "oak_button",
			"wooden_pressure_plate", "oak_pressure_plate", "golden_rail", "powered_rail", "mob_spawner", "spawner", "sign", "oak_sign", "boat", "oak_boat",
			"golden_apple#1", "enchanted_golden_apple", "fish", "cod", "fish#1", "salmon", "fish#2", "tropical_fish", "fish#3", "pufferfish", "cooked_fish", "cooked_cod",
			"cooked_fish#1", "cooked_salmon", "reeds", "sugar_cane", "fireworks", "firework_rocket", "firework_charge", "firework_star", "coal#1", "charcoal",
			"dye#4", "lapis_lazuli", "dye#3", "cocoa_beans", "dye#15", "bone_meal", "dye", "ink_sac", "anvil#1", "chipped_anvil", "anvil#2", "damaged_anvil",
			"chorus_fruit_popped", "popped_chorus_fruit", "end_bricks", "end_stone_bricks", "magma", "magma_block", "red_nether_brick", "red_nether_bricks",
			"record_13", "music_disc_13", "record_cat", "music_disc_cat", "record_blocks", "music_disc_blocks", "record_chirp", "music_disc_chirp", "record_far", "music_disc_far",
			"record_mall", "music_disc_mall", "record_mellohi", "music_disc_mellohi", "record_stal", "music_disc_stal", "record_strad", "music_disc_strad", "record_ward", "music_disc_ward",
			"record_11", "music_disc_11", "record_wait", "music_disc_wait",
		};
		for (int i = 0; i < pairs.length; i += 2) {
			pair(pairs[i], pairs[i + 1]);
		}
		for (int i = 0; i < WOODS.length; i++) {
			pair("planks" + number(i), WOODS[i] + "_planks");
			pair("sapling" + number(i), WOODS[i] + "_sapling");
			pair("wooden_slab" + number(i), WOODS[i] + "_slab");
			pair((i < 4 ? "log" : "log2") + number(i & 3), WOODS[i] + "_log");
			pair((i < 4 ? "leaves" : "leaves2") + number(i & 3), WOODS[i] + "_leaves");
		}
		for (int i = 0; i < COLORS.length; i++) {
			pair("wool" + number(i), COLORS[i] + "_wool");
			pair("carpet" + number(i), COLORS[i] + "_carpet");
			pair("stained_glass" + number(i), COLORS[i] + "_stained_glass");
			pair("stained_glass_pane" + number(i), COLORS[i] + "_stained_glass_pane");
			pair("stained_hardened_clay" + number(i), COLORS[i] + "_terracotta");
			pair("concrete" + number(i), COLORS[i] + "_concrete");
			pair("concrete_powder" + number(i), COLORS[i] + "_concrete_powder");
			pair("bed" + number(i), COLORS[i] + "_bed");
			pair("banner" + number(15 - i), COLORS[i] + "_banner");
			if (!NEWER.containsKey(GAME + "dye" + number(15 - i))) {
				pair("dye" + number(15 - i), COLORS[i] + "_dye");
			} else {
				OLDER.put(GAME + COLORS[i] + "_dye", GAME + "dye" + number(15 - i));
			}
		}
		// before 1.12 there was one bed, a red one
		OLDER.put(GAME + "red_bed", GAME + "bed");
		NEWER.put(GAME + "bed", GAME + "red_bed");
	}

	private ItemNames() {
	}

	private static String number(final int number) {
		return number == 0 ? "" : "#" + number;
	}

	private static void pair(final String older, final String newer) {
		NEWER.put(GAME + older, GAME + newer);
		if (!OLDER.containsKey(GAME + newer)) {
			OLDER.put(GAME + newer, GAME + older);
		}
	}

	/** An icon, as it is in a file: always something that can be the name of an item. */
	static String read(final String icon) {
		String item = DRAWINGS.get(icon);
		return item != null ? item : icon.length() <= 120 && icon.matches("[a-z0-9_.-]+:[a-z0-9_./-]+(#[0-9]{1,5})?") ? icon : Waypoint.COMPASS;
	}

	/** The same item in 1.13 and later; the name itself when there is no other. */
	public static String newer(final String item) {
		String name = NEWER.get(item);
		int number = item.indexOf('#');
		// one whose number did not matter: how worn a tool was
		return name != null ? name : number < 0 ? item : newer(item.substring(0, number));
	}

	/** The same item in 1.12 and before, with its number; the name itself when there is no other. */
	public static String older(final String item) {
		String name = OLDER.get(item);
		return name == null ? item : name;
	}
}
