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

import java.awt.image.BufferedImage;
import net.minecraft.client.renderer.ThreadDownloadImageData;
import net.minecraft.util.ResourceLocation;
import online.mistylauncher.legacy.features.ModernSkins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A downloaded skin keeps its whole picture beside the game's cut one: the game reads the skin
 * (ImageBufferDownloadMixin) and gives it to its texture on the same thread, just after.
 */
@Mixin(ThreadDownloadImageData.class)
abstract class ThreadDownloadImageDataMixin implements ModernSkins.Holder {
	@Unique
	private BufferedImage misty$whole;
	@Unique
	private boolean misty$slim;
	@Unique
	private ResourceLocation misty$texture;

	@Inject(method = "setBufferedImage(Ljava/awt/image/BufferedImage;)V", at = @At("HEAD"))
	private void misty$keep(final BufferedImage image, final CallbackInfo ci) {
		BufferedImage whole = ModernSkins.MADE.get();
		Boolean slim = ModernSkins.MADE_SLIM.get();
		ModernSkins.MADE.remove();
		ModernSkins.MADE_SLIM.remove();
		if (whole != null) {
			this.misty$slim = slim != null && slim;
			this.misty$whole = whole;
		}
	}

	@Override
	public BufferedImage misty$whole() {
		return this.misty$whole;
	}

	@Override
	public ResourceLocation misty$texture() {
		return this.misty$texture;
	}

	@Override
	public void misty$texture(final ResourceLocation texture) {
		this.misty$texture = texture;
	}

	@Override
	public boolean misty$slim() {
		return this.misty$slim;
	}
}
