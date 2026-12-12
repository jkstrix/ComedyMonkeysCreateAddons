package com.comedymonkey.createaddons.content.catapult;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.mixin.BoatItemAccessor;
import com.comedymonkey.createaddons.registry.ModEntities;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The seat on a formed Spring Catapult's shuttle: click the cradle with an empty hand to sit on it, or with a boat to put
 * the boat on it, held there (facing down the ramp) until the catapult fires. A Create seat in all but where it lives: it
 * stays while the catapult under it is formed and someone's on it, not while a Seat block is under it, and its rider sits
 * on the shuttle, which rides up the boom as it tilts and turns with the turret.
 */
public class CatapultSeatEntity extends SeatEntity {
	/** Where the seat entity itself stays: over the cradle's centre, half a block under the shuttle's top at rest. */
	static final double SEAT_Y = 20 / 16.0 - 0.5;

	public CatapultSeatEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** The seat on the cradle at {@code cradle}, if there is one. */
	@Nullable
	public static CatapultSeatEntity at(Level level, BlockPos cradle) {
		List<CatapultSeatEntity> seats = all(level, cradle);
		return seats.isEmpty() ? null : seats.get(0);
	}

	/** Every seat on the cradle: one, but a player logging back in brings theirs back, perhaps onto a taken cradle. */
	public static List<CatapultSeatEntity> all(Level level, BlockPos cradle) {
		return level.getEntitiesOfClass(CatapultSeatEntity.class, new AABB(cradle).expandTowards(0, 1, 0));
	}

	private static CatapultSeatEntity place(Level level, BlockPos cradle) {
		CatapultSeatEntity seat = new CatapultSeatEntity(ModEntities.CATAPULT_SEAT.get(), level);
		seat.setPos(cradle.getX() + 0.5, cradle.getY() + SEAT_Y, cradle.getZ() + 0.5);
		level.addFreshEntity(seat);
		return seat;
	}

	/** Server: sits {@code entity} on the cradle's seat. */
	public static void sit(Level level, BlockPos cradle, Entity entity) {
		entity.startRiding(place(level, cradle), true);
	}

	/** Server: puts a boat made from {@code stack} (a boat item) on the cradle's seat, facing down the ramp. */
	public static Boat putBoat(ServerLevel level, BlockPos cradle, ItemStack stack, @Nullable Player player, float heading) {
		BoatItemAccessor item = (BoatItemAccessor) (BoatItem) stack.getItem();
		double x = cradle.getX() + 0.5, y = cradle.getY() + SEAT_Y + 0.5, z = cradle.getZ() + 0.5;
		Boat boat = item.comedymonkeysaddons$hasChest() ? new ChestBoat(level, x, y, z) : new Boat(level, x, y, z);
		boat.setVariant(item.comedymonkeysaddons$type());
		boat.setYRot(heading);
		boat.yRotO = heading;
		EntityType.createDefaultStackConfig(level, stack, player).accept(boat);
		level.addFreshEntity(boat);
		boat.startRiding(place(level, cradle), true);
		return boat;
	}

	/** The cradle block this seat sits in. */
	BlockPos cradle() {
		return BlockPos.containing(getX(), getY() - SEAT_Y + 0.01, getZ());
	}

	@Nullable
	CatapultBaseBlockEntity base() {
		return SpringCradleBlock.formedBase(level(), cradle());
	}

	/** It stays while the catapult under it is formed and something sits on it. */
	@Override
	public void tick() {
		if (level().isClientSide)
			return;
		// a second seat on a taken cradle (brought back by a player logging in) lets its rider off
		boolean second = all(level(), cradle()).stream().anyMatch(other -> other != this && other.getId() < getId());
		if (!second && isVehicle() && base() != null && level().getBlockState(cradle()).getBlock() instanceof SpringCradleBlock)
			return;
		discard();
	}

	/** On the shuttle's top: a boat stands on it facing down the ramp, anything else sits on it as on a Create seat. */
	@Override
	protected void positionRider(Entity rider, Entity.MoveFunction move) {
		if (!hasPassenger(rider))
			return;
		CatapultBaseBlockEntity base = base();
		Vec3 top = base == null ? new Vec3(0, SEAT_Y + 0.5, 0) : base.shuttleTop();
		double x = cradle().getX() + 0.5 + top.x, z = cradle().getZ() + 0.5 + top.z;
		double surface = cradle().getY() + top.y;
		if (rider instanceof Boat) {
			move.accept(rider, x, surface, z);
			if (base != null) {
				rider.setYRot(base.heading());
				rider.yRotO = base.heading();
				rider.setYHeadRot(base.heading());
				// held still: its driver's steering mustn't build up a turn (or spin their view) while it waits
				((com.comedymonkey.createaddons.mixin.BoatAccessor) rider).comedymonkeysaddons$setDeltaRotation(0);
			}
			return;
		}
		// as Create seats it, with the seat's surface half a block over the seat entity
		double heightOffset = getPassengerRidingPosition(rider).y - getY() - rider.getVehicleAttachmentPoint(this).y;
		move.accept(rider, x, surface - 0.5 + 1 / 16.0 + heightOffset + getCustomEntitySeatOffset(rider), z);
	}
}
