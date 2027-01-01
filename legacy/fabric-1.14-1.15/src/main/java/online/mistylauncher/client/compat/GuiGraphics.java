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

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
//? if >=1.15 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11;

/**
 * The game's GuiGraphics (1.20) for 1.14 and 1.15: what the mod draws with. The game drew its
 * interface without a pose stack then (straight through the GL matrix): the mod's own pose is
 * put on the GL matrix around each drawing.
 */
public final class GuiGraphics {
	private static final Gradient GRADIENT = new Gradient();
	private final PoseStack pose;

	public GuiGraphics() {
		this(new PoseStack());
	}

	public GuiGraphics(final PoseStack pose) {
		this.pose = pose;
	}

	public PoseStack pose() {
		return this.pose;
	}

	public int guiWidth() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	public int guiHeight() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}

	/** Draws with the pose on the GL matrix. */
	//? if >=1.15 {
	public void inPose(final Runnable draw) {
		RenderSystem.pushMatrix();
		RenderSystem.multMatrix(this.pose.last().pose());
		draw.run();
		RenderSystem.popMatrix();
	}

	private int inPose(final IntSupplier draw) {
		RenderSystem.pushMatrix();
		RenderSystem.multMatrix(this.pose.last().pose());
		int result = draw.getAsInt();
		RenderSystem.popMatrix();
		return result;
	}
	//?} else {
	/*// 1.14: the pose is already on the GL matrix (see compat.PoseStack)
	public void inPose(final Runnable draw) {
		draw.run();
	}

	private int inPose(final IntSupplier draw) {
		return draw.getAsInt();
	}
	*///?}

	public void fill(final int x1, final int y1, final int x2, final int y2, final int color) {
		this.inPose(() -> GuiComponent.fill(x1, y1, x2, y2, color));
	}

	public void fillGradient(final int x1, final int y1, final int x2, final int y2, final int top, final int bottom) {
		this.inPose(() -> GRADIENT.gradient(x1, y1, x2, y2, top, bottom));
	}

	public void renderOutline(final int x, final int y, final int width, final int height, final int color) {
		this.fill(x, y, x + width, y + 1, color);
		this.fill(x, y + height - 1, x + width, y + height, color);
		this.fill(x, y + 1, x + 1, y + height - 1, color);
		this.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
	}

	public int drawString(final Font font, final @Nullable String text, final int x, final int y, final int color, final boolean shadow) {
		if (text == null) {
			return 0;
		}
		// the font skips the text when its alpha is almost nothing
		if ((color & 0xFC000000) == 0) {
			return x;
		}
		RenderSystem.enableBlend();
		return this.inPose(() -> shadow ? font.drawShadow(text, x, y, color) : font.draw(text, x, y, color));
	}

	public int drawString(final Font font, final @Nullable Component text, final int x, final int y, final int color, final boolean shadow) {
		return this.drawString(font, text == null ? null : Texts.str(text), x, y, color, shadow);
	}

	// an area of the screen drawn into only (in GUI pixels, as the game's)
	public void enableScissor(final int x1, final int y1, final int x2, final int y2) {
		Window window = Minecraft.getInstance().getWindow();
		double scale = window.getGuiScale();
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor((int)(x1 * scale), (int)(window.getHeight() - y2 * scale), Math.max(0, (int)((x2 - x1) * scale)), Math.max(0, (int)((y2 - y1) * scale)));
	}

	public void disableScissor() {
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	public void blit(final ResourceLocation texture, final int x, final int y, final int width, final int height, final float u, final float v,
		final int regionW, final int regionH, final int texW, final int texH) {
		Minecraft.getInstance().getTextureManager().bind(texture);
		this.inPose(() -> GuiComponent.blit(x, y, width, height, u, v, regionW, regionH, texW, texH));
	}

	public void blit(final ResourceLocation texture, final int x, final int y, final float u, final float v, final int width, final int height,
		final int texW, final int texH) {
		Minecraft.getInstance().getTextureManager().bind(texture);
		this.inPose(() -> GuiComponent.blit(x, y, u, v, width, height, texW, texH));
	}

	public void renderItem(final ItemStack stack, final int x, final int y) {
		//? if <1.15
		/*com.mojang.blaze3d.platform.Lighting.turnOnGui();*/
		this.inPose(() -> Minecraft.getInstance().getItemRenderer().renderGuiItem(stack, x, y));
		//? if <1.15
		/*com.mojang.blaze3d.platform.Lighting.turnOff();*/
	}

	public void renderItemDecorations(final Font font, final ItemStack stack, final int x, final int y) {
		this.inPose(() -> Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y));
	}

	public void renderItemDecorations(final Font font, final ItemStack stack, final int x, final int y, final @Nullable String text) {
		this.inPose(() -> Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y, text));
	}

	//? if >=1.15 {
	public MultiBufferSource.BufferSource bufferSource() {
		return Minecraft.getInstance().renderBuffers().bufferSource();
	}

	public void flush() {
		RenderSystem.disableDepthTest();
		this.bufferSource().endBatch();
		RenderSystem.enableDepthTest();
	}
	//?} else {
	/*// 1.14: everything is drawn at once
	public void flush() {
	}
	*///?}

	// the game's gradient is only open to its GUI components
	private static final class Gradient extends GuiComponent {
		void gradient(final int x1, final int y1, final int x2, final int y2, final int top, final int bottom) {
			this.fillGradient(x1, y1, x2, y2, top, bottom);
		}
	}

	// a player's face from their skin texture: the face, then the hat layer over it
	public static void face(final GuiGraphics graphics, final ResourceLocation skin, final int x, final int y, final int size) {
		Minecraft.getInstance().getTextureManager().bind(skin);
		RenderSystem.enableBlend();
		graphics.inPose(() -> {
			GuiComponent.blit(x, y, size, size, 8.0F, 8.0F, 8, 8, 64, 64);
			GuiComponent.blit(x, y, size, size, 40.0F, 8.0F, 8, 8, 64, 64);
		});
		RenderSystem.disableBlend();
	}
}
