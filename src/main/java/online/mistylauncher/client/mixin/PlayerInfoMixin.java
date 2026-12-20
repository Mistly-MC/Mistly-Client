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

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.cosmetics.Cosmetics;
import online.mistylauncher.client.features.OfflineSkins;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Misty cape and elytra, and the skins an offline-mode server does not give: the skin every renderer asks for goes through here. */
@Mixin(PlayerInfo.class)
abstract class PlayerInfoMixin {
	@Shadow
	@Final
	private GameProfile profile;

	//? if >=1.20.2 {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void misty$dress(final CallbackInfoReturnable<PlayerSkin> cir) {
		// a server that gives no skin (offline mode): the skin of the account of the name
		PlayerSkin found = OfflineSkins.skin(this.profile);
		cir.setReturnValue(Cosmetics.dress(Versions.id(this.profile), found != null ? found : cir.getReturnValue()));
	}
	//?} else {
	/*// before 1.20.2 the skin, its model, the cape and the elytra are asked for one by one; a server
	// that gives no skin (offline mode): the skin of the account of the name
	@Inject(method = "getSkinLocation", at = @At("RETURN"), cancellable = true)
	private void misty$skin(final CallbackInfoReturnable<net.minecraft.resources.ResourceLocation> cir) {
		PlayerSkin found = OfflineSkins.skin(this.profile);
		if (found != null) {
			cir.setReturnValue(found.texture());
		}
	}

	@Inject(method = "getModelName", at = @At("RETURN"), cancellable = true)
	private void misty$model(final CallbackInfoReturnable<String> cir) {
		PlayerSkin found = OfflineSkins.skin(this.profile);
		if (found != null) {
			cir.setReturnValue(found.model() == PlayerSkin.Model.SLIM ? "slim" : "default");
		}
	}

	@Inject(method = "getCapeLocation", at = @At("RETURN"), cancellable = true)
	private void misty$cape(final CallbackInfoReturnable<net.minecraft.resources.ResourceLocation> cir) {
		cir.setReturnValue(this.misty$dressed(cir.getReturnValue(), null).capeTexture());
	}

	@Inject(method = "getElytraLocation", at = @At("RETURN"), cancellable = true)
	private void misty$elytra(final CallbackInfoReturnable<net.minecraft.resources.ResourceLocation> cir) {
		cir.setReturnValue(this.misty$dressed(null, cir.getReturnValue()).elytraTexture());
	}

	private PlayerSkin misty$dressed(final net.minecraft.resources.ResourceLocation cape, final net.minecraft.resources.ResourceLocation elytra) {
		return Cosmetics.dress(Versions.id(this.profile), new PlayerSkin(net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(), null, cape, elytra, PlayerSkin.Model.WIDE, false));
	}
	*///?}
}
