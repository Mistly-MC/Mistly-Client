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

package online.mistylauncher.client.net;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

/**
 * Caps on what comes from the network: an answer larger than expected is dropped before it fills
 * the memory, and a picture is checked to be a PNG of a sensible size before the game decodes it
 * (a small file can unpack into a huge picture).
 */
public final class Limits {
	private Limits() {
	}

	/** An answer read whole, refused past {@code max} bytes. */
	public static HttpResponse.BodyHandler<byte[]> bytes(final int max) {
		return info -> {
			// announced larger than the cap: dropped at once, without downloading it
			long length = info.headers().firstValueAsLong("Content-Length").orElse(-1L);
			return new Capped(max, length > max);
		};
	}

	/** An answer read as UTF-8 text, refused past {@code max} bytes. */
	public static HttpResponse.BodyHandler<String> text(final int max) {
		return info -> HttpResponse.BodySubscribers.mapping(bytes(max).apply(info), body -> body == null ? null : new String(body, StandardCharsets.UTF_8));
	}

	/** The body of an answer, or an error when it was too large (null). */
	public static <T> T body(final HttpResponse<T> response) throws IOException {
		T body = response.body();
		if (body == null) {
			throw new IOException("Answer too large");
		}
		return body;
	}

	/**
	 * Whether {@code data} is a PNG of at most {@code maxWidth} × {@code maxHeight} pixels, read
	 * from its header (the IHDR chunk, always first) without decoding the picture.
	 */
	public static boolean png(final byte[] data, final int maxWidth, final int maxHeight) {
		if (data == null || data.length < 24) {
			return false;
		}
		byte[] signature = { (byte)0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };
		for (int i = 0; i < signature.length; i++) {
			if (data[i] != signature[i]) {
				return false;
			}
		}
		if (data[12] != 'I' || data[13] != 'H' || data[14] != 'D' || data[15] != 'R') {
			return false;
		}
		long width = int32(data, 16);
		long height = int32(data, 20);
		return width > 0 && height > 0 && width <= maxWidth && height <= maxHeight;
	}

	private static long int32(final byte[] data, final int at) {
		return (data[at] & 0xFFL) << 24 | (data[at + 1] & 0xFFL) << 16 | (data[at + 2] & 0xFFL) << 8 | data[at + 3] & 0xFFL;
	}

	/** Gathers the answer and gives up (null) as soon as it goes past the cap. */
	private static final class Capped implements HttpResponse.BodySubscriber<byte[]> {
		private final int max;
		private final boolean refused;
		private final ByteArrayOutputStream out = new ByteArrayOutputStream();
		private final CompletableFuture<byte[]> result = new CompletableFuture<>();
		private Flow.Subscription subscription;

		Capped(final int max, final boolean refused) {
			this.max = max;
			this.refused = refused;
		}

		@Override
		public CompletionStage<byte[]> getBody() {
			return this.result;
		}

		@Override
		public void onSubscribe(final Flow.Subscription subscription) {
			this.subscription = subscription;
			if (this.refused) {
				subscription.cancel();
				this.result.complete(null);
				return;
			}
			subscription.request(Long.MAX_VALUE);
		}

		@Override
		public void onNext(final List<ByteBuffer> items) {
			if (this.result.isDone()) {
				return;
			}
			for (ByteBuffer item : items) {
				if (this.out.size() + (long)item.remaining() > this.max) {
					this.subscription.cancel();
					this.result.complete(null);
					return;
				}
				byte[] chunk = new byte[item.remaining()];
				item.get(chunk);
				this.out.write(chunk, 0, chunk.length);
			}
		}

		@Override
		public void onError(final Throwable error) {
			this.result.completeExceptionally(error);
		}

		@Override
		public void onComplete() {
			this.result.complete(this.out.toByteArray());
		}
	}
}
