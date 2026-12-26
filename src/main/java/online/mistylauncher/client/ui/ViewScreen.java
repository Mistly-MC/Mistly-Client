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

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Painter;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.menu.MistyMenuScreen;
import online.mistylauncher.client.menu.MistyTitle;
import online.mistylauncher.client.view.Panel;
import online.mistylauncher.client.view.Spot;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * A screen of Mistly that is a {@link Panel}: the view draws everything, the game's widgets lie on
 * its places ({@link Spots}) for the clicks, the keyboard and the narrator. The view is kept from an
 * opening to the next, with its pictures: a second opening costs nothing.
 */
public abstract class ViewScreen extends MistyScreen {
	private final Panel view;
	protected final Spots spots = new Spots();
	/** The places of the view changed: the widgets go on them before the next frame. */
	private boolean stale;

	protected ViewScreen(final Component title, final @Nullable Screen parent, final Panel view) {
		super(title, parent);
		this.view = view;
	}

	/** The language of the game, for the dates. */
	static Locale locale() {
		return Locale.forLanguageTag(Minecraft.getInstance().options.languageCode.replace('_', '-'));
	}

	/** Puts what it shows in the view, and opens it. Not again when one comes back to it from another screen. */
	protected abstract void fill();

	/** A frame of the view; what the game draws in it goes to {@link Painter#graphics}. */
	protected abstract void draw(Canvas canvas, float time, float mouseX, float mouseY);

	/** Called by the view, sometimes in the middle of a click: the widgets are changed later. */
	final void changed() {
		this.stale = true;
	}

	@Override
	protected void init() {
		if (this.view.owner != this) {
			this.view.owner = this;
			this.fill();
		}
		this.spots.put(this.view, this::addRenderableWidget);
		this.stale = false;
	}

	// ── drawing ──

	/** Out of a world, the menu under this screen and those it was opened from stays behind; null: they have a background of their own. */
	private @Nullable Screen menu() {
		if (this.minecraft.level != null || !MistyClient.config().customMenu) {
			return null;
		}
		Screen under = this.parent;
		while (under instanceof MistyScreen screen) {
			under = screen.parent;
		}
		return under instanceof MistyMenuScreen || under instanceof TitleScreen ? under : null;
	}

	/** It has you in 3D: the menu behind does not then, the game keeps one such picture a frame. */
	protected boolean hasYou() {
		return false;
	}

	@Override
	protected float veil() {
		// the game blurs what is behind since 1.20.5
		//? if >=1.20.5 {
		return 0.38F;
		//?} else {
		/*return 0.6F;
		*///?}
	}

	//? if >=1.20.2 {
	@Override
	//?}
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		Screen menu = this.menu();
		if (menu == null) {
			super.extractBackground(graphics, mouseX, mouseY, a);
			return;
		}
		// no mouse for it: nothing lights up under the panel
		MistyTitle.without = this.hasYou();
		//? if >=1.20 {
		menu.extractRenderState(graphics, -1, -1, a);
		//?} else {
		/*menu.render(graphics.pose(), -1, -1, a);
		*///?}
		MistyTitle.without = false;
		//? if >=1.21.6 {
		// only what is in the layers before is blurred
		graphics.nextStratum();
		this.extractBlurredBackground(graphics);
		//?} else {
		/*graphics.flush();
		//? if >=1.20.5
		/^this.extractBlurredBackground(a);^/
		// your 3D is drawn in depth: the panel would go through it
		com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
		*///?}
		graphics.fill(0, 0, this.width, this.height, Ui.alpha(View.BLACK, this.veil()));
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		if (this.stale) {
			Spot on = this.spots.focused();
			this.rebuildWidgets();
			this.spots.focus(this, on);
		}
		super.extractRenderState(graphics, mouseX, mouseY, a);
		// under the emote wheel, the mouse is not for it
		boolean mouse = mouseX >= 0;
		this.draw(Painter.begin(graphics), View.clock(), mouse ? Painter.mouseX() : -1.0F, mouse ? Painter.mouseY() : -1.0F);
		Painter.end();
		this.spots.follow();
	}

	// ── the mouse and the keys ──

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		this.view.scroll((float)scrollY);
		return true;
	}

	/** Escape: from a page of the panel to the one before, then out. */
	@Override
	public void onClose() {
		if (!this.view.back()) {
			super.onClose();
		}
	}

	/** Out, whatever the page. */
	protected final void close() {
		super.onClose();
	}

	@Override
	public void removed() {
		this.view.leave();
		MistyClient.config().save();
	}
}
