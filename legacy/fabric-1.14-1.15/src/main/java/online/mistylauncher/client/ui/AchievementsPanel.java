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

package online.mistylauncher.client.ui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import online.mistylauncher.client.achievements.Achievements;
import online.mistylauncher.client.compat.GuiGraphics;
import online.mistylauncher.client.compat.Texts;
import online.mistylauncher.client.achievements.Catalog;
import online.mistylauncher.client.net.MistyNetwork;

/**
 * The Achievements category of the settings: the Minecraft advancements got in any version, tab
 * by tab as in the game, each with the versions it was got in (and when, and where, under the
 * mouse). The advancements the version played does not have are shown too, with the version they
 * came in. The last button turns to the achievements of 1.7 to 1.11 (and back): they are shown,
 * but can only be got in those versions.
 */
final class AchievementsPanel {
	private static final int TABS_H = 16;
	private static final int CARD_H = 30;
	private static final int GAP = 4;
	private static final int GOT = 0xFF7FD69B;
	private static final int LATER = 0xFFE0B060;
	private static final int CHALLENGE = 0xFFB98CFF;

	/** Kept while the screen comes back. */
	private static String tab = "story";
	private static int scroll;

	private int x;
	private int y;
	private int w;
	private int listY;
	private int listH;
	private int maxScroll;
	private final Map<String, ItemStack> icons = new HashMap<>();

	/** Lays the panel out in this box; the tabs, to add to the screen. */
	List<AbstractWidget> init(final int x, final int y, final int w, final int h, final Runnable rebuild) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.listY = y + TABS_H + 18;
		this.listH = y + h - this.listY;
		boolean old = tab.equals(Catalog.ACHIEVEMENTS);
		List<AbstractWidget> buttons = new ArrayList<>();
		// the button to the other kind, as wide as its name needs; the tabs share the rest
		Font font = Minecraft.getInstance().font;
		Component other = new net.minecraft.network.chat.TranslatableComponent(old ? "misty.achievements.mode.progress" : "misty.achievements.mode.achievements");
		int otherW = Math.max((w - Catalog.TABS.size() * 2) / (Catalog.TABS.size() + 1), Texts.width(font, other) + 14);
		int last = w - otherW;
		int tabW = (last - Catalog.TABS.size() * 2) / Catalog.TABS.size();
		if (old) {
			// the achievements are one list: back to the advancements on the left, the achievements
			// chosen on the right, where their button always is
			buttons.add(new MistyButton(x, y, otherW, TABS_H, other, () -> {
				tab = Catalog.TABS.get(0);
				scroll = 0;
				rebuild.run();
			}));
			buttons.add(new MistyButton(x + last, y, otherW, TABS_H, new net.minecraft.network.chat.TranslatableComponent("misty.achievements.mode.achievements"), () -> {
			}).selectedWhen(() -> true));
		} else {
			for (int i = 0; i < Catalog.TABS.size(); i++) {
				String name = Catalog.TABS.get(i);
				int tw = i == Catalog.TABS.size() - 1 ? last - 2 - i * (tabW + 2) : tabW;
				buttons.add(new MistyButton(x + i * (tabW + 2), y, tw, TABS_H, new net.minecraft.network.chat.TranslatableComponent("advancements." + name + ".root.title"), () -> {
					tab = name;
					scroll = 0;
					rebuild.run();
				}).selectedWhen(() -> tab.equals(name)));
			}
			buttons.add(new MistyButton(x + last, y, otherW, TABS_H, other, () -> {
				tab = Catalog.ACHIEVEMENTS;
				scroll = 0;
				rebuild.run();
			}));
		}
		int rows = (Catalog.tab(tab).size() + 1) / 2;
		this.maxScroll = Math.max(0, rows * (CARD_H + GAP) - GAP - this.listH);
		scroll = Mth.clamp(scroll, 0, this.maxScroll);
		MistyNetwork.refreshAchievements();
		return buttons;
	}

	boolean scrolled(final double mouseY, final double amount) {
		if (this.maxScroll == 0 || mouseY < this.listY || mouseY > this.listY + this.listH) {
			return false;
		}
		scroll = Mth.clamp(scroll - (int)Math.signum(amount) * (CARD_H + GAP), 0, this.maxScroll);
		return true;
	}

	void render(final GuiGraphics graphics, final Font font, final int mouseX, final int mouseY) {
		Map<String, List<Achievements.Got>> mine = Achievements.mine();

		// the progress over every tab (advancements or achievements), and whether the site has it
		boolean old = tab.equals(Catalog.ACHIEVEMENTS);
		List<Catalog.Entry> kind = Catalog.all().stream().filter(entry -> entry.achievement() == old).toList();
		int total = kind.size();
		int got = (int)kind.stream().filter(entry -> mine.containsKey(entry.id())).count();
		int lineY = this.y + TABS_H + 5;
		Component count = new net.minecraft.network.chat.TranslatableComponent(old ? "misty.achievements.countOld" : "misty.achievements.count", got, total);
		graphics.drawString(font, count, this.x, lineY, Ui.TEXT, false);
		Component status = this.status();
		int statusX = this.x + this.w - Texts.width(font, status);
		graphics.drawString(font, status, statusX, lineY, Ui.DIM, false);
		// the bar, between the two texts when there is room for it
		int barX = this.x + Texts.width(font, count) + 8;
		int barW = Math.min(Math.min(120, this.w / 4), statusX - 8 - barX);
		if (barW >= 20) {
			graphics.fill(barX, lineY + 3, barX + barW, lineY + 5, Ui.TRACK);
			graphics.fill(barX, lineY + 3, barX + barW * got / Math.max(1, total), lineY + 5, Ui.ACCENT);
		}

		List<Catalog.Entry> entries = Catalog.tab(tab);
		int colW = (this.w - GAP - 4) / 2;
		Catalog.Entry hovered = null;
		graphics.enableScissor(this.x, this.listY, this.x + this.w, this.listY + this.listH);
		for (int i = 0; i < entries.size(); i++) {
			Catalog.Entry entry = entries.get(i);
			int cx = this.x + i % 2 * (colW + GAP);
			int cy = this.listY + i / 2 * (CARD_H + GAP) - scroll;
			if (cy + CARD_H < this.listY || cy > this.listY + this.listH) {
				continue;
			}
			List<Achievements.Got> where = mine.get(entry.id());
			this.card(graphics, font, entry, where, cx, cy, colW);
			if (mouseX >= cx && mouseX < cx + colW && mouseY >= Math.max(cy, this.listY) && mouseY < Math.min(cy + CARD_H, this.listY + this.listH)) {
				hovered = entry;
			}
		}
		graphics.disableScissor();

		// the scroll bar
		if (this.maxScroll > 0) {
			int sx = this.x + this.w - 2;
			int barH = Math.max(12, this.listH * this.listH / (this.listH + this.maxScroll));
			int sy = this.listY + (this.listH - barH) * scroll / this.maxScroll;
			graphics.fill(sx, this.listY, sx + 2, this.listY + this.listH, Ui.alpha(Ui.ACCENT, 0.2F));
			graphics.fill(sx, sy, sx + 2, sy + barH, Ui.ACCENT);
		}

		if (hovered != null) {
			this.tooltip(graphics, font, hovered, mine.get(hovered.id()), mouseX, mouseY);
		}
	}

	private Component status() {
		Minecraft minecraft = Minecraft.getInstance();
		java.util.UUID self = minecraft.getUser().getGameProfile().getId();
		int waiting = self == null ? 0 : Achievements.waiting(self.toString());
		if (waiting > 0) {
			return new net.minecraft.network.chat.TranslatableComponent("misty.achievements.waiting", waiting);
		}
		if (Achievements.synced()) {
			return new net.minecraft.network.chat.TranslatableComponent("misty.achievements.synced");
		}
		return new net.minecraft.network.chat.TranslatableComponent(MistyNetwork.signedIn() || MistyNetwork.signingIn() ? "misty.achievements.syncing" : "misty.achievements.offline");
	}

	private void card(final GuiGraphics graphics, final Font font, final Catalog.Entry entry, final List<Achievements.Got> where,
		final int cx, final int cy, final int colW) {
		boolean got = where != null && !where.isEmpty();
		boolean secret = entry.hidden() && !got;
		boolean here = entry.here();
		int border = got ? (entry.challenge() ? CHALLENGE : Ui.ACCENT) : Ui.BORDER;
		Ui.card(graphics, cx, cy, colW, CARD_H, got ? 0xF0182544 : (here ? Ui.GLASS : 0x80111A30), got ? Ui.alpha(border, 0.6F) : border);
		if (secret) {
			Ui.centered(graphics, font, new net.minecraft.network.chat.TextComponent("?"), cx + 15, cy + 11, Ui.DIM);
		} else {
			graphics.renderItem(this.icon(entry), cx + 7, cy + 7);
		}
		int textX = cx + 29;
		int room = colW - 29 - 6;
		Component title = secret ? new net.minecraft.network.chat.TranslatableComponent("misty.achievements.secret") : entry.title();
		graphics.drawString(font, cut(font, title, room), textX, cy + 5, got ? Ui.TEXT : (here ? Ui.MUTED : Ui.DIM), false);
		Component second;
		int color;
		if (got) {
			List<String> versions = new ArrayList<>();
			where.forEach(g -> versions.add(g.version()));
			second = new net.minecraft.network.chat.TranslatableComponent("misty.achievements.got", String.join(", ", versions));
			color = GOT;
		} else if (entry.gone()) {
			second = new net.minecraft.network.chat.TranslatableComponent("misty.achievements.until", entry.until());
			color = LATER;
		} else if (!here) {
			second = new net.minecraft.network.chat.TranslatableComponent("misty.achievements.since", entry.since());
			color = LATER;
		} else {
			second = secret ? new net.minecraft.network.chat.TranslatableComponent("misty.achievements.secret.text") : entry.description();
			color = Ui.DIM;
		}
		graphics.drawString(font, cut(font, second, room), textX, cy + 17, color, false);
	}

	/** The item of its icon; a book where this version does not have it. */
	private ItemStack icon(final Catalog.Entry entry) {
		ItemStack known = this.icons.get(entry.icon());
		if (known != null) {
			return known;
		}
		net.minecraft.world.item.Item item = net.minecraft.core.Registry.ITEM.get(new ResourceLocation(entry.icon()));
		if (item == net.minecraft.world.item.Items.AIR) {
			item = net.minecraft.world.item.Items.BOOK;
		}
		ItemStack stack = new ItemStack(item);
		this.icons.put(entry.icon(), stack);
		return stack;
	}

	/** Under the mouse: its name, what to do, and each version it was got in (when, where). */
	private void tooltip(final GuiGraphics graphics, final Font font, final Catalog.Entry entry, final List<Achievements.Got> where,
		final int mouseX, final int mouseY) {
		boolean got = where != null && !where.isEmpty();
		boolean secret = entry.hidden() && !got;
		int maxW = 230;
		List<String> lines = new ArrayList<>();
		List<Integer> colors = new ArrayList<>();
		lines.add(Texts.str(secret ? new net.minecraft.network.chat.TranslatableComponent("misty.achievements.secret") : entry.title()));
		colors.add(Ui.TEXT);
		for (String line : Texts.split(font, secret ? new net.minecraft.network.chat.TranslatableComponent("misty.achievements.secret.text") : entry.description(), maxW)) {
			lines.add(line);
			colors.add(Ui.MUTED);
		}
		if (got) {
			DateTimeFormatter date = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withZone(ZoneId.systemDefault());
			for (Achievements.Got g : where) {
				Component line = new net.minecraft.network.chat.TranslatableComponent("misty.achievements.gotIn", g.version(), date.format(Instant.ofEpochSecond(g.date())), place(g.place()));
				for (String part : Texts.split(font, line, maxW)) {
					lines.add(part);
					colors.add(GOT);
				}
			}
		} else if (entry.gone()) {
			lines.add(Texts.str(new net.minecraft.network.chat.TranslatableComponent("misty.achievements.notHereOld", entry.until())));
			colors.add(LATER);
		} else if (!entry.here()) {
			lines.add(Texts.str(new net.minecraft.network.chat.TranslatableComponent("misty.achievements.notHere", entry.since())));
			colors.add(LATER);
		} else {
			lines.add(Texts.str(new net.minecraft.network.chat.TranslatableComponent("misty.achievements.notYet")));
			colors.add(Ui.DIM);
		}
		int width = 0;
		for (String line : lines) {
			width = Math.max(width, Texts.width(font, line));
		}
		int height = lines.size() * 10 + 6;
		Minecraft minecraft = Minecraft.getInstance();
		int screenW = minecraft.getWindow().getGuiScaledWidth();
		int screenH = minecraft.getWindow().getGuiScaledHeight();
		int tx = mouseX + 10 + width + 8 > screenW ? mouseX - width - 18 : mouseX + 10;
		int ty = Mth.clamp(mouseY - 4, 2, Math.max(2, screenH - height - 2));
		// above the items of the cards
		graphics.pose().pushPose();
		graphics.pose().translate(0.0F, 0.0F, 400.0F);
		Ui.card(graphics, tx, ty, width + 8, height, Ui.SURFACE, Ui.alpha(Ui.ACCENT, 0.5F));
		for (int i = 0; i < lines.size(); i++) {
			graphics.drawString(font, lines.get(i), tx + 4, ty + 4 + i * 10, colors.get(i), false);
		}
		graphics.pose().popPose();
	}

	/** "solo:My world" → "Solo (My world)"; a server's address as it is. */
	private static Component place(final String place) {
		if (place.equals("solo")) {
			return new net.minecraft.network.chat.TranslatableComponent("misty.achievements.soloPlain");
		}
		if (place.startsWith("solo:")) {
			return new net.minecraft.network.chat.TranslatableComponent("misty.achievements.solo", place.substring(5));
		}
		return new net.minecraft.network.chat.TextComponent(place);
	}

	/** The text, cut with "…" to fit. */
	private static Component cut(final Font font, final Component text, final int room) {
		if (Texts.width(font, text) <= room) {
			return text;
		}
		return new net.minecraft.network.chat.TextComponent(font.substrByWidth(text.getString(), room - Texts.width(font, "…")) + "…");
	}
}
