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

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.TranslatableComponent;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.hud.RowsModule;
import online.mistylauncher.client.pvp.Row;
import online.mistylauncher.client.pvp.Session;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.Preview;

/** What you did since the game started: kills, deaths, their ratio, the kills since the last death and the best combo (see Session). */
public final class SessionModule extends RowsModule {
	private static final String KILLS = "kills";
	private static final String DEATHS = "deaths";
	private static final String RATIO = "ratio";
	private static final String STREAK = "streak";
	private static final String COMBO = "combo";

	public SessionModule() {
		super("session", new MistyConfig.Module(false, 5, -4, 0), 74);
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(KILLS, true), new Setting(DEATHS, true), new Setting(RATIO, true), new Setting(STREAK, true), new Setting(COMBO, true));
	}

	@Override
	protected List<Row> rows(final Minecraft minecraft, final boolean preview) {
		// nothing done yet: the editor shows a sample
		boolean sample = preview && Session.kills() + Session.deaths() + Session.bestCombo() == 0;
		int kills = sample ? 12 : Session.kills();
		int deaths = sample ? 5 : Session.deaths();
		List<Row> rows = new ArrayList<>();
		this.row(rows, KILLS, Integer.toString(kills));
		this.row(rows, DEATHS, Integer.toString(deaths));
		this.row(rows, RATIO, Session.ratio(kills, deaths));
		this.row(rows, STREAK, Integer.toString(sample ? 4 : Session.streak()));
		this.row(rows, COMBO, Integer.toString(sample ? 7 : Session.bestCombo()));
		if (rows.isEmpty() && preview) {
			rows.add(new Row(null, this.name().getString(), Ui.TEXT, "", Ui.TEXT));
		}
		return rows;
	}

	private void row(final List<Row> rows, final String key, final String value) {
		if (this.setting(key)) {
			rows.add(new Row(null, new TranslatableComponent("misty.module.session." + key).getString(), Ui.ACCENT, value, Ui.TEXT));
		}
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.value(Preview.said(() -> Session.kills() + Session.deaths() == 0 ? 12 : Session.kills(), Integer::toString), new TranslatableComponent("misty.module.session.kills").getString());
	}
}
