package online.mistylauncher.legacy.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The server played on, private in 1.6.4 (see compat.Servers). */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Accessor("currentServerData")
	ServerData misty$serverData();
}
