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

import java.util.List;
import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.world.chunk.Chunk;
import online.mistylauncher.legacy.features.SentArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The chunks the server sends and takes back (see {@link SentArea}). */
@Mixin(ChunkProviderClient.class)
abstract class ChunkProviderClientMixin {
	@Shadow
	private List<Chunk> chunkListing;

	@Inject(method = "loadChunk", at = @At("RETURN"))
	private void misty$came(final int x, final int z, final CallbackInfoReturnable<Chunk> cir) {
		SentArea.changed(this, this.chunkListing);
	}

	@Inject(method = "unloadChunk", at = @At("RETURN"))
	private void misty$left(final int x, final int z, final CallbackInfo ci) {
		SentArea.changed(this, this.chunkListing);
	}
}
