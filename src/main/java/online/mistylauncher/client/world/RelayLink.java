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

package online.mistylauncher.client.world;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * A connection to the relay ({@code relay.mistly.cc}): messages for the host of a world, or the bytes
 * of the game between a guest and the host. The game encrypts them from one to the other, so the relay
 * cannot read them, except for a guest with an offline account: Minecraft only encrypts with Mojang,
 * and theirs are protected by TLS up to the relay, then from it to the host.
 */
final class RelayLink implements WebSocket.Listener {
	static final Duration TIMEOUT = Duration.ofSeconds(10);
	private static final int CHUNK = 32 * 1024;
	private static final int MESSAGE_MAX = 16 * 1024;
	static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

	/** The relay said no: its HTTP status (404 closed, 409 full, 0 when it cannot be reached). */
	static final class Refused extends IOException {
		final int status;

		Refused(final int status, final @Nullable Throwable cause) {
			super("relay: " + status, cause);
			this.status = status;
		}
	}

	private final @Nullable OutputStream bytes;
	private final @Nullable Consumer<String> messages;
	private final Runnable closed;
	private final AtomicBoolean over = new AtomicBoolean();
	private final StringBuilder text = new StringBuilder();
	private volatile @Nullable WebSocket socket;

	private RelayLink(final @Nullable OutputStream bytes, final @Nullable Consumer<String> messages, final Runnable closed) {
		this.bytes = bytes;
		this.messages = messages;
		this.closed = closed;
	}

	/** The messages of the relay go to {@code messages}, {@code closed} runs once when it is over. */
	static RelayLink messages(final URI address, final String ticket, final Consumer<String> messages, final Runnable closed) throws Refused {
		return new RelayLink(null, messages, closed).connect(address, ticket);
	}

	/** Joins the game's connection and the relay, until one of them ends; does not return before. */
	static void join(final URI address, final @Nullable String ticket, final Socket game, final byte[] first) throws IOException {
		RelayLink link = new RelayLink(game.getOutputStream(), null, () -> finish(game)).connect(address, ticket);
		try {
			if (first.length > 0) {
				link.send(first, first.length);
			}
			InputStream in = game.getInputStream();
			byte[] chunk = new byte[CHUNK];
			// the next bytes are read once these are sent: a slow network slows the game down, nothing piles up
			for (int read = in.read(chunk); read >= 0; read = in.read(chunk)) {
				link.send(chunk, read);
			}
		} catch (IOException e) {
			// one of them left
		} finally {
			link.leave();
			drain(game);
		}
	}

	/** Nothing more comes for the game: it reads what was sent (why it was kicked), then leaves by itself. */
	private static void finish(final Socket game) {
		try {
			game.shutdownOutput();
		} catch (IOException e) {
			// gone already
		}
	}

	/** Closed with bytes left to read, a connection forgets the last ones it sent: they are read first. */
	private static void drain(final Socket game) {
		try {
			game.shutdownOutput();
			game.setSoTimeout(2_000);
			game.getInputStream().skip(1024 * 1024);
		} catch (IOException e) {
			// gone already
		}
	}

	private RelayLink connect(final URI address, final @Nullable String ticket) throws Refused {
		WebSocket.Builder builder = HTTP.newWebSocketBuilder().connectTimeout(TIMEOUT);
		if (ticket != null) {
			builder.header("Authorization", "Bearer " + ticket);
		}
		try {
			this.socket = builder.buildAsync(address, this).join();
			return this;
		} catch (CompletionException e) {
			throw new Refused(e.getCause() instanceof WebSocketHandshakeException no ? no.getResponse().statusCode() : 0, e.getCause());
		}
	}

	private void send(final byte[] data, final int length) throws IOException {
		this.wait(this.open().sendBinary(ByteBuffer.wrap(data, 0, length), true));
	}

	synchronized void send(final String message) throws IOException {
		this.wait(this.open().sendText(message, true));
	}

	private WebSocket open() throws IOException {
		WebSocket socket = this.socket;
		if (socket == null || this.over.get()) {
			throw new IOException("closed");
		}
		return socket;
	}

	private void wait(final CompletableFuture<WebSocket> sent) throws IOException {
		try {
			sent.join();
		} catch (CompletionException e) {
			throw new IOException(e.getCause());
		}
	}

	/** Ends once what was sent has arrived. */
	private void leave() {
		WebSocket socket = this.socket;
		if (socket != null && !socket.isOutputClosed()) {
			socket.sendClose(WebSocket.NORMAL_CLOSURE, "");
			CompletableFuture.delayedExecutor(3, TimeUnit.SECONDS).execute(socket::abort);
		}
		this.end();
	}

	void close() {
		WebSocket socket = this.socket;
		if (socket != null) {
			socket.abort();
		}
		this.end();
	}

	private void end() {
		if (this.over.compareAndSet(false, true)) {
			this.closed.run();
		}
	}

	// ── what comes from the relay ──

	@Override
	public @Nullable CompletionStage<?> onBinary(final WebSocket socket, final ByteBuffer data, final boolean last) {
		if (this.bytes != null) {
			byte[] chunk = new byte[data.remaining()];
			data.get(chunk);
			try {
				this.bytes.write(chunk);
			} catch (IOException e) {
				socket.abort();
				this.end();
				return null;
			}
		}
		socket.request(1);
		return null;
	}

	@Override
	public @Nullable CompletionStage<?> onText(final WebSocket socket, final CharSequence data, final boolean last) {
		if (this.messages != null && this.text.length() + data.length() <= MESSAGE_MAX) {
			this.text.append(data);
			if (last) {
				String message = this.text.toString();
				this.text.setLength(0);
				this.messages.accept(message);
			}
		}
		socket.request(1);
		return null;
	}

	@Override
	public @Nullable CompletionStage<?> onClose(final WebSocket socket, final int status, final String reason) {
		this.end();
		return null;
	}

	@Override
	public void onError(final WebSocket socket, final Throwable error) {
		this.end();
	}
}
