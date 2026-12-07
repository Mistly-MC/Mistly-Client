package online.mistylauncher.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import online.mistylauncher.client.features.Clips;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clips: once the game renderer has drawn the frame (the world, the HUD, the screens) and before
 * it is shown, the frame is read for the recording (see Clips).
 */
@Mixin(GameRenderer.class)
abstract class ClipFrameMixin {
	@Inject(method = "render", at = @At("TAIL"), require = 1)
	private void misty$clipFrame(final CallbackInfo ci) {
		Clips.frame(Minecraft.getInstance());
	}
}
