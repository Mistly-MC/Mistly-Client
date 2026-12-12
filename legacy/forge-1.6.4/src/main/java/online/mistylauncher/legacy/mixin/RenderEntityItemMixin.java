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

import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.item.EntityItem;
import online.mistylauncher.legacy.Config;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dropped items (1.6.4 draws them in RenderItem), as in the Fabric versions: item physics (lying
 * on the ground, without bobbing nor spinning) or 2D items (flat, always facing you). Both
 * settings off, the game draws them as it does.
 */
@Mixin(RenderItem.class)
abstract class RenderEntityItemMixin {
	@Unique
	private int misty$age = -1;

	// item physics: the item's age stopped (no spinning), its frame time too
	@Inject(method = "doRenderItem(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At("HEAD"))
	private void misty$freeze(final EntityItem entity, final double x, final double y, final double z, final float yaw, final float partialTicks,
		final CallbackInfo ci) {
		if (Config.get().itemPhysics) {
			this.misty$age = entity.age;
			entity.age = 0;
		}
	}

	@ModifyVariable(method = "doRenderItem(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At("HEAD"), index = 9, argsOnly = true) // this, the item, x, y, z (two slots each), the yaw: 9
	private float misty$noTime(final float partialTicks) {
		return Config.get().itemPhysics ? 0.0F : partialTicks;
	}

	@Inject(method = "doRenderItem(Lnet/minecraft/entity/item/EntityItem;DDDFF)V", at = @At("RETURN"))
	private void misty$thaw(final EntityItem entity, final double x, final double y, final double z, final float yaw, final float partialTicks,
		final CallbackInfo ci) {
		if (this.misty$age >= 0) {
			entity.age = this.misty$age;
			this.misty$age = -1;
		}
	}

	// item physics: lying on the ground, just above it
	@Inject(method = "doRenderItem(Lnet/minecraft/entity/item/EntityItem;DDDFF)V",
		at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glEnable(I)V", ordinal = 0, remap = false))
	private void misty$flat(final EntityItem entity, final double x, final double y, final double z, final float yaw, final float partialTicks,
		final CallbackInfo ci) {
		if (Config.get().itemPhysics) {
			GL11.glTranslatef(0.0F, 0.02F, 0.0F);
			GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
		}
	}

	// Forge's switch for the bobbing (its own method)
	@Inject(method = "shouldBob", at = @At("HEAD"), cancellable = true, remap = false)
	private void misty$noBob(final CallbackInfoReturnable<Boolean> cir) {
		if (Config.get().itemPhysics) {
			cir.setReturnValue(false);
		}
	}

	// 2D items: drawn as the game does with fast graphics, a flat picture facing you
	@Redirect(method = "renderDroppedItem(Lnet/minecraft/entity/item/EntityItem;Lnet/minecraft/util/Icon;IFFFFI)V",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;fancyGraphics:Z", remap = true), remap = false)
	private boolean misty$flatPicture(final GameSettings settings) {
		return settings.fancyGraphics && !Config.get().items2D;
	}
}
