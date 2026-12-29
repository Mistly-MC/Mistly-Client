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

import java.io.File;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import online.mistylauncher.legacy.features.KeyFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The options file has the places of the keys, as the versions since 1.13 read it (see {@link KeyFile}). */
@Mixin(GameSettings.class)
abstract class GameSettingsMixin {
	@Shadow
	public KeyBinding[] keyBindings;
	@Shadow
	private File optionsFile;

	@Inject(method = "loadOptions", at = @At("HEAD"))
	private void misty$loading(final CallbackInfo ci) {
		KeyFile.loading(this.optionsFile, this.keyBindings);
	}

	@Inject(method = "loadOptions", at = @At("RETURN"))
	private void misty$loaded(final CallbackInfo ci) {
		KeyFile.loaded();
	}

	@Inject(method = "saveOptions", at = @At("HEAD"))
	private void misty$saving(final CallbackInfo ci) {
		KeyFile.saving(this.keyBindings);
	}

	@Inject(method = "saveOptions", at = @At("RETURN"))
	private void misty$saved(final CallbackInfo ci) {
		KeyFile.saved(this.keyBindings);
	}

	// the last return only: the first one, while Forge loads, wrote nothing
	@Inject(method = "saveOptions", at = @At("TAIL"))
	private void misty$mark(final CallbackInfo ci) {
		KeyFile.mark(this.optionsFile);
	}
}
