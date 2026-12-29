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

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Preview;

/** Potions carried (drinkable, splash and lingering), in one slot as a single stack (or "Potions : 5"). */
public final class PotionModule extends ItemCountModule {
	private static final Identifier LIQUID = texture("potion_overlay");
	private static final Identifier BOTTLE = texture("splash_potion");

	public PotionModule() {
		super("potions", new MistyConfig.Module(false, 7, 112, -4),
			stack -> stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION), Items.SPLASH_POTION);
	}

	@Override
	protected void sample(final GuiGraphicsExtractor graphics, final int x, final int y) {
		texture(graphics, LIQUID, x, y, 0xFFF82423);
		texture(graphics, BOTTLE, x, y, 0xFFFFFFFF);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		// a healing one: the game puts the colour under the bottle
		return this.preview(sprites.item(64.0F, "item/potion_overlay", 0xF82423, "item/potion"), 5);
	}

	/** The next kinds of potions go to the right at first. */
	@Override
	protected boolean rightByDefault() {
		return true;
	}
}
