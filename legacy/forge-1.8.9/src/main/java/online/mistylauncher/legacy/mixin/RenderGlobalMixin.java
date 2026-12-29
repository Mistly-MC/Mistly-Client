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

import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.entity.Entity;
import online.mistylauncher.legacy.features.SentArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What is in sight: OptiFine's walk stops where the server sent nothing (see {@link SentArea}). */
@Mixin(RenderGlobal.class)
abstract class RenderGlobalMixin {
	@Shadow
	private WorldClient theWorld;

	@Inject(method = "setupTerrain", at = @At("HEAD"))
	private void misty$look(final Entity eyes, final double partialTicks, final ICamera camera, final int frame, final boolean spectator, final CallbackInfo ci) {
		SentArea.look(this.theWorld.getChunkProvider(), eyes);
	}

	// OptiFine's own method: its local, the next part of the walk. No @Inject here, it would make an
	// object for each of thousands of steps. The second name is the game's method: nothing to change in
	// it, but a hook that finds no method at all stops the game, and OptiFine is not always there
	@ModifyVariable(method = {"getRenderChunkOffset", "func_181562_a"}, at = @At("STORE"), index = 6, remap = false)
	private RenderChunk misty$step(final RenderChunk next) {
		return SentArea.step(next);
	}
}
