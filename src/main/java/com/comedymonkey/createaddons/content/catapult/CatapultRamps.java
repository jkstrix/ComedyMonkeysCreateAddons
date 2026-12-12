package com.comedymonkey.createaddons.content.catapult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The formed ramps' collision. A formed Spring Catapult's rails are drawn, not blocks (they swing round and tilt), so
 * entities are stopped by them here: {@code EntityCatapultRampMixin} adds each nearby ramp's boxes
 * ({@link CatapultBaseBlockEntity#rampBoxes()}) to what an entity moving collides with. Both sides work them out from the
 * same heading and angle, so a player's client and the server agree. What was just thrown doesn't catch on its own ramp.
 * <p>
 * One set a side, each touched only by its own thread (the client's, or the server's).
 */
public final class CatapultRamps {
	private static final Set<CatapultBaseBlockEntity> CLIENT = Collections.newSetFromMap(new WeakHashMap<>()),
		SERVER = Collections.newSetFromMap(new WeakHashMap<>());
	/** Game time until which an entity just thrown passes through ramps. */
	private static final Map<Entity, Long> THROWN_CLIENT = new WeakHashMap<>(), THROWN_SERVER = new WeakHashMap<>();
	/** How long something thrown passes through ramps: long enough to clear the ramp at the slowest throw. */
	static final int THROWN_TICKS = 20;

	private CatapultRamps() {}

	static void track(CatapultBaseBlockEntity be, boolean formed) {
		if (be.getLevel() == null)
			return;
		Set<CatapultBaseBlockEntity> set = be.getLevel().isClientSide ? CLIENT : SERVER;
		if (formed)
			set.add(be);
		else
			set.remove(be);
	}

	/** {@code entity} was just thrown: it passes through ramps for a moment. */
	public static void thrown(Entity entity) {
		(entity.level().isClientSide ? THROWN_CLIENT : THROWN_SERVER).put(entity, entity.level().getGameTime() + THROWN_TICKS);
	}

	/**
	 * A player, or what a player drives, is moved by their own client, which collides with ramps; the server re-running
	 * their move with its own (a little different, while it turns or tilts) would pull them back.
	 */
	private static boolean movedByAClient(Entity entity) {
		return !entity.level().isClientSide && (entity instanceof net.minecraft.server.level.ServerPlayer
			|| entity.getControllingPassenger() instanceof net.minecraft.server.level.ServerPlayer);
	}

	private static boolean justThrown(Entity entity) {
		Long until = (entity.level().isClientSide ? THROWN_CLIENT : THROWN_SERVER).get(entity);
		return until != null && entity.level().getGameTime() <= until;
	}

	/** {@code shapes}, plus the boxes of every ramp {@code box} (where the entity's moving through) reaches. */
	public static List<VoxelShape> withRamps(Entity entity, AABB box, net.minecraft.world.phys.Vec3 movement, List<VoxelShape> shapes) {
		Set<CatapultBaseBlockEntity> set = entity.level().isClientSide ? CLIENT : SERVER;
		if (set.isEmpty() || entity.isPassenger() || entity.isSpectator() || movedByAClient(entity))
			return shapes;
		List<VoxelShape> out = null;
		for (CatapultBaseBlockEntity be : set) {
			if (be.getLevel() != entity.level() || be.isRemoved() || !be.formed() || !be.rampBounds().intersects(box))
				continue;
			// just thrown: clear of its ramp on the way up; a weak throw falling back lands on it
			if (movement.y > 0 && justThrown(entity))
				return shapes;
			for (AABB part : be.rampBoxes())
				if (part.intersects(box)) {
					if (out == null)
						out = new ArrayList<>(shapes);
					out.add(Shapes.create(part));
				}
		}
		return out == null ? shapes : out;
	}
}
