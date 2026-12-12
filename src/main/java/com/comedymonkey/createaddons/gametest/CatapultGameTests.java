package com.comedymonkey.createaddons.gametest;

import java.util.ArrayList;
import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.advancement.ModAdvancements;
import com.comedymonkey.createaddons.config.CMConfig;
import com.comedymonkey.createaddons.content.catapult.CatapultBaseBlockEntity;
import com.comedymonkey.createaddons.content.catapult.CatapultLaunches;
import com.comedymonkey.createaddons.content.catapult.CatapultPattern;
import com.comedymonkey.createaddons.content.catapult.LaunchTrackBlock;
import com.comedymonkey.createaddons.content.catapult.SpringCradleBlock;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModItems;
import com.simibubi.create.api.contraption.BlockMovementChecks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Spring Catapult in a world (player-catapult spec): it forms from its parts and unforms with room (D21, D22), winds
 * from a shaft at the side under stress only while winding (D23), throws mobs and boats but never items or TNT (D20),
 * at a speed set by the charge alone (D37), at the wings or ballistic angle (D34, D38), once a cooldown (D24); an empty
 * cradle keeps the charge; breaking it drops each part once (D22); contraptions may carry it, pistons can't (D29); the
 * shaft below aims it and a block stops the ramp (D15); "Stupid Far" on landing 3,000 blocks out (D32).
 */
@GameTestHolder(ComedyMonkeysCreateAddons.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CatapultGameTests {
	/** 24 x 12 x 24 of air on a floor. */
	private static final String COURSE = "battery_course";
	private static final BlockPos BASE = new BlockPos(6, 1, 12);

	private CatapultGameTests() {}

	public static void register(RegisterGameTestsEvent event) {
		event.register(CatapultGameTests.class);
	}

	/** The parts laid out (the 4 tracks running {@code towards} from the cradle), not yet formed. */
	private static void lay(GameTestHelper helper, BlockPos base, Direction towards) {
		helper.setBlock(base, ModBlocks.CATAPULT_BASE.get().defaultBlockState());
		helper.setBlock(base.above(), ModBlocks.SPRING_CRADLE.get().defaultBlockState().setValue(SpringCradleBlock.FACING, towards));
		for (int i = 1; i <= CatapultPattern.TRACKS; i++)
			helper.setBlock(base.above().relative(towards, i), ModBlocks.LAUNCH_TRACK.get().defaultBlockState().setValue(LaunchTrackBlock.FACING, towards));
	}

	/** A formed catapult aimed {@code towards}. */
	private static CatapultBaseBlockEntity build(GameTestHelper helper, BlockPos base, Direction towards) {
		lay(helper, base, towards);
		helper.assertTrue(CatapultPattern.tryForm(helper.getLevel(), helper.absolutePos(base)), "it should form");
		return helper.getBlockEntity(base);
	}

	private static Vec3 cradleTop(GameTestHelper helper, BlockPos base) {
		return helper.absoluteVec(Vec3.atBottomCenterOf(base.above(2)));
	}

	private static <T extends Entity> T place(GameTestHelper helper, EntityType<T> type, BlockPos base) {
		T entity = type.create(helper.getLevel());
		Vec3 at = cradleTop(helper, base);
		entity.moveTo(at.x, at.y, at.z, 0, 0);
		if (entity instanceof net.minecraft.world.entity.Mob mob)
			mob.setNoAi(true);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	private static void assertSpeed(GameTestHelper helper, Entity entity, double expected, String what) {
		double speed = entity.getDeltaMovement().length();
		helper.assertTrue(Math.abs(speed - expected) < 1e-3, what + " should leave at " + expected + " b/t, left at " + speed);
	}

	/** D21, D22: the 4th track forms it (tracks into the Base); the wrench unforms it back along its aim, only with room. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void formsAndUnformsWithRoom(GameTestHelper helper) {
		lay(helper, BASE, Direction.EAST);
		BlockPos last = BASE.above().relative(Direction.EAST, 4);
		helper.setBlock(last, Blocks.AIR);
		CatapultPattern.tryFormAround(helper.getLevel(), helper.absolutePos(BASE.above()));
		CatapultBaseBlockEntity be = helper.getBlockEntity(BASE);
		helper.assertFalse(be.formed(), "3 tracks shouldn't form it");
		helper.setBlock(last, ModBlocks.LAUNCH_TRACK.get().defaultBlockState().setValue(LaunchTrackBlock.FACING, Direction.EAST));
		CatapultPattern.tryFormAround(helper.getLevel(), helper.absolutePos(last));
		helper.assertTrue(be.formed(), "the 4th track should form it");
		for (int i = 1; i <= 4; i++)
			helper.assertBlockNotPresent(ModBlocks.LAUNCH_TRACK.get(), BASE.above().relative(Direction.EAST, i));
		helper.assertBlockProperty(BASE.above(), SpringCradleBlock.FORMED, true);
		helper.assertTrue(Direction.fromYRot(be.heading()) == Direction.EAST, "it should aim along its tracks, aims " + be.heading());

		// no room: a block where a track would go back
		helper.setBlock(BASE.above().relative(Direction.EAST, 2), Blocks.STONE);
		helper.assertFalse(CatapultPattern.unform(helper.getLevel(), helper.absolutePos(BASE)), "no room: it shouldn't unform");
		helper.assertTrue(be.formed(), "and should stay formed");
		helper.setBlock(BASE.above().relative(Direction.EAST, 2), Blocks.AIR);
		helper.assertTrue(CatapultPattern.unform(helper.getLevel(), helper.absolutePos(BASE)), "with room it should unform");
		for (int i = 1; i <= 4; i++)
			helper.assertBlockPresent(ModBlocks.LAUNCH_TRACK.get(), BASE.above().relative(Direction.EAST, i));
		helper.assertBlockProperty(BASE.above(), SpringCradleBlock.FORMED, false);
		helper.assertFalse(be.formed(), "the Base should know");
		helper.succeed();
	}

	/** D23: a shaft into the side winds it, 16 turns to full, under 4 SU/RPM while winding and none when full. */
	@GameTest(template = COURSE, timeoutTicks = 200)
	public static void windsFromASideShaft(GameTestHelper helper) {
		CatapultBaseBlockEntity be = build(helper, BASE, Direction.EAST);
		BlockState motor = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "creative_motor")).defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.EAST);
		helper.setBlock(BASE.west(), motor);
		if (helper.getBlockEntity(BASE.west()) instanceof com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity creative)
			creative.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE).setValue(256);
		double stressPerRpm = CMConfig.Server.get(CMConfig.SERVER.catapultStressPerRpm);
		long start = helper.getTick();
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(be.charge() > 0 && be.charge() < 1, "it should be winding, has " + be.charge());
			helper.assertTrue(Math.abs(be.calculateStressApplied() - stressPerRpm) < 1e-6, "winding, it should take " + stressPerRpm + " SU/RPM");
			helper.assertTrue(be.hasNetwork() && Math.abs(be.getOrCreateNetwork().calculateStress() - stressPerRpm * 256) < 1e-3,
				"and its network should be loaded with it, has " + (be.hasNetwork() ? be.getOrCreateNetwork().calculateStress() : -1));
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(be.charge() >= 1, "it should wind full, has " + be.charge());
			// 16 turns at 256 RPM: 75 ticks
			helper.assertTrue(helper.getTick() - start <= 90, "full in about 75 ticks, took " + (helper.getTick() - start));
			helper.assertTrue(be.calculateStressApplied() == 0, "full, it should take no stress");
			helper.assertTrue(be.getOrCreateNetwork().calculateStress() == 0, "full, its network should carry none of it");
		});
	}

	/** D20: it throws a mob, and never a dropped item or primed TNT. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void throwsMobsButNotItemsOrTnt(GameTestHelper helper) {
		CatapultBaseBlockEntity be = build(helper, BASE, Direction.EAST);
		be.setCharge(1);
		Zombie zombie = place(helper, EntityType.ZOMBIE, BASE);
		Vec3 at = cradleTop(helper, BASE);
		ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE), 0, 0, 0);
		helper.getLevel().addFreshEntity(item);
		PrimedTnt tnt = place(helper, EntityType.TNT, BASE);
		be.fireNow();
		assertSpeed(helper, zombie, CMConfig.Server.get(CMConfig.SERVER.catapultMaxLaunchSpeed), "the zombie");
		helper.assertTrue(item.getDeltaMovement().length() < 0.5, "an item should be left alone");
		helper.assertTrue(tnt.getDeltaMovement().length() < 0.5, "TNT should be left alone");
		helper.assertTrue(be.charge() == 0, "a shot empties the charge");
		item.discard();
		tnt.discard();
		zombie.discard();
		helper.succeed();
	}

	/** D37: one mob, two mobs, a boat: at the same charge all leave at the same speed, charge x the most. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void speedIsSetByChargeAlone(GameTestHelper helper) {
		double expected = 0.5 * CMConfig.Server.get(CMConfig.SERVER.catapultMaxLaunchSpeed);
		List<Entity> spawned = new ArrayList<>();
		BlockPos[] bases = {new BlockPos(4, 1, 4), new BlockPos(4, 1, 12), new BlockPos(4, 1, 20)};
		List<List<Entity>> loads = new ArrayList<>();
		for (BlockPos base : bases) {
			CatapultBaseBlockEntity be = build(helper, base, Direction.EAST);
			be.setCharge(0.5f);
			loads.add(new ArrayList<>());
		}
		loads.get(0).add(place(helper, EntityType.ZOMBIE, bases[0]));
		loads.get(1).add(place(helper, EntityType.ZOMBIE, bases[1]));
		loads.get(1).add(place(helper, EntityType.PIG, bases[1]));
		loads.get(2).add(place(helper, EntityType.BOAT, bases[2]));
		for (int i = 0; i < bases.length; i++) {
			((CatapultBaseBlockEntity) helper.getBlockEntity(bases[i])).fireNow();
			for (Entity e : loads.get(i)) {
				assertSpeed(helper, e, expected, e.getType().toShortString() + " on catapult " + i);
				spawned.add(e);
			}
		}
		spawned.forEach(Entity::discard);
		helper.succeed();
	}

	/** D34, D36, D38: flat for anything wingless, steep if any player going wears an elytra or a Clockwork Jetpack. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void picksTheAngleForWhatsInIt(GameTestHelper helper) {
		CatapultBaseBlockEntity be = build(helper, BASE, Direction.EAST);
		float wings = (float) CMConfig.Server.get(CMConfig.SERVER.catapultAngleWings), flat = (float) CMConfig.Server.get(CMConfig.SERVER.catapultAngleBallistic);
		ServerPlayer plain = player(helper, "catapult_plain"), elytra = player(helper, "catapult_elytra"), jetpack = player(helper, "catapult_jetpack");
		elytra.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		jetpack.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CLOCKWORK_JETPACK.get()));
		helper.assertTrue(be.pitchFor(List.of()) == flat, "empty: the ballistic angle");
		helper.assertTrue(be.pitchFor(List.of(plain)) == flat, "a wingless player: the ballistic angle");
		helper.assertTrue(be.pitchFor(List.of(elytra)) == wings, "an elytra: the wings angle");
		helper.assertTrue(be.pitchFor(List.of(jetpack)) == wings, "a Clockwork Jetpack: the wings angle");
		Zombie zombie = place(helper, EntityType.ZOMBIE, BASE);
		helper.assertTrue(be.pitchFor(List.of(zombie, elytra)) == wings, "a mob with a winged player: everyone at the wings angle");

		// and a shot goes at that angle along its heading: here a mob alone, flat, east
		be.setCharge(1);
		be.fireNow();
		Vec3 v = zombie.getDeltaMovement();
		double angle = Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
		helper.assertTrue(Math.abs(angle - flat) < 0.01, "it should leave at " + flat + " degrees, left at " + angle);
		helper.assertTrue(v.x > 0 && Math.abs(v.z) < 1e-6, "it should go east, went " + v);
		zombie.discard();
		helper.succeed();
	}

	/** D24: after a shot it won't fire again within the cooldown; a pulse with nothing in it keeps the charge. */
	@GameTest(template = COURSE, timeoutTicks = 60)
	public static void cooldownAndEmptyCradle(GameTestHelper helper) {
		CatapultBaseBlockEntity be = build(helper, BASE, Direction.EAST);
		be.setCharge(0.5f);
		be.fireNow();
		helper.assertTrue(be.charge() == 0.5f, "empty: the charge should be kept, has " + be.charge());
		helper.runAfterDelay(15, () -> {
			Zombie first = place(helper, EntityType.ZOMBIE, BASE);
			be.setCharge(1);
			be.fireNow();
			helper.assertTrue(first.getDeltaMovement().length() > 1, "the first shot should go");
			Zombie second = place(helper, EntityType.ZOMBIE, BASE);
			be.setCharge(1);
			be.fireNow();
			helper.assertTrue(second.getDeltaMovement().length() < 0.5, "within the cooldown nothing should go");
			helper.assertTrue(be.cooldown() > 0, "it should be cooling down");
			first.discard();
			second.discard();
			helper.succeed();
		});
	}

	/** D22: breaking a formed catapult by any part drops the Base, the Cradle and 4 Launch Track, each once. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void breakingDropsEachPartOnce(GameTestHelper helper) {
		BlockPos a = new BlockPos(4, 1, 6), b = new BlockPos(4, 1, 18);
		build(helper, a, Direction.EAST).setCharge(1);
		build(helper, b, Direction.EAST);
		helper.getLevel().destroyBlock(helper.absolutePos(a.above()), true); // the cradle
		helper.getLevel().destroyBlock(helper.absolutePos(b), true); // the Base
		for (BlockPos base : new BlockPos[] {a, b}) {
			AABB around = new AABB(helper.absolutePos(base)).inflate(3);
			helper.assertTrue(count(helper, around, ModItems.CATAPULT_BASE.get()) == 1, "one Base should drop at " + base);
			helper.assertTrue(count(helper, around, ModItems.SPRING_CRADLE.get()) == 1, "one Cradle should drop at " + base);
			helper.assertTrue(count(helper, around, ModItems.LAUNCH_TRACK.get()) == 4, "4 Launch Track should drop at " + base);
			helper.assertBlockNotPresent(ModBlocks.SPRING_CRADLE.get(), base.above());
			helper.assertBlockNotPresent(ModBlocks.CATAPULT_BASE.get(), base);
		}
		helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(30)).forEach(Entity::discard);
		helper.succeed();
	}

	private static int count(GameTestHelper helper, AABB box, Item item) {
		int n = 0;
		for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box))
			if (e.getItem().is(item))
				n += e.getItem().getCount();
		return n;
	}

	/** D29: Create contraptions may carry every part; pistons can't push any. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void contraptionsCarryItPistonsDont(GameTestHelper helper) {
		build(helper, BASE, Direction.EAST);
		helper.setBlock(new BlockPos(14, 1, 12), ModBlocks.LAUNCH_TRACK.get().defaultBlockState());
		for (BlockPos p : new BlockPos[] {BASE, BASE.above(), new BlockPos(14, 1, 12)}) {
			BlockState state = helper.getBlockState(p);
			helper.assertTrue(state.getPistonPushReaction() == PushReaction.BLOCK, state + " should block pistons");
			helper.assertTrue(BlockMovementChecks.isMovementAllowed(state, helper.getLevel(), helper.absolutePos(p)), state + " should go on a contraption");
		}
		helper.succeed();
	}

	/**
	 * D13, D15: the shaft below swings the ramp round, geared 16:1 so a Hand Crank (32 RPM) aims it slowly; with blocks
	 * in its way it can't.
	 */
	@GameTest(template = COURSE, timeoutTicks = 60)
	public static void theShaftBelowAimsItUntilABlockIsInTheWay(GameTestHelper helper) {
		BlockPos free = new BlockPos(6, 2, 6), boxed = new BlockPos(6, 2, 18), cranked = new BlockPos(18, 2, 6);
		CatapultBaseBlockEntity a = build(helper, free, Direction.EAST), b = build(helper, boxed, Direction.EAST),
			c = build(helper, cranked, Direction.WEST);
		// round the second: a ring of stone at radius 3, but for the line it's aimed along
		for (int dx = -3; dx <= 3; dx++)
			for (int dz = -3; dz <= 3; dz++)
				if (Math.max(Math.abs(dx), Math.abs(dz)) == 3 && !(dz == 0 && dx > 0))
					helper.setBlock(boxed.above().offset(dx, 0, dz), Blocks.STONE);
		float startA = a.heading(), startB = b.heading(), startC = c.heading();
		long start = helper.getTick();
		for (BlockPos base : new BlockPos[] {free, boxed, cranked}) {
			BlockState motor = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "creative_motor")).defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.UP);
			helper.setBlock(base.below(), motor);
			if (helper.getBlockEntity(base.below()) instanceof com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity creative)
				creative.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE)
					.setValue(base == cranked ? 32 : 256);
		}
		helper.runAfterDelay(40, () -> {
			float turnedA = Math.abs(net.minecraft.util.Mth.wrapDegrees(a.heading() - startA));
			float turnedB = Math.abs(net.minecraft.util.Mth.wrapDegrees(b.heading() - startB));
			float turnedC = Math.abs(net.minecraft.util.Mth.wrapDegrees(c.heading() - startC));
			long ticks = helper.getTick() - start;
			helper.assertTrue(turnedA > 45, "the free one should swing round at 256 RPM, turned " + turnedA);
			helper.assertTrue(turnedB < 25, "the boxed-in one should stop at the stone, turned " + turnedB);
			// 32 RPM is 0.6 degrees a tick: 12 a second
			helper.assertTrue(turnedC > 0 && turnedC <= 0.6f * ticks + 0.01f,
				"a crank's 32 RPM should turn it 0.6 degrees a tick at most, turned " + turnedC + " in " + ticks);
			helper.succeed();
		});
	}

	/** Sat on the shuttle's seat, a mob is held over the shuttle, then thrown off the seat, which goes. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void throwsWhatSitsOnTheSeat(GameTestHelper helper) {
		CatapultBaseBlockEntity be = build(helper, BASE, Direction.EAST);
		be.setCharge(1);
		Zombie zombie = place(helper, EntityType.ZOMBIE, BASE);
		BlockPos cradle = helper.absolutePos(BASE.above());
		com.comedymonkey.createaddons.content.catapult.CatapultSeatEntity.sit(helper.getLevel(), cradle, zombie);
		helper.assertTrue(zombie.getVehicle() instanceof com.comedymonkey.createaddons.content.catapult.CatapultSeatEntity, "it should sit on the seat");
		helper.runAfterDelay(2, () -> {
			Vec3 top = Vec3.atBottomCenterOf(cradle).add(be.shuttleTop());
			helper.assertTrue(Math.hypot(zombie.getX() - top.x, zombie.getZ() - top.z) < 0.05 && zombie.getY() < top.y && zombie.getY() > top.y - 1,
				"it should sit over the shuttle at " + top + ", sits at " + zombie.position());
			Entity seat = zombie.getVehicle();
			helper.assertTrue(be.payload().contains(zombie), "what sits on the seat goes");
			be.fireNow();
			helper.assertFalse(zombie.isPassenger(), "it should be off the seat");
			assertSpeed(helper, zombie, CMConfig.Server.get(CMConfig.SERVER.catapultMaxLaunchSpeed), "the seated zombie");
			helper.assertTrue(seat.isRemoved(), "and the seat should go");
			zombie.discard();
			helper.succeed();
		});
	}

	/** A boat clicked onto the cradle sits on its seat facing down the ramp, and goes flat even with a winged player in it. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void aBoatOnTheSeatGoesFlat(GameTestHelper helper) {
		CatapultBaseBlockEntity be = build(helper, BASE, Direction.EAST);
		be.setCharge(1);
		BlockPos cradle = helper.absolutePos(BASE.above());
		Boat boat = com.comedymonkey.createaddons.content.catapult.CatapultSeatEntity.putBoat(helper.getLevel(), cradle,
			new ItemStack(Items.SPRUCE_BOAT), null, be.heading());
		helper.assertTrue(boat.getVehicle() instanceof com.comedymonkey.createaddons.content.catapult.CatapultSeatEntity, "the boat should be on the seat");
		helper.assertTrue(boat.getVariant() == Boat.Type.SPRUCE, "a spruce boat from a spruce boat item, got " + boat.getVariant());
		helper.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(boat.getYRot() - be.heading())) < 0.01, "facing down the ramp");
		ServerPlayer winged = player(helper, "catapult_boat_elytra");
		winged.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		winged.startRiding(boat, true);
		float flat = (float) CMConfig.Server.get(CMConfig.SERVER.catapultAngleBallistic);
		helper.assertTrue(be.payload().contains(boat), "the boat on the seat goes");
		helper.assertTrue(be.pitchFor(be.payload()) == flat, "a winged player in a boat: still the ballistic angle");
		be.fireNow();
		Vec3 v = boat.getDeltaMovement();
		double angle = Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
		helper.assertFalse(boat.isPassenger(), "the boat should be off the seat");
		helper.assertTrue(Math.abs(angle - flat) < 0.01 && v.x > 0, "the boat should go east at " + flat + " degrees, went " + v);
		winged.stopRiding();
		boat.discard();
		helper.succeed();
	}

	/** D40: a thrown winged player keeps the throw's level speed in the air until they open their wings, a second at most. */
	@GameTest(template = COURSE, timeoutTicks = 60)
	public static void aWingedThrowKeepsItsSpeedTillTheWingsOpen(GameTestHelper helper) {
		Vec3 velocity = new Vec3(0.8, 0, 0);
		Zombie held = place(helper, EntityType.ZOMBIE, BASE), plain = place(helper, EntityType.ZOMBIE, BASE);
		Vec3 a = helper.absoluteVec(new Vec3(2.5, 10, 4.5)), b = helper.absoluteVec(new Vec3(2.5, 10, 8.5));
		held.moveTo(a.x, a.y, a.z, 0, 0);
		plain.moveTo(b.x, b.y, b.z, 0, 0);
		// with AI, so they move under physics (a NoAI mob doesn't), and no gravity, so they stay in the air
		held.setNoAi(false);
		plain.setNoAi(false);
		held.setNoGravity(true);
		plain.setNoGravity(true);
		held.setDeltaMovement(velocity);
		plain.setDeltaMovement(velocity);
		com.comedymonkey.createaddons.content.catapult.CatapultSpeedHold.hold(held, velocity);
		int start = held.tickCount;
		helper.onEachTick(() -> com.comedymonkey.createaddons.content.catapult.CatapultSpeedHold.tick(held));
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(held.getDeltaMovement().horizontalDistance() > 0.7, "held, it should keep its speed (read after this tick's drag, before the hold puts it back: 0.8 x 0.91), has " + held.getDeltaMovement());
			helper.assertTrue(plain.getDeltaMovement().horizontalDistance() < 0.4, "air drag should slow one not held, has " + plain.getDeltaMovement());
		});
		helper.runAfterDelay(35, () -> {
			helper.assertTrue(held.tickCount - start > com.comedymonkey.createaddons.content.catapult.CatapultSpeedHold.HOLD_TICKS, "past the hold");
			helper.assertTrue(held.getDeltaMovement().horizontalDistance() < 0.4, "after a second it should slow as usual, has " + held.getDeltaMovement());
			held.discard();
			plain.discard();
			helper.succeed();
		});
	}

	/** The rails stop what walks into them, though they're drawn, not blocks; what was just thrown passes on its way up. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void theRailsStopWhatWalksIntoThem(GameTestHelper helper) {
		build(helper, BASE, Direction.EAST);
		// two blocks out along the rails (east), a block and a half to the south, at the rails' height
		Vec3 at = helper.absoluteVec(new Vec3(BASE.getX() + 2.5, BASE.getY() + 2.0, BASE.getZ() + 2.0));
		Zombie walker = place(helper, EntityType.ZOMBIE, BASE), thrown = place(helper, EntityType.ZOMBIE, BASE);
		walker.moveTo(at.x, at.y, at.z, 0, 0);
		thrown.moveTo(at.x + 1, at.y, at.z, 0, 0);
		com.comedymonkey.createaddons.content.catapult.CatapultRamps.thrown(thrown);
		walker.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0, -2));
		// on its way up, as a throw is (falling back, it would land on the rails)
		thrown.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, 0.05, -2));
		double rails = helper.absoluteVec(Vec3.atCenterOf(BASE)).z + 5 / 16.0;
		helper.assertTrue(walker.getZ() > rails + 0.29, "the rails should stop it at their side (z " + (rails + 0.3) + "), it got to " + walker.getZ());
		helper.assertTrue(thrown.getZ() < at.z - 1.9, "something just thrown should pass, it got to " + thrown.getZ());
		walker.discard();
		thrown.discard();
		helper.succeed();
	}

	/** D32: landed 3,000 blocks out in the same dimension earns "Stupid Far"; short of it, or elsewhere, doesn't. */
	@GameTest(template = COURSE, timeoutTicks = 40)
	public static void stupidFarOnLandingFarAway(GameTestHelper helper) {
		List<String> awards = new ArrayList<>();
		ModAdvancements.Award listener = (player, action, value) -> {
			if (ModAdvancements.CATAPULT_STUPID_FAR.equals(action))
				awards.add(player.toString());
		};
		ModAdvancements.TEST_AWARDS.add(listener);
		try {
			ServerPlayer far = player(helper, "catapult_far"), near = player(helper, "catapult_near"), away = player(helper, "catapult_away");
			launched(far, far.getX() - 3001, far.level().dimension().location().toString());
			launched(near, near.getX() - 100, near.level().dimension().location().toString());
			launched(away, away.getX() - 5000, "minecraft:the_nether");
			for (ServerPlayer p : List.of(far, near, away)) {
				p.setOnGround(true);
				CatapultLaunches.onPlayerTick(new PlayerTickEvent.Post(p));
			}
			helper.assertTrue(awards.size() == 1 && awards.get(0).equals(far.getUUID().toString()), "only the far one should earn it, got " + awards);
			for (ServerPlayer p : List.of(far, near, away))
				helper.assertFalse(p.getPersistentData().contains(ComedyMonkeysCreateAddons.MOD_ID + ":catapult_launch"), "landing clears the record");
		} finally {
			ModAdvancements.TEST_AWARDS.remove(listener);
		}
		helper.succeed();
	}

	/** A signal already on when it forms isn't a pulse: nothing in the cradle is thrown until the next one. */
	@GameTest(template = COURSE, timeoutTicks = 30)
	public static void formingByALitLeverDoesntFire(GameTestHelper helper) {
		lay(helper, BASE, Direction.EAST);
		helper.setBlock(BASE.west(), Blocks.REDSTONE_BLOCK);
		CatapultBaseBlockEntity be = helper.getBlockEntity(BASE);
		be.setCharge(1);
		helper.assertTrue(CatapultPattern.tryForm(helper.getLevel(), helper.absolutePos(BASE)), "it should form");
		Zombie zombie = place(helper, EntityType.ZOMBIE, BASE);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(zombie.getDeltaMovement().horizontalDistance() < 0.5, "forming by a lit signal shouldn't throw it");
			helper.assertTrue(be.charge() == 1, "and should keep the charge");
			zombie.discard();
			helper.succeed();
		});
	}

	/** A slow connection can leave a thrown player on the cradle for a moment: that isn't landing. */
	@GameTest(template = COURSE, timeoutTicks = 20)
	public static void standingOnTheCradleIsntLanding(GameTestHelper helper) {
		ServerPlayer player = player(helper, "catapult_slow");
		CompoundTag launch = new CompoundTag();
		launch.putDouble("x", player.getX() - 5000);
		launch.putDouble("z", player.getZ());
		launch.putString("dim", player.level().dimension().location().toString());
		launch.putLong("at", player.level().getGameTime());
		launch.putBoolean("air", false);
		player.getPersistentData().put(CatapultLaunches.LAUNCH, launch);
		player.setOnGround(true);
		CatapultLaunches.onPlayerTick(new PlayerTickEvent.Post(player));
		helper.assertTrue(player.getPersistentData().contains(CatapultLaunches.LAUNCH), "still on the cradle: the throw isn't over");
		player.setOnGround(false);
		CatapultLaunches.onPlayerTick(new PlayerTickEvent.Post(player));
		helper.assertTrue(player.getPersistentData().getCompound(CatapultLaunches.LAUNCH).getBoolean("air"), "off the ground: it took off");
		player.getPersistentData().remove(CatapultLaunches.LAUNCH);
		helper.succeed();
	}

	private static void launched(ServerPlayer player, double fromX, String dimension) {
		CompoundTag launch = new CompoundTag();
		launch.putDouble("x", fromX);
		launch.putDouble("z", player.getZ());
		launch.putString("dim", dimension);
		launch.putLong("at", player.level().getGameTime() - 50);
		launch.putBoolean("air", true);
		player.getPersistentData().put(ComedyMonkeysCreateAddons.MOD_ID + ":catapult_launch", launch);
	}

	private static ServerPlayer player(GameTestHelper helper, String name) {
		ServerPlayer player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
			new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name));
		Vec3 at = helper.absoluteVec(new Vec3(20.5, 1, 20.5));
		player.moveTo(at.x, at.y, at.z, 0, 0);
		player.setGameMode(GameType.SURVIVAL);
		for (EquipmentSlot slot : EquipmentSlot.values())
			player.setItemSlot(slot, ItemStack.EMPTY);
		return player;
	}
}
