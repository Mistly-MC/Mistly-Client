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

/**
 * 1.8's vertex builder over 1.7.10's tessellator: begin, then for each vertex its position, its
 * texture and colour if any, endVertex.
 */
public final class WorldRenderer {
	private final net.minecraft.client.renderer.Tessellator tessellator;
	private double x;
	private double y;
	private double z;
	private boolean textured;
	private double u;
	private double v;

	WorldRenderer(final net.minecraft.client.renderer.Tessellator tessellator) {
		this.tessellator = tessellator;
	}

	public void begin(final int mode, final DefaultVertexFormats format) {
		this.tessellator.startDrawing(mode);
	}

	public WorldRenderer pos(final double x, final double y, final double z) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.textured = false;
		return this;
	}

	public WorldRenderer tex(final double u, final double v) {
		this.textured = true;
		this.u = u;
		this.v = v;
		return this;
	}

	public WorldRenderer color(final int r, final int g, final int b, final int a) {
		this.tessellator.setColorRGBA(r, g, b, a);
		return this;
	}

	public WorldRenderer color(final float r, final float g, final float b, final float a) {
		this.tessellator.setColorRGBA_F(r, g, b, a);
		return this;
	}

	public void endVertex() {
		if (this.textured) {
			this.tessellator.addVertexWithUV(this.x, this.y, this.z, this.u, this.v);
		} else {
			this.tessellator.addVertex(this.x, this.y, this.z);
		}
	}
}
