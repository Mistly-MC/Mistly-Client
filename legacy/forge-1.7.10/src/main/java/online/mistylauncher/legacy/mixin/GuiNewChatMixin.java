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

package online.mistylauncher.legacy.mixin;

import java.util.List;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.util.IChatComponent;
import online.mistylauncher.legacy.Events;
import online.mistylauncher.legacy.compat.GlStateManager;
import online.mistylauncher.legacy.hud.ChatLog;
import online.mistylauncher.legacy.hud.modules.ChatModule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each chat line as it is added: read (kills, game ends), the Mistly cloud put before names; and the chat where the player wants it ({@link ChatModule}). */
@Mixin(GuiNewChat.class)
abstract class GuiNewChatMixin implements ChatLog {
	@Shadow
	@Final
	private List field_146253_i;
	@Shadow
	private int field_146250_j;
	@Unique
	private boolean misty$moved;

	@ModifyVariable(method = "printChatMessageWithOptionalDeletion", at = @At("HEAD"), argsOnly = true)
	private IChatComponent misty$chat(final IChatComponent message) {
		return Events.chat(message);
	}

	@Override
	public List<?> misty$lines() {
		return this.field_146253_i;
	}

	@Override
	public int misty$scroll() {
		return this.field_146250_j;
	}

	@Inject(method = "drawChat", at = @At("HEAD"))
	private void misty$move(final CallbackInfo ci) {
		this.misty$moved = ChatModule.place();
		if (this.misty$moved) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(ChatModule.x(), ChatModule.y(), 0.0F);
			GlStateManager.scale(ChatModule.size(), ChatModule.size(), 1.0F);
		}
	}

	@Inject(method = "drawChat", at = @At("RETURN"))
	private void misty$moved(final CallbackInfo ci) {
		if (this.misty$moved) {
			this.misty$moved = false;
			GlStateManager.popMatrix();
		}
	}

	@ModifyVariable(method = "func_146236_a", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int misty$clickX(final int x) {
		return ChatModule.gameX(x);
	}

	@ModifyVariable(method = "func_146236_a", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int misty$clickY(final int y) {
		return ChatModule.gameY(y);
	}
}
