package com.comedymonkey.createaddons.content.catapult;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * A winged player thrown by a Spring Catapult keeps the throw's speed until they open their wings, for a second at most
 * (the user, 2026-12-12: thrown fast and low, not high, and still about 3,000 blocks). Vanilla air drag takes 9% of a
 * player's speed every tick before they open their wings, so at a low angle the moment it takes to press jump would
 * throw away most of the throw. Their own client moves them, so it holds the speed there ({@code CatapultLaunchPayload});
 * the server allows for it (the launch exemption already covers the throw's speed).
 */
public final class CatapultSpeedHold {
	/** How long the speed is held at most: a second. */
	public static final int HOLD_TICKS = 20;
	private static final Map<Entity, Hold> HOLDS = new WeakHashMap<>();

	private record Hold(double x, double z, int until) {}

	private CatapultSpeedHold() {}

	/** Hold {@code velocity}'s level part for {@code entity} until it opens its wings, lands or hits something. */
	public static void hold(Entity entity, Vec3 velocity) {
		synchronized (HOLDS) {
			HOLDS.put(entity, new Hold(velocity.x, velocity.z, entity.tickCount + HOLD_TICKS));
		}
	}

	/** After the entity's tick: put back the level speed the air took, or let go. */
	public static void tick(Entity entity) {
		Hold hold;
		synchronized (HOLDS) {
			hold = HOLDS.get(entity);
			if (hold == null)
				return;
			boolean gliding = entity instanceof net.minecraft.world.entity.LivingEntity living && living.isFallFlying();
			if (gliding || entity.onGround() || entity.isInWater() || entity.isInLava() || entity.horizontalCollision
				|| entity.isPassenger() || entity.tickCount > hold.until()) {
				HOLDS.remove(entity);
				return;
			}
		}
		entity.setDeltaMovement(hold.x(), entity.getDeltaMovement().y, hold.z());
	}
}
