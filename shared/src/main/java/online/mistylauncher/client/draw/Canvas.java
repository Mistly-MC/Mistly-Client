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
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Draws Mistly's interface: rounded shapes, Geist text, icons and pictures, in units that are the
 * pixels of a 1920 × 1080 window. What it draws is gathered and sent to the graphics card in as few
 * goes as possible ({@link Target}): one for everything that is in the same texture.
 *
 * <p>Two kinds of moves: {@link #place} puts something somewhere, on whole pixels so that it stays
 * sharp; {@link #move}, {@link #zoom} and {@link #fade} are for animations, and must end at 0, 1 and 1.
 * Nothing is allocated to draw a frame: keep {@link Type}s in constants, and don't build texts each time.
 */
public final class Canvas {
	private static final int STATE = 12;
	private static final int TEXTURES = Target.TEXTURES;
	/** The sizes Mistly's icon is shown at, in units. */
	private static final int[] BRANDS = { 28, 48, 52, 56 };
	private static final int BRANDS_WIDE = 28 + 48 + 52 + 56;
	/** The player wants no round corner: every shape is a rectangle, a disc too. The pictures are painted on another thread. */
	public static volatile boolean square;

	/** Where the pictures are read and made: never while a frame is drawn. */
	private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(work -> {
		Thread thread = new Thread(work, "Mistly pictures");
		thread.setDaemon(true);
		thread.setPriority(Thread.NORM_PRIORITY - 1);
		return thread;
	});

	final Target target;
	final Outlines font = Outlines.get();
	final Sheet sheet = new Sheet();
	/** Pixels of the window for one unit. */
	float scale = 1.0F;
	private float width;
	private float height;

	private float zoom;
	private float moveX;
	private float moveY;
	private float alpha;
	private float clipLeft;
	private float clipTop;
	private float clipRight;
	private float clipBottom;
	/** What is drawn appears from {@code hidden} to {@code shown}, and goes from {@code going} to {@code gone}. */
	private float hidden;
	private float shown;
	private float going;
	private float gone;
	private final float[] saved = new float[STATE * 16];
	private int depth;
	private final float[] cut = new float[4];

	private int texture;
	private float[] quads = new float[8 * 512];
	private int[] colors = new int[2 * 512];
	private int count;
	/** The items that wait for the quads under them to be sent. */
	private String[] items = new String[64];
	private float[] itemsAt = new float[4 * 64];
	private final float[] itemsCut = new float[4];
	private boolean itemsAreCut;
	private int waiting;
	/** All of them are in this rectangle. */
	private float itemsLeft;
	private float itemsTop;
	private float itemsRight;
	private float itemsBottom;
	/** How many times the last frame went to the graphics card, and with how many quads (for the measures). */
	public int batches;
	public int drawn;
	private int nextBatches;
	private int nextDrawn;

	/** Pictures that are ready, waiting for the next frame to be sent to the graphics card. */
	private final Queue<Runnable> arrived = new ConcurrentLinkedQueue<>();
	private final boolean[] there = new boolean[TEXTURES];
	private float brandScale;
	private boolean brandSquare;

	public Canvas(final Target target) {
		this.target = target;
		this.there[Target.SHEET] = true;
		this.later(() -> {
			try {
				Pixels clouds = Pixels.read("/assets/misty/ui/clouds.png");
				this.bring(Target.CLOUDS, clouds.argb, clouds.width, clouds.height, null);
				int w = clouds.width / 2;
				int h = clouds.height / 2;
				int[] half = new int[w * h];
				clouds.shrink(half, w, 0, 0, w, h);
				this.bring(Target.CLOUDS_HALF, half, w, h, null);
			} catch (IOException e) {
				throw new IllegalStateException("Mistly's clouds cannot be read", e);
			}
		});
	}

	// ── the pictures ──

	/** Work for the pictures' thread. */
	void later(final Runnable work) {
		THREAD.execute(work);
	}

	/**
	 * Work for when the game starts, on that same thread because it never ends: before LWJGL 3.4 (Minecraft
	 * 26), a thread that ends while the game loads LWJGL stops the game at once, without a crash report.
	 */
	public static void ahead(final Runnable work) {
		THREAD.execute(() -> {
			Thread.currentThread().setPriority(Thread.NORM_PRIORITY);
			work.run();
			Thread.currentThread().setPriority(Thread.NORM_PRIORITY - 1);
		});
	}

	/** From that thread: this picture is ready. It is drawn from the next frame on, after {@code then}. */
	void bring(final int texture, final int[] argb, final int width, final int height, final Runnable then) {
		Object prepared = this.target.prepare(argb, width, height);
		this.arrived.add(() -> {
			this.target.keep(texture, prepared);
			this.there[texture] = true;
			if (then != null) {
				then.run();
			}
		});
	}

	/** Mistly's icon: {@code size} is one of 28, 48, 52 and 56, the sizes it is made for. */
	public void brand(final float x, final float y, final int size, final float alpha) {
		if (this.brandScale != this.scale || this.brandSquare != square) {
			this.brandScale = this.scale;
			this.brandSquare = square;
			float scale = this.scale;
			boolean plain = square;
			this.later(() -> {
				int w = Math.round(BRANDS_WIDE * scale) + BRANDS.length * 2;
				int h = Math.round(56 * scale);
				int[] all = new int[w * h];
				try {
					Pixels icon = Pixels.read("/assets/misty/icon.png");
					int left = 0;
					for (int brand : BRANDS) {
						int pixels = Math.round(brand * scale);
						icon.shrink(all, w, left, 0, pixels, pixels);
						if (plain) {
							fillOut(all, w, left, pixels);
						} else {
							roundOff(all, w, left, pixels);
						}
						left += pixels + 1;
					}
				} catch (IOException e) {
					throw new IllegalStateException("Mistly's icon cannot be read", e);
				}
				this.bring(Target.BRAND, all, w, h, null);
			});
		}
		float w = Math.round(BRANDS_WIDE * this.scale) + BRANDS.length * 2;
		float h = Math.round(56 * this.scale);
		int left = 0;
		for (int brand : BRANDS) {
			int pixels = Math.round(brand * this.scale);
			if (brand == size) {
				float x0 = this.pixelX(x);
				float y0 = this.pixelY(y);
				this.quad(Target.BRAND, x0, y0, x0 + pixels * this.zoom, y0 + pixels * this.zoom, left / w, 0.0F, (left + pixels) / w, pixels / h, Ease.fade(0xFFFFFFFF, alpha), Ease.fade(0xFFFFFFFF, alpha));
			}
			left += pixels + 1;
		}
	}

	/** Starts a frame, on a window of this many pixels, with {@code scale} pixels for one unit. */
	public void begin(final float pixelsWide, final float pixelsHigh, final float scale) {
		for (Runnable picture = this.arrived.poll(); picture != null; picture = this.arrived.poll()) {
			picture.run();
		}
		if (scale != this.scale) {
			this.scale = scale;
			this.sheet.clear();
		}
		this.sheet.begin();
		this.width = pixelsWide / scale;
		this.height = pixelsHigh / scale;
		this.zoom = 1.0F;
		this.moveX = 0.0F;
		this.moveY = 0.0F;
		this.alpha = 1.0F;
		this.clipLeft = 0.0F;
		this.clipTop = 0.0F;
		this.clipRight = pixelsWide;
		this.clipBottom = pixelsHigh;
		this.hidden = Float.NEGATIVE_INFINITY;
		this.shown = Float.NEGATIVE_INFINITY;
		this.going = Float.POSITIVE_INFINITY;
		this.gone = Float.POSITIVE_INFINITY;
		this.depth = 0;
		this.count = 0;
		this.waiting = 0;
		this.nextBatches = 0;
		this.nextDrawn = 0;
	}

	/** Ends the frame: everything is sent. */
	public void end() {
		this.flush();
		this.batches = this.nextBatches;
		this.drawn = this.nextDrawn;
	}

	/** Sends what was drawn so far: before the game itself draws something over it. */
	public void flush() {
		this.send();
		if (this.waiting > 0) {
			this.target.items(this.items, this.itemsAt, this.waiting, this.itemsCut);
			this.waiting = 0;
			this.itemsAreCut = false;
		}
	}

	private void send() {
		if (this.count == 0) {
			return;
		}
		if (this.texture == Target.SHEET) {
			this.sheet.upload(this.target);
			// the sheet may have grown since the first quad: only now is its size known
			float u = 1.0F / this.sheet.width();
			float v = 1.0F / this.sheet.height();
			for (int i = 0; i < this.count * 8; i += 8) {
				this.quads[i + 4] *= u;
				this.quads[i + 5] *= v;
				this.quads[i + 6] *= u;
				this.quads[i + 7] *= v;
			}
		}
		this.target.draw(this.texture, this.quads, this.colors, this.count);
		this.nextBatches++;
		this.nextDrawn += this.count;
		this.count = 0;
	}

	/** The window's size, in units. */
	public float width() {
		return this.width;
	}

	public float height() {
		return this.height;
	}

	public float scale() {
		return this.scale;
	}

	/** Rounds the corners of a square picture, a quarter of its size. */
	private static void roundOff(final int[] argb, final int wide, final int left, final int size) {
		float radius = size / 4.0F;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				float dx = Math.max(0.0F, radius - Math.min(x + 0.5F, size - x - 0.5F));
				float dy = Math.max(0.0F, radius - Math.min(y + 0.5F, size - y - 0.5F));
				argb[y * wide + left + x] = Ease.fade(argb[y * wide + left + x], radius + 0.5F - (float)Math.sqrt(dx * dx + dy * dy));
			}
		}
	}

	/** The icon's own picture has small round corners: each line's outer colours go on to its ends. */
	private static void fillOut(final int[] argb, final int wide, final int left, final int size) {
		for (int y = 0; y < size; y++) {
			int first = y * wide + left;
			int last = first + size - 1;
			int from = first;
			int to = last;
			while (from < to && argb[from] >>> 24 != 0xFF) {
				from++;
			}
			while (to > from && argb[to] >>> 24 != 0xFF) {
				to--;
			}
			if (from < to) {
				Arrays.fill(argb, first, from, argb[from]);
				Arrays.fill(argb, to + 1, last + 1, argb[to]);
			}
		}
	}

	// ── moves ──

	public void push() {
		int at = this.depth++ * STATE;
		this.saved[at] = this.zoom;
		this.saved[at + 1] = this.moveX;
		this.saved[at + 2] = this.moveY;
		this.saved[at + 3] = this.alpha;
		this.saved[at + 4] = this.clipLeft;
		this.saved[at + 5] = this.clipTop;
		this.saved[at + 6] = this.clipRight;
		this.saved[at + 7] = this.clipBottom;
		this.saved[at + 8] = this.hidden;
		this.saved[at + 9] = this.shown;
		this.saved[at + 10] = this.going;
		this.saved[at + 11] = this.gone;
	}

	public void pop() {
		int at = --this.depth * STATE;
		this.zoom = this.saved[at];
		this.moveX = this.saved[at + 1];
		this.moveY = this.saved[at + 2];
		this.alpha = this.saved[at + 3];
		this.clipLeft = this.saved[at + 4];
		this.clipTop = this.saved[at + 5];
		this.clipRight = this.saved[at + 6];
		this.clipBottom = this.saved[at + 7];
		this.hidden = this.saved[at + 8];
		this.shown = this.saved[at + 9];
		this.going = this.saved[at + 10];
		this.gone = this.saved[at + 11];
	}

	/** What comes next starts from here, on a whole pixel. */
	public void place(final float x, final float y) {
		this.moveX += Math.round(x * this.scale) * this.zoom;
		this.moveY += Math.round(y * this.scale) * this.zoom;
	}

	/** An animation's shift, as fine as it is (0 when it is over). */
	public void move(final float x, final float y) {
		this.moveX += x * this.scale * this.zoom;
		this.moveY += y * this.scale * this.zoom;
	}

	/** An animation's zoom around a point (1 when it is over). */
	public void zoom(final float x, final float y, final float factor) {
		this.moveX += x * this.scale * this.zoom * (1.0F - factor);
		this.moveY += y * this.scale * this.zoom * (1.0F - factor);
		this.zoom *= factor;
	}

	public void fade(final float alpha) {
		this.alpha *= Ease.clamp(alpha);
	}

	/** Nothing is drawn out of this rectangle, until {@link #pop}. */
	public void clip(final float x, final float y, final float w, final float h) {
		this.clipLeft = Math.max(this.clipLeft, this.pixelX(x));
		this.clipTop = Math.max(this.clipTop, this.pixelY(y));
		this.clipRight = Math.min(this.clipRight, this.pixelX(x + w));
		this.clipBottom = Math.min(this.clipBottom, this.pixelY(y + h));
	}

	/**
	 * A list that scrolls between these heights, until {@link #pop}: cut there, it fades in over the
	 * first {@code in} units and out over the last {@code out}.
	 */
	public void window(final float top, final float bottom, final float in, final float out) {
		this.hidden = this.pixelY(top);
		this.shown = this.pixelY(top + in);
		this.going = this.pixelY(bottom - out);
		this.gone = this.pixelY(bottom);
		this.clipTop = Math.max(this.clipTop, this.hidden);
		this.clipBottom = Math.min(this.clipBottom, this.gone);
	}

	/** Where a place in units is in the window, in pixels: to put the game's own drawings there. */
	public float pixelX(final float x) {
		return this.moveX + this.zoom * Math.round(x * this.scale);
	}

	public float pixelY(final float y) {
		return this.moveY + this.zoom * Math.round(y * this.scale);
	}

	/** Pixels for one unit here, zoom included. */
	public float pixels() {
		return this.scale * this.zoom;
	}

	public float alpha() {
		return this.alpha;
	}

	// ── shapes ──

	public void rect(final float x, final float y, final float w, final float h, final int color) {
		this.gradient(x, y, w, h, color, color);
	}

	/** From {@code top} to {@code bottom}. */
	public void gradient(final float x, final float y, final float w, final float h, final int top, final int bottom) {
		this.plain(this.pixelX(x), this.pixelY(y), this.pixelX(x + w), this.pixelY(y + h), top, bottom);
	}

	private void plain(final float x0, final float y0, final float x1, final float y1, final int top, final int bottom) {
		float u = this.sheet.white.x + 3.0F;
		float v = this.sheet.white.y + 3.0F;
		this.quad(Target.SHEET, x0, y0, x1, y1, u, v, u, v, top, bottom);
	}

	public void round(final float x, final float y, final float w, final float h, final float radius, final int color) {
		this.round(x, y, w, h, radius, color, color);
	}

	public void disc(final float centerX, final float centerY, final float radius, final int color) {
		this.round(centerX - radius, centerY - radius, radius * 2.0F, radius * 2.0F, radius, color, color);
	}

	/** A rectangle with round corners, from {@code top} to {@code bottom}. */
	public void round(final float x, final float y, final float w, final float h, final float radius, final int top, final int bottom) {
		this.shape(x, y, w, h, radius, 0, top, bottom);
	}

	/** Its edge only, {@code thickness} thick. */
	public void ring(final float x, final float y, final float w, final float h, final float radius, final float thickness, final int color) {
		this.shape(x, y, w, h, radius, Math.max(4, Math.round(thickness * this.scale) * 4), color, color);
	}

	/** What is out of its round corners, to round off a picture on a plain background. */
	public void around(final float x, final float y, final float w, final float h, final float radius, final int color) {
		this.shape(x, y, w, h, radius, -1, color, color);
	}

	/** The four sides of a ring with square corners, in pixels; each corner is in one side only, or it would show twice when seen through. */
	private void frame(final float x, final float y, final float w, final float h, final float thick, final int color) {
		this.plain(x, y, x + w, y + thick, color, color);
		this.plain(x, y + h - thick, x + w, y + h, color, color);
		this.plain(x, y + thick, x + thick, y + h - thick, color, color);
		this.plain(x + w - thick, y + thick, x + w, y + h - thick, color, color);
	}

	private void shape(final float x, final float y, final float w, final float h, final float radius, final int ring, final int top, final int bottom) {
		if (((top | bottom) & 0xFF000000) == 0 || square && ring < 0) {
			return;
		}
		int left = Math.round(x * this.scale);
		int up = Math.round(y * this.scale);
		int wide = Math.round((x + w) * this.scale) - left;
		int high = Math.round((y + h) * this.scale) - up;
		if (wide <= 0 || high <= 0) {
			return;
		}
		if (square && ring > 0) {
			this.frame(this.moveX + this.zoom * left, this.moveY + this.zoom * up, this.zoom * wide, this.zoom * high, this.zoom * (ring / 4), top);
			return;
		}
		int quarters = square ? 0 : Math.round(Math.min(radius * this.scale, Math.min(wide, high) / 2.0F) * 4.0F);
		if (quarters <= 1 && ring == 0) {
			this.gradient(x, y, w, h, top, bottom);
			return;
		}
		Sheet.Cell cell = this.sheet.corner(quarters, ring);
		int size = cell.width - 2;
		if (size <= 0) {
			return;
		}
		// an odd width: the two corners share their middle column
		int right = Math.min(size, wide - size);
		int low = Math.min(size, high - size);
		float x0 = this.moveX + this.zoom * left;
		float y0 = this.moveY + this.zoom * up;
		float x1 = x0 + this.zoom * size;
		float x2 = x0 + this.zoom * (wide - right);
		float x3 = x0 + this.zoom * wide;
		float y1 = y0 + this.zoom * size;
		float y2 = y0 + this.zoom * (high - low);
		float y3 = y0 + this.zoom * high;
		int upper = top == bottom ? top : Ease.blend(top, bottom, size / (float)high);
		int lower = top == bottom ? top : Ease.blend(top, bottom, (high - low) / (float)high);
		float u = cell.x + 1.0F;
		float v = cell.y + 1.0F;
		this.quad(Target.SHEET, x0, y0, x1, y1, u, v, u + size, v + size, top, upper);
		this.quad(Target.SHEET, x2, y0, x3, y1, u + right, v, u, v + size, top, upper);
		this.quad(Target.SHEET, x0, y2, x1, y3, u, v + low, u + size, v, lower, bottom);
		this.quad(Target.SHEET, x2, y2, x3, y3, u + right, v + low, u, v, lower, bottom);
		if (ring < 0) {
			return;
		}
		if (ring > 0) {
			float thick = this.zoom * (ring / 4);
			this.plain(x1, y0, x2, y0 + thick, top, top);
			this.plain(x1, y3 - thick, x2, y3, bottom, bottom);
			this.plain(x0, y1, x0 + thick, y2, upper, lower);
			this.plain(x3 - thick, y1, x3, y2, upper, lower);
			return;
		}
		this.plain(x1, y0, x2, y1, top, upper);
		this.plain(x0, y1, x3, y2, upper, lower);
		this.plain(x1, y2, x2, y3, lower, bottom);
	}

	/** An icon, centred here; {@code stroke} is the thickness of its lines on a grid of 24. */
	public void icon(final String name, final float centerX, final float centerY, final float size, final float stroke, final int color) {
		if ((color & 0xFF000000) == 0) {
			return;
		}
		int pixels = Math.max(1, Math.round(size * this.scale));
		Sheet.Cell cell = this.sheet.icon(this.font, name, pixels, Math.round(stroke * 100.0F));
		this.cell(cell, Math.round(centerX * this.scale - pixels / 2.0F), Math.round(centerY * this.scale - pixels / 2.0F), color);
	}

	/** Mistly's mark in one colour, centred here, on a grid {@code size} wide (it takes about 0.7 of it each way). */
	public void mark(final float centerX, final float centerY, final float size, final int color) {
		if ((color & 0xFF000000) != 0) {
			this.cell(this.sheet.mark(this.font, Math.max(1, Math.round(size * this.scale))), Math.round(centerX * this.scale), Math.round(centerY * this.scale), color);
		}
	}

	/**
	 * An item of the game, centred here. The game cannot draw one seen through: while something fades, it
	 * grows instead. Items wait to be drawn together, until something comes over one of them.
	 */
	public void item(final String item, final float centerX, final float centerY, final float size) {
		float wide = Math.round(size * this.scale) * this.zoom * this.alpha;
		float x = this.moveX + this.zoom * centerX * this.scale - wide / 2.0F;
		float y = this.moveY + this.zoom * centerY * this.scale - wide / 2.0F;
		if (this.zoom == 1.0F && this.alpha == 1.0F) {
			x = Math.round(x);
			y = Math.round(y);
		}
		if (wide < 2.0F || x >= this.clipRight || x + wide <= this.clipLeft || y >= this.clipBottom || y + wide <= this.clipTop) {
			return;
		}
		boolean inside = x >= this.clipLeft && x + wide <= this.clipRight && y >= this.clipTop && y + wide <= this.clipBottom;
		if (!inside) {
			if (this.itemsAreCut && (this.itemsCut[0] != this.clipLeft || this.itemsCut[1] != this.clipTop || this.itemsCut[2] != this.clipRight || this.itemsCut[3] != this.clipBottom)) {
				this.flush();
			}
			this.itemsAreCut = true;
			this.itemsCut[0] = this.clipLeft;
			this.itemsCut[1] = this.clipTop;
			this.itemsCut[2] = this.clipRight;
			this.itemsCut[3] = this.clipBottom;
		}
		if (this.waiting == this.items.length) {
			this.items = Arrays.copyOf(this.items, this.waiting * 2);
			this.itemsAt = Arrays.copyOf(this.itemsAt, this.waiting * 8);
		}
		boolean first = this.waiting == 0;
		this.itemsLeft = first ? x : Math.min(this.itemsLeft, x);
		this.itemsTop = first ? y : Math.min(this.itemsTop, y);
		this.itemsRight = first ? x + wide : Math.max(this.itemsRight, x + wide);
		this.itemsBottom = first ? y + wide : Math.max(this.itemsBottom, y + wide);
		int at = this.waiting * 4;
		this.items[this.waiting++] = item;
		this.itemsAt[at] = x;
		this.itemsAt[at + 1] = y;
		this.itemsAt[at + 2] = wide;
		this.itemsAt[at + 3] = inside ? 0.0F : 1.0F;
	}

	/** An item that waits is under this rectangle. */
	private boolean covers(final float x0, final float y0, final float x1, final float y1) {
		if (x0 >= this.itemsRight || x1 <= this.itemsLeft || y0 >= this.itemsBottom || y1 <= this.itemsTop) {
			return false;
		}
		for (int i = 0; i < this.waiting * 4; i += 4) {
			if (x0 < this.itemsAt[i] + this.itemsAt[i + 2] && x1 > this.itemsAt[i] && y0 < this.itemsAt[i + 1] + this.itemsAt[i + 2] && y1 > this.itemsAt[i + 1]) {
				return true;
			}
		}
		return false;
	}

	private void cell(final Sheet.Cell cell, final int x, final int y, final int color) {
		if (cell.width == 0) {
			return;
		}
		float x0 = this.moveX + this.zoom * (x + cell.left);
		float y0 = this.moveY + this.zoom * (y + cell.top);
		this.quad(Target.SHEET, x0, y0, x0 + this.zoom * cell.width, y0 + this.zoom * cell.height, cell.x, cell.y, cell.x + cell.width, cell.y + cell.height, color, color);
	}

	/** A picture stretched to this place; (u0, v0) to (u1, v1) is the part of it to draw, from 0 to 1. */
	public void picture(final int texture, final float x, final float y, final float w, final float h, final float u0, final float v0, final float u1, final float v1, final int color) {
		this.quad(texture, this.pixelX(x), this.pixelY(y), this.pixelX(x + w), this.pixelY(y + h), u0, v0, u1, v1, color, color);
	}

	/** The same, not held on whole pixels: for what moves all the time. */
	void sprite(final int texture, final float x, final float y, final float w, final float h, final float u0, final float v0, final float u1, final float v1, final int color) {
		float unit = this.scale * this.zoom;
		float x0 = this.moveX + x * unit;
		float y0 = this.moveY + y * unit;
		this.quad(texture, x0, y0, x0 + w * unit, y0 + h * unit, u0, v0, u1, v1, color, color);
	}

	/** A part of a picture at its own size in pixels, centred here: it stays sharp. */
	void stamp(final int texture, final float centerX, final float centerY, final int size, final float u0, final float v0, final float u1, final float v1, final int color) {
		float x0 = this.moveX + this.zoom * Math.round(centerX * this.scale - size / 2.0F);
		float y0 = this.moveY + this.zoom * Math.round(centerY * this.scale - size / 2.0F);
		this.quad(texture, x0, y0, x0 + this.zoom * size, y0 + this.zoom * size, u0, v0, u1, v1, color, color);
	}

	// ── text ──

	/** Text that starts at {@code x}, its capitals centred on {@code centerY}. */
	public void text(final Type type, final String text, final float x, final float centerY, final int color) {
		this.write(type.line(this, text), type, text, Math.round(x * this.scale), centerY, color);
	}

	public void centered(final Type type, final String text, final float centerX, final float centerY, final int color) {
		Type.Line line = type.line(this, text);
		this.write(line, type, text, Math.round(centerX * this.scale - line.width / 2.0F), centerY, color);
	}

	/** Text that ends at {@code x}. */
	public void ending(final Type type, final String text, final float x, final float centerY, final int color) {
		Type.Line line = type.line(this, text);
		this.write(line, type, text, Math.round(x * this.scale - line.width), centerY, color);
	}

	private void write(final Type.Line line, final Type type, final String text, final int x, final float centerY, final int color) {
		if ((color & 0xFF000000) == 0 || this.alpha <= 0.004F) {
			return;
		}
		float pixels = type.size * this.scale;
		if (line.foreign) {
			this.foreign(text, this.moveX + this.zoom * x, this.moveY + this.zoom * centerY * this.scale, this.zoom * line.width, pixels * this.zoom, color);
			return;
		}
		int baseline = Math.round(centerY * this.scale + this.font.middle * pixels);
		for (int i = 0; i < line.cells.length; i++) {
			this.cell(line.cells[i], x + line.x[i], baseline, color);
		}
	}

	/** A text the game's font draws: not one of our quads, so the area is cut and the edges fade here. */
	private void foreign(final String text, final float x, final float middle, final float wide, final float pixels, final int color) {
		// its letters are up to twice as high as its capitals
		float half = pixels * 0.75F;
		if (x >= this.clipRight || x + wide <= this.clipLeft || middle - half >= this.clipBottom || middle + half <= this.clipTop) {
			return;
		}
		int seen = Ease.fade(color, this.alpha * Ease.clamp(this.seen(middle)));
		if (seen >>> 24 == 0) {
			return;
		}
		this.flush();
		boolean inside = x >= this.clipLeft && x + wide <= this.clipRight && middle - half >= this.clipTop && middle + half <= this.clipBottom;
		if (!inside) {
			this.cut[0] = this.clipLeft;
			this.cut[1] = this.clipTop;
			this.cut[2] = this.clipRight;
			this.cut[3] = this.clipBottom;
		}
		this.target.text(text, x, middle, pixels, seen, inside ? null : this.cut);
	}

	/** The width of a text, in units. */
	public float width(final Type type, final String text) {
		return type.line(this, text).width / this.scale;
	}

	/** The game's own font writes it: it has letters that Geist does not. */
	public boolean foreign(final Type type, final String text) {
		return type.line(this, text).foreign;
	}

	/** The text, cut with "…" when it is wider than this. */
	public String cut(final Type type, final String text, final float room) {
		if (this.width(type, text) <= room) {
			return text;
		}
		int end = text.length();
		while (end > 0) {
			end = text.offsetByCodePoints(end, -1);
			String shorter = text.substring(0, end).trim() + "…";
			if (this.width(type, shorter) <= room) {
				return shorter;
			}
		}
		return "…";
	}

	/** The text on lines no wider than this. It makes them: call it once for a text, not at each frame. */
	public List<String> wrap(final Type type, final String text, final float room) {
		List<String> lines = new ArrayList<>();
		for (String paragraph : text.split("\n")) {
			String line = "";
			String[] words = paragraph.split(" ");
			for (int i = 0; i < words.length; i++) {
				String word = words[i];
				while (i + 1 < words.length && (word.equals("«") || words[i + 1].length() == 1 && ":;!?»".contains(words[i + 1]))) {
					// French puts a space before these: they stay with their word
					word += " " + words[++i];
				}
				String longer = line.isEmpty() ? word : line + " " + word;
				if (!line.isEmpty() && this.width(type, longer) > room) {
					lines.add(line);
					longer = word;
				}
				while (longer.length() > 1 && this.width(type, longer) > room) {
					// a word longer than a line (an address)
					int fits = 1;
					while (this.width(type, longer.substring(0, fits + 1)) <= room) {
						fits++;
					}
					lines.add(longer.substring(0, fits));
					longer = longer.substring(fits);
				}
				line = longer;
			}
			lines.add(line);
		}
		return lines;
	}

	// ── quads ──

	private void quad(final int texture, final float x0, final float y0, final float x1, final float y1, final float u0, final float v0, final float u1, final float v1,
		final int top, final int bottom) {
		if (!this.there[texture] || this.alpha <= 0.004F || x1 <= this.clipLeft || x0 >= this.clipRight || y1 <= this.clipTop || y0 >= this.clipBottom || x1 <= x0 || y1 <= y0) {
			return;
		}
		// across the edge of a fade: in two
		float edge = y0 < this.shown && y1 > this.shown ? this.shown : y0 < this.going && y1 > this.going ? this.going : y0;
		if (edge > y0) {
			float part = (edge - y0) / (y1 - y0);
			float v = Ease.mix(v0, v1, part);
			int color = Ease.blend(top, bottom, part);
			this.quad(texture, x0, y0, x1, edge, u0, v0, u1, v, top, color);
			this.quad(texture, x0, edge, x1, y1, u0, v, u1, v1, color, bottom);
			return;
		}
		if (this.waiting > 0 && this.covers(x0, y0, x1, y1)) {
			this.flush();
		}
		if (texture != this.texture) {
			this.send();
			this.texture = texture;
		}
		if ((this.count + 1) * 8 > this.quads.length) {
			this.quads = Arrays.copyOf(this.quads, this.quads.length * 2);
			this.colors = Arrays.copyOf(this.colors, this.colors.length * 2);
		}
		int at = this.count * 8;
		float left = Math.max(x0, this.clipLeft);
		float up = Math.max(y0, this.clipTop);
		float right = Math.min(x1, this.clipRight);
		float down = Math.min(y1, this.clipBottom);
		float perX = (u1 - u0) / (x1 - x0);
		float perY = (v1 - v0) / (y1 - y0);
		this.quads[at] = left;
		this.quads[at + 1] = up;
		this.quads[at + 2] = right;
		this.quads[at + 3] = down;
		this.quads[at + 4] = u0 + (left - x0) * perX;
		this.quads[at + 5] = v0 + (up - y0) * perY;
		this.quads[at + 6] = u1 - (x1 - right) * perX;
		this.quads[at + 7] = v1 - (y1 - down) * perY;
		int from = top;
		int to = bottom;
		if (top != bottom && (up > y0 || down < y1)) {
			from = Ease.blend(top, bottom, (up - y0) / (y1 - y0));
			to = Ease.blend(top, bottom, (down - y0) / (y1 - y0));
		}
		if (this.alpha < 1.0F || y0 < this.shown || y1 > this.going) {
			from = Ease.fade(from, this.alpha * this.seen(up));
			to = Ease.fade(to, this.alpha * this.seen(down));
		}
		this.colors[this.count * 2] = from;
		this.colors[this.count * 2 + 1] = to;
		this.count++;
	}

	/** How visible {@link #window} leaves what is at this height. */
	private float seen(final float y) {
		return y < this.shown ? (y - this.hidden) / (this.shown - this.hidden) : y > this.going ? (this.gone - y) / (this.gone - this.going) : 1.0F;
	}
}
