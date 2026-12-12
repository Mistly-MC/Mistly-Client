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

package online.mistylauncher.client.mixin;

//? if >=1.15 {
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.MistyPlayers;
import online.mistylauncher.client.social.Badge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The Misty cloud in front of the Misty players' name above their head. */
@Mixin(EntityRenderer.class)
abstract class NameTagMixin {
	// before 1.21.2 the name is given to renderNameTag while the entity is drawn
	@ModifyArg(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderNameTag(Lnet/minecraft/world/entity/Entity;Ljava/lang/String;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"),
		index = 1)
	private String misty$badge(final Entity entity, final String name, final PoseStack pose, final MultiBufferSource buffers, final int light) {
		return badge(entity, name);
	}

	// a string before 1.16: the cloud as § codes
	private static String badge(final Entity entity, final String name) {
		if (name != null && entity instanceof Player player && MistyClient.config().nametagBadge && MistyPlayers.isMisty(player.getUUID())) {
			return "§b☁§r " + name;
		}
		return name;
	}
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

// Not on 1.14 (its entities are drawn straight with GL): skipped by MistyMixinPlugin, its target is
// not in the game
@Mixin(targets = "online.mistylauncher.client.Absent")
abstract class NameTagMixin {
}
*///?}
