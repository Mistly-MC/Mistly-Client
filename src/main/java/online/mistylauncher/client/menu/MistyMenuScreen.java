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

package online.mistylauncher.client.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.MistyClient;
import org.jspecify.annotations.Nullable;

/**
 * The Mistly menu, as a screen of its own. It is not the game's title screen, so the mods that change
 * or replace the title screen (a modpack's menu, FancyMenu layouts, buttons added to the title
 * screen…) never touch it: while the Mistly menu is on, it shows in every modpack, whatever other
 * mods do (see {@link TitleGuard}). Turned off, the game's title screen comes back, with what the
 * other mods put on it.
 */
public final class MistyMenuScreen extends Screen {
	/** A title screen of the game, never shown, to ask it why multiplayer is off (account banned…). */
	private static @Nullable TitleScreen reasons;

	public MistyMenuScreen() {
		super(Component.translatable("narrator.screen.title"));
		MistyTitle.enter();
	}

	@Override
	protected void init() {
		MistyTitle.init(this, multiplayerDisabled(), this::addRenderableWidget);
	}

	@Override
	public void tick() {
		super.tick();
		// the Mistly menu turned off in its settings: the game's title screen comes back
		if (!MistyClient.config().customMenu) {
			TitleGuard.open(new TitleScreen());
		}
	}

	/** Nothing: the menu is its own background (from 1.20.2 to 1.21.5 the game would draw one over it). */
	//? if >=1.20.2 {
	@Override
	//?}
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		if (MistyTitle.stale()) {
			this.rebuildWidgets();
		}
		MistyTitle.draw(this, graphics, mouseX);
		super.extractRenderState(graphics, mouseX, mouseY, a);
	}

	// the emote key opens the emote wheel over the menu
	//? if >=1.21.9 {
	@Override
	public boolean keyPressed(final net.minecraft.client.input.KeyEvent event) {
		if (MistyTitle.hasYou() && online.mistylauncher.client.features.Emotes.menuKey(this, event)) {
			return true;
		}
		return super.keyPressed(event);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {
		if (MistyTitle.hasYou() && online.mistylauncher.client.features.Emotes.menuKey(this, keyCode, scanCode)) {
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	*///?}

	/** Like the title screen, Escape does not close it (there is nothing under it). */
	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	/** Why multiplayer is off (account banned from multiplayer…), as the game's title screen says it; null: it is on. */
	private static @Nullable Component multiplayerDisabled() {
		//? if >=1.19 {
		if (reasons == null) {
			// before 1.21.11 a screen gets the client only when it opens, and this one never opens:
			// given here, or asking it crashed the game as soon as the menu opened
			//? if <1.21.11 {
			/*reasons = new TitleScreen() {
				{
					this.minecraft = net.minecraft.client.Minecraft.getInstance();
				}
			};
			*///?} else {
			reasons = new TitleScreen();
			//?}
		}
		return ((online.mistylauncher.client.mixin.TitleScreenAccessor)reasons).misty$multiplayerDisabled();
		//?} else {
		/*return net.minecraft.client.Minecraft.getInstance().allowsMultiplayer() ? null : Component.translatable("title.multiplayer.disabled");
		*///?}
	}
}
