package com.comedymonkey.createaddons.gametest;

import java.util.List;
import java.util.UUID;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.config.CMConfig;
import com.comedymonkey.createaddons.content.breeder.VillagerItem;
import com.comedymonkey.createaddons.content.breeder.VillagerNurseryBlock;
import com.comedymonkey.createaddons.content.breeder.VillagerNurseryBlockEntity;
import com.comedymonkey.createaddons.content.breeder.VillagerNurseryMenu;
import com.comedymonkey.createaddons.content.pen.BottledAnimalItem;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Villager Nursery's rules (design/specs/villager-nursery.md, Technical Notes' test list) on the Trade Bot's empty
 * course (run with ./gradlew runGameTestServer). Babies are put in most of the way grown, so a 20-minute grow-up takes
 * a few seconds; daytime tests set the clock to 1,000 as the Trade Bot's do, and the night one runs in a batch of its
 * own and puts the morning back.
 */
@GameTestHolder(ComedyMonkeysCreateAddons.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VillagerNurseryGameTests {
	private static final String COURSE = "trade_bot_course";
	private static final int DAY = 1000, NIGHT = 13000;
	private static final int GROW = VillagerNurseryBlockEntity.GROW_TIME;

	private VillagerNurseryGameTests() {}

	public static void register(RegisterGameTestsEvent event) {
		event.register(VillagerNurseryGameTests.class);
	}

	// ---------------------------------------------------------------- growing

	/**
	 * A baby grows up exactly when its 24,000 turning ticks are done, into a Villager of its own type, in its own slot
	 * (D3, D4, D7); all six grow at once (D13).
	 */
	@GameTest(template = COURSE, timeoutTicks = 200)
	public static void sixGrowUpTogetherAsTheirType(GameTestHelper helper) {
		helper.getLevel().setDayTime(DAY);
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerNurseryBlockEntity nursery = nursery(helper, at);
		VillagerType[] types = {VillagerType.DESERT, VillagerType.JUNGLE, VillagerType.PLAINS, VillagerType.SAVANNA,
			VillagerType.SNOW, VillagerType.TAIGA};
		for (int i = 0; i < 6; i++)
			nursery.setPonderSlot(i, baby(types[i]), GROW - 100);
		helper.runAtTickTime(2, () -> motor(helper, at.south(), 64));
		helper.runAtTickTime(60, () -> {
			if (nursery.adults() != 0)
				helper.fail("grew up early: " + nursery.adults() + " adults after about 58 of the last 100 ticks");
		});
		helper.runAtTickTime(140, () -> {
			for (int i = 0; i < 6; i++) {
				ItemStack stack = nursery.getSlots().getStackInSlot(i);
				if (!stack.is(ModItems.VILLAGER.get()) || VillagerItem.typeOf(stack) != types[i])
					helper.fail("slot " + i + " holds " + stack + " (" + VillagerItem.typeOf(stack) + "), not a "
						+ types[i] + " Villager");
			}
			helper.succeed();
		});
	}

	/**
	 * With the shaft still nothing grows, and it puts no stress on anything; turning, a baby grows at 256 SU, and a
	 * Nursery of grown Villagers takes none (D9, D14).
	 */
	@GameTest(template = COURSE, timeoutTicks = 200)
	public static void growsOnlyWhileTurningAt256(GameTestHelper helper) {
		helper.getLevel().setDayTime(DAY);
		BlockPos stillAt = new BlockPos(3, 1, 4), turningAt = new BlockPos(7, 1, 4), grownAt = new BlockPos(11, 1, 4);
		VillagerNurseryBlockEntity still = nursery(helper, stillAt), turning = nursery(helper, turningAt), grown = nursery(helper, grownAt);
		still.setPonderSlot(0, baby(VillagerType.PLAINS), 1000);
		turning.setPonderSlot(0, baby(VillagerType.PLAINS), 1000);
		grown.setPonderSlot(0, adult(VillagerType.PLAINS), 0);
		helper.runAtTickTime(2, () -> {
			motor(helper, turningAt.south(), 64);
			motor(helper, grownAt.south(), 64);
		});
		helper.runAtTickTime(102, () -> {
			if (still.getGrowth()[0] != 1000)
				helper.fail("a baby grew without a shaft: " + still.getGrowth()[0]);
			if (turning.getGrowth()[0] < 1080)
				helper.fail("a baby didn't grow while turning: " + turning.getGrowth()[0]);
			float su = held(turning);
			if (Math.abs(su - 256) > 0.5f)
				helper.fail("growing, it puts " + su + " SU on the network, not 256");
			if (held(grown) > 0.5f)
				helper.fail("with only a grown Villager it puts " + held(grown) + " SU on the network");
			helper.succeed();
		});
	}

	/** Babies keep growing at night (D15). Its own batch, since it needs the night. */
	@GameTest(template = COURSE, batch = "villager_nursery_night", timeoutTicks = 200)
	public static void growsThroughTheNight(GameTestHelper helper) {
		helper.getLevel().setDayTime(NIGHT);
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerNurseryBlockEntity nursery = nursery(helper, at);
		nursery.setPonderSlot(2, baby(VillagerType.SWAMP), GROW - 60);
		helper.runAtTickTime(2, () -> motor(helper, at.south(), 64));
		helper.runAtTickTime(120, () -> {
			helper.getLevel().setDayTime(DAY);
			if (!nursery.getSlots().getStackInSlot(2).is(ModItems.VILLAGER.get()))
				helper.fail("no baby grew up at night: " + nursery.getSlots().getStackInSlot(2));
			helper.succeed();
		});
	}

	// ---------------------------------------------------------------- in and out

	/**
	 * Automation puts babies in and takes only grown Villagers out (D5, D11, D16): a hopper underneath takes the adults
	 * and leaves the babies, and nothing but a baby can be put in.
	 */
	@GameTest(template = COURSE, timeoutTicks = 100)
	public static void hopperTakesOnlyTheGrown(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 2, 4), hopperAt = new BlockPos(4, 1, 4);
		VillagerNurseryBlockEntity nursery = nursery(helper, at);
		nursery.setPonderSlot(0, baby(VillagerType.PLAINS), 500);
		nursery.setPonderSlot(1, adult(VillagerType.TAIGA), 0);
		nursery.setPonderSlot(4, adult(VillagerType.DESERT), 0);
		var automation = nursery.getAutomationHandler();
		for (ItemStack refused : List.of(adult(VillagerType.PLAINS), BottledAnimalItem.of(EntityType.COW.create(helper.getLevel())),
			new ItemStack(ModItems.CAPTURE_BOTTLE.get()), new ItemStack(Items.BREAD)))
			if (automation.insertItem(5, refused.copy(), false).isEmpty())
				helper.fail("automation put " + refused + " in");
		if (!automation.extractItem(0, 1, false).isEmpty())
			helper.fail("automation took a baby out");
		if (!automation.insertItem(5, baby(VillagerType.SNOW), false).isEmpty())
			helper.fail("automation couldn't put a baby in");
		helper.setBlock(hopperAt, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		helper.runAtTickTime(60, () -> {
			HopperBlockEntity hopper = helper.getBlockEntity(hopperAt);
			int adults = 0, babies = 0;
			for (int i = 0; i < hopper.getContainerSize(); i++) {
				adults += hopper.getItem(i).is(ModItems.VILLAGER.get()) ? 1 : 0;
				babies += hopper.getItem(i).is(ModItems.BABY_VILLAGER.get()) ? 1 : 0;
			}
			if (adults != 2 || babies != 0 || nursery.babies() != 2 || nursery.adults() != 0)
				helper.fail("the hopper took " + adults + " adults and " + babies + " babies; left " + nursery.babies()
					+ " babies and " + nursery.adults() + " adults");
			helper.succeed();
		});
	}

	/**
	 * By hand: a baby goes into the first free cradle; a grown Villager and a Capture Bottle stay in the hand (D16). A
	 * baby taken out half-grown comes out fresh, and starts again from nothing when put back (D12).
	 */
	@GameTest(template = COURSE)
	public static void byHandAndHalfGrown(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerNurseryBlockEntity nursery = nursery(helper, at);
		FakePlayer player = player(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, baby(VillagerType.JUNGLE));
		helper.useBlock(at, player);
		if (!player.getMainHandItem().isEmpty() || !VillagerNurseryBlockEntity.isBaby(nursery.getSlots().getStackInSlot(0)))
			helper.fail("a baby didn't go in by hand");
		for (ItemStack refused : List.of(adult(VillagerType.PLAINS), new ItemStack(ModItems.CAPTURE_BOTTLE.get()))) {
			player.setItemInHand(InteractionHand.MAIN_HAND, refused.copy());
			helper.useBlock(at, player);
			if (player.getMainHandItem().getCount() != 1 || nursery.getSlots().getStackInSlot(1).getCount() != 0)
				helper.fail("it took " + refused);
		}
		nursery.setPonderSlot(0, baby(VillagerType.JUNGLE), 12000);
		ItemStack out = nursery.getSlots().extractItem(0, 1, false);
		if (!ItemStack.isSameItemSameComponents(out, baby(VillagerType.JUNGLE)) || nursery.getGrowth()[0] != 0)
			helper.fail("a half-grown baby came out as " + out.getComponentsPatch() + ", growth left " + nursery.getGrowth()[0]);
		nursery.getSlots().insertItem(0, out, false);
		if (nursery.getGrowth()[0] != 0)
			helper.fail("put back, it carried on from " + nursery.getGrowth()[0]);
		helper.succeed();
	}

	/**
	 * The screen's slots ask a cradle how much it holds by emptying and refilling it with the same stack
	 * (SlotItemHandler.getMaxStackSize: the mouse wheel and clicks both do): a growing baby keeps its growth. Clicking a
	 * second baby onto a full cradle doesn't touch it either.
	 */
	@GameTest(template = COURSE)
	public static void theScreenLeavesGrowthAlone(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerNurseryBlockEntity nursery = nursery(helper, at);
		nursery.setPonderSlot(0, baby(VillagerType.PLAINS), 12000);
		FakePlayer player = player(helper);
		VillagerNurseryMenu menu = (VillagerNurseryMenu) nursery.createMenu(1, player.getInventory(), player);
		menu.getSlot(0).getMaxStackSize(baby(VillagerType.PLAINS));
		if (nursery.getGrowth()[0] != 12000)
			helper.fail("asking the slot's size reset the baby's growth to " + nursery.getGrowth()[0]);
		menu.setCarried(baby(VillagerType.PLAINS));
		menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
		if (nursery.getGrowth()[0] != 12000)
			helper.fail("clicking a baby onto a full cradle reset its growth to " + nursery.getGrowth()[0]);
		helper.succeed();
	}

	/** Breaking drops itself, every baby (fresh) and every grown Villager, once each (D17). */
	@GameTest(template = COURSE)
	public static void breakingDropsEverything(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 2, 4);
		VillagerNurseryBlockEntity nursery = nursery(helper, at);
		nursery.setPonderSlot(0, baby(VillagerType.PLAINS), 9000);
		nursery.setPonderSlot(2, baby(VillagerType.TAIGA), 100);
		nursery.setPonderSlot(5, adult(VillagerType.DESERT), 0);
		helper.getLevel().destroyBlock(helper.absolutePos(at), true);
		int babies = 0, adults = 0, blocks = 0;
		for (ItemEntity drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(at)).inflate(2))) {
			ItemStack stack = drop.getItem();
			if (stack.is(ModItems.BABY_VILLAGER.get()))
				babies += stack.getCount();
			else if (stack.is(ModItems.VILLAGER.get()))
				adults += stack.getCount();
			else if (stack.is(ModItems.VILLAGER_NURSERY.get()))
				blocks += stack.getCount();
			drop.discard();
		}
		if (babies != 2 || adults != 1 || blocks != 1)
			helper.fail("dropped " + babies + " babies, " + adults + " adults, " + blocks + " Nurseries");
		helper.succeed();
	}

	/** Right-click with an empty hand opens its screen, like a chest (D10). */
	@GameTest(template = COURSE)
	public static void rightClickOpensTheScreen(GameTestHelper helper) {
		BlockPos at = new BlockPos(4, 1, 4);
		VillagerNurseryBlockEntity nursery = nursery(helper, at);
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
		if (opened[0] != nursery)
			helper.fail("right-click opened " + opened[0]);
		if (!(nursery.createMenu(1, player.getInventory(), player) instanceof VillagerNurseryMenu))
			helper.fail("its menu isn't the Nursery's");
		helper.succeed();
	}

	/** The config's default (D14), and no enchantment fits it: nothing speeds it up (D20). */
	@GameTest(template = COURSE)
	public static void defaultsAndNoEnchantments(GameTestHelper helper) {
		if (CMConfig.SERVER.nurseryStress.getDefault() != 256)
			helper.fail("default stress " + CMConfig.SERVER.nurseryStress.getDefault());
		ItemStack stack = new ItemStack(ModItems.VILLAGER_NURSERY.get());
		for (Holder.Reference<Enchantment> enchantment : helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
			.holders().toList())
			if (stack.supportsEnchantment(enchantment))
				helper.fail(enchantment.key().location() + " can go on a Villager Nursery");
		helper.succeed();
	}

	// ---------------------------------------------------------------- helpers

	private static ItemStack baby(VillagerType type) {
		return VillagerItem.of(ModItems.BABY_VILLAGER.get(), type);
	}

	private static ItemStack adult(VillagerType type) {
		return VillagerItem.of(ModItems.VILLAGER.get(), type);
	}

	/** What the network holds for it, in SU at its speed. */
	private static float held(VillagerNurseryBlockEntity nursery) {
		Float impact = nursery.hasNetwork() ? nursery.getOrCreateNetwork().members.get(nursery) : null;
		return impact == null ? 0 : impact * Math.abs(nursery.getSpeed());
	}

	/** A Nursery facing north, so its shaft is at the south. */
	private static VillagerNurseryBlockEntity nursery(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, ModBlocks.VILLAGER_NURSERY.get().defaultBlockState().setValue(VillagerNurseryBlock.FACING, Direction.NORTH));
		return helper.getBlockEntity(pos);
	}

	/** A Creative Motor behind it (its back faces south), turning at {@code rpm}. */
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
