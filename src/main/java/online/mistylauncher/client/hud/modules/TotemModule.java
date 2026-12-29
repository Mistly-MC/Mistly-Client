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

/** Totems of undying carried, in one slot as a single stack (or "Totems : 3"). */
public final class TotemModule extends ItemCountModule {
	private static final Identifier TOTEM = texture("totem_of_undying");

	public TotemModule() {
		super("totems", new MistyConfig.Module(false, 7, -112, -4), stack -> stack.is(Items.TOTEM_OF_UNDYING), Items.TOTEM_OF_UNDYING);
	}

	@Override
	protected void sample(final GuiGraphicsExtractor graphics, final int x, final int y) {
		texture(graphics, TOTEM, x, y, 0xFFFFFFFF);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return this.preview(sprites.item(64.0F, "item/totem_of_undying"), 3);
	}
}
