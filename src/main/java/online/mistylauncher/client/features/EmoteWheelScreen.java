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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.cosmetics.Extras;
import online.mistylauncher.client.ui.MistyScreen;
import online.mistylauncher.client.ui.PlayerFigure;
import online.mistylauncher.client.ui.Ui;
import online.mistylauncher.client.view.View;
import online.mistylauncher.client.view.WheelView;
import org.jspecify.annotations.Nullable;

/**
 * The emote wheel ({@link WheelView}): the emotes around the middle of the screen, the one in the
 * mouse's direction picked. Held key (B by default): released, it plays the picked emote; a short
 * press keeps the wheel open, to click one. Escape or a right click closes it. The game goes on
 * behind it; in a menu (the title screen, the wardrobe), the menu stays behind it and your player
 * there plays it.
 */
public final class EmoteWheelScreen extends MistyScreen {
	private static final WheelView VIEW = new WheelView();
	/** An emote shown in the wheel starts again after this long. */
	private static final float AGAIN = 3.0F;

	private final PlayerFigure figure = new PlayerFigure();

	/** {@code parent}: the menu it opens over (null: in game). */
	public EmoteWheelScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.emote.wheel"), parent);
		KeyMapping key = Emotes.key();
		VIEW.clear(Component.translatable("misty.emote.hint", key != null ? Versions.keyName(key) : "B").getString());
		for (Emotes.Emote emote : Emotes.ALL) {
			VIEW.emote(emote.name().getString(), Emotes.forTwo(emote) ? "users" : emote.id());
		}
		this.figure.wings = false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		if (this.parent == null) {
			super.extractBackground(graphics, mouseX, mouseY, a);
			return;
		}
		// over a menu: the menu as it is (its player plays the emote once picked), a little veiled
		// (up to 1.21.5 it draws its background itself)
		//? if >=1.21.6 {
		if (this.parent instanceof MistyScreen) {
			this.parent.extractBackground(graphics, -1, -1, a);
		}
		//?}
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
		graphics.fill(0, 0, this.width, this.height, Ui.alpha(View.BLACK, 0.45F));
	}

	@Override
	protected float veil() {
		return 0.3F;
	}

	@Override
	protected boolean blur() {
		return false;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		// over a menu, the player there is the one who plays it: the game keeps one such picture a frame
		VIEW.draw(Painter.begin(graphics), this.parent == null ? this::you : null, View.clock(), Painter.mouseX(), Painter.mouseY());
		Painter.end();
	}

	/** You in the middle, doing the emote the mouse is towards. */
	private void you(final int emote, final float seconds, final float left, final float top, final float right, final float bottom, final float feetY) {
		float unit = (float)(1.0 / this.minecraft.getWindow().getGuiScale());
		this.figure.emote = emote < 0 ? null : new Emotes.Playing(Emotes.ALL.get(emote), seconds % AGAIN);
		this.figure.draw(Painter.graphics(), Extras.outfit(), (left + right) / 2.0F * unit, feetY * unit, (feetY - top) * 0.46F * unit,
			Math.round(left * unit), Math.round(top * unit), Math.round(right * unit), Math.round(bottom * unit));
	}

	/** Plays the picked emote and closes the wheel. False: nothing picked. */
	private boolean playPicked() {
		if (VIEW.picked < 0) {
			return false;
		}
		Emotes.Emote emote = Emotes.ALL.get(VIEW.picked);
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
