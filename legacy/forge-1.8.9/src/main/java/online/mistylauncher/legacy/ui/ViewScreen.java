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

import java.io.IOException;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.view.Panel;
import online.mistylauncher.client.view.View;
import online.mistylauncher.legacy.Config;
import online.mistylauncher.legacy.compat.Painter;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * A screen of Mistly that is a {@link Panel}: the view draws everything, {@link Spots} gives its
 * places the mouse and the keyboard. The view is kept from an opening to the next, with its pictures:
 * a second opening costs nothing.
 */
public abstract class ViewScreen extends MistyScreen {
	private final Panel view;
	protected final Spots spots;

	protected ViewScreen(final GuiScreen parent, final Panel view) {
		super(parent);
		this.view = view;
		this.spots = new Spots(view);
	}

	/** The language of the game, for the dates. */
	static Locale locale() {
		return Locale.forLanguageTag(Minecraft.getMinecraft().gameSettings.language.replace('_', '-'));
	}

	/** Puts what it shows in the view, and opens it. Not again when one comes back to it from another screen. */
	protected abstract void fill();

	/** A frame of the view. */
	protected abstract void draw(Canvas canvas, float time, float mouseX, float mouseY);

	/** Called by the view when its places are others; {@link Spots} looks at them at each frame. */
	protected final void changed() {
	}

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		if (this.view.owner != this) {
			this.view.owner = this;
			this.fill();
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partial) {
		this.drawBehind(partial);
		// under the emote wheel, the mouse is not for it
		boolean mouse = mouseX >= 0;
		this.draw(Painter.begin(), View.clock(), mouse ? Painter.mouseX() : -1.0F, mouse ? Painter.mouseY() : -1.0F);
		Painter.end();
		this.spots.follow();
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			this.view.scroll(wheel / 120.0F);
		}
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
		if (button == 0) {
			this.spots.click();
		}
	}

	/** Escape: from a page of the panel to the one before, then out. */
	protected final void back() {
		if (!this.view.back()) {
			this.close();
		}
	}

	@Override
	protected void keyTyped(final char typed, final int key) {
		if (key == Keyboard.KEY_ESCAPE) {
			this.back();
		} else {
			this.spots.typed(typed, key);
		}
	}

	@Override
	public void onGuiClosed() {
		this.view.leave();
		Config.save();
		Keyboard.enableRepeatEvents(false);
	}
}
