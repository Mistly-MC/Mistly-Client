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
import online.mistylauncher.client.features.Hitboxes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Hitbox color before 1.21: the box's colour is set inside renderHitbox, where it draws the line box
@Mixin(EntityRenderDispatcher.class)
abstract class HitboxColorMixin {
	private static final String BOX = "Lnet/minecraft/client/renderer/LevelRenderer;renderLineBox(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDDDDFFFF)V";

	@ModifyArg(method = "renderHitbox", at = @At(value = "INVOKE", target = BOX, ordinal = 0), index = 8)
	private static float misty$red(final float red) {
		return (Hitboxes.color() >> 16 & 0xFF) / 255.0F;
	}

	@ModifyArg(method = "renderHitbox", at = @At(value = "INVOKE", target = BOX, ordinal = 0), index = 9)
	private static float misty$green(final float green) {
		return (Hitboxes.color() >> 8 & 0xFF) / 255.0F;
	}

	@ModifyArg(method = "renderHitbox", at = @At(value = "INVOKE", target = BOX, ordinal = 0), index = 10)
	private static float misty$blue(final float blue) {
		return (Hitboxes.color() & 0xFF) / 255.0F;
	}
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// Not on 1.14 (its entities are drawn straight with GL): skipped by MistyMixinPlugin, its target is
// not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class HitboxColorMixin {
}
*///?}
