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

import online.mistylauncher.client.compat.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.systems.RenderSystem;

/**
 * The interface's drawing that changed in 1.21.6: its own 2D matrix (before: the 3D pose stack)
 * and pictures drawn with a pipeline and a tint (before: the shader colour).
 */
public final class Gui2D {
	private Gui2D() {
	}

	public static void push(final GuiGraphics graphics) {
		graphics.pose().pushPose();
	}

	public static void pop(final GuiGraphics graphics) {
		graphics.pose().popPose();
	}

	public static void translate(final GuiGraphics graphics, final float x, final float y) {
		graphics.pose().translate(x, y, 0.0F);
	}

	public static void scale(final GuiGraphics graphics, final float x, final float y) {
		graphics.pose().scale(x, y, 1.0F);
	}

	/** A picture: (u, v) and the region's size in it, stretched to width × height. */
	public static void blit(final GuiGraphics graphics, final ResourceLocation texture, final int x, final int y, final float u, final float v,
		final int width, final int height, final int regionW, final int regionH, final int texW, final int texH, final int color) {
		RenderSystem.enableBlend();
		com.mojang.blaze3d.systems.RenderSystem.color4f((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, (color >>> 24) / 255.0F);
		graphics.blit(texture, x, y, width, height, u, v, regionW, regionH, texW, texH);
		com.mojang.blaze3d.systems.RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	public static void blit(final GuiGraphics graphics, final ResourceLocation texture, final int x, final int y, final float u, final float v,
		final int width, final int height, final int regionW, final int regionH, final int texW, final int texH) {
		blit(graphics, texture, x, y, u, v, width, height, regionW, regionH, texW, texH, 0xFFFFFFFF);
	}

	/** The region the size of the picture drawn. */
	public static void blit(final GuiGraphics graphics, final ResourceLocation texture, final int x, final int y, final float u, final float v,
		final int width, final int height, final int texW, final int texH) {
		blit(graphics, texture, x, y, u, v, width, height, width, height, texW, texH, 0xFFFFFFFF);
	}

	/** The region the size of the picture drawn, tinted. */
	public static void blit(final GuiGraphics graphics, final ResourceLocation texture, final int x, final int y, final float u, final float v,
		final int width, final int height, final int texW, final int texH, final int color) {
		blit(graphics, texture, x, y, u, v, width, height, width, height, texW, texH, color);
	}

	/** A sprite of the game's GUI atlas, tinted (ARGB: its alpha fades it). */
	public static void sprite(final GuiGraphics graphics, final ResourceLocation sprite, final int x, final int y, final int width, final int height,
		final int color) {
		RenderSystem.enableBlend();
		com.mojang.blaze3d.systems.RenderSystem.color4f((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, (color >>> 24) / 255.0F);
		blitSprite(graphics, sprite, x, y, width, height);
		com.mojang.blaze3d.systems.RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** A sprite of the game's GUI atlas. */
	public static void sprite(final GuiGraphics graphics, final ResourceLocation sprite, final int x, final int y, final int width, final int height) {
		RenderSystem.enableBlend();
		blitSprite(graphics, sprite, x, y, width, height);
	}

	private static void blitSprite(final GuiGraphics graphics, final ResourceLocation sprite, final int x, final int y, final int width, final int height) {
		// no GUI atlas before 1.20.2: the textures the sprites came from
		String path = sprite.getPath();
		String namespace = sprite.getNamespace();
		if (path.startsWith("hud/food_")) {
			int u = path.equals("hud/food_empty") ? 16 : path.equals("hud/food_half") ? 61 : 52;
			graphics.blit(new ResourceLocation("textures/gui/icons.png"), x, y, width, height, u, 27, 9, 9, 256, 256);
			return;
		}
		String texture = path.startsWith("textures/") ? path
			: path.startsWith("mob_effect/") ? "textures/" + path + ".png"
			: path.startsWith("container/slot/") ? "textures/item/empty_armor_slot_" + path.substring("container/slot/".length()) + ".png"
			: "textures/gui/sprites/" + path + ".png";
		graphics.blit(new ResourceLocation(namespace, texture), x, y, 0.0F, 0.0F, width, height, width, height);
	}
}
