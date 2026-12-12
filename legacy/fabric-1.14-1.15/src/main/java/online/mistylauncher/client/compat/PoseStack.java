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

package online.mistylauncher.client.compat;

//? if <1.15 {
/*import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.math.Quaternion;

/^*
 * The pose stack for 1.14, which had none: each change goes straight onto the GL matrix (the
 * interface is drawn right away, so the order is the same).
 ^/
public final class PoseStack {
	public void pushPose() {
		GlStateManager.pushMatrix();
	}

	public void popPose() {
		GlStateManager.popMatrix();
	}

	public void translate(final double x, final double y, final double z) {
		GlStateManager.translated(x, y, z);
	}

	public void scale(final float x, final float y, final float z) {
		GlStateManager.scalef(x, y, z);
	}

	public void mulPose(final Quaternion rotation) {
		float r = Math.max(-1.0F, Math.min(1.0F, rotation.r()));
		float angle = (float)Math.toDegrees(2.0 * Math.acos(r));
		double s = Math.sqrt(1.0 - r * r);
		if (s < 1.0E-4) {
			return;
		}
		GlStateManager.rotatef(angle, (float)(rotation.i() / s), (float)(rotation.j() / s), (float)(rotation.k() / s));
	}
}
*///?}
