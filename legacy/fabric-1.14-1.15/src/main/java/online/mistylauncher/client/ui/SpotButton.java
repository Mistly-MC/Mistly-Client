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

import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.resources.language.I18n;
import online.mistylauncher.client.view.Spot;

/** The game's button on a place of a view: its click and its sound, Tab and the narrator. */
final class SpotButton extends AbstractButton implements SpotWidget {
	private final Spot spot;
	private boolean on;

	SpotButton(final Spot spot) {
		super(0, 0, 0, 0, spot.label);
		this.spot = spot;
		if (spot.on != null) {
			this.on = spot.on.getAsBoolean();
			this.say();
		}
	}

	/** A switch says if it is on. */
	private void say() {
		this.setMessage(this.spot.label + ": " + I18n.get(this.on ? "options.on" : "options.off"));
	}

	@Override
	public void size(final int width, final int height) {
		this.width = width;
		this.height = height;
	}

	@Override
	public void refresh() {
		if (this.spot.on != null && this.spot.on.getAsBoolean() != this.on) {
			this.on = !this.on;
			this.say();
		}
	}

	@Override
	public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
		return this.isMouseOver(mouseX, mouseY) && Spots.takes(this.spot) && super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void onPress() {
		this.spot.action.run();
	}

	@Override
	public void renderButton(final int mouseX, final int mouseY, final float a) {
	}
}
