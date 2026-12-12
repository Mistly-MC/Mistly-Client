package online.mistylauncher.client.mixin;

// no gizmos before 1.21.11: nothing to hook (the option is hidden)
@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.renderer.debug.ChunkBorderRenderer.class)
abstract class ChunkBorderMixin {
}
