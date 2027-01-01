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

import net.minecraft.client.renderer.debug.DebugRenderer;
import online.mistylauncher.client.features.Marks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** The coloured blocks of the waypoints, with what the game draws over its world: behind what hides them. */
@Mixin(DebugRenderer.class)
abstract class DebugRendererMixin {
	//? if >=1.15 {
	@Inject(method = "render", at = @At("HEAD"))
	private void misty$tint(final com.mojang.blaze3d.vertex.PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
		final double x, final double y, final double z, final org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		Marks.tint(x, y, z);
	}
	//?} else {
	/*// asked in each frame, where it would draw
	@Inject(method = "shouldRender", at = @At("HEAD"))
	private void misty$tint(final org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
		net.minecraft.world.phys.Vec3 eye = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		Marks.tint(eye.x, eye.y, eye.z);
	}
	*///?}
}
