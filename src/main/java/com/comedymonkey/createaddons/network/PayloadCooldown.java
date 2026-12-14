package com.comedymonkey.createaddons.network;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;

/** At most one of a client's requests every so many ticks, per player: a client sending one every frame does no more. */
final class PayloadCooldown {
	private final Map<UUID, Long> last = new ConcurrentHashMap<>();

	/** Whether this player may act now ({@code ticks} since their last one), noting it if so. */
	boolean ready(ServerPlayer player, int ticks) {
		long now = player.serverLevel().getGameTime();
		Long before = last.get(player.getUUID());
		if (before != null && now - before < ticks && now >= before)
			return false;
		// players who've left are forgotten once there are many
		if (last.size() > 256)
			last.clear();
		last.put(player.getUUID(), now);
		return true;
	}
}
