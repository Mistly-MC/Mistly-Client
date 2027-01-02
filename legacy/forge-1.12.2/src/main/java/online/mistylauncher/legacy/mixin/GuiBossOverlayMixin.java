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

import java.util.Map;
import net.minecraft.client.gui.GuiBossOverlay;
import net.minecraft.client.renderer.GlStateManager;
import online.mistylauncher.legacy.hud.modules.BossBarModule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The bars of the bosses where the player wants them ({@link BossBarModule}). */
@Mixin(GuiBossOverlay.class)
abstract class GuiBossOverlayMixin {
	@Shadow
	@Final
	private Map<?, ?> mapBossInfos;
	@Unique
	private boolean misty$moved;

	@Inject(method = "renderBossHealth", at = @At("HEAD"), cancellable = true)
	private void misty$move(final CallbackInfo ci) {
		if (BossBarModule.hidden()) {
			ci.cancel();
			return;
		}
		this.misty$moved = BossBarModule.place(this.mapBossInfos.size());
		if (this.misty$moved) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(BossBarModule.x(), BossBarModule.y(), 0.0F);
			GlStateManager.scale(BossBarModule.size(), BossBarModule.size(), 1.0F);
		}
	}

	@Inject(method = "renderBossHealth", at = @At("RETURN"))
	private void misty$moved(final CallbackInfo ci) {
		if (this.misty$moved) {
			this.misty$moved = false;
			GlStateManager.popMatrix();
		}
	}
}
