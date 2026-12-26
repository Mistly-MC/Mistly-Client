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
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.hud.HudModule;
import online.mistylauncher.legacy.ui.Ui;

/**
 * The potions carried, one inventory slot per kind (strength, speed, splash or not...) holding them
 * all as a single stack, or as text ("Potions : 5") in the settings. The first kind's slot stays
 * where it was placed; the next kinds go to its left, or to its right with "Right" in the settings.
 */
public final class PotionsModule extends HudModule {
	private static final int SLOT = 18;
	private static final int GAP = 2;
	private static final int PADDING = 3;
	private static final int LINE = 10;

	/** One kind carried: a potion of it (its look) and how many in all. */
	private static final class Kind {
		final ItemStack icon;
		int count;

		Kind(final ItemStack icon, final int count) {
			this.icon = icon;
			this.count = count;
		}
	}

	/** The next kinds of potions go to the right at first. */
	private static Config.Module rightAtFirst(final Config.Module defaults) {
		defaults.right = true;
		return defaults;
	}

	public PotionsModule() {
		super("potions", rightAtFirst(new Config.Module(false, 7, 112, -4)));
	}

	/** The kinds carried, in inventory order, the same potions (same bottle, same effect) merged. */
	private static List<Kind> carried(final Minecraft minecraft) {
		List<Kind> kinds = new ArrayList<Kind>();
		if (minecraft.player == null) {
			return kinds;
		}
		for (ItemStack stack : minecraft.player.inventory.mainInventory) {
			if (stack.isEmpty() || !(stack.getItem() instanceof net.minecraft.item.ItemPotion)) {
				continue;
			}
			Kind same = null;
			for (Kind kind : kinds) {
				if (kind.icon.getItem() == stack.getItem() && net.minecraft.potion.PotionUtils.getPotionFromItem(kind.icon) == net.minecraft.potion.PotionUtils.getPotionFromItem(stack)) {
					same = kind;
					break;
				}
			}
			if (same != null) {
				same.count += stack.getCount();
			} else {
				ItemStack icon = stack.copy();
				icon.setCount(1);
				kinds.add(new Kind(icon, stack.getCount()));
			}
		}
		return kinds;
	}

	/** What is drawn: the kinds carried, or in the editor a sample to place it. */
	private static List<Kind> kinds(final Minecraft minecraft, final boolean preview) {
		List<Kind> kinds = carried(minecraft);
		if (kinds.isEmpty() && preview) {
			// a splash potion of healing II
			kinds.add(new Kind(net.minecraft.potion.PotionUtils.addPotionToItemStack(new ItemStack(Items.SPLASH_POTION), net.minecraft.init.PotionTypes.STRONG_HEALING), 3));
		}
		return kinds;
	}

	private boolean text() {
		return this.state().text;
	}

	@Override
	public java.util.List<Setting> settings() {
		return java.util.Arrays.asList(new Setting("text", false), new Setting("right", true));
	}

	@Override
	public boolean available(final Minecraft minecraft) {
		return !carried(minecraft).isEmpty();
	}

	/** In slots: the first kind's slot stays in place, the next kinds are added beside it. */
	@Override
	public int fixedWidth(final Minecraft minecraft, final boolean preview) {
		return this.text() ? 0 : SLOT + 2 * PADDING;
	}

	@Override
	public boolean growsRight() {
		return this.state().right;
	}

	/** "Potions : 3" for a single kind, else each kind's name: "Splash Potion of Healing : 2". */
	private static String label(final Kind kind, final boolean named) {
		String name = named ? kind.icon.getDisplayName() : I18n.format("misty.module.potions.label");
		return name;
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		List<Kind> kinds = kinds(minecraft, preview);
		if (this.text()) {
			int widest = 0;
			for (Kind kind : kinds) {
				widest = Math.max(widest, minecraft.fontRenderer.getStringWidth(label(kind, kinds.size() > 1) + " : " + kind.count));
			}
			return Math.max(50, widest + 10);
		}
		int n = Math.max(1, kinds.size());
		return n * SLOT + (n - 1) * GAP + 2 * PADDING;
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		if (this.text()) {
			return Math.max(1, kinds(minecraft, preview).size()) * LINE + 4;
		}
		return SLOT + 2 * PADDING;
	}

	@Override
	public void draw(final Minecraft minecraft, final boolean preview) {
		FontRenderer font = minecraft.fontRenderer;
		List<Kind> kinds = kinds(minecraft, preview);
		int width = this.width(minecraft, preview);
		background(width, this.height(minecraft, preview));
		if (this.text()) {
			int y = 3;
			for (Kind kind : kinds) {
				String name = label(kind, kinds.size() > 1);
				String count = " : " + kind.count;
				int x = (width - font.getStringWidth(name + count)) / 2;
				Ui.text(name, x, y, Ui.ACCENT);
				Ui.text(count, x + Ui.width(name), y, Ui.TEXT);
				y += LINE;
			}
			return;
		}
		// the first kind keeps its slot: the leftmost when the next ones are added on the right,
		// the rightmost when they are added on the left
		boolean right = this.growsRight();
		int y = PADDING;
		for (int i = 0; i < kinds.size(); i++) {
			int x = PADDING + (right ? i : kinds.size() - 1 - i) * (SLOT + GAP);
			// a slot as in the inventory: dark top-left edge, light bottom-right edge
			Gui.drawRect(x, y, x + SLOT, y + SLOT, 0xFF373737);
			Gui.drawRect(x + 1, y + 1, x + SLOT, y + SLOT, 0xFFFFFFFF);
			Gui.drawRect(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF8B8B8B);
		}
		RenderHelper.enableGUIStandardItemLighting();
		for (int i = 0; i < kinds.size(); i++) {
			int x = PADDING + (right ? i : kinds.size() - 1 - i) * (SLOT + GAP);
			Kind kind = kinds.get(i);
			minecraft.getRenderItem().renderItemAndEffectIntoGUI(kind.icon, x + 1, y + 1);
			// the count as the game writes a stack's, even for 1
			minecraft.getRenderItem().renderItemOverlayIntoGUI(font, kind.icon, x + 1, y + 1, Integer.toString(kind.count));
		}
		RenderHelper.disableStandardItemLighting();
	}

	@Override
	public Preview preview(final Sprites sprites) {
		// a healing one: the game puts the colour under the bottle
		Sprites.Sprite potion = sprites.item(64.0F, "item/potion_overlay", 0xF82423, "item/potion");
		String text = I18n.format("misty.module.potions.label") + " : 5";
		return Preview.value(() -> this.setting("text") ? text : "5", null).after(potion, () -> !this.setting("text"));
	}
}
