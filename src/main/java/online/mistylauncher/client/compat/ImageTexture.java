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

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * A texture made in code from an image, registered under a name. Since 26.4 the game has no
 * such texture: the image goes to the GPU itself and the texture manager gets it as an external
 * one (the previous one under the same name is closed here, the game does not).
 */
public final class ImageTexture {
	//? if >=26.4 {
	/*private static final java.util.Map<Identifier, ImageTexture> REGISTERED = new java.util.HashMap<>();
	private final NativeImage image;
	private final net.minecraft.client.renderer.texture.TextureResources resources;
	*///?} else {
	private final net.minecraft.client.renderer.texture.DynamicTexture texture;
	//?}

	private ImageTexture(final String name, final NativeImage image) {
		//? if >=26.4 {
		/*this.image = image;
		this.resources = net.minecraft.client.renderer.texture.TextureResources.from2dImage(() -> name, image);
		*///?} else if >=1.21.5 {
		this.texture = new net.minecraft.client.renderer.texture.DynamicTexture(() -> name, image);
		//?} else {
		/*this.texture = new net.minecraft.client.renderer.texture.DynamicTexture(image);
		*///?}
	}

	/** The image in a texture named {@code id} (in place of the one it had), on the render thread. */
	public static ImageTexture register(final Identifier id, final String name, final NativeImage image) {
		ImageTexture texture = new ImageTexture(name, image);
		//? if >=26.4 {
		/*Minecraft.getInstance().getTextureManager().registerProvider(id, new net.minecraft.client.renderer.texture.ExternalTextureProvider(texture.resources));
		ImageTexture old = REGISTERED.put(id, texture);
		if (old != null) {
			old.resources.close();
			old.image.close();
		}
		*///?} else {
		Minecraft.getInstance().getTextureManager().register(id, texture.texture);
		//?}
		return texture;
	}

	/** The image, to paint in before {@link #upload()}. */
	public NativeImage pixels() {
		//? if >=26.4 {
		/*return this.image;
		*///?} else {
		return this.texture.getPixels();
		//?}
	}

	/** Sends the image as it is now to the GPU. */
	public void upload() {
		//? if >=26.4 {
		/*this.image.writeToGpuTexture(com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder(), this.resources.texture());
		*///?} else {
		this.texture.upload();
		//?}
	}
}
