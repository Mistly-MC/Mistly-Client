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

package online.mistylauncher.client.ui;

import online.mistylauncher.client.compat.Versions;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import net.minecraft.world.entity.Pose;
import online.mistylauncher.client.compat.PlayerSkin;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Cosmetics;
import online.mistylauncher.client.cosmetics.Outfit;

/**
 * The player in 3D, drawn by the game's own player renderer (like in the inventory): their
 * skin and what they wear on the back (the Misty cape, or their own Mojang cape), with the
 * right depth from every side. It turns slowly on its own; drag to turn it yourself.
 *
 * <p>No entity is needed: a player render state is filled by hand, so it works on the title
 * screen too. The game draws only one such 3D picture per area of a screen, so the body and the
 * cape must be one render, not two.
 */
public class PlayerPreview extends AbstractWidget {
	/** Degrees per second of the slow turn, while nobody drags. */
	private static final float AUTO_TURN = 18.0F;
	private static final float PLAYER_HEIGHT = 1.8F;
	/** The player is 1.8 blocks tall: a little room above the head and under the feet. */
	private static final float HEIGHT_IN_BLOCKS = 2.05F;
	/** Room added above the head for a hat (it floats up to half a block over the head). */
	private static final float HAT_ROOM = 0.5F;
	/** The width the mist wings need, in blocks: their tips go a little over a block from the middle of the body. */
	private static final float WINGS_SPAN = 2.5F;
	/** During an emote the arms go out to the sides (about two blocks across) and up over the head (a fifth of a block). */
	private static final float EMOTE_SPAN = 2.2F;
	private static final float EMOTE_ROOM = 0.2F;

	private final Supplier<Outfit> outfit;
	private float rotationX = 0.0F;
	private float rotationY = -25.0F;
	private float headYaw;
	private float headPitch;
	private long lastFrame = Util.getMillis();
	/** Last time the player turned it: the slow turn starts again a moment after. */
	private long draggedAt;

	/** How far the drawing may go past each side of the area (for spread wings), in GUI pixels. */
	private int sideRoom;

	/** Lets the drawing go up to {@code room} pixels past each side of the area (the screen leaves it empty). */
	public PlayerPreview sideRoom(final int room) {
		this.sideRoom = Math.max(0, room);
		return this;
	}

	public PlayerPreview(final int x, final int y, final int width, final int height, final Supplier<Outfit> outfit) {
		super(x, y, width, height, online.mistylauncher.client.compat.Texts.str(new net.minecraft.network.chat.TextComponent("")));
		this.outfit = outfit;
	}

	/** The local player's skin (kept and asked again when Mojang refused it at start, see SelfSkin). */
	public static PlayerSkin skin() {
		return skin(online.mistylauncher.client.features.SelfSkin.profile());
	}

	/** The skin of this profile (with its textures), the default one while it is not loaded. */
	public static PlayerSkin skin(final com.mojang.authlib.GameProfile profile) {
		Minecraft minecraft = Minecraft.getInstance();
		// before 1.20.2 the skin manager gives the textures one by one
		var textures = minecraft.getSkinManager().getInsecureSkinInformation(profile);
		var body = textures.get(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN);
		var cape = textures.get(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.CAPE);
		String model = body != null ? body.getMetadata("model") : net.minecraft.client.resources.DefaultPlayerSkin.getSkinModelName(Versions.id(profile));
		return new PlayerSkin((body != null ? minecraft.getSkinManager().registerTexture(body, com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN) : net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(Versions.id(profile))), body != null ? body.getUrl() : null,
			cape != null ? minecraft.getSkinManager().registerTexture(cape, com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.CAPE) : null, null,
			"slim".equals(model) ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, false);
	}

	@Override
	public void renderButton(final int mouseX, final int mouseY, final float a) { GuiGraphics graphics = new GuiGraphics();
		long now = Util.getMillis();
		float seconds = Math.min(0.1F, (now - this.lastFrame) / 1000.0F);
		this.lastFrame = now;
		if (now - this.draggedAt > 2500L) {
			this.rotationY = Mth.wrapDegrees(this.rotationY + AUTO_TURN * seconds);
		}
		// what is worn: a Misty cape (its texture also holds the elytra), or the own Mojang cape;
		// the Misty elytra alone mean no cape on the back; and the hat
		Outfit worn = this.outfit.get();
		// your own official cape as chosen in the wardrobe, under a Misty cape
		PlayerSkin own = online.mistylauncher.client.cosmetics.OfficialCapes.onSelf(skin());
		PlayerSkin skin = worn.back() == Cosmetic.ELYTRA ? own : Cosmetics.wear(worn.back(), own);
		boolean cape = worn.back() != Cosmetic.ELYTRA && Cosmetics.hasCape(skin);
		float ageInTicks = (now % 1_000_000L) / 50.0F;
		// the whole body turns; the head looks at the mouse (as in the inventory), as long as the
		// body faces you: seen from behind, the head goes back to straight ahead
		float headX = this.x + this.getWidth() / 2.0F;
		float headY = this.y + this.height * 0.18F;
		float lookX = (float)Math.atan((headX - mouseX) / 40.0F);
		float lookY = (float)Math.atan((headY - mouseY) / 40.0F);
		float facing = Mth.wrapDegrees(this.rotationY);
		float weight = Mth.clamp(1.0F - Math.abs(facing) / 100.0F, 0.0F, 1.0F);
		float targetYaw = Mth.clamp(lookX * 60.0F - facing, -70.0F, 70.0F) * weight;
		float targetPitch = Mth.clamp(-lookY * 20.0F, -30.0F, 30.0F) * weight;
		// eased, so the head turns smoothly instead of jumping
		this.headYaw = Mth.lerp(0.25F, this.headYaw, targetYaw);
		this.headPitch = Mth.lerp(0.25F, this.headPitch, targetPitch);

		// like the inventory: the model centred in its area, seen from a little above or below
		float room = worn.hat() == Cosmetic.NONE ? 0.0F : HAT_ROOM;
		float scale = this.height / (HEIGHT_IN_BLOCKS + room);
		// spread wings are wider than the area: it is widened on both sides into the room the screen
		// leaves there, and the model made smaller only if that is not enough
		int side = 0;
		if (online.mistylauncher.client.cosmetics.Extras.wings() != null) {
			side = Math.min(this.sideRoom, Math.max(0, (int)Math.ceil((scale * WINGS_SPAN - this.getWidth()) / 2.0F)));
			scale = Math.min(scale, (this.getWidth() + 2 * side) / WINGS_SPAN);
		}
		// the extra room goes above the head: the feet stay where they were
		// during an emote the drawing goes past the area too, over the head and to the sides
		int up = 0;
		if (online.mistylauncher.client.features.Emotes.playing() != null) {
			int needed = Math.max(0, (int)Math.ceil((scale * EMOTE_SPAN - this.getWidth()) / 2.0F));
			side = Math.max(side, Math.min(this.sideRoom, needed));
			scale = Math.min(scale, (this.getWidth() + 2 * side) / EMOTE_SPAN);
			up = (int)Math.ceil(scale * EMOTE_ROOM);
		}
		float lift = PLAYER_HEIGHT / 2.0F + 0.0625F + room / 2.0F;
		// no player render state before 1.21.2: the player model is drawn by hand, as the game's
		// player renderer would (body turned, flipped, a little smaller), with its cape and hat
		//? if >=1.15 {
		graphics.enableScissor(this.x - side, this.y - up, (this.x + this.getWidth()) + side, (this.y + this.height));
		com.mojang.blaze3d.vertex.PoseStack stack = graphics.pose();
		stack.pushPose();
		stack.translate(this.x + this.getWidth() / 2.0F, this.y + this.height / 2.0F, 50.0F);
		// as the game's inventory: on the matrix only, the normals left alone (scaling them by a
		// negative depth lit the model from the wrong side before 1.20)
		Versions.scaleMatrix(stack, scale, scale, -scale);
		stack.translate(0.0F, lift, 0.0F);
		// upside down (the GUI's y goes down), seen from a little above or below
		stack.mulPose(com.mojang.math.Vector3f.ZP.rotation((float)Math.PI));
		stack.mulPose(com.mojang.math.Vector3f.XP.rotation(this.rotationX * ((float)(Math.PI / 180.0))));
		com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
		stack.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees(-this.rotationY));
		stack.scale(-0.9375F, -0.9375F, 0.9375F);
		stack.translate(0.0F, -1.501F, 0.0F);
		net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model = model(skin.model() == PlayerSkin.Model.SLIM);
		pose(model, ageInTicks);
		net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = graphics.bufferSource();
		int light = 0xF000F0;
		int overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
		Versions.renderModel(model, stack, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(skin.texture())), light, overlay);
		if (cape) {
			// as the game's cape layer, for a player standing still
			stack.pushPose();
			// on the body, when an emote moves it
			if (online.mistylauncher.client.features.Emotes.playing() != null) {
				model.body.translateAndRotate(stack);
			}
			stack.translate(0.0F, 0.0F, 0.125F);
			stack.mulPose(com.mojang.math.Vector3f.XP.rotationDegrees(9.0F));
			stack.mulPose(com.mojang.math.Vector3f.YP.rotationDegrees(180.0F));
			model.renderCloak(stack, buffers.getBuffer(net.minecraft.client.renderer.RenderType.entitySolid(skin.capeTexture())), light, overlay);
			stack.popPose();
		}
		if (worn.hat() == Cosmetic.CLOUDLY) {
			online.mistylauncher.client.cosmetics.CloudHatLayer.draw(stack, buffers, model.head, ageInTicks, overlay);
		}
		online.mistylauncher.client.cosmetics.ExtrasLayer.draw(stack, buffers, model.head, model.body, worn.hat(), online.mistylauncher.client.cosmetics.Extras.wings(),
			online.mistylauncher.client.cosmetics.Extras.minime(), ageInTicks, false, cape, light, overlay,
			online.mistylauncher.client.cosmetics.MinimeSkin.skin(online.mistylauncher.client.MistyClient.config().minimeSkin, skin));
		graphics.flush();
		com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
		stack.popPose();
		graphics.disableScissor();
		//?} else {
		/*graphics.enableScissor(this.x - side, this.y - up, (this.x + this.getWidth()) + side, (this.y + this.height));
		// 1.14: the model's parts drawn straight with GL, the skin bound
		com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
		com.mojang.blaze3d.platform.GlStateManager.translatef(this.x + this.getWidth() / 2.0F, this.y + this.height / 2.0F, 50.0F);
		com.mojang.blaze3d.platform.GlStateManager.scalef(scale, scale, -scale);
		com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, lift, 0.0F);
		com.mojang.blaze3d.platform.GlStateManager.rotatef(180.0F, 0.0F, 0.0F, 1.0F);
		com.mojang.blaze3d.platform.GlStateManager.rotatef(this.rotationX, 1.0F, 0.0F, 0.0F);
		com.mojang.blaze3d.platform.Lighting.turnOn();
		com.mojang.blaze3d.platform.GlStateManager.rotatef(-this.rotationY, 0.0F, 1.0F, 0.0F);
		com.mojang.blaze3d.platform.GlStateManager.scalef(-0.9375F, -0.9375F, 0.9375F);
		com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, -1.501F, 0.0F);
		com.mojang.blaze3d.platform.GlStateManager.enableDepthTest();
		com.mojang.blaze3d.platform.GlStateManager.enableBlend();
		// as the game's entity renderer: the normals, shrunk by the GUI's big scale, made unit
		// again (else only the ambient light is left: the model dark)
		com.mojang.blaze3d.platform.GlStateManager.enableRescaleNormal();
		com.mojang.blaze3d.platform.GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
		net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model = model(skin.model() == PlayerSkin.Model.SLIM);
		pose(model, ageInTicks);
		Minecraft.getInstance().getTextureManager().bind(skin.texture());
		float unit = 0.0625F;
		for (net.minecraft.client.model.geom.ModelPart part : new net.minecraft.client.model.geom.ModelPart[] {model.head, model.body, model.rightArm,
			model.leftArm, model.rightLeg, model.leftLeg, model.hat, model.jacket, model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants}) {
			part.render(unit);
		}
		if (cape) {
			Minecraft.getInstance().getTextureManager().bind(skin.capeTexture());
			com.mojang.blaze3d.platform.GlStateManager.pushMatrix();
			// on the body, when an emote moves it
			if (online.mistylauncher.client.features.Emotes.playing() != null) {
				model.body.translateTo(unit);
			}
			com.mojang.blaze3d.platform.GlStateManager.translatef(0.0F, 0.0F, 0.125F);
			com.mojang.blaze3d.platform.GlStateManager.rotatef(9.0F, 1.0F, 0.0F, 0.0F);
			com.mojang.blaze3d.platform.GlStateManager.rotatef(180.0F, 0.0F, 1.0F, 0.0F);
			model.renderCloak(unit);
			com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		}
		online.mistylauncher.client.cosmetics.ExtrasLayer.draw(model.head, model.body, worn.hat(), online.mistylauncher.client.cosmetics.Extras.wings(),
			online.mistylauncher.client.cosmetics.Extras.minime(), ageInTicks, false, cape,
			online.mistylauncher.client.cosmetics.MinimeSkin.skin(online.mistylauncher.client.MistyClient.config().minimeSkin, skin));
		com.mojang.blaze3d.platform.GlStateManager.disableRescaleNormal();
		com.mojang.blaze3d.platform.Lighting.turnOff();
		com.mojang.blaze3d.platform.GlStateManager.disableDepthTest();
		com.mojang.blaze3d.platform.GlStateManager.popMatrix();
		graphics.disableScissor();
		*///?}
	}

	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> wide;
	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> slim;

	// the game's player model (wide or slim arms), made once
	private static net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model(final boolean slimArms) {
		if (slimArms) {
			if (slim == null) {
				slim = new net.minecraft.client.model.PlayerModel<>(0.0F, true);
			}
			return slim;
		}
		if (wide == null) {
			wide = new net.minecraft.client.model.PlayerModel<>(0.0F, false);
		}
		return wide;
	}

	// standing still, the arms swaying a little, the head where it looks; each layer of the skin
	// (hat, jacket, sleeves, trousers) follows its part
	private static online.mistylauncher.client.features.Emotes.@org.jspecify.annotations.Nullable Rest restWide;
	private static online.mistylauncher.client.features.Emotes.@org.jspecify.annotations.Nullable Rest restSlim;

	private void pose(final net.minecraft.client.model.PlayerModel<net.minecraft.world.entity.LivingEntity> model, final float ageInTicks) {
		// what an emote moved last frame, back as made
		online.mistylauncher.client.features.Emotes.Rest rest = model == wide ? restWide : restSlim;
		if (rest == null) {
			rest = new online.mistylauncher.client.features.Emotes.Rest(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
			if (model == wide) {
				restWide = rest;
			} else {
				restSlim = rest;
			}
		}
		rest.before();
		// a model is a baby's until told otherwise (the game sets it each frame)
		model.young = false;
		model.setAllVisible(true);
		for (net.minecraft.client.model.geom.ModelPart part : new net.minecraft.client.model.geom.ModelPart[] {model.head, model.body, model.rightArm,
			model.leftArm, model.rightLeg, model.leftLeg}) {
			// straight, as made (only the rotations move here)
			part.xRot = 0.0F;
			part.yRot = 0.0F;
			part.zRot = 0.0F;
		}
		model.head.yRot = this.headYaw * ((float)(Math.PI / 180.0));
		model.head.xRot = this.headPitch * ((float)(Math.PI / 180.0));
		model.rightArm.zRot += net.minecraft.util.Mth.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
		model.leftArm.zRot -= net.minecraft.util.Mth.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
		model.rightArm.xRot += net.minecraft.util.Mth.sin(ageInTicks * 0.067F) * 0.05F;
		model.leftArm.xRot -= net.minecraft.util.Mth.sin(ageInTicks * 0.067F) * 0.05F;
		// the emote you play (picked with the wheel)
		online.mistylauncher.client.features.Emotes.Playing emote = online.mistylauncher.client.features.Emotes.playing();
		if (emote != null) {
			online.mistylauncher.client.features.Emotes.animate(emote, model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
			rest.moved();
		}
		model.hat.copyFrom(model.head);
		model.jacket.copyFrom(model.body);
		model.rightSleeve.copyFrom(model.rightArm);
		model.leftSleeve.copyFrom(model.leftArm);
		model.rightPants.copyFrom(model.rightLeg);
		model.leftPants.copyFrom(model.leftLeg);
	}

	@Override
	protected void onDrag(final double mouseX, final double mouseY, final double dragX, final double dragY) {
		// both ways reversed from 1.0.4, where players found them inverted
		this.rotationX = Mth.clamp(this.rotationX - (float)dragY * 1.5F, -35.0F, 35.0F);
		this.rotationY -= (float)dragX * 2.5F;
		this.draggedAt = Util.getMillis();
	}

	@Override
	public void playDownSound(final SoundManager soundManager) {
	}

	
}
