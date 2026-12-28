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

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Gui2D;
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

	//? if >=26.1 {
	@ModifyVariable(method = { "addPlayerMessage", "addServerSystemMessage" }, at = @At("HEAD"), argsOnly = true)
	//?} else {
	/*@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), argsOnly = true)
	*///?}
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

	// since 1.21.11 what draws the chat also finds what one clicks in it: moved once, for both
	//? if >=1.21.11 {
	//? if >=26.1 {
	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V", at = @At("HEAD"))
	private void misty$move(final ChatComponent.ChatGraphicsAccess access, final int height, final int ticks, final ChatComponent.DisplayMode mode, final CallbackInfo ci) {
	//?} else {
	/*@Inject(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V", at = @At("HEAD"))
	private void misty$move(final ChatComponent.ChatGraphicsAccess access, final int height, final int ticks, final boolean focused, final CallbackInfo ci) {
	*///?}
		if (ChatModule.place()) {
			access.updatePose(pose -> pose.translate(ChatModule.x(), ChatModule.y(0.0F)).scale(ChatModule.size()));
		}
	}
	//?} else {
	/*@Unique
	private GuiGraphicsExtractor misty$graphics;

	//? if >=1.20.5 {
	@Inject(method = "render", at = @At("HEAD"))
	private void misty$move(final GuiGraphicsExtractor graphics, final int ticks, final int mouseX, final int mouseY, final boolean focused, final CallbackInfo ci) {
	//?} else if >=1.19.4 {
	/^@Inject(method = "render", at = @At("HEAD"))
	private void misty$move(final GuiGraphicsExtractor graphics, final int ticks, final int mouseX, final int mouseY, final CallbackInfo ci) {
	^///?} else {
	/^@Inject(method = "render", at = @At("HEAD"))
	private void misty$move(final GuiGraphicsExtractor graphics, final int ticks, final CallbackInfo ci) {
	^///?}
		this.misty$graphics = ChatModule.place() ? graphics : null;
		if (this.misty$graphics == null) {
			return;
		}
		// before 1.19 the game goes down to its place first
		//? if >=1.19 {
		float y = ChatModule.y(0.0F);
		//?} else {
		/^float y = ChatModule.y(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledHeight() - 48);
		^///?}
		//? if >=1.17 {
		Gui2D.push(graphics);
		Gui2D.translate(graphics, ChatModule.x(), y);
		Gui2D.scale(graphics, ChatModule.size(), ChatModule.size());
		//?} else {
		/^com.mojang.blaze3d.systems.RenderSystem.pushMatrix();
		com.mojang.blaze3d.systems.RenderSystem.translatef(ChatModule.x(), y, 0.0F);
		com.mojang.blaze3d.systems.RenderSystem.scalef(ChatModule.size(), ChatModule.size(), 1.0F);
		^///?}
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void misty$moved(final CallbackInfo ci) {
		if (this.misty$graphics != null) {
			//? if >=1.17 {
			Gui2D.pop(this.misty$graphics);
			//?} else {
			/^com.mojang.blaze3d.systems.RenderSystem.popMatrix();
			^///?}
			this.misty$graphics = null;
		}
	}

	//? if >=1.19 {
	@ModifyVariable(method = "screenToChatX", at = @At("HEAD"), argsOnly = true)
	private double misty$x(final double x) {
		return ChatModule.gameX(x);
	}

	@ModifyVariable(method = "screenToChatY", at = @At("HEAD"), argsOnly = true)
	private double misty$y(final double y) {
		return ChatModule.gameY(y);
	}

	@ModifyVariable(method = "handleChatQueueClicked", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	//?} else {
	/^@ModifyVariable(method = { "handleChatQueueClicked", "getClickedComponentStyleAt" }, at = @At("HEAD"), argsOnly = true, ordinal = 0)
	^///?}
	private double misty$clickX(final double x) {
		return ChatModule.gameX(x);
	}

	//? if >=1.19 {
	@ModifyVariable(method = "handleChatQueueClicked", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	//?} else {
	/^@ModifyVariable(method = { "handleChatQueueClicked", "getClickedComponentStyleAt" }, at = @At("HEAD"), argsOnly = true, ordinal = 1)
	^///?}
	private double misty$clickY(final double y) {
		return ChatModule.gameY(y);
	}
	*///?}
}
