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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.config.MistyConfig;
import online.mistylauncher.client.draw.Sprites;
import online.mistylauncher.client.hud.HudManager;
import online.mistylauncher.client.hud.TextModule;
import online.mistylauncher.client.ui.Palette;
import online.mistylauncher.client.view.Preview;

/**
 * Saturation, as AppleSkin shows it on the hunger bar:
 * <ul>
 * <li>the saturation, the hidden food reserve the game spends before the drumsticks, as coloured
 * outlines over them (each holds 2 points, drawn by quarters);</li>
 * <li>with food in hand, what eating it would give, blinking: the drumsticks it fills and the
 * saturation it adds.</li>
 * </ul>
 * Behind the gear: the food preview, and "As text" to also show the saturation in a box ("5.0
 * saturation") placed like any module, and
 * the colour of it all.
 */
public final class SaturationModule extends TextModule {
	private static final String COLOR = "color";
	private static final String TEXT = "text";
	private static final String PREVIEW = "preview";
	/** Yellow, the colour of the saturation in AppleSkin. */
	private static final int DEFAULT_COLOR = 3;
	/** The same on the hunger bar, as dark as its outlines are in AppleSkin. */
	private static final int GOLD = 0xC2A100;
	private static final int ICON = 9;
	/** AppleSkin's saturation outlines (Unlicense): a quarter, a half, three quarters, full; 9 × 9 each. */
	private static final Identifier OUTLINES = MistyClient.id("textures/gui/saturation.png");
	private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
	private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
	private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
	/** One blink of the food preview, as AppleSkin's (32 ticks). */
	private static final long BLINK_MS = 1600;

	public SaturationModule() {
		super("saturation", new MistyConfig.Module(false, 6, 4, -40), 60);
	}

	@Override
	public List<Setting> settings() {
		return List.of(new Setting(PREVIEW, true), new Setting(TEXT, false));
	}

	@Override
	public Tint tint() {
		return new Tint(COLOR, DEFAULT_COLOR);
	}

	/** A sample out of a world. */
	private static float level(final Minecraft minecraft) {
		return minecraft.player == null ? 5.0F : minecraft.player.getFoodData().getSaturationLevel();
	}

	@Override
	public Preview preview(final Sprites sprites) {
		Minecraft minecraft = Minecraft.getInstance();
		return Preview.value(Preview.said(() -> Math.round(level(minecraft) * 10.0F), tenths -> String.format(Locale.ROOT, "%.1f", tenths / 10.0F)), null)
			.after(sprites.item(48.0F, "item/cooked_chicken"), () -> true).tint(this::color);
	}

	private int color() {
		return Palette.color(this.state().value(COLOR, DEFAULT_COLOR));
	}

	/** The box only "as text"; the bar overlay does not need it. */
	@Override
	public boolean available(final Minecraft minecraft) {
		return minecraft.player != null && this.setting(TEXT);
	}

	@Override
	protected Component text(final Minecraft minecraft, final boolean preview) {
		return value(String.format(Locale.ROOT, "%.1f", level(minecraft)), this.color(), "saturation");
	}

	/** The module, when it is switched on. */
	private static SaturationModule enabled() {
		if (!MistyClient.config().hud) {
			return null;
		}
		for (var module : HudManager.modules()) {
			if (module instanceof SaturationModule saturation && saturation.state().enabled) {
				return saturation;
			}
		}
		return null;
	}

	/** What the food in hand gives, or null: nothing to eat, or the player can't eat it now. */
	private static FoodProperties held(final Player player) {
		for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
			FoodProperties food = online.mistylauncher.client.compat.Versions.food(stack);
			if (food != null) {
				return player.canEat(food.canAlwaysEat()) ? food : null;
			}
		}
		return null;
	}

	/** AppleSkin's blink: fades in, stays, fades out, stays off, 0 to 1. */
	private static float blink() {
		float t = (System.currentTimeMillis() % BLINK_MS) / (float) BLINK_MS;
		float wave = t < 0.5F ? -0.5F + t * 4.0F : 1.5F - (t - 0.5F) * 4.0F;
		return Math.max(0.0F, Math.min(1.0F, wave));
	}

	private static int white(final float alpha) {
		return Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24 | 0xFFFFFF;
	}

	/** The colour of the outlines, this visible: the one chosen, and for the first one AppleSkin's gold. */
	private int outline(final float alpha) {
		int color = this.state().value(COLOR, DEFAULT_COLOR) == DEFAULT_COLOR ? GOLD : this.color();
		return white(alpha) & 0xFF000000 | color & 0xFFFFFF;
	}

	/** Left of drumstick {@code i} (0: the rightmost), as the game lays out the hunger bar. */
	private static int drumstick(final int xRight, final int i) {
		return xRight - i * 8 - 9;
	}

	/**
	 * After the game drew the hunger bar ({@code xRight}: its right end, {@code yLine}: its top):
	 * the food in hand blinking over it, then the saturation's golden outlines.
	 */
	public static void overlay(final GuiGraphicsExtractor graphics, final Player player, final int yLine, final int xRight) {
		SaturationModule module = enabled();
		if (module == null) {
			return;
		}
		int food = player.getFoodData().getFoodLevel();
		float saturation = player.getFoodData().getSaturationLevel();
		FoodProperties held = module.setting(PREVIEW) ? held(player) : null;
		if (held == null) {
			outlines(graphics, xRight, yLine, saturation, 0.0F, module.outline(1.0F));
			return;
		}
		// eating it: the food goes up (20 at most), then the saturation, never above the food
		int fed = Math.min(20, food + online.mistylauncher.client.compat.Versions.nutrition(held));
		float sated = Math.max(0.0F, Math.min(saturation + online.mistylauncher.client.compat.Versions.saturation(held), fed));
		float alpha = blink();
		for (int i = food / 2; i < (fed + 1) / 2; i++) {
			int x = drumstick(xRight, i);
			Gui2D.sprite(graphics, FOOD_EMPTY, x, yLine, ICON, ICON, white(alpha * 0.25F));
			Gui2D.sprite(graphics, i * 2 + 1 == fed ? FOOD_HALF : FOOD_FULL, x, yLine, ICON, ICON, white(alpha));
		}
		outlines(graphics, xRight, yLine, saturation, 0.0F, module.outline(1.0F));
		outlines(graphics, xRight, yLine, sated, saturation, module.outline(alpha));
	}

	/**
	 * The saturation outlines from {@code from} to {@code to} points, right to left, 2 points a
	 * drumstick: a full outline per 2, the last one by quarters (AppleSkin's icons).
	 */
	private static void outlines(final GuiGraphicsExtractor graphics, final int xRight, final int yLine, final float to, final float from,
		final int color) {
		float level = Math.max(0.0F, Math.min(20.0F, to));
		int first = (int) Math.max(0.0F, from / 2.0F);
		int last = (int) Math.ceil(level / 2.0F);
		for (int i = first; i < last; i++) {
			float held = level / 2.0F - i;
			int quarter = held >= 1.0F ? 3 : held > 0.5F ? 2 : held > 0.25F ? 1 : 0;
			Gui2D.blit(graphics, OUTLINES, drumstick(xRight, i), yLine, quarter * ICON, 0.0F, ICON, ICON, ICON, ICON, 4 * ICON, ICON,
				color);
		}
	}
}
