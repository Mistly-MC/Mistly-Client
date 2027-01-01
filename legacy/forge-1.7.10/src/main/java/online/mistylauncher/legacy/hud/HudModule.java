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

package online.mistylauncher.legacy.hud;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.view.Preview;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.ui.Ui;

/** One box of the HUD: what it shows, its size, and where the player put it (Config.Module). */
public abstract class HudModule {
	/** Background of every module: the launcher's night sky, see-through (as in the Fabric versions). */
	public static final int BACKGROUND = 0xB00A0F1D;

	private final String id;
	private final Config.Module defaults;

	protected HudModule(final String id, final Config.Module defaults) {
		this.id = id;
		this.defaults = defaults;
	}

	public final String id() {
		return this.id;
	}

	public final String name() {
		return I18n.format("misty.module." + this.id);
	}

	/** The saved state, or the defaults put there. */
	public final Config.Module state() {
		Config.Module state = Config.get().modules.get(this.id);
		if (state == null) {
			state = this.defaults.copy();
			Config.get().modules.put(this.id, state);
		}
		return state;
	}

	/** Nobody moved it. */
	final boolean placedAsFirst() {
		Config.Module state = this.state();
		return state.anchor == this.defaults.anchor && state.x == this.defaults.x && state.y == this.defaults.y;
	}

	/** A copy of the module's first state (where it sits, on or off), for a ready-made preset. */
	public final Config.Module defaultState() {
		return this.defaults.copy();
	}

	/** One setting of the module, shown behind its gear in the settings. */
	public static final class Setting {
		public final String key;
		public final boolean byDefault;

		public Setting(final String key, final boolean byDefault) {
			this.key = key;
			this.byDefault = byDefault;
		}

		public String name(final HudModule module) {
			return I18n.format("misty.module." + module.id() + "." + this.key);
		}

		public String tip(final HudModule module) {
			return I18n.format("misty.module." + module.id() + "." + this.key + ".tip");
		}
	}

	/** The module's own settings (none: no gear). */
	public List<Setting> settings() {
		return Collections.emptyList();
	}

	/** A colour the module can take, behind its gear: its key in the settings, and the one it has at first (see {@code Palette}). */
	public static final class Tint {
		public final String key;
		public final int byDefault;

		public Tint(final String key, final int byDefault) {
			this.key = key;
			this.byDefault = byDefault;
		}
	}

	/** Its colour, null: it has none to choose. */
	public Tint tint() {
		return null;
	}

	/** A setting with a few choices, in a row: the number of the chosen one is among the saved values. */
	public static final class Choice {
		public final String key;
		public final int byDefault;
		public final String[] names;

		public Choice(final String key, final int byDefault, final String... names) {
			this.key = key;
			this.byDefault = byDefault;
			this.names = names;
		}

		public String name(final HudModule module) {
			return I18n.format("misty.module." + module.id() + "." + this.key);
		}

		public String tip(final HudModule module) {
			return I18n.format("misty.module." + module.id() + "." + this.key + ".tip");
		}

		public String said(final HudModule module, final int number) {
			return I18n.format("misty.module." + module.id() + "." + this.key + "." + this.names[number]);
		}
	}

	/** The module's settings of that kind, behind its gear, over its switches. */
	public List<Choice> choices() {
		return Collections.emptyList();
	}

	/** The module has a gear: settings, or a colour. */
	public final boolean hasGear() {
		return !this.settings().isEmpty() || !this.choices().isEmpty() || this.tint() != null;
	}

	/** False for a module switched on from elsewhere than the HUD category (CubeCraft's kills). */
	public boolean inHudCategory() {
		return true;
	}

	/** Current value of one of the module's settings. */
	public final boolean setting(final String key) {
		for (Setting setting : this.settings()) {
			if (setting.key.equals(key)) {
				return this.state().option(key, setting.byDefault);
			}
		}
		return false;
	}

	/** What it looks like on its tile of the grid: with what is known now, or a sample. */
	public abstract Preview preview(Sprites sprites);

	/** False when there is nothing to show right now (no potions, ping in single player…). */
	public boolean available(final Minecraft minecraft) {
		return minecraft.thePlayer != null;
	}

	public abstract int width(Minecraft minecraft, boolean preview);

	public abstract int height(Minecraft minecraft, boolean preview);

	/**
	 * Draws the module with its top-left corner at (0, 0). {@code preview}: in the editor, where
	 * sample values stand in for what is missing.
	 */
	public abstract void draw(Minecraft minecraft, boolean preview);

	/**
	 * For a module that widens with what it shows (the potions counter): the width of its first
	 * item, which stays where the player put it while the others are added on one side
	 * ({@link #growsRight()}). 0: the module is placed by its whole width.
	 */
	public int fixedWidth(final Minecraft minecraft, final boolean preview) {
		return 0;
	}

	/** With a {@link #fixedWidth}: the items after the first are added on the right, else on the left. */
	public boolean growsRight() {
		return false;
	}

	/** It is drawn by {@link #paint}, not by {@link #draw}. */
	public boolean painted() {
		return false;
	}

	/** Draws a {@link #painted} module with Mistly's canvas, its top-left corner there, {@code scale} times as big as it is. */
	public void paint(final Canvas canvas, final Minecraft minecraft, final float x, final float y, final float scale, final boolean preview) {
	}

	protected static void background(final int width, final int height) {
		Ui.panel(0, 0, width, height, BACKGROUND);
	}
}
