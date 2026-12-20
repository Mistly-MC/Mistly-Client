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

package online.mistylauncher.client.ui;

import online.mistylauncher.client.compat.Gui2D;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;

import java.lang.Object;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;

/** Button of the Misty screens: frosted glass, accent bar on hover. */
public class MistyButton extends AbstractButton {
	private final Runnable onPress;
	private boolean primary;
	private boolean alignLeft;
	private @Nullable ResourceLocation icon;
	private @Nullable ResourceLocation texture;
	private boolean cloud;
	private @Nullable BooleanSupplier selected;
	private @Nullable BooleanSupplier badge;

	public MistyButton(final int x, final int y, final int width, final int height, final Component message, final Runnable onPress) {
		super(x, y, width, height, online.mistylauncher.client.compat.Texts.str(message));
		this.onPress = onPress;
	}

	/** Filled with the accent colour: the main action of a screen. */
	public MistyButton primary() {
		this.primary = true;
		return this;
	}

	/** Label on the left, after an accent bar: the entries of the main menu. */
	public MistyButton alignLeft() {
		this.alignLeft = true;
		return this;
	}

	/** A sprite of the GUI atlas instead of the label (the label stays for the narrator). */
	public MistyButton icon(final ResourceLocation sprite) {
		this.icon = sprite;
		return this;
	}

	/** A 16 × 16 texture (the Misty icons) instead of the label (the label stays for the narrator). */
	public MistyButton texture(final ResourceLocation texture) {
		this.texture = texture;
		return this;
	}

	/** The Misty cloud instead of the label. */
	public MistyButton cloud() {
		this.cloud = true;
		return this;
	}

	/** Drawn as chosen while this holds: tabs. */
	/** A red dot in the corner while {@code shown} says so (a friend wrote). */
	public MistyButton badge(final BooleanSupplier shown) {
		this.badge = shown;
		return this;
	}

	public MistyButton selectedWhen(final BooleanSupplier selected) {
		this.selected = selected;
		return this;
	}

	@Override
	public void onPress() {
		this.onPress.run();
	}

	@Override
	public void renderButton(final int mouseX, final int mouseY, final float a) { GuiGraphics graphics = new GuiGraphics();
		this.renderContents(graphics);
		if (this.badge != null && this.badge.getAsBoolean()) {
			int bx = this.x + this.getWidth() - 6;
			int by = this.y + 1;
			graphics.fill(bx + 1, by, bx + 4, by + 5, 0xFFFF4D5E);
			graphics.fill(bx, by + 1, bx + 5, by + 4, 0xFFFF4D5E);
		}
	}

	private void renderContents(final GuiGraphics graphics) {
		Font font = Minecraft.getInstance().font;
		int x = this.x;
		int y = this.y;
		int width = this.getWidth();
		int height = this.height;
		boolean hot = this.active && this.isHovered();
		boolean chosen = this.selected != null && this.selected.getAsBoolean();

		int background;
		int textColor;
		if (this.primary || chosen) {
			background = hot ? Ui.FILL_HOVER : Ui.FILL;
			textColor = Ui.INK;
		} else {
			background = hot ? Ui.GLASS_HOVER : Ui.GLASS;
			textColor = this.active ? (hot ? 0xFFFFFFFF : Ui.TEXT) : Ui.DIM;
		}
		Ui.card(graphics, x, y, width, height, Ui.alpha(background, this.alpha), Ui.alpha(hot ? Ui.ACCENT : Ui.BORDER, this.alpha * (hot ? 0.6F : 1.0F)));

		if (this.cloud) {
			int size = Math.min(width, height) - 6;
			Ui.logo(graphics, x + (width - size) / 2, y + (height - size) / 2, size);
			return;
		}
		if (this.texture != null) {
			int size = Math.min(width, height) - 4;
			Gui2D.blit(graphics, this.texture, x + (width - size) / 2, y + (height - size) / 2, 0.0F, 0.0F, size, size, 16, 16, 16, 16);
			return;
		}
		if (this.icon != null) {
			int size = Math.min(width, height) - 5;
			Gui2D.sprite(graphics, this.icon, x + (width - size) / 2, y + (height - size) / 2, size, size);
			return;
		}
		int textY = y + (height - 8) / 2;
		if (this.alignLeft) {
			if (hot) {
				graphics.fill(x + 1, y + 3, x + 3, y + height - 3, Ui.ACCENT);
			}
			graphics.drawString(font, this.getMessage(), x + (hot ? 12 : 9), textY, Ui.alpha(textColor, this.alpha), false);
		} else {
			Ui.centered(graphics, font, this.getMessage(), x + width / 2, textY, Ui.alpha(textColor, this.alpha));
		}
	}

	
}
