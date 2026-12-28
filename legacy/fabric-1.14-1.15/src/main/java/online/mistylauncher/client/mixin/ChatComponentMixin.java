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

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.hud.ChatLog;
import online.mistylauncher.client.hud.modules.ChatModule;
import online.mistylauncher.client.social.Badge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Misty cloud in front of what the Misty players say in the chat, and the chat where the player wants it ({@link ChatModule}). */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin implements ChatLog {
	@Shadow
	@Final
	private List<?> trimmedMessages;
	@Shadow
	private int chatScrollbarPos;
	@Unique
	private boolean misty$moved;

	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;I)V", at = @At("HEAD"), argsOnly = true)
	private Component misty$badge(final Component message) {
		online.mistylauncher.client.features.KillSound.chat(message);
		return Badge.chat(message);
	}

	@Override
	public List<?> misty$lines() {
		return this.trimmedMessages;
	}

	@Override
	public int misty$scroll() {
		return this.chatScrollbarPos;
	}

	@Inject(method = "render", at = @At("HEAD"))
	private void misty$move(final CallbackInfo ci) {
		this.misty$moved = ChatModule.place();
		if (this.misty$moved) {
			RenderSystem.pushMatrix();
			// the game has gone down to its place
			RenderSystem.translatef(ChatModule.x(), ChatModule.y(Minecraft.getInstance().getWindow().getGuiScaledHeight() - 48), 0.0F);
			RenderSystem.scalef(ChatModule.size(), ChatModule.size(), 1.0F);
		}
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void misty$moved(final CallbackInfo ci) {
		if (this.misty$moved) {
			this.misty$moved = false;
			RenderSystem.popMatrix();
		}
	}

	@ModifyVariable(method = "getClickedComponentAt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double misty$clickX(final double x) {
		return ChatModule.gameX(x);
	}

	@ModifyVariable(method = "getClickedComponentAt", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private double misty$clickY(final double y) {
		return ChatModule.gameY(y);
	}
}
