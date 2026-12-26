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

package online.mistylauncher.client.view;

import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.draw.Ease;
import online.mistylauncher.client.draw.Type;

/** Something that waits for an answer while one plays: a card at the top of the window. */
public final class NoticeView extends View {
	private static final Type TITLE = bold(21.0F, -0.02F);
	private static final Type TEXT_LINE = medium(17.0F, -0.01F);

	private String shown = "";
	private float since;

	/** At {@code y} from the top; the card comes when what it says changes. */
	public void draw(final Canvas canvas, final String icon, final String title, final String text, final float y, final float time) {
		this.frame(time, -1.0F, -1.0F);
		if (!title.equals(this.shown)) {
			this.shown = title;
			this.since = time;
		}
		float in = Ease.out((time - this.since) / 0.3F);
		float wide = 78.0F + Math.max(canvas.width(TITLE, title), canvas.width(TEXT_LINE, text)) + 28.0F;
		float x = (canvas.width() - wide) / 2.0F;
		canvas.push();
		canvas.fade(in);
		canvas.move(0.0F, (in - 1.0F) * 24.0F);
		canvas.round(x, y, wide, 78.0F, 24.0F, 0xE6000000);
		canvas.round(x + 14.0F, y + 14.0F, 50.0F, 50.0F, 16.0F, BUTTON_OVER);
		canvas.icon(icon, x + 39.0F, y + 39.0F, 25.0F, 2.0F, TEXT);
		canvas.text(TITLE, title, x + 80.0F, y + 28.0F, TEXT);
		canvas.text(TEXT_LINE, text, x + 80.0F, y + 53.0F, MUTED);
		canvas.pop();
	}

	/** It is gone: it comes again the next time. */
	public void gone() {
		this.shown = "";
	}
}
