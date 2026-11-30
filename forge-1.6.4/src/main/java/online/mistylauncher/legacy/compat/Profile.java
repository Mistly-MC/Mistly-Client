package online.mistylauncher.legacy.compat;

import java.util.UUID;

/** A player's account: its id and name (1.6.4 has no GameProfile, the 1.7.10 one's place). */
public final class Profile {
	private final UUID id;
	private final String name;

	public Profile(final UUID id, final String name) {
		this.id = id;
		this.name = name;
	}

	public UUID getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}
}
