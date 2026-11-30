package online.mistylauncher.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

// No player render state before 1.21.2: the hat is read from the player (see CloudHatLayer).
// Skipped by MistyMixinPlugin: its target is not in this version.
@Mixin(targets = "net.minecraft.client.renderer.entity.state.PlayerRenderState")
abstract class AvatarRenderStateMixin {
}
