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

package online.mistylauncher.client.ping;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Hashtable;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.InitialDirContext;

/**
 * The servers of the list answer all at once. The game pings them with five threads, and a server
 * that is off keeps its thread for thirty seconds: five of them, and the rest of the list stays on
 * "Pinging..." meanwhile.
 *
 * <p>A connection is also ready before it is used, in the list and when joining. The game sends its
 * first packet as soon as the socket is open, while its network thread still sets the connection up:
 * when it loses that race, the answer is never read, and the server stays on "Pinging..." or on
 * "Logging in..." for good.
 */
public final class FastPing {
	/** How long a server of the list has to accept the connection, in milliseconds (30 s in the game). */
	public static final int CONNECT_MS = 5000;
	private static final int THREADS = 32;
	/** Java 8 opens 25 UDP sockets at most under Forge, the game and its mods included. */
	private static final Semaphore LOOKUPS = new Semaphore(12);

	private FastPing() {
	}

	/** More threads for the game's pings; they go away once the list is done. */
	public static void widen(final ThreadPoolExecutor pool) {
		pool.setKeepAliveTime(10, TimeUnit.SECONDS);
		pool.allowCoreThreadTimeOut(true);
		pool.setCorePoolSize(THREADS);
	}

	/** Is this one of the game's ping threads? Joining a server keeps the game's own delays. */
	public static boolean pinging() {
		return Thread.currentThread().getName().startsWith("Server Pinger");
	}

	/** Waits until the game knows the connection is open, a moment after it is. */
	public static boolean opened(final BooleanSupplier open) {
		try {
			for (int i = 0; i < 200 && !open.getAsBoolean(); i++) {
				Thread.sleep(1);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		return open.getAsBoolean();
	}

	/**
	 * A server written as a bare IP address, for its ping only: the address stands for its name. The
	 * game would ask the DNS for the name of each one, up to five seconds on Windows when it has none.
	 */
	public static InetAddress named(final InetAddress address) {
		if (!pinging() || !address.toString().startsWith("/")) {
			return address;
		}
		try {
			return InetAddress.getByAddress(address.getHostAddress(), address.getAddress());
		} catch (UnknownHostException e) {
			return address;
		}
	}

	/**
	 * Where the SRV record of a host leads, as { host, port }, or null without one. Since 1.17 the
	 * game asks for them through a single DNS client, one after the other: a slow answer held back
	 * the whole list, and the server being joined. Before, it opens a client for each and never closes
	 * it: under Forge, after about 25 servers Java opens no more, and every one of these servers was
	 * called at the wrong address.
	 */
	public static String[] srv(final String host) {
		final Hashtable<String, String> settings = new Hashtable<>();
		settings.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
		settings.put("java.naming.provider.url", "dns:");
		settings.put("com.sun.jndi.dns.timeout.retries", "1");
		LOOKUPS.acquireUninterruptibly();
		try {
			final InitialDirContext dns = new InitialDirContext(settings);
			try {
				final Attribute srv = dns.getAttributes("_minecraft._tcp." + host, new String[] { "SRV" }).get("srv");
				if (srv == null) {
					return null;
				}
				final String[] parts = srv.get().toString().split(" ", 4);
				return parts.length < 4 ? null : new String[] { parts[3], parts[2] };
			} finally {
				dns.close();
			}
		} catch (NamingException | RuntimeException | LinkageError e) {
			return null;
		} finally {
			LOOKUPS.release();
		}
	}
}
