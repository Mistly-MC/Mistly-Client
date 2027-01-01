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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The coloured blocks of the waypoints, with what the game draws over its world: behind what hides them. */
@Mixin(DebugRenderer.class)
abstract class DebugRendererMixin {
	//? if >=1.21.11 {
	@Inject(method = "emitGizmos", at = @At("HEAD"))
	private void misty$tint(final net.minecraft.client.renderer.culling.Frustum frustum, final double x, final double y, final double z, final float partialTicks, final CallbackInfo ci) {
		Marks.tint(x, y, z);
	}
	//?} else if >=1.21.2 {
	/*@Inject(method = "render", at = @At("HEAD"))
	private void misty$tint(final com.mojang.blaze3d.vertex.PoseStack pose, final net.minecraft.client.renderer.culling.Frustum frustum,
		final net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers, final double x, final double y, final double z, final CallbackInfo ci) {
		Marks.tint(x, y, z);
	}
	*///?} else {
	/*@Inject(method = "render", at = @At("HEAD"))
	private void misty$tint(final com.mojang.blaze3d.vertex.PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
		final double x, final double y, final double z, final CallbackInfo ci) {
		//? if >=1.19.4 <1.20.5 {
		/^// these versions do not turn the world yet, where they call it
		com.mojang.blaze3d.vertex.PoseStack view = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
		view.pushPose();
		view.mulPoseMatrix(pose.last().pose());
		com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
		^///?}
		Marks.tint(x, y, z);
		//? if >=1.19.4 <1.20.5 {
		/^view.popPose();
		com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
		^///?}
	}
	*///?}
}
