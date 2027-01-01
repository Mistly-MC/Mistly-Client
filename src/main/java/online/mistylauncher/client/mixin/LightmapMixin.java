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

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import online.mistylauncher.client.MistyClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fullbright: the brightness the lightmap reads is pushed far above the game's maximum, so caves
 * and nights are lit. The option itself is not changed (nothing to restore).
 *
 * <p>The Warden's darkness is taken off the light before that: nothing is left to brighten, and it
 * was all black. With fullbright it counts as the game's own "Darkness Pulsing" option at 0 %; its
 * fog stays.
 */
//? if >=26.1 {
@Mixin(net.minecraft.client.renderer.LightmapRenderStateExtractor.class)
//?} else {
/*@Mixin(net.minecraft.client.renderer.LightTexture.class)
*///?}
abstract class LightmapMixin {
	// The brightness (gamma) option: the first Double.floatValue() of extract() since 26.1, the
	// second of updateLightTexture() before (the first is the darkness effect)
	//? if >=26.1 {
	@ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0))
	//?} else if >=1.19 {
	/*
	@ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
	*///?}
	//? if >=1.19 {
	private float misty$fullbright(final float gamma) {
		return MistyClient.config().fullbright ? 15.0F : gamma;
	}

	//? if >=26.1 {
	@ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
	//?} else {
	/*@ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0))
	*///?}
	private float misty$darkness(final float scale) {
		return MistyClient.config().fullbright ? 0.0F : scale;
	}
	//?} else {
	/*// before 1.19 the option was a field of the options, a double
	@ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;gamma:D"))
	private double misty$fullbright(final double gamma) {
		return MistyClient.config().fullbright ? 15.0 : gamma;
	}
	*///?}
}
