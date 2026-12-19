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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.ui.Ui;

/** A module that is one short line: a value in white and its unit in the accent colour. */
public abstract class TextModule extends HudModule {
	private static final int HEIGHT = 14;
	private static final int PADDING = 5;

	private final int minWidth;
	/** The text of the frame being drawn in game, and its width (worked out once a frame). */
	private long cachedFrame = -1L;
	private @org.jspecify.annotations.Nullable Component cachedText;
	private int cachedWidth;

	protected TextModule(final String id, final MistyConfig.Module defaults, final int minWidth) {
		super(id, defaults);
		this.minWidth = minWidth;
	}

	protected abstract Component text(Minecraft minecraft, boolean preview);

	protected static MutableComponent value(final String value, final String unit) {
		return Component.literal(value).append(Component.literal(" " + unit).withColor(Ui.ACCENT & 0xFFFFFF));
	}

	/** Same, with the value in its own colour (RGB). */
	protected static MutableComponent value(final String value, final int color, final String unit) {
		return Component.literal(value).withColor(color & 0xFFFFFF).append(Component.literal(" " + unit).withColor(Ui.ACCENT & 0xFFFFFF));
	}

	/** The text, worked out once a frame in game (the editor's preview each time: it has no frame). */
	private Component current(final Minecraft minecraft, final boolean preview) {
		if (preview) {
			return this.text(minecraft, true);
		}
		long frame = HudManager.frame();
		if (this.cachedText == null || this.cachedFrame != frame) {
			this.cachedText = this.text(minecraft, false);
			this.cachedWidth = minecraft.font.width(this.cachedText);
			this.cachedFrame = frame;
		}
		return this.cachedText;
	}

	private int textWidth(final Minecraft minecraft, final boolean preview, final Component text) {
		return preview ? minecraft.font.width(text) : this.cachedWidth;
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		Component text = this.current(minecraft, preview);
		return Math.max(this.minWidth, this.textWidth(minecraft, preview, text) + 2 * PADDING);
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return HEIGHT;
	}

	@Override
	public void draw(final GuiGraphicsExtractor graphics, final Minecraft minecraft, final boolean preview) {
		Component text = this.current(minecraft, preview);
		int width = this.width(minecraft, preview);
		background(graphics, width, HEIGHT);
		graphics.text(minecraft.font, text, (width - this.textWidth(minecraft, preview, text)) / 2, 3, Ui.TEXT, false);
	}
}
