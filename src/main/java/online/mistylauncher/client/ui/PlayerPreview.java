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

import online.mistylauncher.client.compat.Gui2D;
import online.mistylauncher.client.compat.Versions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerSkin;
import online.mistylauncher.client.cosmetics.Cosmetic;
import online.mistylauncher.client.cosmetics.Extras;
import online.mistylauncher.client.cosmetics.Outfit;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.features.Emotes;

/** You in 3D ({@link PlayerFigure}), in the wardrobe: turning slowly, or turned with the mouse. The view says where and when. */
public final class PlayerPreview extends AbstractWidget {
	/** Degrees per second of the slow turn, while nobody drags. */
	private static final float AUTO_TURN = 18.0F;
	/** What has to fit, in blocks: you, and a hat (it floats up to half a block over the head). */
	private static final float TALL = 1.95F;
	private static final float HAT = 0.5F;
	/** How wide the mist wings are: their tips go a little over a block from the middle of the body; and the arms during an emote. */
	private static final float WINGS_SPAN = 2.5F;
	private static final float EMOTE_SPAN = 2.2F;

	private final PlayerFigure figure = new PlayerFigure();
	private float rotationX = 0.0F;
	private float rotationY = -25.0F;
	private float headYaw;
	private float headPitch;
	/** GUI pixels per block; 0: not drawn yet. */
	private float scale;
	private long lastFrame = Util.getMillis();
	/** Last time the player turned it: the slow turn starts again a moment after. */
	private long draggedAt;

	public PlayerPreview() {
		super(0, 0, 0, 0, Component.empty());
	}

	/** The local player's skin (kept and asked again when Mojang refused it at start, see SelfSkin). */
	public static PlayerSkin skin() {
		return skin(online.mistylauncher.client.features.SelfSkin.profile());
	}

	/** The skin of this player (another's too: their Minime wears it). */
	public static PlayerSkin skin(final com.mojang.authlib.GameProfile profile) {
		Minecraft minecraft = Minecraft.getInstance();
		//? if >=1.21.9 {
		return minecraft.getSkinManager().createLookup(profile, false).get();
		//?} else if >=1.20.2 {
		/*return minecraft.getSkinManager().getInsecureSkin(profile);
		*///?} else {
		/*// before 1.20.2 the skin manager gives the textures one by one
		var textures = minecraft.getSkinManager().getInsecureSkinInformation(profile);
		var body = textures.get(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.SKIN);
		var cape = textures.get(com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.CAPE);
		String model = body != null ? body.getMetadata("model") : net.minecraft.client.resources.DefaultPlayerSkin.getSkinModelName(Versions.id(profile));
		return new PlayerSkin(minecraft.getSkinManager().getInsecureSkinLocation(profile), body != null ? body.getUrl() : null,
			cape != null ? minecraft.getSkinManager().registerTexture(cape, com.mojang.authlib.minecraft.MinecraftProfileTexture.Type.CAPE) : null, null,
			"slim".equals(model) ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, false);
		*///?}
	}

	/** Your face, at this place in pixels of the window. */
	public static void face(final GuiGraphicsExtractor graphics, final float x, final float y, final float size) {
		float unit = (float)(1.0 / Minecraft.getInstance().getWindow().getGuiScale());
		Gui2D.push(graphics);
		Gui2D.translate(graphics, x * unit, y * unit);
		Gui2D.scale(graphics, unit, unit);
		PlayerFaceExtractor.extractRenderState(graphics, PlayerPreview.skin(), 0, 0, Math.round(size));
		Gui2D.pop(graphics);
	}

	/** Draws you in this window, your feet at this height or {@code down} under it; everything is in pixels, the mouse too. */
	void draw(final GuiGraphicsExtractor graphics, final Outfit worn, final float left, final float top, final float right, final float bottom, final float feetY, final float down,
		final float mouseX, final float mouseY) {
		float unit = (float)(1.0 / Minecraft.getInstance().getWindow().getGuiScale());
		int areaX = Math.round(left * unit);
		int areaY = Math.round(top * unit);
		int areaRight = Math.round(right * unit);
		int areaBottom = Math.round(bottom * unit);
		//? if >=1.19.3 {
		this.setX(areaX);
		this.setY(areaY);
		//?} else {
		/*this.x = areaX;
		this.y = areaY;
		*///?}
		this.width = areaRight - areaX;
		this.height = areaBottom - areaY;

		long now = Util.getMillis();
		float seconds = Math.min(0.1F, (now - this.lastFrame) / 1000.0F);
		this.lastFrame = now;
		if (!Ease.still && now - this.draggedAt > 2500L) {
			this.rotationY = Mth.wrapDegrees(this.rotationY + AUTO_TURN * seconds);
		}
		// as big as the window lets everything be seen; it goes a little further when wings are put on
		Emotes.Playing emote = Emotes.playing();
		float span = Extras.wings() != null ? WINGS_SPAN : emote != null ? EMOTE_SPAN : 1.0F;
		float room = (feetY - top) * unit;
		float wanted = Math.min(room / (TALL + (worn.hat() == Cosmetic.NONE ? 0.0F : HAT)), this.width / span);
		this.scale = this.scale == 0.0F ? wanted : Ease.mix(this.scale, wanted, Ease.follow(seconds, 9.0F));
		// the whole body turns; the head looks at the mouse (as in the inventory), as long as the
		// body faces you: seen from behind, the head goes back to straight ahead
		float centerX = (left + right) / 2.0F * unit;
		float lookX = (float)Math.atan((centerX - mouseX * unit) / (this.scale * 1.4F));
		float lookY = (float)Math.atan((feetY * unit - this.scale * 1.6F - mouseY * unit) / (this.scale * 1.4F));
		float facing = Mth.wrapDegrees(this.rotationY);
		float weight = Ease.clamp(1.0F - Math.abs(facing) / 100.0F);
		float eased = Ease.follow(seconds, 17.0F);
		this.headYaw = Ease.mix(this.headYaw, Ease.clamp(lookX * 36.0F - facing, -60.0F, 60.0F) * weight, eased);
		this.headPitch = Ease.mix(this.headPitch, Ease.clamp(-lookY * 13.0F, -16.0F, 16.0F) * weight, eased);

		this.figure.tilt = this.rotationX;
		this.figure.bodyYaw = this.rotationY;
		this.figure.headYaw = this.headYaw;
		this.figure.headPitch = this.headPitch;
		this.figure.emote = emote;
		this.figure.draw(graphics, worn, centerX, (feetY + down) * unit, this.scale, areaX, areaY, areaRight, areaBottom);
	}

	/** Nothing: {@link #draw} does, in the middle of what the view draws. */
	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
	}

	@Override
	//? if >=1.21.9 {
	protected void onDrag(final net.minecraft.client.input.MouseButtonEvent event, final double dragX, final double dragY) {
	//?} else {
	/*protected void onDrag(final double mouseX, final double mouseY, final double dragX, final double dragY) {
	*///?}
		// both ways reversed from 1.0.4, where players found them inverted
		this.rotationX = Mth.clamp(this.rotationX - (float)dragY * 1.5F, -35.0F, 35.0F);
		this.rotationY -= (float)dragX * 2.5F;
		this.draggedAt = Util.getMillis();
	}

	@Override
	public void playDownSound(final SoundManager soundManager) {
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
	}
}
