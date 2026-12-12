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
	//? if >=26.2 {
	@Inject(method = "submitFire", at = @At("HEAD"))
	private static void misty$lowFire(final PoseStack pose, final net.minecraft.client.renderer.SubmitNodeCollector collector, final TextureAtlasSprite sprite, final CallbackInfo ci) {
	//?} else if >=1.21.9 {
	/*@Inject(method = "renderFire", at = @At("HEAD"))
	private static void misty$lowFire(final PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource buffers, final TextureAtlasSprite sprite, final CallbackInfo ci) {
	*///?} else if >=1.21.5 {
	/*@Inject(method = "renderFire", at = @At("HEAD"))
	private static void misty$lowFire(final PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource buffers, final CallbackInfo ci) {
	*///?} else {
	/*// before 1.21.2: the game and the pose only
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void misty$lowFire(final net.minecraft.client.Minecraft minecraft, final PoseStack pose, final CallbackInfo ci) {
	*///?}
		pose.pushPose();
		PvpVisuals.fire(pose);
	}

	//? if >=26.2 {
	@Inject(method = "submitFire", at = @At("RETURN"))
	private static void misty$lowFireEnd(final PoseStack pose, final net.minecraft.client.renderer.SubmitNodeCollector collector, final TextureAtlasSprite sprite, final CallbackInfo ci) {
	//?} else if >=1.21.9 {
	/*@Inject(method = "renderFire", at = @At("RETURN"))
	private static void misty$lowFireEnd(final PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource buffers, final TextureAtlasSprite sprite, final CallbackInfo ci) {
	*///?} else if >=1.21.5 {
	/*@Inject(method = "renderFire", at = @At("RETURN"))
	private static void misty$lowFireEnd(final PoseStack pose, final net.minecraft.client.renderer.MultiBufferSource buffers, final CallbackInfo ci) {
	*///?} else {
	/*@Inject(method = "renderFire", at = @At("RETURN"))
	private static void misty$lowFireEnd(final net.minecraft.client.Minecraft minecraft, final PoseStack pose, final CallbackInfo ci) {
	*///?}
		pose.popPose();
	}
}
