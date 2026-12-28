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

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.view.Slide;

/** The game's slider on a {@link Slide} of a view: the mouse drags it, the left and right keys move it by steps. */
final class SpotSlider extends AbstractSliderButton implements SpotWidget {
	/** The game counts from half a handle in from each end; the view, from its ends. */
	private static final int HALF_HANDLE = 4;

	private final Slide slide;
	private String said = "";

	SpotSlider(final Slide slide) {
		super(0, 0, 0, 0, Component.literal(slide.label), slide.part());
		this.slide = slide;
	}

	@Override
	public void size(final int width, final int height) {
		this.width = width;
		this.height = height;
	}

	@Override
	public int past() {
		return HALF_HANDLE;
	}

	@Override
	public void refresh() {
		this.value = this.slide.part();
		String said = this.slide.said();
		if (!said.equals(this.said)) {
			this.said = said;
			this.setMessage(Component.literal(this.slide.label + ": " + said));
		}
	}

	@Override
	protected void applyValue() {
		this.slide.put((float)this.value);
	}

	@Override
	protected void updateMessage() {
	}

	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		return this.isMouseOver(event.x(), event.y()) && Spots.takes(this.slide) && super.mouseClicked(event, doubleClick);
	}
	//?} else {
	/*@Override
	public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
		return this.isMouseOver(mouseX, mouseY) && Spots.takes(this.slide) && super.mouseClicked(mouseX, mouseY, button);
	}
	*///?}

	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		if (event.isLeft() || event.isRight()) {
			this.slide.step(event.isLeft() ? -1 : 1);
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT) {
			this.slide.step(keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT ? -1 : 1);
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

	@Override
	public void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		//? if >=1.21.9 {
		if (this.isHovered()) {
			graphics.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.RESIZE_EW);
		}
		//?}
	}
}
