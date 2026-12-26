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
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.hud.Combo;
import online.mistylauncher.client.hud.TextModule;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.Preview;

/**
 * Players hit in a row without being hit back (see Combo). Behind the gear, "Record": a second
 * line "Record : 7" once a combo is over, the best of the last minute, gone after a minute.
 */
public final class ComboModule extends TextModule {
	private static final String RECORD = "record";
	private static final int LINE = 10;

	public ComboModule() {
		super("combo", new MistyConfig.Module(true, 3, 4, 82), 58);
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(RECORD, false));
	}

	@Override
	protected Component text(final Minecraft minecraft, final boolean preview) {
		int combo = Combo.combo();
		return value(Integer.toString(preview && combo == 0 ? 3 : combo), "combo");
	}

	@Override
	public Preview preview(final Sprites sprites) {
		Supplier<String> record = Preview.said(() -> Combo.record() == 0 ? 7 : Combo.record(),
			best -> new net.minecraft.network.chat.TranslatableComponent("misty.module.combo.recordLine").getString() + " : " + best);
		return Preview.value(Preview.said(() -> Combo.combo() == 0 ? 3 : Combo.combo(), Integer::toString), "combo").under(() -> this.setting(RECORD) ? record.get() : null);
	}

	/** The record line, null when it is off or there is none to show. */
	private Component record(final boolean preview) {
		if (!this.setting(RECORD)) {
			return null;
		}
		int record = Combo.record();
		if (record == 0 && preview) {
			record = 7;
		}
		return record == 0 ? null : new net.minecraft.network.chat.TranslatableComponent("misty.module.combo.recordLine").withStyle(online.mistylauncher.client.compat.Texts.nearest(Ui.ACCENT & 0xFFFFFF))
			.append(new net.minecraft.network.chat.TextComponent(" : " + record).withStyle(online.mistylauncher.client.compat.Texts.nearest(Ui.TEXT & 0xFFFFFF)));
	}

	@Override
	public int width(final Minecraft minecraft, final boolean preview) {
		Component record = this.record(preview);
		return Math.max(super.width(minecraft, preview), record == null ? 0 : online.mistylauncher.client.compat.Texts.width(minecraft.font, record) + 10);
	}

	@Override
	public int height(final Minecraft minecraft, final boolean preview) {
		return super.height(minecraft, preview) + (this.record(preview) == null ? 0 : LINE);
	}

	@Override
	public void draw(final GuiGraphics graphics, final Minecraft minecraft, final boolean preview) {
		Component record = this.record(preview);
		if (record == null) {
			super.draw(graphics, minecraft, preview);
			return;
		}
		int width = this.width(minecraft, preview);
		background(graphics, width, this.height(minecraft, preview));
		Component text = this.text(minecraft, preview);
		graphics.drawString(minecraft.font, text, (width - online.mistylauncher.client.compat.Texts.width(minecraft.font, text)) / 2, 3, Ui.TEXT, false);
		graphics.drawString(minecraft.font, record, (width - online.mistylauncher.client.compat.Texts.width(minecraft.font, record)) / 2, 3 + LINE + 1, Ui.TEXT, false);
	}
}
