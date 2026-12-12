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

package online.mistylauncher.client.features;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import online.mistylauncher.client.ui.MistyScreen;
import online.mistylauncher.client.ui.Ui;

/**
 * The emote wheel: the emotes around the middle of the screen, the one in the mouse's direction
 * picked. Held key (B by default): released, it plays the picked emote; a short press keeps the
 * wheel open, to click one. Escape or a right click closes it. The game goes on behind it; in a
 * menu (the title screen, the wardrobe), the menu stays behind it and your player there plays it.
 */
public final class EmoteWheelScreen extends MistyScreen {
	private static final int RADIUS = 66;
	private static final int CARD_WIDTH = 74;
	private static final int CARD_HEIGHT = 20;
	/** Around the middle, no emote is picked. */
	private static final int DEAD_ZONE = 16;
	private static final long OPENING_MS = 140;

	private final long openedAt = Util.getMillis();
	/** The emote in the mouse's direction (-1: none). */
	private int picked = -1;

	/** {@code parent}: the menu it opens over (null: in game). */
	public EmoteWheelScreen(final net.minecraft.client.gui.screens.@org.jspecify.annotations.Nullable Screen parent) {
		super(Component.translatable("misty.emote.wheel"), parent);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		if (this.parent == null) {
			super.extractBackground(graphics, mouseX, mouseY, a);
			return;
		}
		// over a menu: the menu as it is (its player plays the emote once picked), a little veiled
		//? if >=1.20 {
		this.parent.extractRenderState(graphics, -1, -1, a);
		//?} else {
		/*this.parent.render(graphics.pose(), -1, -1, a);
		*///?}
		// before 1.21.6, its player preview is drawn in depth: the wheel would go behind it
		//? if <1.21.6 {
		/*graphics.flush();
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
		*///?}
		graphics.fill(0, 0, this.width, this.height, Ui.alpha(Ui.INK, 0.35F));
	}

	@Override
	protected float veil() {
		return 0.25F;
	}

	@Override
	protected boolean blur() {
		return false;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int centerX = this.width / 2;
		int centerY = this.height / 2;
		this.picked = this.pickedAt(mouseX - centerX, mouseY - centerY);
		// opening: the emotes slide out from the middle
		float t = Math.clamp((Util.getMillis() - this.openedAt) / (float)OPENING_MS, 0.0F, 1.0F);
		float radius = RADIUS * (0.55F + 0.45F * (1.0F - (1.0F - t) * (1.0F - t)));

		// a dotted line from the middle to the picked emote
		if (this.picked >= 0) {
			Emotes.Emote emote = Emotes.ALL.get(this.picked);
			double angle = angle(this.picked);
			for (int d = 12; d < radius - 12; d += 4) {
				int x = centerX + (int)Math.round(Math.cos(angle) * d);
				int y = centerY + (int)Math.round(Math.sin(angle) * d);
				graphics.fill(x - 1, y - 1, x + 1, y + 1, Ui.alpha(emote.color(), 0.8F));
			}
		}

		for (int i = 0; i < Emotes.ALL.size(); i++) {
			Emotes.Emote emote = Emotes.ALL.get(i);
			double angle = angle(i);
			int x = centerX + (int)Math.round(Math.cos(angle) * radius) - CARD_WIDTH / 2;
			int y = centerY + (int)Math.round(Math.sin(angle) * radius) - CARD_HEIGHT / 2;
			boolean on = i == this.picked;
			Ui.card(graphics, x, y, CARD_WIDTH, CARD_HEIGHT, on ? Ui.GLASS_HOVER : Ui.GLASS, on ? emote.color() : Ui.BORDER);
			graphics.fill(x + 6, y + 8, x + 10, y + 12, emote.color());
			Component name = emote.name();
			graphics.text(this.font, name, x + 14 + (CARD_WIDTH - 18 - this.font.width(name)) / 2, y + 6, on ? Ui.TEXT : Ui.MUTED, false);
		}

		// the middle: the picked emote, or the wheel's name
		Ui.card(graphics, centerX - 22, centerY - 10, 44, 20, Ui.SURFACE, this.picked >= 0 ? Emotes.ALL.get(this.picked).color() : Ui.BORDER);
		int dot = this.picked >= 0 ? Emotes.ALL.get(this.picked).color() : Ui.ACCENT;
		graphics.fill(centerX - 1, centerY - 4, centerX + 1, centerY + 4, dot);
		graphics.fill(centerX - 4, centerY - 1, centerX + 4, centerY + 1, dot);

		// how to use it, above the wheel (under it, it would cover the hotbar)
		KeyMapping key = Emotes.key();
		Component hint = Component.translatable("misty.emote.hint", key != null ? key.getTranslatedKeyMessage() : Component.literal("B"));
		int hintWidth = this.font.width(hint) + 12;
		int hintY = Math.max(2, centerY - RADIUS - CARD_HEIGHT / 2 - 18);
		Ui.panel(graphics, centerX - hintWidth / 2, hintY, hintWidth, 13, Ui.SURFACE);
		Ui.centered(graphics, this.font, hint, centerX, hintY + 3, Ui.MUTED);
	}

	/** Angle of the emote {@code index} (radians): the first at the top, then clockwise. */
	private static double angle(final int index) {
		return -Math.PI / 2 + index * (2 * Math.PI / Emotes.ALL.size());
	}

	/** The emote in the direction of (dx, dy) from the middle, -1 near the middle. */
	private int pickedAt(final double dx, final double dy) {
		if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) {
			return -1;
		}
		double step = 2 * Math.PI / Emotes.ALL.size();
		double angle = Math.atan2(dy, dx) + Math.PI / 2 + step / 2;
		angle = (angle % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI);
		return (int)(angle / step) % Emotes.ALL.size();
	}

	/** Plays the picked emote and closes the wheel. False: nothing picked. */
	private boolean playPicked() {
		if (this.picked < 0) {
			return false;
		}
		Emotes.Emote emote = Emotes.ALL.get(this.picked);
		this.onClose();
		Emotes.play(emote);
		return true;
	}

	/** A click: left plays the picked emote, right closes. */
	private boolean click(final int button) {
		if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
			this.onClose();
			return true;
		}
		return button == InputConstants.MOUSE_BUTTON_LEFT && this.playPicked();
	}

	// The input events: one object since 1.21.9, the position, button and keys before
	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		return this.click(event.button()) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyReleased(final net.minecraft.client.input.KeyEvent event) {
		KeyMapping key = Emotes.key();
		if (key != null && key.matches(event) && this.playPicked()) {
			return true;
		}
		return super.keyReleased(event);
	}
	//?} else {
	/*@Override
	public boolean mouseClicked(final double x, final double y, final int button) {
		return this.click(button) || super.mouseClicked(x, y, button);
	}

	@Override
	public boolean keyReleased(final int keyCode, final int scanCode, final int modifiers) {
		KeyMapping key = Emotes.key();
		if (key != null && key.matches(keyCode, scanCode) && this.playPicked()) {
			return true;
		}
		return super.keyReleased(keyCode, scanCode, modifiers);
	}
	*///?}
}
