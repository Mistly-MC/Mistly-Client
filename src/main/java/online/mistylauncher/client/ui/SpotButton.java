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
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.view.Spot;

/** The game's button on a place of a view: its click and its sound, Tab and the narrator. */
final class SpotButton extends AbstractButton implements SpotWidget {
	private final Spot spot;
	private boolean on;

	SpotButton(final Spot spot) {
		super(0, 0, 0, 0, Component.literal(spot.said == null ? spot.label : spot.said));
		this.spot = spot;
		if (spot.on != null) {
			this.on = spot.on.getAsBoolean();
			this.say();
		}
	}

	/** A switch says if it is on. */
	private void say() {
		this.setMessage(CommonComponents.optionStatus(Component.literal(this.spot.label), this.on));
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

	//? if >=1.21.9 {
	@Override
	public boolean mouseClicked(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		return this.isMouseOver(event.x(), event.y()) && Spots.takes(this.spot) && super.mouseClicked(event, doubleClick);
	}
	//?} else {
	/*@Override
	public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
		return this.isMouseOver(mouseX, mouseY) && Spots.takes(this.spot) && super.mouseClicked(mouseX, mouseY, button);
	}
	*///?}

	@Override
	public void onPress(final InputWithModifiers input) {
		this.spot.action.run();
	}

	@Override
	protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
