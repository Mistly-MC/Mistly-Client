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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import online.mistylauncher.client.compat.Versions;
import online.mistylauncher.client.draw.Canvas;
import online.mistylauncher.client.net.LauncherAccounts;
import online.mistylauncher.client.view.AccountsView;
import online.mistylauncher.client.view.View;
import org.jspecify.annotations.Nullable;

/**
 * The accounts of the Mistly launcher ({@link AccountsView}): plays with another one without closing
 * the game. The launcher keeps them; the game only asks it for the one it goes to.
 */
public final class AccountsScreen extends ViewScreen {
	private static final AccountsView VIEW = new AccountsView();

	private @Nullable List<LauncherAccounts.Account> accounts;
	private boolean busy;
	private String status = text("misty.chats.loading");
	private int color = View.MUTED;

	public AccountsScreen(final @Nullable Screen parent) {
		super(Component.translatable("misty.accounts.title"), parent, VIEW);
		LauncherAccounts.list(list -> {
			this.accounts = list;
			if (list == null) {
				this.say(text("misty.accounts.unavailable"), View.ALERT);
			} else {
				this.say(list.size() < 2 ? text("misty.accounts.empty") : "", View.MUTED);
			}
		});
	}

	/** Opens the accounts over {@code parent}. */
	public static void open(final @Nullable Screen parent) {
		Versions.setScreen(new AccountsScreen(parent));
	}

	@Override
	protected void fill() {
		AccountsView.Words words = new AccountsView.Words();
		words.title = text("misty.accounts.title");
		words.back = text("gui.back");
		words.playing = text("misty.accounts.playing");
		VIEW.clear(words, this::onClose, this::changed);
		this.show();
		VIEW.enter();
	}

	@Override
	protected void draw(final Canvas canvas, final float time, final float mouseX, final float mouseY) {
		VIEW.draw(canvas, Heads::head, time, mouseX, mouseY);
	}

	private static String text(final String key, final Object... with) {
		return Component.translatable(key, with).getString();
	}

	private static String plain(final String uuid) {
		return uuid.replace("-", "").toLowerCase(Locale.ROOT);
	}

	private void say(final String status, final int color) {
		this.status = status;
		this.color = color;
		this.show();
	}

	/** Puts in the view what is known now. */
	private void show() {
		if (VIEW.owner != this) {
			return;
		}
		String me = plain(String.valueOf(Minecraft.getInstance().getUser().getProfileId()));
		List<AccountsView.Account> rows = new ArrayList<>();
		if (this.accounts != null) {
			for (LauncherAccounts.Account account : this.accounts) {
				rows.add(new AccountsView.Account(account.uuid(), account.name(), text(account.offline() ? "misty.accounts.offline" : "misty.accounts.microsoft"),
					plain(account.uuid()).equals(me) ? null : () -> this.use(account)));
			}
		}
		VIEW.now = text("misty.accounts.current", Minecraft.getInstance().getUser().getName());
		VIEW.accounts(rows);
		VIEW.wait(this.busy);
		VIEW.status = this.status;
		VIEW.color = this.color;
	}

	private void use(final LauncherAccounts.Account account) {
		if (this.busy || Minecraft.getInstance().level != null) {
			return;
		}
		this.busy = true;
		this.say(text("misty.accounts.switching", account.name()), View.MUTED);
		LauncherAccounts.use(account, error -> {
			this.busy = false;
			this.say(error == null ? text("misty.accounts.done", account.name()) : text(error), error == null ? View.OK : View.ALERT);
		});
	}
}
