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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.hud.HudModule;
import online.mistylauncher.legacy.ui.Ui;

/** Your block coordinates, one axis per line, and the direction you face on the right. */
public final class CoordsModule extends HudModule {
	private static final String[] AXES = {"X", "Y", "Z"};
	private static final String[] FACING = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
	private static final int ROW = 10;
	private static final int PADDING = 5;
	private static final String DIRECTION = "direction";

	public CoordsModule() {
		super("coords", new Config.Module(true, 0, 4, 36));
	}

	@Override
	public List<Setting> settings() {
		return Collections.singletonList(new Setting(DIRECTION, true));
	}

	private static int[] position(final Minecraft minecraft) {
		if (minecraft.thePlayer == null) {
			return new int[] {128, 64, -256};
		}
		return new int[] {MathHelper.floor_double(minecraft.thePlayer.posX), MathHelper.floor_double(minecraft.thePlayer.posY),
			MathHelper.floor_double(minecraft.thePlayer.posZ)};
	}

	private static String facing(final Minecraft minecraft) {
		if (minecraft.thePlayer == null) {
			return "N";
		}
		// yaw 0 looks south and grows clockwise: eight slices of 45°
		int slice = Math.round(minecraft.thePlayer.rotationYaw / 45.0F);
		return FACING[((slice % 8) + 8) % 8];
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		int widest = 0;
		for (int value : position(minecraft)) {
			widest = Math.max(widest, Ui.width(Integer.toString(value)));
		}
		// without the direction, only as wide as the numbers
		return this.setting(DIRECTION) ? Math.max(72, PADDING + 10 + widest + 8 + Ui.width("NW") + PADDING) : PADDING + 10 + widest + PADDING;
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return 3 * ROW + 2 * PADDING - 2;
	}

	@Override
	public void draw(final Minecraft minecraft, final boolean preview) {
		int width = this.width(minecraft, preview);
		background(width, this.height(minecraft, preview));
		int[] position = position(minecraft);
		for (int i = 0; i < 3; i++) {
			int y = PADDING + i * ROW;
			Ui.text(AXES[i], PADDING, y, Ui.ACCENT);
			Ui.text(Integer.toString(position[i]), PADDING + 10, y, Ui.TEXT);
		}
		if (this.setting(DIRECTION)) {
			String facing = facing(minecraft);
			Ui.text(facing, width - PADDING - Ui.width(facing), PADDING + ROW, Ui.MUTED);
		}
	}

	@Override
	public Preview preview(final Sprites sprites) {
		Minecraft minecraft = Minecraft.getMinecraft();
		List<Supplier<String>> axes = Arrays.asList(Preview.said(() -> position(minecraft)[0], Integer::toString), Preview.said(() -> position(minecraft)[1], Integer::toString),
			Preview.said(() -> position(minecraft)[2], Integer::toString));
		String[] now = new String[3];
		return Preview.place(() -> {
			for (int i = 0; i < now.length; i++) {
				now[i] = axes.get(i).get();
			}
			return now;
		}, () -> this.setting(DIRECTION) ? facing(minecraft) : null);
	}
}
