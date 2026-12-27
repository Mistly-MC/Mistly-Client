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
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.features.CubeCraftGame;
import online.mistylauncher.client.hud.TextModule;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.Preview;
import org.jspecify.annotations.Nullable;

/**
 * Kills of the current CubeCraft game, in Lucky Islands, EggWars, BedWars, SkyWars, Pillars of
 * Fortune and FFA (see CubeCraftGame). Shown only while the player is in one of them: it stays
 * on, and comes back with the next game. Behind the gear, "K/D": a second line with the kills per
 * death since the player joined CubeCraft.
 */
public final class KillsModule extends TextModule {
	private static final String KD = "kd";
	private static final int LINE = 10;
	private static final float SAMPLE = 2.5F;

	/** The K/D line, made again only when its value changes. */
	private float said = Float.NaN;
	private @Nullable Component line;

	public KillsModule() {
		super("kills", new MistyConfig.Module(true, 3, 4, 100), 50);
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(KD, false));
	}

	/** Switched on in the CubeCraft options of the Server category, not in the HUD one. */
	@Override
	public boolean inHudCategory() {
		return false;
	}

	@Override
	public boolean available(final Minecraft minecraft) {
		return CubeCraftGame.countingKills();
	}

	@Override
	protected Component text(final Minecraft minecraft, final boolean preview) {
		int kills = CubeCraftGame.kills();
		return value(Integer.toString(preview && !this.available(minecraft) ? 4 : kills), kills == 1 ? "kill" : "kills");
	}

	@Override
	public Preview preview(final Sprites sprites) {
		// in hundredths, as the preview says whole numbers
		Supplier<String> kd = Preview.said(() -> Math.round(100.0F * (CubeCraftGame.hasKillsPerDeath() ? CubeCraftGame.killsPerDeath() : SAMPLE)),
			hundredths -> ratio(hundredths / 100.0F));
		return Preview.value(Preview.said(() -> CubeCraftGame.countingKills() ? CubeCraftGame.kills() : 4, Integer::toString), "kills")
			.under(() -> this.setting(KD) ? "K/D : " + kd.get() : null);
	}

	private static String ratio(final float value) {
		return String.format(Locale.ROOT, "%.2f", value);
	}

	/** The K/D line, null when it is off. */
	private @Nullable Component kd(final boolean preview) {
		if (!this.setting(KD)) {
			return null;
		}
		float value = !CubeCraftGame.hasKillsPerDeath() && preview ? SAMPLE : CubeCraftGame.killsPerDeath();
		if (value != this.said || this.line == null) {
			this.said = value;
			this.line = Component.literal("K/D").withColor(Ui.ACCENT & 0xFFFFFF)
				.append(Component.literal(" : " + ratio(value)).withColor(Ui.TEXT & 0xFFFFFF));
		}
		return this.line;
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		Component kd = this.kd(preview);
		return Math.max(super.width(minecraft, preview), kd == null ? 0 : minecraft.font.width(kd) + 10);
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return super.height(minecraft, preview) + (this.kd(preview) == null ? 0 : LINE);
	}

	@Override
	public void draw(final GuiGraphicsExtractor graphics, final Minecraft minecraft, final boolean preview) {
		Component kd = this.kd(preview);
		if (kd == null) {
			super.draw(graphics, minecraft, preview);
			return;
		}
		int width = this.width(minecraft, preview);
		background(graphics, width, this.height(minecraft, preview));
		Component text = this.text(minecraft, preview);
		graphics.text(minecraft.font, text, (width - minecraft.font.width(text)) / 2, 3, Ui.TEXT, false);
		graphics.text(minecraft.font, kd, (width - minecraft.font.width(kd)) / 2, 3 + LINE + 1, Ui.TEXT, false);
	}
}
