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

package online.mistylauncher.client.hud.modules;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.hud.RowsModule;
import online.mistylauncher.client.pvp.Cooling;
import online.mistylauncher.client.pvp.Row;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.Preview;

/** What you have to wait for: the items of your hotbar and of your other hand that the game holds back (a pearl, a shield…), and the full strength of the next hit. */
public final class CooldownsModule extends RowsModule {
	private static final String ITEMS = "items";
	private static final String ATTACK = "attack";
	private static final int HOTBAR = 9;
	/** The bare hand and most items are ready in 5 ticks: not worth a line. */
	private static final float QUICK = 5.5F;

	private final Cooling cooling = new Cooling();

	public CooldownsModule() {
		super("cooldowns", new MistyConfig.Module(false, 4, 60, 0), 52);
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(ITEMS, true), new Setting(ATTACK, true));
	}

	@Override
	protected List<Row> rows(final Minecraft minecraft, final boolean preview) {
		List<Row> rows = new ArrayList<>();
		if (minecraft.player != null) {
			if (this.setting(ITEMS)) {
				for (int slot = 0; slot < HOTBAR; slot++) {
					this.item(minecraft, rows, minecraft.player.getInventory().getItem(slot));
				}
				this.item(minecraft, rows, minecraft.player.getOffhandItem());
				this.cooling.clean(minecraft.player.tickCount);
			}
			ItemStack held = minecraft.player.getMainHandItem();
			float wait = minecraft.player.getCurrentItemAttackStrengthDelay();
			float strength = minecraft.player.getAttackStrengthScale(0.0F);
			if (this.setting(ATTACK) && !held.isEmpty() && wait > QUICK && strength < 1.0F && weapon(held)) {
				rows.add(row(held, (1.0F - strength) * wait));
			}
		}
		if (rows.isEmpty() && preview) {
			// no stack before the first world: since 26.1 an item has no components until then, and the game stops
			rows.add(row(minecraft.level == null ? "ender_pearl" : new ItemStack(Items.ENDER_PEARL), 14.0F));
			rows.add(row(minecraft.level == null ? "diamond_sword" : new ItemStack(Items.DIAMOND_SWORD), 8.0F));
		}
		return rows;
	}

	/** An item with a speed of its own: a sword, an axe. Without this, a pearl showed the end of the sword's for an instant. */
	private static boolean weapon(final ItemStack stack) {
		//? if >=1.20.5 {
		return stack.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY).modifiers().stream()
			.anyMatch(entry -> entry.attribute().equals(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED));
		//?} else {
		/*return stack.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).containsKey(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
		*///?}
	}

	private void item(final Minecraft minecraft, final List<Row> rows, final ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		//? if >=1.21.2 {
		float share = minecraft.player.getCooldowns().getCooldownPercent(stack, 0.0F);
		//?} else {
		/*float share = minecraft.player.getCooldowns().getCooldownPercent(stack.getItem(), 0.0F);
		*///?}
		if (share <= 0.0F) {
			return;
		}
		// the same item in two places waits once
		for (Row row : rows) {
			if (((ItemStack)row.item).getItem() == stack.getItem()) {
				return;
			}
		}
		rows.add(row(stack, this.cooling.left(stack.getItem(), share, minecraft.player.tickCount)));
	}

	private static Row row(final Object item, final float ticks) {
		return new Row(item, "", Ui.TEXT, Cooling.say(ticks), Ui.TEXT);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.pictures(sprites.item(64.0F, "item/ender_pearl"));
	}
}
