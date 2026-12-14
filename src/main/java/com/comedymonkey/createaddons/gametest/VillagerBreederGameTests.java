package com.comedymonkey.createaddons.gametest;

import java.util.List;
import java.util.UUID;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.config.CMConfig;
import com.comedymonkey.createaddons.content.pen.AnimalCapture;
import com.comedymonkey.createaddons.content.pen.AnimalPenBlockEntity;
import com.comedymonkey.createaddons.content.pen.BottledAnimalItem;
import com.comedymonkey.createaddons.content.breeder.BreederFood;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederBlock;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederBlockEntity;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederMenu;
import com.comedymonkey.createaddons.content.breeder.VillagerItem;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModDataComponents;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Villager Breeder's rules (design/specs/villager-breeder.md, Technical Notes' test list) on the Trade Bot's empty
 * course (run with ./gradlew runGameTestServer). Daytime tests set the clock to 1,000 as the Trade Bot's do; the ones
 * that need night each run in a batch of their own and put the morning back when they finish.
 */
@GameTestHolder(ComedyMonkeysCreateAddons.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillagerBreederGameTests {
	private static final String COURSE = "trade_bot_course";
	private static final int DAY = 1000, NIGHT = 13000;
	/** Spin-up, then the 275-tick courtship, with room to spare. */
	private static final int BIRTH_TIMEOUT = 420;

	private VillagerBreederGameTests() {}

	public static void register(RegisterGameTestsEvent event) {
		event.register(VillagerBreederGameTests.class);
	}

	// ---------------------------------------------------------------- breeding

	/**
	 * A birth eats exactly 24 food points, bread first and then potatoes to make up the rest (D9), and the baby takes
	 * one of its parents' types (D26). Afterwards both parents wait the vanilla 6,000 ticks (D22).
	 */
	@GameTest(template = COURSE, timeoutTicks = BIRTH_TIMEOUT)
	public static void birthUsesTwentyFourPoints(GameTestHelper helper) {
		helper.getLevel().setDayTime(DAY);
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		parents(breeder, helper, VillagerType.DESERT, VillagerType.TAIGA);
		breeder.getAutomationHandler().insertItem(2, new ItemStack(Items.BREAD, 5), false);
		breeder.getAutomationHandler().insertItem(3, new ItemStack(Items.POTATO, 6), false);
		if (breeder.foodPoints() != 26)
			helper.fail("5 bread and 6 potatoes came to " + breeder.foodPoints() + " points, not 26");
		helper.runAtTickTime(2, () -> motor(helper, at.south(), 64));
		helper.succeedWhen(() -> {
			if (breeder.babiesWaiting() != 1)
				helper.fail("no baby yet (" + breeder.getStatus().getString() + ")");
			if (breeder.foodPoints() != 2)
				helper.fail("a birth left " + breeder.foodPoints() + " food points of 26, not 2");
			if (!breeder.getFood().getStackInSlot(0).isEmpty() || breeder.getFood().getStackInSlot(1).getCount() != 2)
				helper.fail("it ate the wrong food: " + breeder.getFood().getStackInSlot(0) + ", " + breeder.getFood().getStackInSlot(1));
			ItemStack baby = firstBaby(breeder);
			VillagerType type = VillagerItem.typeOf(baby);
			if (type != VillagerType.DESERT && type != VillagerType.TAIGA)
				helper.fail("a desert and a taiga villager had a " + type + " baby");
			for (int wait : breeder.getWaits())
				if (wait < 5900 || wait > VillagerBreederBlockEntity.BREEDING_WAIT)
					helper.fail("after a birth a parent waits " + wait + " ticks, not 6,000");
		});
	}

	/**
	 * With the output full, less than a baby's food, or the shaft still, nothing is born, nothing is eaten, and the
	 * parents' wait still counts down (D22, D25). Each one is then put right, and has its baby, so the test can fail.
	 */
	@GameTest(template = COURSE, timeoutTicks = BIRTH_TIMEOUT + 400)
	public static void waitsWhenFullUnfedOrStopped(GameTestHelper helper) {
		helper.getLevel().setDayTime(DAY);
		BlockPos fullAt = new BlockPos(3, 1, 4), unfedAt = new BlockPos(7, 1, 4), stoppedAt = new BlockPos(11, 1, 4);
		VillagerBreederBlockEntity full = breeder(helper, fullAt), unfed = breeder(helper, unfedAt), stopped = breeder(helper, stoppedAt);
		for (VillagerBreederBlockEntity breeder : List.of(full, unfed, stopped)) {
			parents(breeder, helper, VillagerType.PLAINS, VillagerType.PLAINS);
			breeder.setWaits(100);
		}
		for (int i = 0; i < 6; i++)
			full.getOutput().setStackInSlot(i, VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.PLAINS));
		full.getAutomationHandler().insertItem(2, new ItemStack(Items.BREAD, 6), false);
		unfed.getAutomationHandler().insertItem(2, new ItemStack(Items.BREAD, 5), false);
		unfed.getAutomationHandler().insertItem(3, new ItemStack(Items.CARROT, 3), false);
		stopped.getAutomationHandler().insertItem(2, new ItemStack(Items.BREAD, 6), false);
		helper.runAtTickTime(2, () -> {
			motor(helper, fullAt.south(), 64);
			motor(helper, unfedAt.south(), 64);
		});
		helper.runAtTickTime(400, () -> {
			for (VillagerBreederBlockEntity breeder : List.of(full, unfed, stopped))
				if (breeder.waitLeft() != 0)
					helper.fail("the wait didn't count down while waiting: " + breeder.waitLeft() + " left");
			if (full.babiesWaiting() != 6 || full.foodPoints() != 24)
				helper.fail("a full Breeder made a baby or ate (" + full.babiesWaiting() + " babies, " + full.foodPoints() + " points)");
			if (unfed.babiesWaiting() != 0 || unfed.foodPoints() != 23)
				helper.fail("a Breeder with 23 points made a baby or ate");
			if (stopped.babiesWaiting() != 0 || stopped.foodPoints() != 24)
				helper.fail("a Breeder without a shaft made a baby or ate");
			if (!full.getStatus().getString().equals(text("output_full")) || !unfed.getStatus().getString().equals(text("needs_food"))
				|| !stopped.getStatus().getString().equals(text("needs_rotation")))
				helper.fail("statuses read " + full.getStatus().getString() + " / " + unfed.getStatus().getString() + " / "
					+ stopped.getStatus().getString());
			// put each right: it breeds
			full.getAutomationHandler().extractItem(4, 1, false);
			unfed.getAutomationHandler().insertItem(3, new ItemStack(Items.CARROT, 1), false);
			motor(helper, stoppedAt.south(), 64);
		});
		helper.runAtTickTime(400 + BIRTH_TIMEOUT - 60, () -> {
			if (full.babiesWaiting() != 6 || unfed.babiesWaiting() != 1 || stopped.babiesWaiting() != 1)
				helper.fail("once put right they didn't breed: " + full.babiesWaiting() + " / " + unfed.babiesWaiting() + " / "
					+ stopped.babiesWaiting());
			helper.succeed();
		});
	}

	/**
	 * At night nothing is born, but the wait still counts down and the Breeder keeps its 256 SU (D36, D37). Its own
	 * batch, since it needs the night.
	 */
	@GameTest(template = COURSE, batch = "villager_breeder_night", timeoutTicks = 400)
	public static void asleepAtNightKeepsStress(GameTestHelper helper) {
		helper.getLevel().setDayTime(NIGHT);
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		parents(breeder, helper, VillagerType.PLAINS, VillagerType.SWAMP);
		breeder.setWaits(100);
		breeder.getAutomationHandler().insertItem(2, new ItemStack(Items.BREAD, 6), false);
		helper.runAtTickTime(2, () -> motor(helper, at.south(), 64));
		helper.runAtTickTime(360, () -> {
			if (!breeder.isAsleep())
				helper.fail("awake at night");
			if (breeder.waitLeft() != 0)
				helper.fail("the wait stopped at night: " + breeder.waitLeft() + " left");
			if (breeder.babiesWaiting() != 0 || breeder.courtTicks() >= 0)
				helper.fail("they bred or courted at night");
			// what the network holds for it, not what it would ask for
			Float held = breeder.hasNetwork() ? breeder.getOrCreateNetwork().members.get(breeder) : null;
			float su = held == null ? 0 : held * Math.abs(breeder.getSpeed());
			if (Math.abs(su - 256) > 0.5f)
				helper.fail("asleep it puts " + su + " SU on the network, not 256");
			helper.getLevel().setDayTime(DAY);
			helper.succeed();
		});
	}

	/** A wait that ends at night gives its baby in the morning (D25, D38). */
	@GameTest(template = COURSE, batch = "villager_breeder_dawn", timeoutTicks = BIRTH_TIMEOUT + 200)
	public static void nightWaitGivesBirthAtDawn(GameTestHelper helper) {
		helper.getLevel().setDayTime(NIGHT);
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		parents(breeder, helper, VillagerType.PLAINS, VillagerType.PLAINS);
		breeder.setWaits(20);
		breeder.getAutomationHandler().insertItem(2, new ItemStack(Items.BREAD, 6), false);
		helper.runAtTickTime(2, () -> motor(helper, at.south(), 64));
		helper.runAtTickTime(150, () -> {
			if (breeder.babiesWaiting() != 0 || breeder.waitLeft() != 0)
				helper.fail("at night: " + breeder.babiesWaiting() + " babies, " + breeder.waitLeft() + " ticks' wait");
			helper.getLevel().setDayTime(24000 + 100); // the next morning
		});
		helper.runAtTickTime(150 + BIRTH_TIMEOUT - 60, () -> {
			helper.getLevel().setDayTime(DAY);
			if (breeder.babiesWaiting() != 1)
				helper.fail("no baby the morning after (" + breeder.getStatus().getString() + ")");
			helper.succeed();
		});
	}

	/** Other dimensions follow the Overworld's clock, as vanilla's villagers do there (D39). */
	@GameTest(template = COURSE, batch = "villager_breeder_clock")
	public static void netherFollowsTheOverworldClock(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		if (nether == null)
			helper.fail("no Nether");
		helper.getLevel().setDayTime(NIGHT);
		boolean asleep = !VillagerBreederBlockEntity.isAwakeTime(nether);
		helper.getLevel().setDayTime(DAY);
		boolean awake = VillagerBreederBlockEntity.isAwakeTime(nether);
		if (!asleep || !awake)
			helper.fail("in the Nether, Overworld night " + (asleep ? "sleeps" : "doesn't sleep") + " and day "
				+ (awake ? "wakes" : "doesn't wake"));
		helper.succeed();
	}

	// ---------------------------------------------------------------- parents

	/**
	 * Babies (bottled or as items), other animals, and anything that isn't a villager stay in the player's hand; the
	 * Capture Bottle doesn't catch wandering traders or zombie villagers (D21). A third parent is refused too.
	 */
	@GameTest(template = COURSE)
	public static void refusesWhatCantBeAParent(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		FakePlayer player = player(helper);
		Villager baby = villager(helper, VillagerType.PLAINS, VillagerProfession.NONE, 1);
		baby.setAge(VillagerItem.NEWBORN_AGE);
		for (ItemStack refused : List.of(BottledAnimalItem.of(baby), VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.PLAINS),
			BottledAnimalItem.of(EntityType.COW.create(helper.getLevel())))) {
			player.setItemInHand(InteractionHand.MAIN_HAND, refused.copy());
			helper.useBlock(at, player);
			if (breeder.parentCount() != 0 || player.getMainHandItem().getCount() != 1)
				helper.fail("it took " + refused);
		}
		if (AnimalCapture.canCapture(player, EntityType.WANDERING_TRADER.create(helper.getLevel()))
			|| AnimalCapture.canCapture(player, EntityType.ZOMBIE_VILLAGER.create(helper.getLevel())))
			helper.fail("the Capture Bottle catches wandering traders or zombie villagers");
		if (!AnimalCapture.canCapture(player, villager(helper, VillagerType.PLAINS, VillagerProfession.FARMER, 1)))
			helper.fail("the Capture Bottle doesn't catch villagers");
		parents(breeder, helper, VillagerType.PLAINS, VillagerType.PLAINS);
		player.setItemInHand(InteractionHand.MAIN_HAND, bottledVillager(helper, VillagerType.PLAINS, VillagerProfession.NONE, 1));
		helper.useBlock(at, player);
		if (player.getMainHandItem().getCount() != 1)
			helper.fail("a third parent went in");
		helper.succeed();
	}

	/**
	 * A bottled villager goes in by hand and comes back out the same, job, level and trades included (D21); a Villager
	 * item goes in by a hopper's way and comes back as the item, keeping its wait (D40). Animal Pens refuse villagers.
	 */
	@GameTest(template = COURSE)
	public static void parentsComeBackAsTheyWentIn(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		FakePlayer player = player(helper);
		Villager librarian = villager(helper, VillagerType.SNOW, VillagerProfession.LIBRARIAN, 3);
		librarian.setCustomName(Component.literal("Ada"));
		librarian.getOffers();
		ItemStack bottle = BottledAnimalItem.of(librarian);
		player.setItemInHand(InteractionHand.MAIN_HAND, bottle.copy());
		helper.useBlock(at, player);
		if (!player.getMainHandItem().isEmpty() || breeder.parentCount() != 1)
			helper.fail("the bottle didn't go in by hand");
		ItemStack adult = VillagerItem.of(ModItems.VILLAGER.get(), VillagerType.JUNGLE);
		if (!breeder.getAutomationHandler().insertItem(1, adult.copy(), false).isEmpty())
			helper.fail("automation couldn't put a Villager item in");
		breeder.setWaits(500);
		VillagerData look = breeder.parentLook(0);
		if (look == null || look.getProfession() != VillagerProfession.LIBRARIAN || look.getType() != VillagerType.SNOW)
			helper.fail("the parent reads as " + look);
		ItemStack outBottle = breeder.getParents().extractItem(0, 1, false);
		ItemStack outItem = breeder.getParents().extractItem(1, 1, false);
		CompoundTagCheck.sameExceptAge(helper, bottle, outBottle, 500);
		if (!outItem.is(ModItems.VILLAGER.get()) || VillagerItem.typeOf(outItem) != VillagerType.JUNGLE
			|| outItem.getOrDefault(ModDataComponents.BREEDING_WAIT.get(), 0) != 500)
			helper.fail("the Villager item came back as " + outItem + " with wait "
				+ outItem.get(ModDataComponents.BREEDING_WAIT.get()));
		if (breeder.parentCount() != 0)
			helper.fail("parents still inside");

		BlockPos penAt = new BlockPos(8, 1, 4);
		helper.setBlock(penAt, ModBlocks.ANIMAL_PEN.get());
		AnimalPenBlockEntity pen = helper.getBlockEntity(penAt);
		player.setItemInHand(InteractionHand.MAIN_HAND, bottle.copy());
		helper.useBlock(penAt, player);
		if (pen.hasAnimal() || player.getMainHandItem().isEmpty())
			helper.fail("an Animal Pen took a villager");
		helper.succeed();
	}

	/** Breaking drops itself, both parents in their bottles (with the wait they had left), the food and the babies (D35). */
	@GameTest(template = COURSE)
	public static void breakingDropsEverything(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 2, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		parents(breeder, helper, VillagerType.SAVANNA, VillagerType.SAVANNA);
		breeder.setWaits(300);
		breeder.getAutomationHandler().insertItem(2, new ItemStack(Items.BREAD, 10), false);
		breeder.getOutput().setStackInSlot(0, VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.SAVANNA));
		breeder.getOutput().setStackInSlot(3, VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.SAVANNA));
		helper.getLevel().destroyBlock(helper.absolutePos(at), true);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(at)).inflate(2));
		int bottles = 0, bread = 0, babies = 0, blocks = 0;
		for (ItemEntity drop : drops) {
			ItemStack stack = drop.getItem();
			if (stack.getItem() instanceof BottledAnimalItem) {
				bottles += stack.getCount();
				if (VillagerBreederBlockEntity.lookOf(stack).getType() != VillagerType.SAVANNA)
					helper.fail("a parent came out changed: " + stack);
				@SuppressWarnings("deprecation")
				int age = stack.get(net.minecraft.core.component.DataComponents.ENTITY_DATA).getUnsafe().getInt("Age");
				if (age != 300)
					helper.fail("a parent left with " + age + " ticks' wait, not 300");
			} else if (stack.is(Items.BREAD))
				bread += stack.getCount();
			else if (stack.is(ModItems.BABY_VILLAGER.get()))
				babies += stack.getCount();
			else if (stack.is(ModItems.VILLAGER_BREEDER.get()))
				blocks += stack.getCount();
			drop.discard();
		}
		if (bottles != 2 || bread != 10 || babies != 2 || blocks != 1)
			helper.fail("dropped " + bottles + " bottles, " + bread + " bread, " + babies + " babies, " + blocks + " Breeders");
		helper.succeed();
	}

	// ---------------------------------------------------------------- items and automation

	/** No enchantment can go on it: no Fruitful, nothing else that might speed it up (D30). */
	@GameTest(template = COURSE)
	public static void noEnchantmentFits(GameTestHelper helper) {
		ItemStack stack = new ItemStack(ModItems.VILLAGER_BREEDER.get());
		for (Holder.Reference<Enchantment> enchantment : helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
			.holders().toList())
			if (enchantment.value().canEnchant(stack) || stack.supportsEnchantment(enchantment))
				helper.fail(enchantment.key().location() + " can go on a Villager Breeder");
		helper.succeed();
	}

	/**
	 * A Dispenser and a Deployer (a fake player) do nothing with a Baby Villager (D43), but a player lets a newborn of
	 * its type out (D27).
	 */
	@GameTest(template = COURSE)
	public static void onlyAPlayerLetsABabyOut(GameTestHelper helper) {
		BlockPos dispenserAt = new BlockPos(4, 1, 4);
		helper.setBlock(dispenserAt, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		DispenserBlockEntity dispenser = helper.getBlockEntity(dispenserAt);
		dispenser.setItem(0, VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.SWAMP));
		ItemStack inDispenser = dispenser.getItem(0);
		DispenseItemBehavior behaviour = DispenserBlock.DISPENSER_REGISTRY.get(inDispenser.getItem());
		BlockPos abs = helper.absolutePos(dispenserAt);
		dispenser.setItem(0, behaviour.dispense(new BlockSource(helper.getLevel(), abs, helper.getLevel().getBlockState(abs), dispenser), inDispenser));
		if (!dispenser.getItem(0).is(ModItems.BABY_VILLAGER.get()) || villagersNear(helper, dispenserAt) != 0)
			helper.fail("a Dispenser let a baby out");

		BlockPos floor = new BlockPos(8, 0, 4);
		FakePlayer deployer = player(helper);
		ItemStack forDeployer = VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.SWAMP);
		deployer.setItemInHand(InteractionHand.MAIN_HAND, forDeployer);
		if (useOn(helper, deployer, floor) != InteractionResult.PASS || forDeployer.getCount() != 1 || villagersNear(helper, floor) != 0)
			helper.fail("a fake player (a Deployer) let a baby out");

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack forPlayer = VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.SWAMP);
		player.setItemInHand(InteractionHand.MAIN_HAND, forPlayer);
		useOn(helper, player, floor);
		List<Villager> out = helper.getLevel().getEntitiesOfClass(Villager.class, new AABB(helper.absolutePos(floor)).inflate(2));
		if (out.size() != 1 || forPlayer.getCount() != 0)
			helper.fail("a player's use let out " + out.size() + " villagers and left " + forPlayer.getCount());
		Villager baby = out.get(0);
		if (baby.getAge() != VillagerItem.NEWBORN_AGE || baby.getVillagerData().getType() != VillagerType.SWAMP
			|| baby.getVillagerData().getProfession() != VillagerProfession.NONE)
			helper.fail("let out a villager aged " + baby.getAge() + ", " + baby.getVillagerData());
		baby.discard();
		helper.succeed();
	}

	/**
	 * With food that can make the points exactly, a birth eats exactly them: here five Bread and a sixth rather than
	 * the three Carrots first and a point over (D25, food never wasted).
	 */
	@GameTest(template = COURSE, timeoutTicks = BIRTH_TIMEOUT)
	public static void birthEatsExactlyWhereItCan(GameTestHelper helper) {
		helper.getLevel().setDayTime(DAY);
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		parents(breeder, helper, VillagerType.PLAINS, VillagerType.PLAINS);
		breeder.getAutomationHandler().insertItem(2, new ItemStack(Items.CARROT, 3), false);
		breeder.getAutomationHandler().insertItem(3, new ItemStack(Items.BREAD, 6), false);
		helper.runAtTickTime(2, () -> motor(helper, at.south(), 64));
		helper.succeedWhen(() -> {
			if (breeder.babiesWaiting() != 1)
				helper.fail("no baby yet");
			if (breeder.getFood().getStackInSlot(0).getCount() != 3 || !breeder.getFood().getStackInSlot(1).isEmpty()
				|| breeder.foodPoints() != 3)
				helper.fail("it ate the wrong food: left " + breeder.getFood().getStackInSlot(0) + ", "
					+ breeder.getFood().getStackInSlot(1) + " (" + breeder.foodPoints() + " points)");
		});
	}

	/**
	 * Catching a villager in its bed gets it up first: the bed is free again, and the bottle doesn't remember the bed
	 * (it would be pulled back there when let out). One that's trading with a player can't be caught.
	 */
	@GameTest(template = COURSE)
	public static void catchingAVillagerLeavesNothingBehind(GameTestHelper helper) {
		BlockPos bedAt = new BlockPos(4, 1, 4);
		helper.setBlock(bedAt, Blocks.RED_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.NORTH));
		Villager sleeper = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 1, 6));
		sleeper.startSleeping(helper.absolutePos(bedAt));
		if (!helper.getBlockState(bedAt).getValue(BlockStateProperties.OCCUPIED))
			helper.fail("the villager didn't get into bed");
		ItemStack bottle = AnimalCapture.bottle(helper.getLevel(), sleeper);
		if (helper.getBlockState(bedAt).getValue(BlockStateProperties.OCCUPIED))
			helper.fail("the bed is still taken after catching its sleeper");
		@SuppressWarnings("deprecation")
		var tag = bottle.get(net.minecraft.core.component.DataComponents.ENTITY_DATA).getUnsafe();
		if (tag.contains("SleepingX"))
			helper.fail("the bottle remembers the bed: " + tag);

		Villager trader = helper.spawn(EntityType.VILLAGER, new BlockPos(8, 1, 6));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		trader.setTradingPlayer(player);
		if (AnimalCapture.canCapture(player, trader))
			helper.fail("a villager was caught in the middle of a trade");
		trader.setTradingPlayer(null);
		trader.discard();
		helper.succeed();
	}

	/** A Villager item that left the Breeder mid-wait lets out a villager still waiting, so the wait can't be skipped (D22). */
	@GameTest(template = COURSE)
	public static void letOutVillagerKeepsItsWait(GameTestHelper helper) {
		ItemStack adult = VillagerItem.of(ModItems.VILLAGER.get(), VillagerType.JUNGLE);
		adult.set(ModDataComponents.BREEDING_WAIT.get(), 1234);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, adult);
		BlockPos floor = new BlockPos(4, 0, 4);
		useOn(helper, player, floor);
		List<Villager> out = helper.getLevel().getEntitiesOfClass(Villager.class, new AABB(helper.absolutePos(floor)).inflate(2));
		if (out.size() != 1)
			helper.fail("let out " + out.size() + " villagers");
		if (out.get(0).getAge() != 1234 || out.get(0).isBaby())
			helper.fail("the villager came out aged " + out.get(0).getAge() + ", not 1234");
		out.get(0).discard();
		helper.succeed();
	}

	/** A Baby Villager kept in a chest is still a newborn later (D44). */
	@GameTest(template = COURSE, timeoutTicks = 200)
	public static void babyDoesntAgeInAChest(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 1, 4);
		helper.setBlock(at, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(at);
		ItemStack baby = VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.DESERT);
		chest.setItem(0, baby.copy());
		helper.runAtTickTime(150, () -> {
			if (!ItemStack.isSameItemSameComponents(chest.getItem(0), baby))
				helper.fail("the baby changed in a chest: " + chest.getItem(0).getComponentsPatch());
			helper.succeed();
		});
	}

	/**
	 * A hopper under it takes the babies out; nothing can put a baby into the output, food goes in only if it's food,
	 * and parents never come out by automation (D43).
	 */
	@GameTest(template = COURSE, timeoutTicks = 100)
	public static void hopperTakesBabiesOut(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 2, 4), hopperAt = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		parents(breeder, helper, VillagerType.PLAINS, VillagerType.PLAINS);
		breeder.getOutput().setStackInSlot(1, VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.PLAINS));
		breeder.getOutput().setStackInSlot(4, VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.PLAINS));
		var automation = breeder.getAutomationHandler();
		if (automation.insertItem(4, VillagerItem.of(ModItems.BABY_VILLAGER.get(), VillagerType.PLAINS), false).isEmpty())
			helper.fail("automation put a baby into the output");
		if (!automation.insertItem(2, new ItemStack(Items.DIRT), false).is(Items.DIRT))
			helper.fail("dirt went in as food");
		if (!automation.extractItem(0, 1, false).isEmpty())
			helper.fail("automation took a parent out");
		helper.setBlock(hopperAt, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.runAtTickTime(60, () -> {
			HopperBlockEntity hopper = helper.getBlockEntity(hopperAt);
			int babies = 0;
			for (int i = 0; i < hopper.getContainerSize(); i++)
				if (hopper.getItem(i).is(ModItems.BABY_VILLAGER.get()))
					babies += hopper.getItem(i).getCount();
			if (babies != 2 || breeder.babiesWaiting() != 0 || breeder.parentCount() != 2)
				helper.fail("the hopper took " + babies + " babies, left " + breeder.babiesWaiting() + " and "
					+ breeder.parentCount() + " parents");
			helper.succeed();
		});
	}

	/** Right-click with an empty hand opens its screen, like a chest (D42). */
	@GameTest(template = COURSE)
	public static void rightClickOpensTheScreen(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerBreederBlockEntity breeder = breeder(helper, at);
		// A real (not fake: a Deployer's never opens it) server player that keeps what it was asked to open; it doesn't
		// join the server (another mod's join sync throws for a mock player)
		MenuProvider[] opened = new MenuProvider[1];
		ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
			new GameProfile(UUID.randomUUID(), "opener"), net.minecraft.server.level.ClientInformation.createDefault()) {
			@Override
			public java.util.OptionalInt openMenu(@org.jetbrains.annotations.Nullable MenuProvider provider) {
				opened[0] = provider;
				return java.util.OptionalInt.empty();
			}
		};
		Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(at.north(2)));
		player.moveTo(stand.x, stand.y, stand.z, 180, 0);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.useBlock(at, player);
		if (opened[0] != breeder)
			helper.fail("right-click opened " + opened[0]);
		if (!(breeder.createMenu(1, player.getInventory(), player) instanceof VillagerBreederMenu))
			helper.fail("its menu isn't the Breeder's");
		helper.succeed();
	}

	/** The config's defaults and the food values (D9, D23). */
	@GameTest(template = COURSE)
	public static void defaultsAndFoodValues(GameTestHelper helper) {
		if (CMConfig.SERVER.breederStress.getDefault() != 256)
			helper.fail("default stress " + CMConfig.SERVER.breederStress.getDefault());
		if (CMConfig.SERVER.breederFoodPerBaby.getDefault() != 24)
			helper.fail("default food per baby " + CMConfig.SERVER.breederFoodPerBaby.getDefault());
		int[] points = {BreederFood.points(new ItemStack(Items.BREAD)), BreederFood.points(new ItemStack(Items.CARROT)),
			BreederFood.points(new ItemStack(Items.POTATO)), BreederFood.points(new ItemStack(Items.BEETROOT)),
			BreederFood.points(new ItemStack(Items.WHEAT))};
		if (points[0] != 4 || points[1] != 1 || points[2] != 1 || points[3] != 1 || points[4] != 0)
			helper.fail("food points bread/carrot/potato/beetroot/wheat: " + java.util.Arrays.toString(points));
		helper.succeed();
	}

	// ---------------------------------------------------------------- helpers

	private static String text(String key) {
		return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".gui.villager_breeder." + key).getString();
	}

	private static final class CompoundTagCheck {
		/** The same bottle, but for the wait stamped into its age. */
		@SuppressWarnings("deprecation")
		static void sameExceptAge(GameTestHelper helper, ItemStack before, ItemStack after, int age) {
			var tagBefore = before.get(net.minecraft.core.component.DataComponents.ENTITY_DATA).copyTag();
			var tagAfter = after.get(net.minecraft.core.component.DataComponents.ENTITY_DATA).copyTag();
			if (tagAfter.getInt("Age") != age)
				helper.fail("the bottle came back aged " + tagAfter.getInt("Age") + ", not " + age);
			tagBefore.remove("Age");
			tagAfter.remove("Age");
			if (!tagBefore.equals(tagAfter) || !after.is(before.getItem()))
				helper.fail("the bottle came back changed:\n" + tagBefore + "\n" + tagAfter);
		}
	}

	private static ItemStack firstBaby(VillagerBreederBlockEntity breeder) {
		for (int i = 0; i < breeder.getOutput().getSlots(); i++)
			if (!breeder.getOutput().getStackInSlot(i).isEmpty())
				return breeder.getOutput().getStackInSlot(i);
		return ItemStack.EMPTY;
	}

	private static int villagersNear(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getEntitiesOfClass(Villager.class, new AABB(helper.absolutePos(pos)).inflate(3)).size();
	}

	/** Uses the held item on the top of the block at {@code floor}. */
	private static InteractionResult useOn(GameTestHelper helper, Player player, BlockPos floor) {
		BlockPos abs = helper.absolutePos(floor);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
		return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}

	/** A Breeder facing north, so its shaft is at the south. */
	private static VillagerBreederBlockEntity breeder(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, ModBlocks.VILLAGER_BREEDER.get().defaultBlockState().setValue(VillagerBreederBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(pos);
	}

	/** Two jobless parents of these types, bottled, put in as a hopper would. */
	private static void parents(VillagerBreederBlockEntity breeder, GameTestHelper helper, VillagerType a, VillagerType b) {
		breeder.getAutomationHandler().insertItem(0, bottledVillager(helper, a, VillagerProfession.NONE, 1), false);
		breeder.getAutomationHandler().insertItem(1, bottledVillager(helper, b, VillagerProfession.NONE, 1), false);
		if (breeder.parentCount() != 2)
			helper.fail("the parents didn't go in");
	}

	private static Villager villager(GameTestHelper helper, VillagerType type, VillagerProfession job, int level) {
		Villager villager = EntityType.VILLAGER.create(helper.getLevel());
		if (villager == null)
			throw new IllegalStateException("can't make a villager");
		villager.setVillagerData(new VillagerData(type, job, level));
		return villager;
	}

	private static ItemStack bottledVillager(GameTestHelper helper, VillagerType type, VillagerProfession job, int level) {
		return BottledAnimalItem.of(villager(helper, type, job, level));
	}

	/** A Creative Motor behind the Breeder (its back faces south), turning at {@code rpm}. */
	private static void motor(GameTestHelper helper, BlockPos pos, int rpm) {
		helper.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "creative_motor")).defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.NORTH));
		if (helper.getBlockEntity(pos) instanceof CreativeMotorBlockEntity motor)
			motor.generatedSpeed.setValue(rpm);
		else
			helper.fail("no creative motor");
	}

	private static FakePlayer player(GameTestHelper helper) {
		FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 6)));
		player.moveTo(at.x, at.y, at.z, 180, 0);
		return player;
	}

}
