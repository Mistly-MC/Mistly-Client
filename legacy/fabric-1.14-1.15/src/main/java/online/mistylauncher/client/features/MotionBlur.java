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

package online.mistylauncher.client.features;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import online.mistylauncher.client.MistyClient;
import online.mistylauncher.client.config.MistyConfig;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

/**
 * Motion blur: each frame of the world is mixed with the frames before it, so what moves on the
 * screen (turning the camera, running) leaves a short trail. The HUD and the screens are drawn
 * after it and stay sharp.
 *
 * <p>A post effect of the game ({@code assets/misty/post_effect/motion_blur_<level>.json}): it keeps
 * the last image in a persistent target and mixes the new one with it. One file per strength,
 * since a post effect's values are fixed in its file. Before 1.21.2 the post effects are of the
 * older kind ({@code assets/misty/post_chain/}, with the program {@code mistly_motion_blur}).
 */
public final class MotionBlur {
	private static final Logger LOG = LogManager.getLogger("misty-client");
	/** Strengths of the slider: 1 (10 % of the last image kept) to 9 (90 %). */
	public static final int MIN = 1;
	public static final int MAX = 9;

	/** The effect failed to load or to run: not tried again until it is turned on again. */
	private static boolean failed;

	private MotionBlur() {
	}

	private static PostChain chain;
	private static int chainStrength;
	private static int chainWidth = -1;
	private static int chainHeight = -1;

	// Called by the game renderer once the world of this frame is drawn (and its own post effects), before the HUD
	public static void apply(final float partialTick) {
		Minecraft minecraft = Minecraft.getInstance();
		MistyConfig config = MistyClient.config();
		if (!config.motionBlur || failed || minecraft.level == null) {
			close();
			return;
		}
		RenderTarget main = mainTarget(minecraft);
		try {
			int strength = strength(config);
			if (chain == null || chainStrength != strength) {
				close();
				chain = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(), main, MistyClient.id("post_chain/motion_blur_" + strength + ".json"));
				chainStrength = strength;
			}
			if (chainWidth != main.width || chainHeight != main.height) {
				chain.resize(main.width, main.height);
				chainWidth = main.width;
				chainHeight = main.height;
			}
			com.mojang.blaze3d.systems.RenderSystem.disableBlend();
			com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
			// the GL state the game sets around its own post effects before 1.17 (texture on, the
			// texture matrix reset), then given back as the HUD expects it
			com.mojang.blaze3d.systems.RenderSystem.disableAlphaTest();
			com.mojang.blaze3d.systems.RenderSystem.enableTexture();
			com.mojang.blaze3d.systems.RenderSystem.matrixMode(5890);
			com.mojang.blaze3d.systems.RenderSystem.pushMatrix();
			com.mojang.blaze3d.systems.RenderSystem.loadIdentity();
			chain.process(partialTick);
			com.mojang.blaze3d.systems.RenderSystem.popMatrix();
			com.mojang.blaze3d.systems.RenderSystem.matrixMode(5888);
			com.mojang.blaze3d.systems.RenderSystem.enableTexture();
			com.mojang.blaze3d.systems.RenderSystem.enableAlphaTest();
		} catch (java.io.IOException | RuntimeException e) {
			failed = true;
			close();
			LOG.warn("Misty Client: motion blur turned off, the effect does not work here", e);
		}
	}

	private static void close() {
		if (chain != null) {
			chain.close();
			chain = null;
			chainWidth = -1;
			chainHeight = -1;
		}
	}

	/** Turned on again in the settings: the effect is tried again, even if it failed before. */
	public static void retry() {
		failed = false;
	}

	public static int strength(final MistyConfig config) {
		return Mth.clamp(config.motionBlurStrength, MIN, MAX);
	}

	private static RenderTarget mainTarget(final Minecraft minecraft) {
		return minecraft.getMainRenderTarget();
	}
}
