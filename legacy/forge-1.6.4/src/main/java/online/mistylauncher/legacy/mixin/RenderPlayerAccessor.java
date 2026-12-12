package online.mistylauncher.legacy.mixin;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The player renderer's model, private on 1.6.4 (the cape and the hat are drawn on it). */
@Mixin(RenderPlayer.class)
public interface RenderPlayerAccessor {
	@Accessor("modelBipedMain")
	ModelBiped misty$model();
}
