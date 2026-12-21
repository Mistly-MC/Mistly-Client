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

package online.mistylauncher.client.mixin;

import online.mistylauncher.client.compat.Versions;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.ui.MistyButton;
import online.mistylauncher.client.ui.MistySettingsScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A way into the Misty settings and conversations from the pause menu, in the top-right corner, and the Mistly players of the server under them. */
@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen {
	@Shadow
	@Final
	private boolean showPauseMenu;

	private PauseScreenMixin(final Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void misty$button(final CallbackInfo ci) {
		if (this.showPauseMenu) {
			Component label = Component.translatable("misty.settings.title");
			int width = this.font.width(label) + 16;
			this.addRenderableWidget(new MistyButton(this.width - width - 8, 8, width, 18, label, () -> Versions.setScreen(new MistySettingsScreen(this))));
			// the Mistly conversations, next to it (as Essential's)
			Component chats = Component.translatable("misty.chats.button");
			int chatsWidth = this.font.width(chats) + 16;
			this.addRenderableWidget(new MistyButton(this.width - width - 8 - 4 - chatsWidth, 8, chatsWidth, 18, chats,
				() -> Versions.setScreen(new online.mistylauncher.client.ui.ConversationsScreen(null, this)))
				.badge(online.mistylauncher.client.net.MistyNetwork::hasUnread));
			// the Mistly players of this server, under the two buttons
			if (this.minecraft.getSingleplayerServer() == null && online.mistylauncher.client.MistyClient.config().nearbyList) {
				online.mistylauncher.client.ui.NearbyPanel.add(this, this::addRenderableWidget, this.width - 8, 8 + 18 + 8, 150);
			}
		}
	}
}
