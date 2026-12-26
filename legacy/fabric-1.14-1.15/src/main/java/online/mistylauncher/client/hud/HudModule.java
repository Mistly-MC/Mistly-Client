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
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.Preview;
import org.jspecify.annotations.Nullable;

/** One piece of the HUD (FPS, keystrokes…): it draws itself from (0, 0), the manager places it. */
public abstract class HudModule {
	/** Background of every module: the launcher's night sky, see-through. */
	protected static final int BACKGROUND = 0xB00A0F1D;

	private final String id;
	private final MistyConfig.Module defaults;
	private MistyConfig.Module state;

	protected HudModule(final String id, final MistyConfig.Module defaults) {
		this.id = id;
		this.defaults = defaults;
		this.state = defaults.copy();
	}

	public final String id() {
		return this.id;
	}

	public final Component name() {
		return new net.minecraft.network.chat.TranslatableComponent("misty.module." + this.id);
	}

	public final MistyConfig.Module state() {
		return this.state;
	}

	/** A copy of the module's first state (where it sits, on or off), for a ready-made preset. */
	public final MistyConfig.Module defaultState() {
		return this.defaults.copy();
	}

	/** Uses the saved state of the settings, or puts the default one there. */
	final void bind(final MistyConfig config) {
		this.state = config.modules.computeIfAbsent(this.id, id -> this.defaults.copy());
	}

	final void reset(final MistyConfig config) {
		this.state = this.defaults.copy();
		config.modules.put(this.id, this.state);
	}

	/** What it looks like on its tile of the grid (GridScreen): with what is known now, or a sample. */
	public abstract Preview preview(Sprites sprites);

	/** One setting of the module, behind the gear of its tile. */
	public record Setting(String key, boolean byDefault) {
		public Component name(final HudModule module) {
			return new net.minecraft.network.chat.TranslatableComponent("misty.module." + module.id() + "." + this.key);
		}

		public Component tip(final HudModule module) {
			return new net.minecraft.network.chat.TranslatableComponent("misty.module." + module.id() + "." + this.key + ".tip");
		}
	}

	/** The module's own settings (none: no gear). */
	public List<Setting> settings() {
		return List.of();
	}

	/** A colour one picks for the module: its key among the saved values, and the one it has at first (an index in Palette.COLORS). */
	public record Tint(String key, int byDefault) {
	}

	/** The module's colour, behind its gear, under its switches; null: it has none to pick. */
	public @Nullable Tint tint() {
		return null;
	}

	/** The module has a gear. */
	public final boolean hasGear() {
		return !this.settings().isEmpty() || this.tint() != null;
	}

	/** Current value of one of the module's settings. */
	public final boolean setting(final String key) {
		for (Setting setting : this.settings()) {
			if (setting.key().equals(key)) {
				return this.state.option(key, setting.byDefault());
			}
		}
		return false;
	}

	/** False for a module switched on from elsewhere than the HUD category (a server's options). */
	public boolean inHudCategory() {
		return true;
	}

	/** False when the module has nothing to show right now (ping in a solo world…). */
	public boolean available(final Minecraft minecraft) {
		return true;
	}

	public abstract int width(Minecraft minecraft, boolean preview);

	public abstract int height(Minecraft minecraft, boolean preview);

	/**
	 * For a module that widens with what it shows (the potions and totems counters): the width of
	 * its first item, which stays where the player put it while the others are added on one side
	 * ({@link #growsRight()}). 0: the module is placed by its whole width, as the others.
	 */
	public int fixedWidth(final Minecraft minecraft, final boolean preview) {
		return 0;
	}

	/** With a {@link #fixedWidth}: the items after the first are added on the right, else on the left. */
	public boolean growsRight() {
		return false;
	}

	/**
	 * Draws the module with its top-left corner at (0, 0). {@code preview}: in the editor, where
	 * sample values stand in for what is missing (no world, no armor on…).
	 */
	public abstract void draw(GuiGraphics graphics, Minecraft minecraft, boolean preview);

	protected static void background(final GuiGraphics graphics, final int width, final int height) {
		Ui.panel(graphics, 0, 0, width, height, BACKGROUND);
	}
}
