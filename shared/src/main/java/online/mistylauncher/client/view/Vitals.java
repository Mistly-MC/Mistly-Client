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

import java.lang.management.ManagementFactory;
import java.util.Locale;
import online.mistylauncher.client.draw.Canvas;

/** What the loading screen says of the computer: the memory the game takes, and how much it makes the processor work. */
final class Vitals {
	private static final float EVERY = 0.5F;
	private static final long MEGA = 1024L * 1024L;

	/** Empty: not known. */
	volatile String memory = "";
	volatile String processor = "";
	private long worked;
	private long readAt;
	private volatile boolean asked;
	private float askedAt = -100.0F;

	/** Once a frame: they are read again twice a second, on the pictures' thread. */
	void follow(final float time) {
		// the first load is not known yet: asked again soon
		if (this.asked || time - this.askedAt < (this.processor.isEmpty() ? EVERY / 5.0F : EVERY)) {
			return;
		}
		this.asked = true;
		this.askedAt = time;
		Canvas.ahead(this::read);
	}

	private void read() {
		try {
			Runtime game = Runtime.getRuntime();
			this.memory = memory((game.totalMemory() - game.freeMemory()) / MEGA, game.maxMemory() / MEGA);
			String load = processor();
			if (!load.isEmpty()) {
				this.processor = load;
			}
		} finally {
			this.asked = false;
		}
	}

	/** The game's own languages are not loaded yet: the computer's. */
	private static String memory(final long used, final long most) {
		String language = Locale.getDefault().getLanguage();
		String unit = "fr".equals(language) ? " Go" : "ru".equals(language) ? " ГБ" : " GB";
		return String.format(Locale.getDefault(), "RAM %.1f / %.1f", used / 1024.0F, most / 1024.0F) + unit;
	}

	/**
	 * What the game has used of the processor since the last time. Java can say it itself, but from Windows'
	 * performance counters, slow to open and broken on some computers.
	 */
	private String processor() {
		try {
			java.lang.management.OperatingSystemMXBean system = ManagementFactory.getOperatingSystemMXBean();
			if (system instanceof com.sun.management.OperatingSystemMXBean) {
				long worked = ((com.sun.management.OperatingSystemMXBean)system).getProcessCpuTime();
				long now = System.nanoTime();
				long lasted = now - this.readAt;
				long done = worked - this.worked;
				boolean first = this.readAt == 0L;
				this.readAt = now;
				this.worked = worked;
				if (worked >= 0L && !first && lasted > 0L) {
					return "CPU " + Math.max(0L, Math.min(100L, Math.round(100.0 * done / lasted / system.getAvailableProcessors()))) + " %";
				}
			}
		} catch (RuntimeException | LinkageError e) {
			// this Java does not say it
		}
		return "";
	}
}
