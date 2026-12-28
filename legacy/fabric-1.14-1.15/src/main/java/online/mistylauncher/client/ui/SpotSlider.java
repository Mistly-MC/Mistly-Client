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

import net.minecraft.client.gui.components.AbstractSliderButton;
import online.mistylauncher.client.view.Slide;

/** The game's slider on a {@link Slide} of a view: the mouse drags it, the left and right keys move it by steps. */
final class SpotSlider extends AbstractSliderButton implements SpotWidget {
	/** The game counts from half a handle in from each end; the view, from its ends. */
	private static final int HALF_HANDLE = 4;

	private final Slide slide;
	private String said = "";

	SpotSlider(final Slide slide) {
		super(0, 0, 0, 0, slide.part());
		this.slide = slide;
		this.setMessage(slide.label);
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
			this.setMessage(this.slide.label + ": " + said);
		}
	}

	@Override
	protected void applyValue() {
		this.slide.put((float)this.value);
	}

	@Override
	protected void updateMessage() {
	}

	@Override
	public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
		return this.isMouseOver(mouseX, mouseY) && Spots.takes(this.slide) && super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT) {
			this.slide.step(keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT ? -1 : 1);
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void renderButton(final int mouseX, final int mouseY, final float a) {
	}
}
