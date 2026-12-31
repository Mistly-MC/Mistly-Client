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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.TranslatableComponent;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.compat.Versions;

/** The question before the pause menu's Disconnect, or Save and Quit to Title (option {@code confirmLeave}, off at first). */
public final class ConfirmLeave {
	/** The answers wait for this many ticks: a double click must not answer. */
	private static final int WAIT = 10;

	private ConfirmLeave() {
	}

	/** True: it is one of those buttons, and the question is asked instead. {@code leave}: what the button does. */
	public static boolean asks(final Button button, final Runnable leave) {
		if (!MistyClient.config().confirmLeave) {
			return false;
		}
		Screen pause = Minecraft.getInstance().screen;
		if (!(pause instanceof PauseScreen)) {
			return false;
		}
		String text = button.getMessage();
		if (!text.equals(I18n.get("menu.disconnect")) && !text.equals(I18n.get("menu.returnToMenu"))) {
			return false;
		}
		String where = Minecraft.getInstance().getSingleplayerServer() != null ? "misty.leave.world" : "misty.leave.server";
		ConfirmScreen question = new ConfirmScreen(yes -> {
			if (yes) {
				leave.run();
			} else {
				Versions.setScreen(pause);
			}
		}, new TranslatableComponent(where), new TranslatableComponent(where + ".text"), I18n.get("misty.leave.yes"), I18n.get("misty.leave.no"));
		Versions.setScreen(question);
		question.setDelay(WAIT);
		return true;
	}
}
