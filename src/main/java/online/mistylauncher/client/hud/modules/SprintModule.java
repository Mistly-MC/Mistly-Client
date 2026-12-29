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
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.hud.RowsModule;
import online.mistylauncher.client.keys.Held;
import online.mistylauncher.client.mixin.KeyMappingAccessor;
import online.mistylauncher.client.pvp.Row;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.Preview;

/**
 * Sprint and sneak with a press instead of a key held down, and a word on the screen that says so. Off, or for the
 * key whose setting is off, the keys are the game's own.
 */
public final class SprintModule extends RowsModule {
	private static final String SPRINT = "sprint";
	private static final String SNEAK = "sneak";
	private static final String SHOW = "show";

	private static final Held sprint = new Held();
	private static final Held sneak = new Held();
	private static SprintModule self;

	public SprintModule() {
		super("sprint", new MistyConfig.Module(false, 5, -4, -46), 58);
		self = this;
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(SPRINT, true), new Setting(SNEAK, false), new Setting(SHOW, true));
	}

	/** Each tick of the game. */
	public static void tick(final Minecraft minecraft) {
		if (self == null) {
			return;
		}
		boolean on = self.state().enabled;
		LocalPlayer player = minecraft.player;
		// the sprint is kept from a world to the next; the sneak stops when you die, and flying down is a key held
		//? if >=1.17 {
		boolean sneaks = player != null && player.isAlive() && !player.getAbilities().flying;
		//?} else {
		/*boolean sneaks = player != null && player.isAlive() && !player.abilities.flying;
		*///?}
		follow(sprint, minecraft.options.keySprint, on && self.setting(SPRINT) && !ownToggle(minecraft, false));
		follow(sneak, minecraft.options.keyShift, on && sneaks && self.setting(SNEAK) && !ownToggle(minecraft, true));
	}

	private static void follow(final Held held, final KeyMapping key, final boolean on) {
		if (!on) {
			held.tick(null, false, false);
			return;
		}
		boolean pressed = false;
		while (key.consumeClick()) {
			pressed = true;
		}
		held.tick(key, pressed, ((KeyMappingAccessor)key).misty$down());
	}

	/** What this key is when it is one of ours: held or not; null: as the game says. */
	public static Held held(final KeyMapping key) {
		return sprint.holds(key) ? sprint : sneak.holds(key) ? sneak : null;
	}

	/** The game holds this key itself, in its controls: left to it. */
	private static boolean ownToggle(final Minecraft minecraft, final boolean sneak) {
		//? if >=1.19 {
		return (sneak ? minecraft.options.toggleCrouch() : minecraft.options.toggleSprint()).get();
		//?} else {
		/*return sneak ? minecraft.options.toggleCrouch : minecraft.options.toggleSprint;
		*///?}
	}

	@Override
	protected List<Row> rows(final Minecraft minecraft, final boolean preview) {
		List<Row> rows = new ArrayList<>();
		if (preview || this.setting(SHOW)) {
			if (this.setting(SPRINT)) {
				rows.add(row(SPRINT, minecraft.options.keySprint.isDown()));
			}
			if (this.setting(SNEAK)) {
				rows.add(row(SNEAK, minecraft.options.keyShift.isDown()));
			}
			if (rows.isEmpty() && preview) {
				rows.add(row(SPRINT, false));
			}
		}
		return rows;
	}

	private static Row row(final String key, final boolean on) {
		return new Row(null, Component.translatable("misty.module.sprint." + key).getString(), on ? Ui.TEXT : Ui.MUTED, Component.translatable(on ? "misty.module.sprint.on" : "misty.module.sprint.off").getString(), on ? Ui.ACCENT : Ui.MUTED);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.icon("sprint");
	}
}
