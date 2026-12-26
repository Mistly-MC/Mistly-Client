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

package online.mistylauncher.client.draw;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A small object made of boxes, as the game's own models are (a hat, a pair of wings), drawn once in a
 * picture: a wardrobe full of them then costs no more than a wardrobe full of icons. It is in the
 * game's model space: y goes down, the front looks towards -z.
 */
public final class Model {
	/** Each pixel is the mean of this many, on each side. */
	private static final int FINE = 3;
	/** Where the light comes from: above, a little to the left, in front. */
	private static final float[] LIGHT = { -0.36F, -0.78F, -0.51F };

	/** Where its texture comes from; called on the pictures' thread. */
	public interface Texture {
		Pixels open() throws IOException;
	}

	/** One side of a box: a corner, the way its texture goes from there, and this part of the texture. */
	private static final class Face {
		final float[] corner;
		final float[] across;
		final float[] down;
		final float u0;
		final float v0;
		final float u1;
		final float v1;

		Face(final float[] corner, final float[] right, final float[] under, final float u0, final float v0, final float u1, final float v1) {
			this.corner = corner;
			this.across = minus(right, corner);
			this.down = minus(under, corner);
			this.u0 = u0;
			this.v0 = v0;
			this.u1 = u1;
			this.v1 = v1;
		}
	}

	private final Texture texture;
	private final int textureWidth;
	private final int textureHeight;
	private final List<Face> faces = new ArrayList<>();

	/** The places in {@code texture} are given as if it were this big. */
	public Model(final Texture texture, final int textureWidth, final int textureHeight) {
		this.texture = texture;
		this.textureWidth = textureWidth;
		this.textureHeight = textureHeight;
	}

	/**
	 * Adds a box: where its sides start in the texture (laid out as in the game), its corner and its
	 * size, then the parts it is on, the closest first: where each one is, and its turns around x, y and z.
	 */
	public Model box(final int u, final int v, final boolean mirror, final float x, final float y, final float z, final float w, final float h, final float d, final float[]... parts) {
		float left = mirror ? x + w : x;
		float right = mirror ? x : x + w;
		float[][] c = new float[8][];
		for (int i = 0; i < 8; i++) {
			// the corners in the game's order: around the front, then around the back
			boolean far = (i & 3) == 1 || (i & 3) == 2;
			c[i] = new float[] { far ? right : left, (i & 2) == 0 ? y : y + h, i < 4 ? z : z + d };
			for (float[] part : parts) {
				c[i] = place(c[i], part);
			}
		}
		float a = u + d;
		float b = a + w;
		float top = v + d;
		float end = top + h;
		this.faces.add(new Face(c[4], c[5], c[0], a, v, b, top));
		this.faces.add(new Face(c[3], c[2], c[7], b, top, b + w, v));
		this.faces.add(new Face(c[4], c[0], c[7], u, top, a, end));
		this.faces.add(new Face(c[0], c[1], c[3], a, top, b, end));
		this.faces.add(new Face(c[1], c[5], c[2], b, top, b + d, end));
		this.faces.add(new Face(c[5], c[4], c[6], b + d, top, b + d + w, end));
		return this;
	}

	private static float[] place(final float[] p, final float[] part) {
		float[] turned = turn(p, part[3], part[4], part[5]);
		return new float[] { turned[0] + part[0], turned[1] + part[1], turned[2] + part[2] };
	}

	/** Turned around x, then y, then z. */
	private static float[] turn(final float[] p, final float aroundX, final float aroundY, final float aroundZ) {
		double y = p[1] * Math.cos(aroundX) - p[2] * Math.sin(aroundX);
		double z = p[1] * Math.sin(aroundX) + p[2] * Math.cos(aroundX);
		double x = p[0] * Math.cos(aroundY) + z * Math.sin(aroundY);
		z = z * Math.cos(aroundY) - p[0] * Math.sin(aroundY);
		return new float[] { (float)(x * Math.cos(aroundZ) - y * Math.sin(aroundZ)), (float)(x * Math.sin(aroundZ) + y * Math.cos(aroundZ)), (float)z };
	}

	private static float[] minus(final float[] a, final float[] b) {
		return new float[] { a[0] - b[0], a[1] - b[1], a[2] - b[2] };
	}

	/** What draws it, for {@link Sprites#made}: turned by {@code yaw}, seen from {@code pitch} above (radians), as big as it fits. */
	public Picture.Painter seen(final float yaw, final float pitch) {
		return (argb, width, height, scale) -> this.paint(argb, width, height, yaw, pitch);
	}

	private void paint(final int[] argb, final int width, final int height, final float yaw, final float pitch) {
		Pixels skin;
		try {
			skin = this.texture.open();
		} catch (IOException e) {
			return;
		}
		List<Face> turned = new ArrayList<>();
		for (Face face : this.faces) {
			float[] corner = this.view(face.corner, yaw, pitch);
			float[] across = this.view(face.across, yaw, pitch);
			float[] down = this.view(face.down, yaw, pitch);
			turned.add(new Face(corner, plus(corner, across), plus(corner, down), face.u0, face.v0, face.u1, face.v1));
		}
		// the ones behind first: what is seen through is right too
		turned.sort((a, b) -> Float.compare(middle(b), middle(a)));
		// once small, to know where it is: parts of its texture are empty
		int probe = 160;
		float reach = 0.0F;
		for (Face face : turned) {
			for (int i = 0; i < 4; i++) {
				reach = Math.max(reach, Math.max(Math.abs(at(face, i, 0)), Math.abs(at(face, i, 1))));
			}
		}
		if (reach <= 0.0F) {
			return;
		}
		float unit = (probe / 2 - 1) / reach;
		int[] small = new int[probe * probe];
		this.fill(small, probe, probe, turned, skin, unit, probe / 2.0F, probe / 2.0F);
		int left = probe;
		int top = probe;
		int right = 0;
		int bottom = 0;
		for (int i = 0; i < small.length; i++) {
			if (small[i] >>> 24 > 16) {
				left = Math.min(left, i % probe);
				right = Math.max(right, i % probe + 1);
				top = Math.min(top, i / probe);
				bottom = Math.max(bottom, i / probe + 1);
			}
		}
		if (left >= right) {
			return;
		}
		int wide = width * FINE;
		int high = height * FINE;
		float bigger = Math.min((wide - 4) / (float)(right - left), (high - 4) / (float)(bottom - top));
		float centerX = wide / 2.0F - ((left + right) / 2.0F - probe / 2.0F) * bigger;
		float centerY = high / 2.0F - ((top + bottom) / 2.0F - probe / 2.0F) * bigger;
		int[] big = new int[wide * high];
		this.fill(big, wide, high, turned, skin, unit * bigger, centerX, centerY);
		new Pixels(wide, high, big).shrink(argb, width, 0, 0, width, height);
	}

	/** As the eye sees it: x to the right, y down, z away. */
	private float[] view(final float[] p, final float yaw, final float pitch) {
		return turn(turn(p, 0.0F, yaw, 0.0F), pitch, 0.0F, 0.0F);
	}

	private static float[] plus(final float[] a, final float[] b) {
		return new float[] { a[0] + b[0], a[1] + b[1], a[2] + b[2] };
	}

	private static float middle(final Face face) {
		return face.corner[2] + (face.across[2] + face.down[2]) / 2.0F;
	}

	private static float at(final Face face, final int corner, final int axis) {
		return face.corner[axis] + ((corner & 1) == 0 ? 0.0F : face.across[axis]) + (corner < 2 ? 0.0F : face.down[axis]);
	}

	private void fill(final int[] argb, final int width, final int height, final List<Face> faces, final Pixels skin, final float unit, final float centerX, final float centerY) {
		float[] depth = new float[argb.length];
		Arrays.fill(depth, Float.MAX_VALUE);
		float perU = skin.width / (float)this.textureWidth;
		float perV = skin.height / (float)this.textureHeight;
		for (Face face : faces) {
			float ax = face.across[0] * unit;
			float ay = face.across[1] * unit;
			float dx = face.down[0] * unit;
			float dy = face.down[1] * unit;
			float area = ax * dy - ay * dx;
			if (Math.abs(area) < 0.01F) {
				continue;
			}
			float light = light(face);
			float x0 = centerX + face.corner[0] * unit;
			float y0 = centerY + face.corner[1] * unit;
			int fromX = Math.max(0, (int)Math.floor(x0 + Math.min(0.0F, ax) + Math.min(0.0F, dx)));
			int toX = Math.min(width, (int)Math.ceil(x0 + Math.max(0.0F, ax) + Math.max(0.0F, dx)) + 1);
			int fromY = Math.max(0, (int)Math.floor(y0 + Math.min(0.0F, ay) + Math.min(0.0F, dy)));
			int toY = Math.min(height, (int)Math.ceil(y0 + Math.max(0.0F, ay) + Math.max(0.0F, dy)) + 1);
			for (int y = fromY; y < toY; y++) {
				for (int x = fromX; x < toX; x++) {
					float px = x + 0.5F - x0;
					float py = y + 0.5F - y0;
					float s = (px * dy - py * dx) / area;
					float t = (ax * py - ay * px) / area;
					if (s < 0.0F || t < 0.0F || s >= 1.0F || t >= 1.0F) {
						continue;
					}
					float z = face.corner[2] + face.across[2] * s + face.down[2] * t;
					int at = y * width + x;
					if (z > depth[at] + 0.001F) {
						continue;
					}
					int u = (int)(Ease.mix(face.u0, face.u1, s) * perU);
					int v = (int)(Ease.mix(face.v0, face.v1, t) * perV);
					int color = skin.argb[Math.min(skin.height - 1, v) * skin.width + Math.min(skin.width - 1, u)];
					int alpha = color >>> 24;
					if (alpha < 16) {
						continue;
					}
					if (alpha > 250) {
						depth[at] = z;
					}
					argb[at] = over(argb[at], color, light);
				}
			}
		}
	}

	private static float light(final Face face) {
		float[] a = face.across;
		float[] d = face.down;
		float x = a[1] * d[2] - a[2] * d[1];
		float y = a[2] * d[0] - a[0] * d[2];
		float z = a[0] * d[1] - a[1] * d[0];
		float long1 = (float)Math.sqrt(x * x + y * y + z * z);
		// the side one sees is the one that is lit
		float way = z > 0.0F ? -1.0F : 1.0F;
		return 0.62F + 0.42F * Math.max(0.0F, way * (x * LIGHT[0] + y * LIGHT[1] + z * LIGHT[2]) / long1);
	}

	/** {@code color}, lit, over what is there. */
	private static int over(final int under, final int color, final float light) {
		float top = (color >>> 24) / 255.0F;
		float low = (under >>> 24) / 255.0F * (1.0F - top);
		float all = top + low;
		int made = Math.round(all * 255.0F) << 24;
		for (int shift = 0; shift <= 16; shift += 8) {
			float mixed = (Math.min(255.0F, (color >> shift & 0xFF) * light) * top + (under >> shift & 0xFF) * low) / all;
			made |= Math.round(mixed) << shift;
		}
		return made;
	}
}
