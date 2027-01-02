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
import java.util.Map;
import net.minecraft.client.gui.components.BossHealthOverlay;
import online.mistylauncher.client.hud.modules.BossBarModule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The bars of the bosses where the player wants them ({@link BossBarModule}). */
@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
	@Shadow
	@Final
	private Map<?, ?> events;
	@Unique
	private boolean misty$moved;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void misty$move(final CallbackInfo ci) {
		if (BossBarModule.hidden()) {
			ci.cancel();
			return;
		}
		this.misty$moved = BossBarModule.place(this.events.size());
		if (this.misty$moved) {
			RenderSystem.pushMatrix();
			RenderSystem.translatef(BossBarModule.x(), BossBarModule.y(), 0.0F);
			RenderSystem.scalef(BossBarModule.size(), BossBarModule.size(), 1.0F);
		}
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void misty$moved(final CallbackInfo ci) {
		if (this.misty$moved) {
			this.misty$moved = false;
			RenderSystem.popMatrix();
		}
	}
}
