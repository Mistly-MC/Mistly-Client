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
import online.mistylauncher.client.map.Waypoint;

/** While one chooses the blocks that are in the colour of a waypoint: what it is, and what the mouse and Enter do. */
public final class PaintView {
	private static final Type NAME = View.bold(23.0F, -0.02F);
	private static final Type SMALL = View.regular(18.0F, 0.0F);
	private static final Type KEY = View.medium(21.0F, -0.01F);
	private static final Type DOES = View.regular(20.0F, 0.0F);
	private static final Type DONE = View.bold(21.0F, -0.015F);
	private static final float HIGH = 84.0F;
	private static final float CHIP = 52.0F;

	private WaypointsView.Game game;
	private Waypoint point;
	private final String[] keys = new String[2];
	private final String[] does = new String[2];
	private String done = "";
	private int number = -1;
	private String said = "";
	private float since;

	public void start(final WaypointsView.Game game, final Waypoint point) {
		this.game = game;
		this.point = point;
		this.number = -1;
		this.since = -1.0F;
		this.keys[0] = game.text("misty.waypoints.paint.left");
		this.keys[1] = game.text("misty.waypoints.paint.right");
		this.does[0] = game.text("misty.waypoints.paint.color");
		this.does[1] = game.text("misty.waypoints.paint.remove");
		this.done = game.text("misty.waypoints.paint.done");
	}

	/** At the bottom of the window, {@code under} units over its edge: the game has its own bar there. */
	public void draw(final Canvas canvas, final float under, final float time) {
		if (this.since < 0.0F) {
			this.since = time;
		}
		int number = this.point.painted();
		if (number != this.number) {
			this.number = number;
			this.said = number == 0 ? this.game.text("misty.waypoints.paint.none") : number == 1 ? this.game.text("misty.waypoints.paint.one")
				: this.game.text("misty.waypoints.paint.many", number + (number == Waypoint.MOST_BLOCKS ? "/" + Waypoint.MOST_BLOCKS : ""));
		}
		String name = canvas.cut(NAME, this.point.name, 260.0F);
		float text = Math.max(canvas.width(NAME, name), canvas.width(SMALL, this.said));
		float wide = 18.0F + CHIP + 16.0F + text + 24.0F + 1.0F + 24.0F;
		for (int i = 0; i < 2; i++) {
			wide += canvas.width(KEY, this.keys[i]) + 26.0F + 16.0F + canvas.width(DOES, this.does[i]) + 26.0F;
		}
		float doneW = canvas.width(DONE, this.done) + 46.0F;
		wide += doneW + 18.0F;
		float in = Ease.out((time - this.since) / 0.3F);
		float x = (canvas.width() - wide) / 2.0F;
		float y = canvas.height() - under - HIGH;
		float middle = y + HIGH / 2.0F;
		canvas.push();
		canvas.fade(in);
		if (wide > canvas.width() - 20.0F) {
			canvas.zoom(canvas.width() / 2.0F, y + HIGH, (canvas.width() - 20.0F) / wide);
		}
		canvas.move(0.0F, (1.0F - in) * 20.0F);
		canvas.round(x, y, wide, HIGH, 26.0F, 0xF00A0A0C);
		float at = x + 18.0F;
		MapView.chip(canvas, this.point.icon, this.point.color, at + CHIP / 2.0F, middle, CHIP);
		at += CHIP + 16.0F;
		canvas.text(NAME, name, at, middle - 13.0F, View.TEXT);
		canvas.text(SMALL, this.said, at, middle + 15.0F, View.MUTED);
		at += text + 24.0F;
		canvas.rect(at, middle - 21.0F, 1.0F, 42.0F, View.BUTTON_OVER);
		at += 25.0F;
		for (int i = 0; i < 2; i++) {
			float key = canvas.width(KEY, this.keys[i]) + 26.0F;
			canvas.round(at, middle - 20.0F, key, 40.0F, 12.0F, View.BUTTON);
			canvas.centered(KEY, this.keys[i], at + key / 2.0F, middle, View.TEXT);
			at += key + 16.0F;
			canvas.text(DOES, this.does[i], at, middle, View.MUTED);
			at += canvas.width(DOES, this.does[i]) + 26.0F;
		}
		canvas.round(at, middle - 26.0F, doneW, 52.0F, 16.0F, View.TEXT);
		canvas.centered(DONE, this.done, at + doneW / 2.0F, middle, View.INK);
		canvas.pop();
	}
}
