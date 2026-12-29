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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.keys.Held;
import online.mistylauncher.client.pvp.Row;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.hud.RowsModule;
import online.mistylauncher.legacy.mixin.KeyBindingAccessor;
import online.mistylauncher.legacy.ui.Ui;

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
		super("sprint", new Config.Module(false, 5, -4, -46), 58);
		self = this;
	}

	@Override
	public List<Setting> settings() {
		return Arrays.asList(new Setting(SPRINT, true), new Setting(SNEAK, false), new Setting(SHOW, true));
	}

	/** Each tick of the game. */
	public static void tick(final Minecraft minecraft) {
		if (self == null) {
			return;
		}
		boolean on = self.state().enabled;
		EntityClientPlayerMP player = minecraft.thePlayer;
		// the sprint is kept from a world to the next; the sneak stops when you die, and flying down is a key held
		boolean sneaks = player != null && !(player.getHealth() <= 0.0F) && !player.capabilities.isFlying;
		follow(sprint, minecraft.gameSettings.keyBindSprint, on && self.setting(SPRINT));
		follow(sneak, minecraft.gameSettings.keyBindSneak, on && sneaks && self.setting(SNEAK));
	}

	private static void follow(final Held held, final KeyBinding key, final boolean on) {
		if (!on) {
			held.tick(null, false, false);
			return;
		}
		boolean pressed = false;
		while (key.isPressed()) {
			pressed = true;
		}
		held.tick(key, pressed, ((KeyBindingAccessor)key).misty$down());
	}

	/** What this key is when it is one of ours: held or not; null: as the game says. */
	public static Held held(final KeyBinding key) {
		return sprint.holds(key) ? sprint : sneak.holds(key) ? sneak : null;
	}

	@Override
	protected List<Row> rows(final Minecraft minecraft, final boolean preview) {
		List<Row> rows = new ArrayList<>();
		if (preview || this.setting(SHOW)) {
			if (this.setting(SPRINT)) {
				rows.add(row(SPRINT, minecraft.gameSettings.keyBindSprint.getIsKeyPressed()));
			}
			if (this.setting(SNEAK)) {
				rows.add(row(SNEAK, minecraft.gameSettings.keyBindSneak.getIsKeyPressed()));
			}
			if (rows.isEmpty() && preview) {
				rows.add(row(SPRINT, false));
			}
		}
		return rows;
	}

	private static Row row(final String key, final boolean on) {
		return new Row(null, I18n.format("misty.module.sprint." + key), on ? Ui.TEXT : Ui.MUTED, I18n.format(on ? "misty.module.sprint.on" : "misty.module.sprint.off"), on ? Ui.ACCENT : Ui.MUTED);
	}

	@Override
	public Preview preview(final Sprites sprites) {
		return Preview.icon("sprint");
	}
}
