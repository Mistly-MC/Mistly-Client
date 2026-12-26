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

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** The pixels of a picture. */
public final class Pixels {
	public final int width;
	public final int height;
	public final int[] argb;

	public Pixels(final int width, final int height, final int[] argb) {
		this.width = width;
		this.height = height;
		this.argb = argb;
	}

	/**
	 * One of the interface's own pictures (RGBA or 256 colours, 8 bits, not interlaced), without the
	 * game: it has another way to read them in each of its versions, and none before it is loaded.
	 */
	public static Pixels read(final String path) throws IOException {
		try (InputStream file = Pixels.class.getResourceAsStream(path)) {
			if (file == null) {
				throw new IOException(path + " is not in the jar");
			}
			DataInputStream in = new DataInputStream(new BufferedInputStream(file, 1 << 16));
			in.readLong();
			int width = 0;
			int height = 0;
			int[] palette = null;
			ByteArrayOutputStream data = new ByteArrayOutputStream(1 << 20);
			while (true) {
				byte[] chunk = new byte[in.readInt()];
				int type = in.readInt();
				in.readFully(chunk);
				in.readInt();
				if (type == 0x49484452) {
					width = (chunk[0] & 0xFF) << 24 | (chunk[1] & 0xFF) << 16 | (chunk[2] & 0xFF) << 8 | chunk[3] & 0xFF;
					height = (chunk[4] & 0xFF) << 24 | (chunk[5] & 0xFF) << 16 | (chunk[6] & 0xFF) << 8 | chunk[7] & 0xFF;
					if (chunk[8] != 8 || chunk[9] != 6 && chunk[9] != 3 || chunk[12] != 0) {
						throw new IOException(path + ": only 8-bit RGBA and palettes are read here");
					}
				} else if (type == 0x504C5445) {
					palette = new int[256];
					for (int i = 0; i < chunk.length / 3; i++) {
						palette[i] = 0xFF000000 | (chunk[i * 3] & 0xFF) << 16 | (chunk[i * 3 + 1] & 0xFF) << 8 | chunk[i * 3 + 2] & 0xFF;
					}
				} else if (type == 0x74524E53 && palette != null) {
					for (int i = 0; i < chunk.length; i++) {
						palette[i] = palette[i] & 0xFFFFFF | (chunk[i] & 0xFF) << 24;
					}
				} else if (type == 0x49444154) {
					data.write(chunk);
				} else if (type == 0x49454E44) {
					return new Pixels(width, height, pixels(data.toByteArray(), width, height, palette));
				}
			}
		} catch (DataFormatException e) {
			throw new IOException(path, e);
		}
	}

	private static int[] pixels(final byte[] data, final int width, final int height, final int[] palette) throws DataFormatException {
		int[] argb = new int[width * height];
		int bytes = palette == null ? 4 : 1;
		int size = width * bytes;
		byte[] above = new byte[size];
		byte[] row = new byte[size + 1];
		Inflater inflater = new Inflater();
		inflater.setInput(data);
		for (int y = 0; y < height; y++) {
			int read = 0;
			while (read <= size) {
				int more = inflater.inflate(row, read, size + 1 - read);
				if (more == 0 && (inflater.finished() || inflater.needsInput())) {
					throw new DataFormatException("cut short");
				}
				read += more;
			}
			byte filter = row[0];
			for (int x = 0; x < size; x++) {
				int left = x >= bytes ? row[x + 1 - bytes] & 0xFF : 0;
				int up = above[x] & 0xFF;
				int guess = 0;
				if (filter == 1) {
					guess = left;
				} else if (filter == 2) {
					guess = up;
				} else if (filter == 3) {
					guess = left + up >> 1;
				} else if (filter == 4) {
					int corner = x >= bytes ? above[x - bytes] & 0xFF : 0;
					int toLeft = Math.abs(up - corner);
					int toUp = Math.abs(left - corner);
					int toCorner = Math.abs(left + up - 2 * corner);
					guess = toLeft <= toUp && toLeft <= toCorner ? left : toUp <= toCorner ? up : corner;
				}
				row[x + 1] += (byte)guess;
			}
			System.arraycopy(row, 1, above, 0, size);
			for (int x = 0, at = y * width; x < size; x += bytes, at++) {
				argb[at] = palette != null ? palette[above[x] & 0xFF]
					: (above[x + 3] & 0xFF) << 24 | (above[x] & 0xFF) << 16 | (above[x + 1] & 0xFF) << 8 | above[x + 2] & 0xFF;
			}
		}
		inflater.end();
		return argb;
	}

	/** This part of the picture shrunk (or not) to {@code w} × {@code h}: each pixel is the mean of what it covers. */
	public void shrink(final int[] to, final int toWidth, final int left, final int top, final int w, final int h) {
		float stepX = this.width / (float)w;
		float stepY = this.height / (float)h;
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				float a = 0.0F;
				float r = 0.0F;
				float g = 0.0F;
				float b = 0.0F;
				float all = 0.0F;
				for (int sy = (int)(y * stepY); sy < this.height && sy < (y + 1) * stepY; sy++) {
					float partY = Math.min(sy + 1, (y + 1) * stepY) - Math.max(sy, y * stepY);
					for (int sx = (int)(x * stepX); sx < this.width && sx < (x + 1) * stepX; sx++) {
						float part = partY * (Math.min(sx + 1, (x + 1) * stepX) - Math.max(sx, x * stepX));
						int color = this.argb[sy * this.width + sx];
						float alpha = (color >>> 24) * part;
						all += part;
						a += alpha;
						r += (color >> 16 & 0xFF) * alpha;
						g += (color >> 8 & 0xFF) * alpha;
						b += (color & 0xFF) * alpha;
					}
				}
				if (a > 0.0F) {
					to[(top + y) * toWidth + left + x] = Math.round(a / all) << 24 | Math.round(r / a) << 16 | Math.round(g / a) << 8 | Math.round(b / a);
				}
			}
		}
	}
}
