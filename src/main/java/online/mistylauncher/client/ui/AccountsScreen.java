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

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.net.LauncherAccounts;
import org.jspecify.annotations.Nullable;

/**
 * Change account without restarting the game: the Microsoft accounts added to the launcher, the
 * one you play with marked. Opened from the Mistly title menu (no world open).
 */
public final class AccountsScreen extends MistyScreen {
	private static final int W = 220;
	private static final int ROW = 20;
	private static final int GAP = 4;
	private static final int ERROR = 0xFFFF7A8A;

	private @Nullable List<LauncherAccounts.Account> accounts;
	private boolean loading = true;
	private boolean busy;
	private Component status = Component.empty();
	private int statusColor = Ui.DIM;

	public AccountsScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.accounts.title"), parent);
		LauncherAccounts.list(list -> {
			this.loading = false;
			this.accounts = list;
			if (list == null) {
				this.status = Component.translatable("misty.accounts.unavailable");
				this.statusColor = ERROR;
			} else if (list.size() < 2) {
				this.status = Component.translatable("misty.accounts.empty");
				this.statusColor = Ui.DIM;
			}
			this.rebuildWidgets();
		});
	}

	@Override
	protected float veil() {
		return 0.6F;
	}

	private int top() {
		int rows = this.accounts == null ? 0 : this.accounts.size();
		return Math.max(30, (this.height - rows * (ROW + GAP) - 60) / 2);
	}

	private static String plain(final String uuid) {
		return uuid.replace("-", "").toLowerCase(java.util.Locale.ROOT);
	}

	private boolean current(final LauncherAccounts.Account account) {
		return plain(account.uuid()).equals(plain(String.valueOf(Minecraft.getInstance().getUser().getProfileId())));
	}

	@Override
	protected void init() {
		int x = (this.width - W) / 2;
		int y = this.top() + 24;
		if (this.accounts != null) {
			for (LauncherAccounts.Account account : this.accounts) {
				// the account in play is drawn as a plain row (extractRenderState), not a button
				if (!this.current(account)) {
					MistyButton button = new MistyButton(x, y, W, ROW, Component.literal(account.name()), () -> this.use(account)).alignLeft();
					button.active = !this.busy;
					this.addRenderableWidget(button);
				}
				y += ROW + GAP;
			}
		}
		this.addRenderableWidget(new MistyButton(x + W / 4, y + 26, W / 2, ROW, Component.translatable("gui.back"), this::onClose));
	}

	private void use(final LauncherAccounts.Account account) {
		if (this.busy || Minecraft.getInstance().level != null) {
			return;
		}
		this.busy = true;
		this.status = Component.translatable("misty.accounts.switching", account.name());
		this.statusColor = Ui.DIM;
		this.rebuildWidgets();
		LauncherAccounts.use(account, error -> {
			this.busy = false;
			this.status = error == null ? Component.translatable("misty.accounts.done", account.name()) : Component.translatable(error);
			this.statusColor = error == null ? 0xFF55FF55 : ERROR;
			this.rebuildWidgets();
		});
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int top = this.top();
		graphics.text(this.font, this.title, (this.width - this.font.width(this.title)) / 2, top, Ui.TEXT, false);
		Component now = Component.translatable("misty.accounts.current", Minecraft.getInstance().getUser().getName());
		graphics.text(this.font, now, (this.width - this.font.width(now)) / 2, top + 12, Ui.DIM, false);
		int x = (this.width - W) / 2;
		int rowY = top + 24;
		if (this.accounts != null) {
			for (LauncherAccounts.Account account : this.accounts) {
				boolean current = this.current(account);
				int textY = rowY + (ROW - 8) / 2;
				if (current) {
					Ui.card(graphics, x, rowY, W, ROW, Ui.GLASS, Ui.ACCENT);
					graphics.text(this.font, Component.literal(account.name()), x + 6, textY, Ui.TEXT, false);
				}
				// on the right: "Playing" for the account in play, else Microsoft or Offline
				Component tag = Component.translatable(current ? "misty.accounts.playing" : account.offline() ? "misty.accounts.offline" : "misty.accounts.microsoft");
				graphics.text(this.font, tag, x + W - 6 - this.font.width(tag), textY, current ? Ui.ACCENT : Ui.DIM, false);
				rowY += ROW + GAP;
			}
		}
		Component shown = this.loading ? Component.translatable("misty.chats.loading") : this.status;
		int y = rowY + 6;
		for (FormattedCharSequence line : this.font.split(shown, W)) {
			graphics.text(this.font, line, (this.width - this.font.width(line)) / 2, y, this.statusColor, false);
			y += 10;
		}
	}

	/** Opens the accounts over {@code parent}. */
	public static void open(final @Nullable Screen parent) {
		Versions.setScreen(new AccountsScreen(parent));
	}
}
