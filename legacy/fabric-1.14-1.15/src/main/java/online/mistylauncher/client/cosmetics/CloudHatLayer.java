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

package online.mistylauncher.client.cosmetics;

//? if >=1.15 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.net.MistyPlayers;

// Cloudly before 1.21.2 (no player render state): the cloud on a head that copies the player's
public final class CloudHatLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static final ResourceLocation TEXTURE = MistyClient.id("textures/entity/cloudly.png");
	private static final int GLOW = 0xF000F0;

	private static ModelPart head;

	public CloudHatLayer(final RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	// the cloud alone, on an empty head (y -8 is the top of the head)
	// before 1.17 a model's parts were made right away, with their texture's size
	private static ModelPart makeHead() {
		ModelPart root = new ModelPart(64, 64, 0, 0);
		ModelPart cloud = new ModelPart(64, 64, 0, 0);
		cloud.texOffs(0, 0).addBox(-5.0F, -12.5F, -4.0F, 10.0F, 3.0F, 8.0F);
		cloud.texOffs(0, 12).addBox(-3.0F, -15.0F, -3.0F, 6.0F, 3.0F, 6.0F);
		cloud.texOffs(26, 12).addBox(0.0F, -14.0F, 0.5F, 4.0F, 2.0F, 4.0F);
		cloud.texOffs(0, 22).addBox(-7.0F, -12.0F, -3.0F, 3.0F, 2.0F, 6.0F);
		cloud.texOffs(20, 22).addBox(4.0F, -12.0F, -2.5F, 3.0F, 2.0F, 5.0F);
		root.addChild(cloud);
		return root;
	}

	@Override
	public void render(final PoseStack pose, final MultiBufferSource buffers, final int light, final AbstractClientPlayer player, final float limbSwing,
		final float limbSwingAmount, final float partialTicks, final float ageInTicks, final float headYaw, final float headPitch) {
		if (!MistyClient.config().cosmetics || player.isInvisible() || MistyPlayers.outfit(player.getUUID()).hat() != Cosmetic.CLOUDLY) {
			return;
		}
		draw(pose, buffers, this.getParentModel().head, ageInTicks, LivingEntityRenderer.getOverlayCoords(player, 0.0F));
	}

	// the cloud on this head (also drawn by the player preview of the menus)
	public static void draw(final PoseStack pose, final MultiBufferSource buffers, final ModelPart parentHead, final float ageInTicks, final int overlay) {
		if (head == null) {
			head = makeHead();
		}
		pose.pushPose();
		// floats up and down a little, slowly
		pose.translate(0.0F, (float)Math.sin(ageInTicks * 0.08F) * 0.03F, 0.0F);
		head.copyFrom(parentHead);
		head.render(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), GLOW, overlay);
		pose.popPose();
	}
}
//?} else {
/*// No Misty hat on 1.14 (its players are drawn straight with GL)
public final class CloudHatLayer {
	private CloudHatLayer() {
	}
}
*///?}
