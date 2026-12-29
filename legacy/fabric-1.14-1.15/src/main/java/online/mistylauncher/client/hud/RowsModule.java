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

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.pvp.Row;
import online.mistylauncher.client.ui.Ui;

/** A module that is a few lines, each a name and its value, with an item before them or not (see Row). */
public abstract class RowsModule extends HudModule {
	private static final int PADDING = 5;
	private static final int LINE = 10;
	private static final int ITEM_LINE = 17;
	private static final int GAP = 6;

	private final int minWidth;
	/** Those of this frame, in game: made once, when the HUD asks if there is something to show. */
	private List<Row> now;

	protected RowsModule(final String id, final MistyConfig.Module defaults, final int minWidth) {
		super(id, defaults);
		this.minWidth = minWidth;
	}

	/** The lines to show now, none: nothing is drawn; in the editor, samples in place of what is missing. */
	protected abstract List<Row> rows(Minecraft minecraft, boolean preview);

	private List<Row> current(final Minecraft minecraft, final boolean preview) {
		return preview || this.now == null ? this.rows(minecraft, preview) : this.now;
	}

	@Override
	public final boolean available(final Minecraft minecraft) {
		this.now = minecraft.player == null ? null : this.rows(minecraft, false);
		return this.now != null && !this.now.isEmpty();
	}

	private static boolean items(final List<Row> rows) {
		for (Row row : rows) {
			if (row.item != null) {
				return true;
			}
		}
		return false;
	}

	private static int y(final List<Row> rows, final int line) {
		return items(rows) ? 2 + line * ITEM_LINE : 3 + line * LINE;
	}

	@Override
	public final int width(final Minecraft minecraft, final boolean preview) {
		List<Row> rows = this.current(minecraft, preview);
		int widest = 0;
		for (Row row : rows) {
			int name = row.name.isEmpty() ? 0 : minecraft.font.width(row.name);
			int value = row.value.isEmpty() ? 0 : minecraft.font.width(row.value);
			widest = Math.max(widest, name + value + (name > 0 && value > 0 ? GAP : 0));
		}
		return Math.max(this.minWidth, widest + 2 * PADDING + (items(rows) ? 18 : 0));
	}

	@Override
	public final int height(final Minecraft minecraft, final boolean preview) {
		List<Row> rows = this.current(minecraft, preview);
		return items(rows) ? rows.size() * ITEM_LINE + 3 : rows.size() * LINE + 4;
	}

	@Override
	public final void draw(final GuiGraphics graphics, final Minecraft minecraft, final boolean preview) {
		List<Row> rows = this.current(minecraft, preview);
		boolean item = items(rows);
		int width = this.width(minecraft, preview);
		background(graphics, width, this.height(minecraft, preview));
		if (item) {
			for (int i = 0; i < rows.size(); i++) {
				if (rows.get(i).item instanceof ItemStack stack) {
					graphics.renderItem(stack, PADDING - 2, y(rows, i));
				} else if (rows.get(i).item instanceof String texture) {
					Gui2D.blit(graphics, new ResourceLocation("textures/item/" + texture + ".png"), PADDING - 2, y(rows, i), 0.0F, 0.0F, 16, 16, 16, 16);
				}
			}
		}
		for (int i = 0; i < rows.size(); i++) {
			Row row = rows.get(i);
			int y = y(rows, i) + (item ? 4 : 0);
			if (!row.name.isEmpty()) {
				graphics.drawString(minecraft.font, row.name, PADDING + (item ? 18 : 0), y, row.nameColor, false);
			}
			if (!row.value.isEmpty()) {
				graphics.drawString(minecraft.font, row.value, width - PADDING - minecraft.font.width(row.value), y, row.valueColor, false);
			}
		}
	}
}
