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

package online.mistylauncher.legacy.ui;

import net.minecraft.client.gui.GuiScreen;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.menu.MistyBackground;
import online.mistylauncher.legacy.menu.MistyTitle;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/** A screen of Mistly, over the game or over the menu it was opened from: Escape goes back there. */
public abstract class MistyScreen extends GuiScreen {
	protected final GuiScreen parent;

	protected MistyScreen(final GuiScreen parent) {
		this.parent = parent;
	}

	/** Back to where it was opened from. */
	protected void close() {
		this.mc.displayGuiScreen(this.parent);
	}

	@Override
	protected void keyTyped(final char typed, final int key) {
		if (key == Keyboard.KEY_ESCAPE) {
			this.close();
		}
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	// ── what is behind ──

	/** How dark what is behind gets, from 0 to 1. */
	protected float veil() {
		return 0.6F;
	}

	/** It has you in 3D: the menu behind it does not then. */
	protected boolean hasYou() {
		return false;
	}

	/** Out of a world, the menu under this screen and those it was opened from stays behind; null: there is none. */
	private MistyTitle menu() {
		if (this.mc.theWorld != null || !Config.get().customMenu) {
			return null;
		}
		GuiScreen under = this.parent;
		while (under instanceof MistyScreen) {
			under = ((MistyScreen)under).parent;
		}
		return under instanceof MistyTitle ? (MistyTitle)under : null;
	}

	/** The game, the menu, or the clouds of Mistly's background, darker. */
	protected final void drawBehind(final float partial) {
		MistyTitle menu = this.menu();
		if (menu != null) {
			// no mouse for it: nothing lights up under the panel
			MistyTitle.without = this.hasYou();
			menu.drawScreen(-1, -1, partial);
			MistyTitle.without = false;
			// your 3D is drawn in depth: the panel would go through it
			GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
		} else if (this.mc.theWorld == null) {
			MistyBackground.draw();
			return;
		}
		Ui.fill(0, 0, this.width, this.height, Ui.alpha(View.BLACK, this.veil()));
	}
}
