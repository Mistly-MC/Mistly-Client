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

//? if >=1.15 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import online.mistylauncher.client.features.PvpVisuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Low fire: the flames over the screen when burning, drawn lower. */
@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
	// before 1.21.2: the game and the pose only
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void misty$lowFire(final net.minecraft.client.Minecraft minecraft, final PoseStack pose, final CallbackInfo ci) {
		pose.pushPose();
		PvpVisuals.fire(pose);
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void misty$lowFireEnd(final net.minecraft.client.Minecraft minecraft, final PoseStack pose, final CallbackInfo ci) {
		pose.popPose();
	}
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// Not on 1.14 (its entities are drawn straight with GL): skipped by MistyMixinPlugin, its target is
// not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class ScreenEffectRendererMixin {
}
*///?}
