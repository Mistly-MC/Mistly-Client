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

import java.util.HashMap;
import java.util.Map;

/**
 * A way to write: weight, size and spacing of the letters. Keep it in a constant: it remembers the
 * place of each letter of the texts it drew, so that drawing them again costs almost nothing.
 */
public final class Type {
	/** Past this many different texts (numbers that change all the time), the ones known are forgotten. */
	private static final int KEPT = 400;

	/** A text, ready to draw: its letters in the sheet and their places, in pixels. */
	static final class Line {
		Sheet.Cell[] cells;
		int[] x;
		float width;
		/** Letters Geist does not have: the game's own font writes it. */
		boolean foreign;
	}

	final int weight;
	public final float size;
	/** Room added between two letters, in ems. */
	final float tracking;
	private final Map<String, Line> lines = new HashMap<>();
	private float scale;
	private int generation;

	public Type(final int weight, final float size, final float tracking) {
		this.weight = weight;
		this.size = size;
		this.tracking = tracking;
	}

	Line line(final Canvas canvas, final String text) {
		if (this.scale != canvas.scale || this.generation != canvas.sheet.generation || this.lines.size() > KEPT) {
			this.lines.clear();
			this.scale = canvas.scale;
			this.generation = canvas.sheet.generation;
		}
		Line known = this.lines.get(text);
		if (known == null) {
			known = this.lay(canvas, text);
			this.lines.put(text, known);
		}
		return known;
	}

	private Line lay(final Canvas canvas, final String text) {
		Outlines font = canvas.font;
		float pixels = this.size * this.scale;
		Line line = new Line();
		int count = text.codePointCount(0, text.length());
		line.cells = new Sheet.Cell[count];
		line.x = new int[count];
		float pen = 0.0F;
		int before = 0;
		for (int i = 0, at = 0; i < count; i++) {
			int letter = text.codePointAt(at);
			at += Character.charCount(letter);
			Outlines.Shape shape = font.letter(this.weight, letter);
			if (shape == null) {
				line.foreign = true;
				line.width = canvas.target.textWidth(text, pixels);
				return line;
			}
			pen += font.kerning(before, letter) * pixels;
			int place = Math.round(pen * Sheet.PHASES);
			int whole = Math.floorDiv(place, Sheet.PHASES);
			line.cells[i] = canvas.sheet.letter(font, this.weight, Math.round(pixels * 2.0F), place - whole * Sheet.PHASES, letter);
			line.x[i] = whole;
			pen += (font.advance(shape) + this.tracking) * pixels;
			before = letter;
		}
		line.width = count == 0 ? 0.0F : pen - this.tracking * pixels;
		return line;
	}
}
