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

package online.mistylauncher.client.compat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import online.mistylauncher.client.map.ItemNames;
import online.mistylauncher.client.map.Waypoint;

/** The items of the game by their names ("minecraft:red_bed"), for what is drawn with them. In a world only. */
public final class GameItems {
	/** All of the game's own, in its order. */
	private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
	private static final Map<String, ItemStack> STACKS = new HashMap<>();

	private GameItems() {
	}

	private static Map<String, Item> items() {
		if (ITEMS.isEmpty()) {
			for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
				String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
				if (name.startsWith("minecraft:") && !name.equals("minecraft:air")) {
					ITEMS.put(name, item);
				}
			}
		}
		return ITEMS;
	}

	/** Another world: what an item is can be another thing there. */
	public static void forget() {
		STACKS.clear();
	}

	/** One this version does not have is a compass. */
	static ItemStack find(final String name) {
		ItemStack stack = STACKS.get(name);
		if (stack == null) {
			Item item = items().get(name);
			if (item == null) {
				item = items().get(ItemNames.newer(name));
			}
			stack = new ItemStack(item == null ? items().get(Waypoint.COMPASS) : item);
			STACKS.put(name, stack);
		}
		return stack;
	}

	public static List<String> all() {
		return new ArrayList<>(items().keySet());
	}

	/** In the language of the game. */
	public static String name(final String item) {
		return find(item).getHoverName().getString();
	}
}
