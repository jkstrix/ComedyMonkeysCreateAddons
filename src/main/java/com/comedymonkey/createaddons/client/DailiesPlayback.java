package com.comedymonkey.createaddons.client;

import java.lang.reflect.Method;

/**
 * Dailies plays a recording back in a client world with no server behind it, and hands the mod's messages from the
 * recording back to it as they were recorded. What would open a screen, ask the server something or draw for the
 * player's own goggles stands down while a recording is watched: Dailies draws what the recorder saw from its own
 * record instead (client/dailies). Asked through Dailies' documented check, DailiesApi.isPlayback, by reflection, so it
 * works without Dailies and before its hooks are registered.
 */
public final class DailiesPlayback {
	private static final String CHECK = "comedymonkey.dailies.api.DailiesApi";

	/** Dailies' check, looked up on first use (every mod has loaded by then); null when Dailies is not installed */
	private static volatile Method check;
	private static volatile boolean looked;

	private DailiesPlayback() {}

	/** Whether a Dailies recording is being played back now. Safe from any thread. */
	public static boolean active() {
		Method method = find();
		if (method == null)
			return false;
		try {
			return (boolean) method.invoke(null);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	private static Method find() {
		if (!looked) {
			try {
				check = Class.forName(CHECK).getMethod("isPlayback");
			} catch (ReflectiveOperationException | LinkageError absent) {
				check = null;
			}
			looked = true;
		}
		return check;
	}
}
