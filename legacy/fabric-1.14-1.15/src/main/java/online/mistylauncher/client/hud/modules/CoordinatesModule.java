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

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.hud.HudModule;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.Preview;

/** Block position, and the direction the player faces. */
public final class CoordinatesModule extends HudModule {
	private static final String[] AXES = { "X", "Y", "Z" };
	private static final String[] FACING = { "S", "SW", "W", "NW", "N", "NE", "E", "SE" };
	private static final int ROW = 10;
	private static final int PADDING = 5;
	/** Setting: the direction faced (N, NE, E…) on the right. */
	private static final String DIRECTION = "direction";

	public CoordinatesModule() {
		super("coords", new MistyConfig.Module(true, 0, 4, 36));
	}

	private static int[] position(final Minecraft minecraft) {
		return new int[] { position(minecraft, 0), position(minecraft, 1), position(minecraft, 2) };
	}

	/** Along one of the axes; a sample out of a world. */
	private static int position(final Minecraft minecraft, final int axis) {
		LocalPlayer player = minecraft.player;
		return switch (axis) {
			case 0 -> player == null ? 128 : net.minecraft.util.Mth.floor(player.getX());
			case 1 -> player == null ? 64 : net.minecraft.util.Mth.floor(player.getY());
			default -> player == null ? -256 : net.minecraft.util.Mth.floor(player.getZ());
		};
	}

	private static String facing(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		// yaw 0 looks south and grows clockwise: eight slices of 45°
		return player == null ? "N" : FACING[Math.floorMod(Math.round(player.yRot / 45.0F), 8)];
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(DIRECTION, true));
	}

	@Override
	public Preview preview(final Sprites sprites) {
		Minecraft minecraft = Minecraft.getInstance();
		List<Supplier<String>> axes = List.of(Preview.said(() -> position(minecraft, 0), Integer::toString), Preview.said(() -> position(minecraft, 1), Integer::toString),
			Preview.said(() -> position(minecraft, 2), Integer::toString));
		String[] now = new String[3];
		return Preview.place(() -> {
			for (int i = 0; i < now.length; i++) {
				now[i] = axes.get(i).get();
			}
			return now;
		}, () -> this.setting(DIRECTION) ? facing(minecraft) : null);
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		Font font = minecraft.font;
		int widest = 0;
		for (int value : position(minecraft)) {
			widest = Math.max(widest, online.mistylauncher.client.compat.Texts.width(font, Integer.toString(value)));
		}
		// without the direction, only as wide as the numbers
		return this.setting(DIRECTION) ? Math.max(72, PADDING + 10 + widest + 8 + online.mistylauncher.client.compat.Texts.width(font, "NW") + PADDING) : PADDING + 10 + widest + PADDING;
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return 3 * ROW + 2 * PADDING - 2;
	}

	@Override
	public void draw(final GuiGraphics graphics, final Minecraft minecraft, final boolean preview) {
		Font font = minecraft.font;
		int width = this.width(minecraft, preview);
		background(graphics, width, this.height(minecraft, preview));
		int[] position = position(minecraft);
		for (int i = 0; i < 3; i++) {
			int y = PADDING + i * ROW;
			graphics.drawString(font, AXES[i], PADDING, y, Ui.ACCENT, false);
			graphics.drawString(font, Integer.toString(position[i]), PADDING + 10, y, Ui.TEXT, false);
		}
		if (!this.setting(DIRECTION)) {
			return;
		}
		String facing = facing(minecraft);
		graphics.drawString(font, facing, width - PADDING - online.mistylauncher.client.compat.Texts.width(font, facing), PADDING + ROW, Ui.MUTED, false);
	}
}
