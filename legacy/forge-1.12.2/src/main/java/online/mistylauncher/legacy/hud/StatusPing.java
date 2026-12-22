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

package online.mistylauncher.legacy.hud;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.Charset;
import net.minecraft.client.multiplayer.ServerAddress;

/**
 * The ping measured by the mod, for the servers whose player list does not give yours: a cracked
 * server gives you another uuid than the game's, some servers replace the list, and the latency
 * there stays 0 for a while after joining.
 *
 * <p>Every few seconds, on its own thread, the server is asked what the server list asks (its
 * status), then a ping: the time until its answer is the ping. Nothing else is sent.
 */
public final class StatusPing {
	private static final long INTERVAL_MS = 5000;
	private static final int TIMEOUT_MS = 3000;
	private static final Charset UTF_8 = Charset.forName("UTF-8");

	/** The server measured (its address, as typed), or null. */
	private static volatile String server;
	/** Its last ping in ms, -1 when not known. */
	private static volatile int measured = -1;
	private static volatile long lastAsked;
	private static volatile boolean busy;

	private StatusPing() {
	}

	/**
	 * The last ping measured for this server (its address as typed), -1 when not known yet; asks
	 * again when it is time.
	 */
	public static int ping(final String address) {
		if (!address.equals(server)) {
			server = address;
			measured = -1;
			lastAsked = 0;
		}
		long now = System.currentTimeMillis();
		if (!busy && now - lastAsked >= INTERVAL_MS) {
			lastAsked = now;
			busy = true;
			Thread thread = new Thread(new Runnable() {
				@Override
				public void run() {
					try {
						int ms = measure(address);
						if (address.equals(server)) {
							measured = ms;
						}
					} catch (IOException | RuntimeException e) {
						// not answered: the last value stays a while, then nothing
						if (address.equals(server) && System.currentTimeMillis() - lastAsked > 3 * INTERVAL_MS) {
							measured = -1;
						}
					} finally {
						busy = false;
					}
				}
			}, "Mistly ping");
			thread.setDaemon(true);
			thread.start();
		}
		return measured;
	}

	private static int measure(final String address) throws IOException {
		// the same address the game connected to (its SRV record followed)
		ServerAddress target = ServerAddress.fromString(address);
		Socket socket = new Socket();
		try {
			socket.setSoTimeout(TIMEOUT_MS);
			socket.setTcpNoDelay(true);
			socket.connect(new InetSocketAddress(target.getIP(), target.getPort()), TIMEOUT_MS);
			DataOutputStream out = new DataOutputStream(socket.getOutputStream());
			DataInputStream in = new DataInputStream(socket.getInputStream());

			// handshake (to the status state), then the status request
			ByteArrayOutputStream handshake = new ByteArrayOutputStream();
			DataOutputStream body = new DataOutputStream(handshake);
			writeVarInt(body, 0x00);
			writeVarInt(body, 340);
			writeString(body, target.getIP());
			body.writeShort(target.getPort());
			writeVarInt(body, 1);
			packet(out, handshake.toByteArray());
			packet(out, new byte[] {0x00});
			// the status (its text is not needed)
			int length = readVarInt(in);
			in.readFully(new byte[length]);

			// the ping: the time until the same number comes back
			long sent = System.nanoTime();
			ByteArrayOutputStream ping = new ByteArrayOutputStream();
			DataOutputStream pingBody = new DataOutputStream(ping);
			writeVarInt(pingBody, 0x01);
			pingBody.writeLong(sent);
			packet(out, ping.toByteArray());
			readVarInt(in);
			if (readVarInt(in) != 0x01 || in.readLong() != sent) {
				throw new IOException("Unexpected answer");
			}
			return (int)Math.max(1, (System.nanoTime() - sent) / 1_000_000L);
		} finally {
			socket.close();
		}
	}

	private static void packet(final OutputStream out, final byte[] data) throws IOException {
		ByteArrayOutputStream framed = new ByteArrayOutputStream();
		writeVarInt(new DataOutputStream(framed), data.length);
		framed.write(data);
		out.write(framed.toByteArray());
		out.flush();
	}

	private static void writeString(final DataOutputStream out, final String text) throws IOException {
		byte[] bytes = text.getBytes(UTF_8);
		writeVarInt(out, bytes.length);
		out.write(bytes);
	}

	private static void writeVarInt(final DataOutputStream out, final int value) throws IOException {
		int rest = value;
		while ((rest & ~0x7F) != 0) {
			out.writeByte(rest & 0x7F | 0x80);
			rest >>>= 7;
		}
		out.writeByte(rest);
	}

	private static int readVarInt(final DataInputStream in) throws IOException {
		int value = 0;
		for (int shift = 0; shift < 35; shift += 7) {
			int b = in.readUnsignedByte();
			value |= (b & 0x7F) << shift;
			if ((b & 0x80) == 0) {
				return value;
			}
		}
		throw new IOException("VarInt too long");
	}
}
