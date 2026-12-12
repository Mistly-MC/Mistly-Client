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

package online.mistylauncher.client.hud;

import net.minecraft.client.Minecraft;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.ui.Ui;

/** A module that is one short line: a value in white and its unit in the accent colour. */
public abstract class TextModule extends HudModule {
	private static final int HEIGHT = 14;
	private static final int PADDING = 5;

	private final int minWidth;

	protected TextModule(final String id, final MistyConfig.Module defaults, final int minWidth) {
		super(id, defaults);
		this.minWidth = minWidth;
	}

	protected abstract Component text(Minecraft minecraft, boolean preview);

	protected static Component value(final String value, final String unit) {
		return new net.minecraft.network.chat.TextComponent(value).append(new net.minecraft.network.chat.TextComponent(" " + unit).withStyle(online.mistylauncher.client.compat.Texts.nearest(Ui.ACCENT & 0xFFFFFF)));
	}

	/** Same, with the value in its own colour (RGB). */
	protected static Component value(final String value, final int color, final String unit) {
		return new net.minecraft.network.chat.TextComponent(value).withStyle(online.mistylauncher.client.compat.Texts.nearest(color & 0xFFFFFF)).append(new net.minecraft.network.chat.TextComponent(" " + unit).withStyle(online.mistylauncher.client.compat.Texts.nearest(Ui.ACCENT & 0xFFFFFF)));
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		return Math.max(this.minWidth, online.mistylauncher.client.compat.Texts.width(minecraft.font, this.text(minecraft, preview)) + 2 * PADDING);
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return HEIGHT;
	}

	@Override
	public void draw(final GuiGraphics graphics, final Minecraft minecraft, final boolean preview) {
		Component text = this.text(minecraft, preview);
		int width = this.width(minecraft, preview);
		background(graphics, width, HEIGHT);
		graphics.drawString(minecraft.font, text, (width - online.mistylauncher.client.compat.Texts.width(minecraft.font, text)) / 2, 3, Ui.TEXT, false);
	}
}
