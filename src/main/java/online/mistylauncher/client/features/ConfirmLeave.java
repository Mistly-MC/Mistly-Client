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
import net.minecraft.network.chat.Component;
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
		Screen pause = Versions.screen();
		if (!(pause instanceof PauseScreen)) {
			return false;
		}
		String text = button.getMessage().getString();
		if (!text.equals(Component.translatable("menu.disconnect").getString()) && !text.equals(Component.translatable("menu.returnToMenu").getString())) {
			return false;
		}
		String where = Minecraft.getInstance().getSingleplayerServer() != null ? "misty.leave.world" : "misty.leave.server";
		ConfirmScreen question = new ConfirmScreen(yes -> {
			if (yes) {
				leave.run();
			} else {
				Versions.setScreen(pause);
			}
		}, Component.translatable(where), Component.translatable(where + ".text"), Component.translatable("misty.leave.yes"), Component.translatable("misty.leave.no"));
		Versions.setScreen(question);
		question.setDelay(WAIT);
		return true;
	}
}
