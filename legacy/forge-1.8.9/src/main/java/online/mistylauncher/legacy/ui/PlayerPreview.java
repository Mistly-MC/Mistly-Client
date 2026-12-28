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

package online.mistylauncher.legacy.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.legacy.compat.Painter;
import online.mistylauncher.legacy.features.Emotes;
import online.mistylauncher.legacy.features.Extras;
import online.mistylauncher.legacy.features.Outfit;

/** You in 3D ({@link PlayerFigure}), in the wardrobe: turning slowly, or turned with the mouse. The view says where and when. */
final class PlayerPreview {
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
	private long lastFrame = Minecraft.getSystemTime();
	/** Last time the player turned it: the slow turn starts again a moment after. */
	private long draggedAt;
	/** Where it is, in GUI pixels. */
	private int left;
	private int top;
	private int right;
	private int bottom;
	/** The mouse turns it, from there. */
	private boolean held;
	private int fromX;
	private int fromY;

	/** Draws you in this window, your feet at this height or {@code down} under it; everything is in pixels, the mouse too. */
	void draw(final float fromLeft, final float fromTop, final float toRight, final float toBottom, final float feetY, final float down, final float mouseX, final float mouseY) {
		float unit = 1.0F / Painter.pixels();
		this.left = Math.round(fromLeft * unit);
		this.top = Math.round(fromTop * unit);
		this.right = Math.round(toRight * unit);
		this.bottom = Math.round(toBottom * unit);

		long now = Minecraft.getSystemTime();
		float seconds = Math.min(0.1F, (now - this.lastFrame) / 1000.0F);
		this.lastFrame = now;
		if (!Ease.still && now - this.draggedAt > 2500L) {
			this.rotationY = MathHelper.wrapAngleTo180_float(this.rotationY + AUTO_TURN * seconds);
		}
		// as big as the window lets everything be seen; it goes a little further when wings are put on
		Emotes.Playing emote = Emotes.playing();
		float span = Extras.wings() != null ? WINGS_SPAN : emote != null ? EMOTE_SPAN : 1.0F;
		float room = (feetY - fromTop) * unit;
		float wanted = Math.min(room / (TALL + (Outfit.NONE.equals(Extras.hat()) ? 0.0F : HAT)), (this.right - this.left) / span);
		this.scale = this.scale == 0.0F ? wanted : Ease.mix(this.scale, wanted, Ease.follow(seconds, 9.0F));
		// the whole body turns; the head looks at the mouse (as in the inventory), as long as the
		// body faces you: seen from behind, the head goes back to straight ahead
		float centerX = (fromLeft + toRight) / 2.0F * unit;
		float lookX = (float)Math.atan((centerX - mouseX * unit) / (this.scale * 1.4F));
		float lookY = (float)Math.atan((feetY * unit - this.scale * 1.6F - mouseY * unit) / (this.scale * 1.4F));
		float facing = MathHelper.wrapAngleTo180_float(this.rotationY);
		float weight = Ease.clamp(1.0F - Math.abs(facing) / 100.0F);
		float eased = Ease.follow(seconds, 17.0F);
		this.headYaw = Ease.mix(this.headYaw, Ui.clamp(lookX * 36.0F - facing, -60.0F, 60.0F) * weight, eased);
		this.headPitch = Ease.mix(this.headPitch, Ui.clamp(-lookY * 13.0F, -16.0F, 16.0F) * weight, eased);

		this.figure.tilt = this.rotationX;
		this.figure.bodyYaw = this.rotationY;
		this.figure.headYaw = this.headYaw;
		this.figure.headPitch = this.headPitch;
		this.figure.emote = emote;
		this.figure.draw(centerX, (feetY + down) * unit, this.scale, this.left, this.top, this.right, this.bottom);
	}

	/** The button of the mouse went down there: on you, it turns you until it is up. */
	void press(final int mouseX, final int mouseY) {
		this.held = mouseX >= this.left && mouseX < this.right && mouseY >= this.top && mouseY < this.bottom;
		this.fromX = mouseX;
		this.fromY = mouseY;
	}

	void drag(final int mouseX, final int mouseY) {
		if (!this.held) {
			return;
		}
		// both ways reversed from 1.0.4, where players found them inverted
		this.rotationX = Ui.clamp(this.rotationX - (mouseY - this.fromY) * 1.5F, -35.0F, 35.0F);
		this.rotationY -= (mouseX - this.fromX) * 2.5F;
		this.draggedAt = Minecraft.getSystemTime();
		this.fromX = mouseX;
		this.fromY = mouseY;
	}

	void release() {
		this.held = false;
	}
}
