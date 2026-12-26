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

/** A friend came online, or wrote: a card that slides in at the top right. For the old versions, whose game has no such notices. */
public final class ToastView extends View {
	private static final Type TITLE = bold(20.0F, -0.02F);
	private static final Type TEXT_LINE = medium(17.0F, -0.01F);
	private static final float WIDE = 380.0F;
	private static final float HIGH = 76.0F;
	private static final float MARGIN = 16.0F;

	/** {@code out}: how much of it is there, from 0 to 1. */
	public void draw(final Canvas canvas, final String title, final String text, final float out) {
		float x = canvas.width() - (WIDE + MARGIN) * Ease.out(out);
		canvas.round(x, MARGIN, WIDE, HIGH, 24.0F, 0xF0000000);
		canvas.ring(x, MARGIN, WIDE, HIGH, 24.0F, 1.5F, BUTTON);
		canvas.brand(x + 14.0F, MARGIN + 14.0F, 48, 1.0F);
		float room = WIDE - 78.0F - 20.0F;
		canvas.text(TITLE, canvas.cut(TITLE, title, room), x + 78.0F, MARGIN + 27.0F, TEXT);
		canvas.text(TEXT_LINE, canvas.cut(TEXT_LINE, text, room), x + 78.0F, MARGIN + 52.0F, MUTED);
	}
}
