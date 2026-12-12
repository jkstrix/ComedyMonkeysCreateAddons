package com.comedymonkey.createaddons.content.catapult;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.advancement.ModAdvancements;
import com.comedymonkey.createaddons.mixin.ServerGamePacketListenerImplAccessor;
import com.comedymonkey.createaddons.network.CatapultLaunchPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What happens to what a Spring Catapult throws (player-catapult spec D11, D32, D33).
 * <p>
 * Mobs and boats nobody steers are moved by the server: their velocity is set there and that's all. A player, or a boat a
 * player steers, is moved by that player's client, so the velocity goes to it in a packet of our own (vanilla's motion
 * packet clamps each axis to 3.9 blocks a tick). The server's "moved too quickly" check is then told to allow for the
 * launch speed (no more: {@code ServerGamePacketListenerImplCatapultMixin}) until they land, or for a minute at most, and
 * they aren't taken for flying meanwhile. Each launched player keeps where they were thrown from, for "Stupid Far" on
 * landing 3,000 blocks away in the same dimension.
 */
public final class CatapultLaunches {
	/** Persistent data: {@code until} (game time the exemption runs out) and {@code speed} (launch speed, blocks a tick). */
	static final String EXEMPT = ComedyMonkeysCreateAddons.MOD_ID + ":catapult_exempt";
	/** Persistent data: where a player was thrown from ({@code x}, {@code z}, {@code dim}, {@code at}, {@code air}). */
	public static final String LAUNCH = ComedyMonkeysCreateAddons.MOD_ID + ":catapult_launch";
	/** Horizontal distance from the catapult that earns "Stupid Far" (D32). */
	public static final double STUPID_FAR = 3000;
	/** A throw that never left the ground in this long (it was blocked, or the cradle was empty of wind) is forgotten. */
	static final int TAKE_OFF_WAIT = 100;

	private CatapultLaunches() {}

	/** Throws one payload: to the top of the cradle, then off at {@code velocity} (blocks a tick). */
	static void launch(Entity root, double x, double y, double z, Vec3 velocity, BlockPos catapult) {
		launch(root, x, y, z, velocity, catapult, false);
	}

	/** {@code holdSpeed}: a winged player keeps the throw's speed until they open their wings ({@link CatapultSpeedHold}). */
	static void launch(Entity root, double x, double y, double z, Vec3 velocity, BlockPos catapult, boolean holdSpeed) {
		ServerPlayer driver = steeringPlayer(root);
		if (root instanceof ServerPlayer player)
			player.connection.teleport(x, y, z, player.getYRot(), player.getXRot());
		else if (driver == null)
			root.teleportTo(x, y, z); // a boat a player steers is wherever their client has it
		root.setDeltaMovement(velocity);
		root.resetFallDistance();
		CatapultRamps.thrown(root);
		if (root instanceof LivingEntity living)
			living.setOnGround(false);
		if (driver == null) {
			// the server moves it: send the velocity the usual way
			root.hurtMarked = true;
			root.hasImpulse = true;
		} else {
			// its player's client moves it: tell that client, after the teleport (which zeroes motion)
			PacketDistributor.sendToPlayer(driver, new CatapultLaunchPayload(root, velocity, holdSpeed && root == driver));
		}
		long until = root.level().getGameTime() + CatapultBaseBlockEntity.EXEMPT_TICKS;
		double speed = velocity.length();
		if (driver != null)
			exempt(root, until, speed);
		for (Entity passenger : root.getIndirectPassengers()) {
			passenger.resetFallDistance();
			if (passenger instanceof ServerPlayer)
				exempt(passenger, until, speed);
		}
		if (root instanceof ServerPlayer player)
			recordLaunch(player, catapult);
		for (Entity passenger : root.getIndirectPassengers())
			if (passenger instanceof ServerPlayer player)
				recordLaunch(player, catapult);
	}

	/** Who moves this payload: itself if it's a player, or the player steering it; null if the server does. */
	@Nullable
	static ServerPlayer steeringPlayer(Entity root) {
		if (root instanceof ServerPlayer player)
			return player;
		return root.getControllingPassenger() instanceof ServerPlayer player ? player : null;
	}

	private static void exempt(Entity entity, long until, double speed) {
		CompoundTag exempt = new CompoundTag();
		exempt.putLong("until", until);
		exempt.putDouble("speed", speed);
		entity.getPersistentData().put(EXEMPT, exempt);
	}

	private static void recordLaunch(ServerPlayer player, BlockPos catapult) {
		CompoundTag launch = new CompoundTag();
		launch.putDouble("x", catapult.getX() + 0.5);
		launch.putDouble("z", catapult.getZ() + 0.5);
		launch.putString("dim", player.level().dimension().location().toString());
		launch.putLong("at", player.level().getGameTime());
		launch.putBoolean("air", false);
		player.getPersistentData().put(LAUNCH, launch);
	}

	/**
	 * How far, squared, the server's speed check should allow this entity to have moved in a tick: a little over its
	 * launch speed while it's thrown and hasn't landed (gliding never makes a player faster than that), else 0 (the
	 * mixin then keeps vanilla's own allowance).
	 */
	public static double allowance(Entity entity) {
		CompoundTag data = entity.getPersistentData();
		if (!data.contains(EXEMPT))
			return 0;
		CompoundTag exempt = data.getCompound(EXEMPT);
		if (exempt.getLong("until") <= entity.level().getGameTime())
			return 0;
		double allowed = exempt.getDouble("speed") * 1.2 + 4;
		return allowed * allowed;
	}

	public static boolean exempt(Entity entity) {
		return allowance(entity) > 0;
	}

	/**
	 * Each player, each tick, on the server. While thrown they aren't taken for flying ("Flying is not enabled" kicks
	 * after 4 s off the ground, a boat after 8 s). Landing only counts once they've left the ground (a slow connection can
	 * still have them standing on the cradle when the server has fired): then the exemption ends, for their vehicle too,
	 * and "Stupid Far" is checked. A death or a new dimension clears it (persistent data isn't carried through a respawn;
	 * the dimension is checked here).
	 */
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		// the client that moves a thrown winged player holds their speed (CatapultSpeedHold)
		if (event.getEntity().level().isClientSide)
			CatapultSpeedHold.tick(event.getEntity());
		if (!(event.getEntity() instanceof ServerPlayer player))
			return;
		CompoundTag data = player.getPersistentData();
		if (!data.contains(EXEMPT) && !data.contains(LAUNCH))
			return;
		long now = player.level().getGameTime();
		Entity vehicle = player.getRootVehicle();
		boolean grounded = player.onGround() || player.isInWater() || player.isInLava()
			|| vehicle != player && (vehicle.onGround() || vehicle.isInWater());
		CompoundTag launch = data.getCompound(LAUNCH);
		boolean tookOff = data.contains(LAUNCH) && launch.getBoolean("air");
		if (data.contains(LAUNCH) && !tookOff && !grounded) {
			launch.putBoolean("air", true);
			tookOff = true;
		}
		boolean landed = tookOff && grounded;
		boolean stale = data.contains(LAUNCH) && !tookOff && now - launch.getLong("at") > TAKE_OFF_WAIT;

		if (exempt(player) && !landed && player.connection != null) {
			ServerGamePacketListenerImplAccessor connection = (ServerGamePacketListenerImplAccessor) player.connection;
			connection.setAboveGroundTickCount(0);
			connection.setAboveGroundVehicleTickCount(0);
		}
		boolean exemptionOver = data.contains(EXEMPT) && data.getCompound(EXEMPT).getLong("until") <= now;
		if (landed || stale || exemptionOver || !data.contains(LAUNCH)) {
			data.remove(EXEMPT);
			if (vehicle != player)
				vehicle.getPersistentData().remove(EXEMPT);
		}
		if (!data.contains(LAUNCH))
			return;
		if (stale || !launch.getString("dim").equals(player.level().dimension().location().toString())) {
			data.remove(LAUNCH);
			return;
		}
		if (landed) {
			double dx = player.getX() - launch.getDouble("x"), dz = player.getZ() - launch.getDouble("z");
			if (dx * dx + dz * dz >= STUPID_FAR * STUPID_FAR)
				ModAdvancements.award(player, ModAdvancements.CATAPULT_STUPID_FAR);
			data.remove(LAUNCH);
		}
	}
}
