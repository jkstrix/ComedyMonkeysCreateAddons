package com.comedymonkey.createaddons.content.catapult;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.config.CMConfig;
import com.comedymonkey.createaddons.content.jetpack.Jetpacks;
import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.comedymonkey.createaddons.registry.ModSounds;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Spring Catapult's one block entity, on its Catapult Base (player-catapult spec D21, D23-D27, D34-D38). It holds
 * the formed tracks, the spring's charge, the ramp's heading and pitch and the cooldown, and fires what stands in the
 * Spring Cradle above it.
 * <p>
 * Two inputs on one block: the charging shaft joins its network on any side (the Base is a gearbox-like kinetic block),
 * while the aiming shaft below is only read, never joined, so aiming costs no stress and a block can't sit in two networks.
 */
public class CatapultBaseBlockEntity extends KineticBlockEntity {
	/** Ramp radius for the sweep check, in blocks from the cradle's centre, and how high above the cradle it can reach. */
	static final double SWEEP_RADIUS = 5;
	static final int SWEEP_HEIGHT = 4;
	/** Turns of the aiming shaft for one turn of the ramp: geared right down, so a Hand Crank aims it finely (12 degrees a second). */
	static final float AIM_GEARING = 16;
	/** Degrees a tick per RPM of the aiming shaft. */
	static final float AIM_PER_RPM = 0.3f / AIM_GEARING;
	/**
	 * The ramp's shape, in pixels of the turret's model, measured from the boom's hinge (14 px up, over the cradle's
	 * centre): the shuttle's top is 6 px over the boom's line and its middle 7 px out along it, drawn back 5.7 px at full
	 * charge; the rails run from the cradle to the buffers 65 px out, 10 px wide, from 3.5 px under the line to 6.5 over.
	 */
	static final float BOOM_Y = 14, SHUTTLE_TOP = 6, SHUTTLE_ALONG = 7, SHUTTLE_BACK = 5.7f;
	static final float RAMP_FROM = 4, RAMP_TO = 65, RAMP_UNDER = -3.5f, RAMP_OVER = 6.5f, RAMP_HALF_WIDTH = 5, RAMP_STEP = 4;
	/** How often (ticks) the cradle is looked into for wings while nothing fires. */
	static final int WING_CHECK_EVERY = 4;
	/** When the shuttle starts rolling back down the boom after a shot (the fire clip, 0.5 s). */
	static final int SHUTTLE_RETURN_DELAY = 10;
	/** A launched player stays exempt from the server's speed checks this long at most (or until they land). */
	static final int EXEMPT_TICKS = 20 * 60;

	private boolean formed;
	/** Launch Track held while formed (4); dropped once when it breaks. */
	private int tracks;
	/** 0..1; launch speed is this times {@code max_launch_speed} and nothing else (D37). */
	private float charge;
	/** Turns wound since the last ratchet click, for one click every quarter-turn (D31). */
	private double clickTurns;
	private long lastClickTick;
	/** Where the ramp points, Minecraft yaw in degrees (0 south, 90 west). */
	private float heading;
	/** The angle it's tilting to: the wings angle or the ballistic one (D34). */
	private float targetPitch = Float.NaN;
	private int cooldown;
	private boolean powered, pendingFire;
	private int shuttleReturnIn;
	private boolean wasCharging;
	private int lastComparator = -1;
	private float lastSentHeading;
	private long lastSentTick;
	/** The ramp's collision boxes, for the heading and angle they were worked out for (CatapultRamps). */
	private List<AABB> rampBoxes = List.of();
	private AABB rampBounds = new AABB(0, 0, 0, 0, 0, 0);
	private float rampHeading = Float.NaN, rampPitch = Float.NaN;
	private boolean rampTracked;

	/** Client: the eased pitch and its speed, last frame's heading and pitch, and when it last fired (game ticks). */
	private float pitch = Float.NaN, pitchVelocity, prevPitch, prevHeading;
	/** Ticks this block entity has ticked here, the clock its release is timed by (game time stands still in Ponder). */
	private long ticks;
	private long firedAt = Long.MIN_VALUE / 2;
	private float firedCharge;

	public CatapultBaseBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CATAPULT_BASE.get(), pos, state);
	}

	// ---- config

	static double maxLaunchSpeed() {
		return CMConfig.Server.get(CMConfig.SERVER.catapultMaxLaunchSpeed);
	}

	static double turnsPerCharge() {
		return Math.max(0.25, CMConfig.Server.get(CMConfig.SERVER.catapultTurnsPerCharge));
	}

	static float wingsAngle() {
		return (float) CMConfig.Server.get(CMConfig.SERVER.catapultAngleWings);
	}

	static float ballisticAngle() {
		return (float) CMConfig.Server.get(CMConfig.SERVER.catapultAngleBallistic);
	}

	// ---- state

	public boolean formed() {
		return formed;
	}

	public float charge() {
		return charge;
	}

	public float heading() {
		return heading;
	}

	public float targetPitch() {
		return Float.isNaN(targetPitch) ? ballisticAngle() : targetPitch;
	}

	public BlockPos cradle() {
		return worldPosition.above();
	}

	/** Launch speed now, blocks a tick (D37: charge times the most, and nothing else). */
	public double launchSpeed() {
		return charge * maxLaunchSpeed();
	}

	/** The angle it's shown at: eased on the client, the one it's tilting to on the server. */
	private float shownPitch() {
		return level != null && level.isClientSide && !Float.isNaN(pitch) ? pitch : targetPitch();
	}

	/**
	 * Where the top of the shuttle is (the seat), from the cradle block's centre at its foot: out along the heading
	 * and up, the boom tilted to its angle and the shuttle drawn back by the charge.
	 */
	public Vec3 shuttleTop() {
		double p = Math.toRadians(shownPitch()), h = Math.toRadians(heading);
		double along = SHUTTLE_ALONG - SHUTTLE_BACK * charge;
		double out = (along * Math.cos(p) - SHUTTLE_TOP * Math.sin(p)) / 16;
		double up = (BOOM_Y + SHUTTLE_TOP * Math.cos(p) + along * Math.sin(p)) / 16;
		return new Vec3(-Math.sin(h) * out, up, Math.cos(h) * out);
	}

	/**
	 * The rails' collision while formed: short boxes stepping out along the ramp at its heading and the angle it's
	 * tilting to (the same on both sides), so they stop what walks into them and can be walked up like stairs.
	 */
	public List<AABB> rampBoxes() {
		float p = targetPitch();
		if (p == rampPitch && heading == rampHeading)
			return rampBoxes;
		rampPitch = p;
		rampHeading = heading;
		double sp = Math.sin(Math.toRadians(p)), cp = Math.cos(Math.toRadians(p));
		double sh = Math.sin(Math.toRadians(heading)), ch = Math.cos(Math.toRadians(heading));
		BlockPos c = cradle();
		double cx = c.getX() + 0.5, cy = c.getY(), cz = c.getZ() + 0.5;
		List<AABB> boxes = new ArrayList<>();
		AABB bounds = null;
		for (float t0 = RAMP_FROM; t0 < RAMP_TO; t0 += RAMP_STEP) {
			float t1 = Math.min(RAMP_TO, t0 + RAMP_STEP);
			double fMin = Double.MAX_VALUE, fMax = -Double.MAX_VALUE, uMin = Double.MAX_VALUE, uMax = -Double.MAX_VALUE;
			for (float t : new float[] {t0, t1})
				for (float v : new float[] {RAMP_UNDER, RAMP_OVER}) {
					double f = t * cp - v * sp, u = BOOM_Y + t * sp + v * cp;
					fMin = Math.min(fMin, f);
					fMax = Math.max(fMax, f);
					uMin = Math.min(uMin, u);
					uMax = Math.max(uMax, u);
				}
			double xMin = Double.MAX_VALUE, xMax = -Double.MAX_VALUE, zMin = Double.MAX_VALUE, zMax = -Double.MAX_VALUE;
			for (double f : new double[] {fMin, fMax})
				for (double s : new double[] {-RAMP_HALF_WIDTH, RAMP_HALF_WIDTH}) {
					// forward is (-sin h, cos h), sideways (cos h, sin h)
					double x = -sh * f + ch * s, z = ch * f + sh * s;
					xMin = Math.min(xMin, x);
					xMax = Math.max(xMax, x);
					zMin = Math.min(zMin, z);
					zMax = Math.max(zMax, z);
				}
			AABB box = new AABB(cx + xMin / 16, cy + uMin / 16, cz + zMin / 16, cx + xMax / 16, cy + uMax / 16, cz + zMax / 16);
			boxes.add(box);
			bounds = bounds == null ? box : bounds.minmax(box);
		}
		rampBoxes = boxes;
		rampBounds = bounds;
		return boxes;
	}

	/** Around all of {@link #rampBoxes()}. */
	public AABB rampBounds() {
		rampBoxes();
		return rampBounds;
	}

	private void trackRamp() {
		boolean track = formed && !isRemoved();
		if (track != rampTracked) {
			rampTracked = track;
			CatapultRamps.track(this, track);
		}
	}

	/** Broken or unloaded: its ramp stops anything no more. */
	@Override
	public void invalidate() {
		super.invalidate();
		rampTracked = false;
		CatapultRamps.track(this, false);
	}

	public int comparatorLevel() {
		return charge <= 0 ? 0 : Math.min(15, 1 + (int) Math.floor(charge * 14.0));
	}

	/** Game tests and Ponder. */
	public void setCharge(float charge) {
		this.charge = Mth.clamp(charge, 0, 1);
		reportStress();
		setChanged();
		sendData();
	}

	/** Game tests and Ponder. */
	public void setHeading(float heading) {
		this.heading = prevHeading = Mth.wrapDegrees(heading);
		setChanged();
		sendData();
	}

	/** Ponder: formed, aimed {@code towards}, with nothing sent anywhere. */
	public void showFormed(Direction towards) {
		formed = true;
		tracks = CatapultPattern.TRACKS;
		heading = prevHeading = towards.toYRot();
	}

	/** Ponder: aim it at {@code heading} at once. */
	public void showHeading(float heading) {
		this.heading = prevHeading = Mth.wrapDegrees(heading);
	}

	/** Ponder: show this much charge (the spring and shuttle follow it). */
	public void showCharge(float charge) {
		this.charge = Mth.clamp(charge, 0, 1);
	}

	/** Ponder: tilt to {@code degrees}, easing there as in play. */
	public void showTargetPitch(float degrees) {
		targetPitch = degrees;
	}

	/** Ponder: tilt it to {@code degrees} at once. */
	public void showPitch(float degrees) {
		targetPitch = pitch = prevPitch = degrees;
		pitchVelocity = 0;
	}

	// ---- forming

	/** The pattern was found complete: the tracks are already gone into this block (CatapultPattern). */
	void form(Direction towards) {
		formed = true;
		tracks = CatapultPattern.TRACKS;
		heading = prevHeading = towards.toYRot();
		targetPitch = ballisticAngle();
		cooldown = 0;
		// a signal already on when it forms (the cradle changing set it off) isn't a pulse
		powered = level != null && (level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(cradle()));
		pendingFire = false;
		trackRamp();
		reportStress();
		setChanged();
		sendData();
	}

	/** Back into blocks, or broken: it's no longer formed and holds no tracks. */
	void unform() {
		formed = false;
		tracks = 0;
		trackRamp();
		reportStress();
		setChanged();
		sendData();
	}

	int tracks() {
		return tracks;
	}

	// ---- kinetics: the charging shaft

	/** Winding: formed, not full, so it loads its shaft (D23); full or not built, it takes nothing. */
	private boolean charging() {
		return formed && charge < 1;
	}

	@Override
	public float calculateStressApplied() {
		float impact = charging() ? (float) CMConfig.Server.get(CMConfig.SERVER.catapultStressPerRpm) : 0;
		lastStressApplied = impact;
		return impact;
	}

	private void reportStress() {
		wasCharging = charging();
		if (level != null && !level.isClientSide && hasNetwork())
			getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
	}

	// ---- kinetics: the aiming shaft, read from below without joining it

	/** The speed of a shaft (or any kinetic block with a shaft up) under the Base; 0 if none. */
	public float aimSpeed() {
		if (level == null)
			return 0;
		BlockPos below = worldPosition.below();
		BlockState state = level.getBlockState(below);
		if (state.getBlock() instanceof IRotate rotate && rotate.hasShaftTowards(level, below, state, Direction.UP)
			&& level.getBlockEntity(below) instanceof KineticBlockEntity kinetic)
			return kinetic.getSpeed();
		return 0;
	}

	// ---- ticking

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		ticks++;
		prevHeading = heading;
		prevPitch = pitch;
		trackRamp();
		if (formed)
			aim();
		if (level.isClientSide) {
			easePitch();
			return;
		}
		if (charging() != wasCharging)
			reportStress();
		if (formed)
			wind();
		if (cooldown > 0)
			cooldown--;
		if (shuttleReturnIn > 0 && --shuttleReturnIn == 0)
			sound("shuttle_return", 0.8f, 1);
		if (formed && (pendingFire || level.getGameTime() % WING_CHECK_EVERY == 0))
			setTargetPitch(pitchFor(payload()));
		if (pendingFire) {
			pendingFire = false;
			fire();
		}
		int comparator = comparatorLevel();
		if (comparator != lastComparator) {
			lastComparator = comparator;
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
			level.updateNeighbourForOutputSignal(cradle(), level.getBlockState(cradle()).getBlock());
		}
		// the heading: at once when it stops turning, else twice a second while it turns (both sides turn it alike)
		if (heading != lastSentHeading && (aimSpeed() == 0 || level.getGameTime() - lastSentTick >= 10)) {
			lastSentHeading = heading;
			lastSentTick = level.getGameTime();
			sendData();
		}
	}

	/** D9, D23: the spring takes {@code turns_per_charge} turns of the charging shaft to fill, faster with RPM. */
	private void wind() {
		float speed = Math.abs(getSpeed());
		if (charge >= 1 || speed == 0 || isOverStressed())
			return;
		double turns = speed / 1200.0; // RPM to turns a tick
		float was = charge;
		charge = (float) Math.min(1, charge + turns / turnsPerCharge());
		clickTurns += turns;
		if (clickTurns >= 0.25) {
			clickTurns %= 0.25;
			// one click every quarter-turn, at most one every other tick at high speed (D31)
			if (level.getGameTime() - lastClickTick >= 2) {
				lastClickTick = level.getGameTime();
				sound("charge_click", 0.7f, 0.95f + 0.1f * level.random.nextFloat());
			}
		}
		if (was < 1 && charge >= 1) {
			sound("charge_full", 0.9f, 1);
			reportStress();
		}
		setChanged();
		if (Math.floor(was * 100) != Math.floor(charge * 100) || charge >= 1)
			sendData();
	}

	/** D13, D15: turned like a Turntable by the shaft below, stopped where the ramp would hit a block. */
	private void aim() {
		float speed = aimSpeed();
		if (speed == 0)
			return;
		float turn = -speed * AIM_PER_RPM;
		float done = 0, step = Math.signum(turn) * Math.min(2, Math.abs(turn));
		LongOpenHashSet checked = new LongOpenHashSet();
		while (Math.abs(done) < Math.abs(turn)) {
			float next = Math.abs(turn - done) < Math.abs(step) ? turn : done + step;
			if (!CatapultPattern.sweepClear(level, cradle(), heading + next, checked))
				break;
			done = next;
		}
		if (done != 0) {
			heading = Mth.wrapDegrees(heading + done);
			if (!level.isClientSide)
				setChanged();
		}
		// the client turns it the same way; prevHeading is kept unwrapped-relative for smooth interpolation
		prevHeading = heading - done;
	}

	/** Client: the ramp eases up or down to its angle in about half a second, overshooting a little (D36). */
	private void easePitch() {
		float target = targetPitch();
		if (Float.isNaN(pitch)) {
			pitch = prevPitch = target;
			return;
		}
		pitchVelocity = pitchVelocity * 0.55f + (target - pitch) * 0.16f;
		pitch += pitchVelocity;
		if (Math.abs(target - pitch) < 0.01f && Math.abs(pitchVelocity) < 0.01f) {
			pitch = target;
			pitchVelocity = 0;
		}
	}

	private void setTargetPitch(float target) {
		float was = targetPitch();
		if (target == targetPitch)
			return;
		targetPitch = target;
		if (target > was)
			sound("tilt_up", 0.6f, 1);
		else if (target < was)
			sound("tilt_down", 0.6f, 1);
		setChanged();
		sendData();
	}

	// ---- firing

	/** A redstone signal on the Base or the Cradle: a rising edge fires it on the next tick (D16). */
	void checkRedstone() {
		if (level == null || level.isClientSide)
			return;
		boolean now = level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(cradle());
		if (now && !powered && formed)
			pendingFire = true;
		powered = now;
		setChanged();
	}

	/**
	 * What it would throw now: every living entity and boat in the space above the cradle (1 x 2), each taken as the
	 * root of what it rides, so a boat goes with its riders and a rider with its mount (D16, D20, D25). Without
	 * {@code throw_mobs}, only players and whatever carries one.
	 */
	public List<Entity> payload() {
		BlockPos c = cradle();
		AABB space = new AABB(c.getX(), c.getY() + 0.5, c.getZ(), c.getX() + 1, c.getY() + 3, c.getZ() + 1);
		boolean mobs = CMConfig.Server.get(CMConfig.SERVER.catapultThrowMobs);
		Set<Entity> roots = new LinkedHashSet<>();
		// whoever sits on the shuttle's seat, or the boat on it (each taken off the seat to go)
		for (CatapultSeatEntity seat : CatapultSeatEntity.all(level, c))
			for (Entity rider : seat.getPassengers())
				consider(rider, mobs, roots);
		for (Entity entity : level.getEntities((Entity) null, space.inflate(1), e -> true)) {
			Vec3 at = entity.position();
			if (at.x < c.getX() || at.x >= c.getX() + 1 || at.z < c.getZ() || at.z >= c.getZ() + 1 || at.y < space.minY || at.y >= space.maxY)
				continue;
			Entity root = entity.getRootVehicle();
			if (root instanceof CatapultSeatEntity)
				continue; // taken above
			consider(root, mobs, roots);
		}
		return new ArrayList<>(roots);
	}

	private static void consider(Entity root, boolean mobs, Set<Entity> roots) {
		if (!(root instanceof LivingEntity || root instanceof Boat) || root.isSpectator() || !root.isAlive())
			return;
		if (!mobs && !carriesPlayer(root))
			return;
		roots.add(root);
	}

	private static boolean carriesPlayer(Entity root) {
		if (root instanceof Player)
			return true;
		for (Entity passenger : root.getIndirectPassengers())
			if (passenger instanceof Player)
				return true;
		return false;
	}

	/**
	 * D34, D38: the wings angle if any player going wears something they can glide with, else the ballistic one. A boat
	 * and what's in it always go at the ballistic angle, wings or not, so a winged player in a boat doesn't count.
	 */
	public float pitchFor(List<Entity> payload) {
		for (Entity root : payload) {
			if (root instanceof Boat)
				continue;
			if (root instanceof Player player && winged(player))
				return wingsAngle();
			for (Entity passenger : root.getIndirectPassengers())
				if (passenger instanceof Player player && winged(player))
					return wingsAngle();
		}
		return ballisticAngle();
	}

	/** The angle one part of a shot goes at: a boat always flat, anything else at the shot's angle. */
	public float pitchFor(Entity root, float shot) {
		return root instanceof Boat ? ballisticAngle() : shot;
	}

	/** Could start an elytra glide now: a glider in the chest slot, or a Clockwork Jetpack worn anywhere. */
	public static boolean winged(Player player) {
		return player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player) || !Jetpacks.worn(player).isEmpty();
	}

	/** Game tests: fire as a rising edge would. */
	public void fireNow() {
		fire();
	}

	public int cooldown() {
		return cooldown;
	}

	private void fire() {
		if (!formed || cooldown > 0)
			return;
		List<Entity> payload = payload();
		if (payload.isEmpty() || charge <= 0) {
			// nothing to throw, or no wind in the spring: a dull clunk and the charge is kept (D24)
			sound("empty_clunk", 0.8f, 1);
			cooldown = Math.max(cooldown, 10);
			return;
		}
		float pitchDeg = pitchFor(payload);
		setTargetPitch(pitchDeg);
		double speed = launchSpeed();
		double h = Math.toRadians(heading);
		// off the shuttle's top, a little over the rails so nothing catches on them
		BlockPos c = cradle();
		Vec3 top = shuttleTop();
		double x = c.getX() + 0.5 + top.x, y = c.getY() + top.y + 0.1, z = c.getZ() + 0.5 + top.z;
		// what sits on the seat gets off it first; its riders' clients hear so before the throw reaches them
		Set<CatapultSeatEntity> seats = new LinkedHashSet<>();
		for (Entity root : payload)
			if (root.getVehicle() instanceof CatapultSeatEntity seat) {
				root.stopRiding();
				seats.add(seat);
			}
		if (level instanceof ServerLevel server)
			for (CatapultSeatEntity seat : seats)
				server.getChunkSource().broadcast(seat, new ClientboundSetPassengersPacket(seat));
		for (Entity root : payload) {
			double p = Math.toRadians(pitchFor(root, pitchDeg));
			Vec3 velocity = new Vec3(-Math.sin(h) * Math.cos(p), Math.sin(p), Math.cos(h) * Math.cos(p)).scale(speed);
			CatapultLaunches.launch(root, x, y, z, velocity, worldPosition, root instanceof Player player && winged(player));
		}
		seats.forEach(Entity::discard);
		int firedPercent = Math.round(charge * 100);
		charge = 0;
		clickTurns = 0;
		cooldown = CMConfig.Server.get(CMConfig.SERVER.catapultCooldownTicks);
		shuttleReturnIn = SHUTTLE_RETURN_DELAY;
		reportStress();
		sound("fire", 1.2f, 1);
		level.blockEvent(worldPosition, getBlockState().getBlock(), CatapultBaseBlock.EVENT_FIRED, firedPercent);
		setChanged();
		sendData();
	}

	/** Client: the shot plays its animation from now. */
	@Override
	public boolean triggerEvent(int id, int param) {
		if (id == CatapultBaseBlock.EVENT_FIRED) {
			if (level != null && level.isClientSide)
				firedAt = ticks;
			firedCharge = Mth.clamp(param / 100f, 0, 1);
			return true;
		}
		return super.triggerEvent(id, param);
	}

	private void sound(String id, float volume, float pitch) {
		level.playSound(null, cradle(), ModSounds.catapult(id), SoundSource.BLOCKS, volume, pitch);
	}

	// ---- the renderer's view

	/** Heading between the last tick and this one, for the frame. */
	public float renderHeading(float partialTicks) {
		return prevHeading + (heading - prevHeading) * partialTicks;
	}

	public float renderPitch(float partialTicks) {
		float target = targetPitch();
		if (Float.isNaN(pitch) || Float.isNaN(prevPitch))
			return target;
		return prevPitch + (pitch - prevPitch) * partialTicks;
	}

	/** Seconds since it last fired, for the release animation; large if it hasn't. */
	public float secondsSinceFired(float partialTicks) {
		if (level == null)
			return 100;
		return Math.min(100, (ticks - firedAt + partialTicks) / 20f);
	}

	/** The charge the last shot had, for how hard its release plays. */
	public float firedCharge() {
		return firedCharge;
	}

	/** Ponder: play the release of a shot with this charge from now. */
	public void showFired(float charge) {
		firedAt = ticks;
		firedCharge = charge;
	}

	@Override
	protected AABB createRenderBoundingBox() {
		// the ramp swings 5 blocks round the cradle and tilts up to about 4 above it
		return new AABB(worldPosition).inflate(6, 0, 6).expandTowards(0, 7, 0);
	}

	// ---- goggles, saving

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID).add(Component.translatable("block.comedymonkeysaddons.spring_catapult").append(":"))
			.forGoggles(tooltip);
		if (!formed) {
			new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID).translate("gui.goggles.spring_catapult.unformed").style(ChatFormatting.GRAY)
				.forGoggles(tooltip, 1);
			super.addToGoggleTooltip(tooltip, isPlayerSneaking);
			return true;
		}
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID)
			.translate("gui.goggles.spring_catapult.charge", String.format(Locale.ROOT, "%d", Math.round(charge * 100)))
			.style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID)
			.translate("gui.goggles.spring_catapult.heading", String.format(Locale.ROOT, "%.0f", compassHeading()),
				Component.translatable("comedymonkeysaddons.gui.goggles.spring_catapult.dir." + Direction.fromYRot(heading).getSerializedName()))
			.style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID)
			.translate("gui.goggles.spring_catapult.angle", String.format(Locale.ROOT, "%.0f", targetPitch()))
			.style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID)
			.translate("gui.goggles.spring_catapult.speed", String.format(Locale.ROOT, "%.0f", launchSpeed() * 20))
			.style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	/** The heading as a compass bearing: 0 north, 90 east, as players read it off F3's "facing". */
	public float compassHeading() {
		return ((heading + 180) % 360 + 360) % 360;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("Formed", formed);
		tag.putInt("Tracks", tracks);
		tag.putFloat("Charge", charge);
		tag.putFloat("Heading", heading);
		tag.putFloat("TargetPitch", targetPitch());
		if (!clientPacket) {
			tag.putInt("Cooldown", cooldown);
			tag.putBoolean("Powered", powered);
			tag.putDouble("ClickTurns", clickTurns);
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		formed = tag.getBoolean("Formed");
		tracks = tag.getInt("Tracks");
		charge = Mth.clamp(tag.getFloat("Charge"), 0, 1);
		float newHeading = Mth.wrapDegrees(tag.getFloat("Heading"));
		if (clientPacket) {
			// the client turns it too: keep its own unless it has drifted
			float error = Mth.wrapDegrees(newHeading - heading);
			if (aimSpeed() == 0 || Math.abs(error) > 3 * Math.abs(aimSpeed()) * AIM_PER_RPM + 1)
				heading = prevHeading = newHeading; // stopped, or far out: where the server has it
			else
				heading = Mth.wrapDegrees(heading + error * 0.5f); // turning: halfway there each update
		} else
			heading = prevHeading = newHeading;
		targetPitch = tag.contains("TargetPitch") ? tag.getFloat("TargetPitch") : Float.NaN;
		if (!clientPacket) {
			cooldown = tag.getInt("Cooldown");
			powered = tag.getBoolean("Powered");
			clickTurns = tag.getDouble("ClickTurns");
		}
	}
}
