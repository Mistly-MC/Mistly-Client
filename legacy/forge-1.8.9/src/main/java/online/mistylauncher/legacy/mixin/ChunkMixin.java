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

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import online.mistylauncher.legacy.features.ChunkEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An entity in a chunk that had none: seen at once, even when the view does not move (see {@link ChunkEntities}). */
@Mixin(Chunk.class)
abstract class ChunkMixin {
	@Shadow
	private boolean hasEntities;
	@Shadow
	private World worldObj;

	@Inject(method = "addEntity", at = @At("HEAD"))
	private void misty$first(final Entity entity, final CallbackInfo ci) {
		// the world of the client only: a world of one's own has the server's chunks too, on its thread
		if (!this.hasEntities && this.worldObj.isRemote) {
			ChunkEntities.first();
		}
	}
}
