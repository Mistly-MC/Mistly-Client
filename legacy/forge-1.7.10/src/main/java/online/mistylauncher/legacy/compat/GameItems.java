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

package online.mistylauncher.legacy.compat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import online.mistylauncher.client.map.ItemNames;
import online.mistylauncher.client.map.Waypoint;

/** The items of the game by their names ("minecraft:bed", "minecraft:wool#14" for the red one), for what is drawn with them. */
public final class GameItems {
	private static final List<String> HELD = Arrays.asList("minecraft:dragon_egg", "minecraft:mob_spawner", "minecraft:command_block");
	/** All of the game's own, in its order, each kind of them. */
	private static final Map<String, ItemStack> ITEMS = new LinkedHashMap<String, ItemStack>();
	private static final Map<String, ItemStack> STACKS = new HashMap<String, ItemStack>();

	private GameItems() {
	}

	private static Map<String, ItemStack> items() {
		if (!ITEMS.isEmpty()) {
			return ITEMS;
		}
		for (Object each : Item.itemRegistry) {
			Item item = (Item)each;
			String name = String.valueOf(Item.itemRegistry.getNameForObject(item));
			if (!name.startsWith("minecraft:") || name.equals("minecraft:air")) {
				continue;
			}
			// the blocks nobody holds (water, fire…) are items too here
			if (item instanceof ItemBlock && item.getCreativeTab() == null && !HELD.contains(name)) {
				continue;
			}
			List<ItemStack> kinds = new ArrayList<ItemStack>();
			item.getSubItems(item, item.getCreativeTab(), kinds);
			if (kinds.isEmpty()) {
				kinds.add(new ItemStack(item));
			}
			for (ItemStack kind : kinds) {
				int number = kind.getItemDamage();
				String full = number == 0 ? name : name + "#" + number;
				// some differ by more than their number: the first one is enough
				if (!ITEMS.containsKey(full)) {
					ITEMS.put(full, kind);
				}
			}
		}
		return ITEMS;
	}

	/** One this version does not have is a compass. */
	static ItemStack find(final String name) {
		ItemStack stack = STACKS.get(name);
		if (stack == null) {
			String older = ItemNames.older(name);
			stack = items().get(name);
			if (stack == null) {
				stack = items().get(older);
			}
			if (stack == null && older.indexOf('#') > 0) {
				stack = items().get(older.substring(0, older.indexOf('#')));
			}
			if (stack == null) {
				stack = items().get(Waypoint.COMPASS);
			}
			STACKS.put(name, stack);
		}
		return stack;
	}

	public static List<String> all() {
		return new ArrayList<String>(items().keySet());
	}

	/** In the language of the game. */
	public static String name(final String item) {
		return find(item).getDisplayName();
	}
}
