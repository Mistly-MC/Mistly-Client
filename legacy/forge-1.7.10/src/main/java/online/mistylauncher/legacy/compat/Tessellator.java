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

package online.mistylauncher.legacy.compat;

/** 1.8's Tessellator (one instance, its vertex builder, draw) over 1.7.10's. */
public final class Tessellator {
	private static final Tessellator INSTANCE = new Tessellator();
	private final WorldRenderer renderer = new WorldRenderer(net.minecraft.client.renderer.Tessellator.instance);

	private Tessellator() {
	}

	public static Tessellator getInstance() {
		return INSTANCE;
	}

	public WorldRenderer getWorldRenderer() {
		return this.renderer;
	}

	public void draw() {
		net.minecraft.client.renderer.Tessellator.instance.draw();
	}
}
