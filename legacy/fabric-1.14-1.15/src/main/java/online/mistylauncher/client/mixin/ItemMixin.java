package online.mistylauncher.client.mixin;

import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;

// 1.16.5: items have no tooltip pictures, the preview is drawn by ClientTooltipComponentMixin
@Mixin(Item.class)
abstract class ItemMixin {
}
