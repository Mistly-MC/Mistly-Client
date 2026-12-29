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

package online.mistylauncher.legacy.hud.modules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.pvp.Row;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.features.KillSounds;
import online.mistylauncher.legacy.hud.RowsModule;
import online.mistylauncher.legacy.ui.Ui;

/** A piece of your armour, or the item you hold, is about to break: it shows on the screen, with what is left of it, and a sound says it once. */
public final class ArmorAlertModule extends RowsModule {
	private static final String HELD = "held";
	private static final String SOUND = "sound";
	/** A piece is worn out under this share of its durability, in percent. */
	private static final int LOW = 10;
	/** The armour from the head to the feet, then the hand. */
	private static final int COUNT = 5;
	private static final int HAND = 4;
	private static final int RED = 0xFFFF5A6E;

	private static ArmorAlertModule self;
	/** Those already told, until they are repaired or changed. */
	private final boolean[] told = new boolean[COUNT];

	public ArmorAlertModule() {
		super("armorAlert", new Config.Module(false, 4, 0, 44), 0);
		self = this;
	}

	@Override
	public List<Setting> settings() {
		return Arrays.asList(new Setting(HELD, true), new Setting(SOUND, true));
	}

	/** The piece in this place when it is about to break, null when it is not. */
	private ItemStack worn(final Minecraft minecraft, final int slot) {
		if (slot == HAND && !this.setting(HELD)) {
			return null;
		}
		ItemStack stack = slot < 4 ? minecraft.player.inventory.armorInventory.get(3 - slot) : minecraft.player.getHeldItemMainhand();
		return !stack.isEmpty() && stack.isItemStackDamageable() && left(stack) * 100 <= stack.getMaxDamage() * LOW ? stack : null;
	}

	private static int left(final ItemStack stack) {
		return stack.getMaxDamage() - stack.getItemDamage();
	}

	/** Each tick of the game: the sound, the moment a piece gets that low. */
	public static void tick(final Minecraft minecraft) {
		if (self == null || !self.state().enabled || minecraft.player == null) {
			return;
		}
		boolean now = false;
		for (int slot = 0; slot < COUNT; slot++) {
			boolean low = self.worn(minecraft, slot) != null;
			now |= low && !self.told[slot];
			self.told[slot] = low;
		}
		if (now && self.setting(SOUND)) {
			KillSounds.play("block.note.pling");
		}
	}

	@Override
	protected List<Row> rows(final Minecraft minecraft, final boolean preview) {
		List<Row> rows = new ArrayList<>();
		for (int slot = 0; slot < COUNT && minecraft.player != null; slot++) {
			ItemStack stack = this.worn(minecraft, slot);
			if (stack != null) {
				rows.add(row(stack, left(stack)));
			}
		}
		if (rows.isEmpty() && preview) {
			rows.add(row(new ItemStack(Items.IRON_CHESTPLATE), 18));
		}
		return rows;
	}

	private static Row row(final ItemStack stack, final int left) {
		return new Row(stack, I18n.format("misty.module.armorAlert.low"), Ui.TEXT, Integer.toString(left), RED);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.pictures(sprites.item(64.0F, "item/iron_chestplate"));
	}
}
