package online.mistylauncher.legacy.mixin;

import java.util.Map;
import net.minecraft.client.renderer.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The texture manager's textures: 1.6.4 has no way to forget one (see compat.Textures). */
@Mixin(TextureManager.class)
public interface TextureManagerAccessor {
	@Accessor("mapTextureObjects")
	Map misty$textures();
}
