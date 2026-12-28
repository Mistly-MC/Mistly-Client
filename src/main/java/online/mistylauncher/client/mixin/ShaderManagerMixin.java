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

//? if >=1.21.2 {
import net.minecraft.client.renderer.ShaderManager;
import online.mistylauncher.client.features.MotionBlur;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When a post effect does not load, the game takes the player's resource packs off, or sends them
 * back to the title screen. Not for ours: without its motion blur, the game goes on.
 */
@Mixin(ShaderManager.class)
abstract class ShaderManagerMixin {
	@Inject(method = "tryTriggerRecovery", at = @At("HEAD"), cancellable = true)
	private void misty$keepPlaying(final Exception exception, final CallbackInfo ci) {
		if (MotionBlur.applying()) {
			ci.cancel();
		}
	}
}
//?} else {
/*import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

// before 1.21.2 a post effect that does not load throws, and MotionBlur catches it: nothing to do
@Mixin(GameRenderer.class)
abstract class ShaderManagerMixin {
}
*///?}
