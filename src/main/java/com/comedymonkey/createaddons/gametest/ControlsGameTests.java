package com.comedymonkey.createaddons.gametest;

import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.chest.ChestUpgrades;
import com.comedymonkey.createaddons.content.chest.UpgradedBarrelBlock;
import com.comedymonkey.createaddons.content.chest.UpgradedChestBlock;
import com.comedymonkey.createaddons.content.chest.UpgradedChestBlockEntity;
import com.comedymonkey.createaddons.content.chest.ChestTier;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelBlockEntity;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu;
import com.comedymonkey.createaddons.content.chest.UpgradePocket;
import com.comedymonkey.createaddons.content.chest.UpgradedChestMenu;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.inventory.Slot;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * The mod's one rule for using blocks: an empty hand opens a block's item screen, and the wrench turns the block (it
 * never opens a screen on these). Chests turn a quarter, double chests half a turn about their middle.
 */
@GameTestHolder(ComedyMonkeysCreateAddons.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ControlsGameTests {
	private static final String COURSE = "trade_bot_course";

	private ControlsGameTests() {}

	public static void register(RegisterGameTestsEvent event) {
		event.register(ControlsGameTests.class);
	}

	/** A real (not fake) server player that records the screen it was asked to open instead of sending it. */
	private static final class Opener extends ServerPlayer {
		@Nullable
		MenuProvider opened;

		Opener(GameTestHelper helper) {
			super(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "opener"),
				ClientInformation.createDefault());
			// A connection to nowhere, for the slot packets an item handed back sends; the player never joins the
			// server (another mod's join sync throws for a mock player)
			Connection link = new Connection(PacketFlow.SERVERBOUND);
			new EmbeddedChannel(link);
			new ServerGamePacketListenerImpl(helper.getLevel().getServer(), link, this,
				CommonListenerCookie.createInitial(getGameProfile(), false));
		}

		@Override
		public OptionalInt openMenu(@Nullable MenuProvider provider) {
			opened = provider;
			return OptionalInt.empty();
		}

		@Override
		public OptionalInt openMenu(@Nullable MenuProvider provider, Consumer<RegistryFriendlyByteBuf> extraData) {
			opened = provider;
			return OptionalInt.empty();
		}

	}

	/** Uses the block at {@code pos} on the given face, as a right-click there would. */
	private static void use(GameTestHelper helper, BlockPos pos, Player player, Direction face) {
		BlockPos abs = helper.absolutePos(pos);
		helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(abs).relative(face, 0.5), face, abs, false));
	}

	private static ItemStack wrench() {
		return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "wrench")));
	}

	private static BlockState facing(Block block, Direction facing) {
		return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
	}

	/** Pens, cages, fish tanks, the harvester, the dripstone generator and the Wellspring open on an empty hand. */
	@GameTest(template = COURSE)
	public static void emptyHandOpensItemScreens(GameTestHelper helper) {
		Block[] blocks = { ModBlocks.ANIMAL_PEN.get(), ModBlocks.BRASS_ANIMAL_PEN.get(), ModBlocks.MONSTER_CAGE.get(),
			ModBlocks.FLOODED_MONSTER_CAGE.get(), ModBlocks.FISH_TANK.get(), ModBlocks.AUTO_HARVESTER.get(),
			ModBlocks.POINTED_DRIPSTONE_GENERATOR.get(), ModBlocks.WELLSPRING.get(), ModBlocks.VILLAGER_BREEDER.get(),
			ModBlocks.VILLAGER_NURSERY.get() };
		for (int i = 0; i < blocks.length; i++) {
			BlockPos pos = new BlockPos(i % 5, 2, 1 + i / 5 * 2);
			BlockState state = blocks[i].defaultBlockState();
			if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
				state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
			helper.setBlock(pos, state);
			Opener player = new Opener(helper);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			use(helper, pos, player, Direction.NORTH);
			if (player.opened == null || player.opened != helper.getBlockEntity(pos))
				helper.fail(blocks[i].getDescriptionId() + ": an empty hand opened " + player.opened, pos);

			// Holding something it has no use for opens nothing
			Opener holding = new Opener(helper);
			holding.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
			use(helper, pos, holding, Direction.NORTH);
			if (holding.opened != null)
				helper.fail(blocks[i].getDescriptionId() + ": cobblestone in hand opened its screen", pos);

			// A Deployer's fake player never opens one (it would hold it open forever)
			FakePlayer fake = FakePlayerFactory.getMinecraft(helper.getLevel());
			fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			fake.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
			use(helper, pos, fake, Direction.NORTH);
			if (fake.containerMenu != fake.inventoryMenu)
				helper.fail(blocks[i].getDescriptionId() + ": a fake player opened " + fake.containerMenu, pos);
		}
		helper.succeed();
	}

	/** With the main hand empty, something in the off hand the block takes is used on it instead of opening the screen. */
	@GameTest(template = COURSE)
	public static void offHandItemIsUsedBeforeTheScreen(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, facing(ModBlocks.POINTED_DRIPSTONE_GENERATOR.get(), Direction.NORTH));
		Opener player = new Opener(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.POINTED_DRIPSTONE, 4));
		use(helper, pos, player, Direction.NORTH);
		if (player.opened != null)
			helper.fail("the screen opened instead of the off-hand dripstone seeding it", pos);
		if (player.getOffhandItem().getCount() == 4)
			helper.fail("the off-hand Pointed Dripstone wasn't used", pos);
		// Something it doesn't take, in the off hand, leaves the screen to open
		Opener other = new Opener(helper);
		other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		other.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
		use(helper, pos, other, Direction.NORTH);
		if (other.opened == null)
			helper.fail("a torch in the off hand kept the screen shut", pos);
		helper.succeed();
	}

	/**
	 * The wrench turns them a quarter clockwise from any face: the top, a side or the front (Create's own rule does
	 * nothing on a side, which played as a broken wrench). It opens nothing.
	 */
	@GameTest(template = COURSE)
	public static void wrenchTurnsMachines(GameTestHelper helper) {
		Block[] blocks = { ModBlocks.ANIMAL_PEN.get(), ModBlocks.MONSTER_CAGE.get(), ModBlocks.FISH_TANK.get(),
			ModBlocks.AUTO_HARVESTER.get(), ModBlocks.POINTED_DRIPSTONE_GENERATOR.get(), ModBlocks.CRAFTING_BARREL.get(),
			ModBlocks.VILLAGER_BREEDER.get(), ModBlocks.VILLAGER_NURSERY.get() };
		for (int i = 0; i < blocks.length; i++) {
			BlockPos pos = new BlockPos(i % 5, 2, 1 + i / 5 * 2);
			helper.setBlock(pos, facing(blocks[i], Direction.NORTH));
			Opener player = new Opener(helper);
			player.setItemInHand(InteractionHand.MAIN_HAND, wrench());
			// top: north -> east; a side (north, now its left): east -> south; its front (south): south -> west
			Direction[] faces = { Direction.UP, Direction.NORTH, Direction.SOUTH };
			Direction[] expected = { Direction.EAST, Direction.SOUTH, Direction.WEST };
			for (int j = 0; j < faces.length; j++) {
				use(helper, pos, player, faces[j]);
				if (player.opened != null)
					helper.fail(blocks[i].getDescriptionId() + ": the wrench opened " + player.opened, pos);
				Direction now = helper.getBlockState(pos).getValue(BlockStateProperties.HORIZONTAL_FACING);
				if (now != expected[j])
					helper.fail(blocks[i].getDescriptionId() + ": wrenched on " + faces[j] + " it faces " + now + ", not " + expected[j], pos);
			}
		}
		helper.succeed();
	}

	/** An upgraded barrel faces any way: the wrench on a side turns it about that side, as Create's turns its own. */
	@GameTest(template = COURSE)
	public static void wrenchTurnsUpgradedBarrel(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, ModBlocks.UPGRADED_BARREL.get().defaultBlockState()
			.setValue(UpgradedBarrelBlock.FACING, Direction.UP).setValue(UpgradedBarrelBlock.TIER, ChestTier.IRON));
		Opener player = new Opener(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, wrench());
		use(helper, pos, player, Direction.NORTH);
		if (player.opened != null)
			helper.fail("the wrench opened " + player.opened, pos);
		if (helper.getBlockState(pos).getValue(UpgradedBarrelBlock.FACING).getAxis() == Direction.Axis.Y)
			helper.fail("the barrel still faces " + helper.getBlockState(pos).getValue(UpgradedBarrelBlock.FACING), pos);
		helper.succeed();
	}

	/** A single upgraded chest turns a quarter; the wrench never opens it. */
	@GameTest(template = COURSE)
	public static void wrenchTurnsSingleChest(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, facing(ModBlocks.UPGRADED_CHEST.get(), Direction.NORTH));
		ModBlocks.UPGRADED_CHEST.get().setPlacedBy(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos), null, ItemStack.EMPTY);
		Opener player = new Opener(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, wrench());
		use(helper, pos, player, Direction.UP);
		if (player.opened != null)
			helper.fail("the wrench opened " + player.opened, pos);
		if (helper.getBlockState(pos).getValue(UpgradedChestBlock.FACING) != Direction.EAST)
			helper.fail("faces " + helper.getBlockState(pos).getValue(UpgradedChestBlock.FACING) + ", not east", pos);
		// On a side it turns too
		use(helper, pos, player, Direction.SOUTH);
		if (helper.getBlockState(pos).getValue(UpgradedChestBlock.FACING) != Direction.SOUTH)
			helper.fail("wrenched on a side it faces " + helper.getBlockState(pos).getValue(UpgradedChestBlock.FACING) + ", not south", pos);
		helper.succeed();
	}

	/** A double chest turns half a turn about its middle: both halves stay put, still paired, with their contents. */
	@GameTest(template = COURSE)
	public static void wrenchTurnsDoubleChestAboutItsMiddle(GameTestHelper helper) {
		// Facing north, the LEFT half pairs with the half east of it (clockwise of its facing), as vanilla
		BlockPos left = new BlockPos(2, 2, 2), right = left.east();
		BlockState base = facing(ModBlocks.UPGRADED_CHEST.get(), Direction.NORTH).setValue(UpgradedChestBlock.TIER, ChestTier.GOLD);
		helper.setBlock(left, base.setValue(UpgradedChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(right, base.setValue(UpgradedChestBlock.TYPE, ChestType.RIGHT));
		ModBlocks.UPGRADED_CHEST.get().setPlacedBy(helper.getLevel(), helper.absolutePos(left), helper.getBlockState(left), null, ItemStack.EMPTY);
		if (!(helper.getBlockEntity(left) instanceof UpgradedChestBlockEntity leftChest)
			|| !(helper.getBlockEntity(right) instanceof UpgradedChestBlockEntity rightChest)) {
			helper.fail("no chest block entities");
			return;
		}
		leftChest.setItem(0, new ItemStack(Items.DIAMOND, 200));
		rightChest.setItem(0, new ItemStack(Items.EMERALD, 7));

		Opener player = new Opener(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, wrench());
		use(helper, right, player, Direction.UP);
		if (player.opened != null)
			helper.fail("the wrench opened " + player.opened, right);

		BlockState l = helper.getBlockState(left), r = helper.getBlockState(right);
		if (l.getValue(UpgradedChestBlock.FACING) != Direction.SOUTH || r.getValue(UpgradedChestBlock.FACING) != Direction.SOUTH)
			helper.fail("faces " + l.getValue(UpgradedChestBlock.FACING) + " / " + r.getValue(UpgradedChestBlock.FACING) + ", not south");
		// Facing south, the west half is now the RIGHT one
		if (l.getValue(UpgradedChestBlock.TYPE) != ChestType.RIGHT || r.getValue(UpgradedChestBlock.TYPE) != ChestType.LEFT)
			helper.fail("halves are " + l.getValue(UpgradedChestBlock.TYPE) + " / " + r.getValue(UpgradedChestBlock.TYPE));
		if (ChestUpgrades.halves(helper.getLevel(), helper.absolutePos(left), l).size() != 2)
			helper.fail("the halves came apart");
		if (helper.getBlockEntity(left) != leftChest || leftChest.getItem(0).getCount() != 200
			|| !leftChest.getItem(0).is(Items.DIAMOND) || !rightChest.getItem(0).is(Items.EMERALD))
			helper.fail("the contents moved or were lost");
		helper.succeed();
	}
	// ---------------------------------------------------------------- the upgrade pocket

	/** A single upgraded chest at {@code pos} that holds its own upgrade, as one converted from a vanilla chest. */
	private static UpgradedChestBlockEntity chest(GameTestHelper helper, BlockPos pos, ChestTier tier) {
		helper.setBlock(pos, facing(ModBlocks.UPGRADED_CHEST.get(), Direction.NORTH).setValue(UpgradedChestBlock.TIER, tier));
		ModBlocks.UPGRADED_CHEST.get().setPlacedBy(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos), null, ItemStack.EMPTY);
		return (UpgradedChestBlockEntity) helper.getBlockEntity(pos);
	}

	/** The chest's screen as a right-click opens it, with its pocket, open for {@code player}. */
	private static UpgradedChestMenu open(GameTestHelper helper, Opener player, UpgradedChestBlockEntity chest) {
		UpgradedChestMenu menu = new UpgradedChestMenu(1, player.getInventory(), chest, chest.getContainerSize() / 9,
			chest.getTier(), chest.getBlockPos());
		player.containerMenu = menu;
		return menu;
	}

	/** Taking the upgrade out of the pocket gives a vanilla chest with the items, the upgrade, and the chest opened again. */
	@GameTest(template = COURSE)
	public static void pocketTakesTheUpgradeOut(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.GOLD);
		chest.setItem(4, new ItemStack(Items.COBBLESTONE, 64));
		Opener player = new Opener(helper);
		UpgradedChestMenu menu = open(helper, player, chest);
		UpgradePocket pocket = menu.pocket();
		if (pocket == null || !pocket.slot().getItem().is(ChestTier.GOLD.upgradeItem())) {
			helper.fail("the pocket doesn't hold the Gold upgrade");
			return;
		}
		menu.clicked(pocket.slot().index, 0, ClickType.PICKUP, player);
		if (!helper.getBlockState(pos).is(Blocks.CHEST))
			helper.fail("still " + helper.getBlockState(pos) + " after taking the upgrade out", pos);
		// (turning back packs the stacks into the first slots)
		if (!(helper.getBlockEntity(pos) instanceof ChestBlockEntity vanilla) || vanilla.countItem(Items.COBBLESTONE) != 64)
			helper.fail("the cobblestone didn't stay in the chest", pos);
		if (!menu.getCarried().is(ChestTier.GOLD.upgradeItem()))
			helper.fail("the upgrade isn't on the cursor: " + menu.getCarried());
		if (player.opened == null)
			helper.fail("the vanilla chest wasn't opened again");
		helper.succeed();
	}

	/** Putting another tier in swaps it: the chest takes the new one, the old one comes back on the cursor. */
	@GameTest(template = COURSE)
	public static void pocketSwapsTiers(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.GOLD);
		Opener player = new Opener(helper);
		UpgradedChestMenu menu = open(helper, player, chest);
		menu.setCarried(new ItemStack(ChestTier.DIAMOND.upgradeItem()));
		menu.clicked(menu.pocket().slot().index, 0, ClickType.PICKUP, player);
		if (helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.DIAMOND)
			helper.fail("tier " + helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) + " after putting Diamond in", pos);
		// on the cursor, or in the inventory if the screen closed first (a tier change closes every screen on the chest)
		if (!menu.getCarried().is(ChestTier.GOLD.upgradeItem()) && player.getInventory().countItem(ChestTier.GOLD.upgradeItem()) != 1)
			helper.fail("the Gold upgrade didn't come back: " + menu.getCarried());
		if (player.opened == null)
			helper.fail("the chest wasn't opened again for its new slots");
		helper.succeed();
	}

	/** Every stack a {@code size} the vanilla chest can't hold, in all 27 slots: too full to take the upgrade out. */
	private static void overfill(UpgradedChestBlockEntity chest, int size) {
		for (int i = 0; i < 27; i++)
			chest.setItem(i, new ItemStack(Items.COBBLESTONE, size));
	}

	private static int upgrades(Opener player, ChestTier tier) {
		return player.getInventory().countItem(tier.upgradeItem())
			+ (player.containerMenu.getCarried().is(tier.upgradeItem()) ? player.containerMenu.getCarried().getCount() : 0);
	}

	/**
	 * A shift-click on the pocket with an upgrade on the cursor is still a take-out, and refused when it doesn't fit:
	 * it once reverted the chest anyway and threw away what didn't fit.
	 */
	@GameTest(template = COURSE)
	public static void pocketShiftClickWithAnUpgradeHeldStillRefuses(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.GOLD);
		overfill(chest, 128);
		Opener player = new Opener(helper);
		UpgradedChestMenu menu = open(helper, player, chest);
		menu.setCarried(new ItemStack(ChestTier.GOLD.upgradeItem()));
		menu.clicked(menu.pocket().slot().index, 0, ClickType.QUICK_MOVE, player);
		if (!helper.getBlockState(pos).is(ModBlocks.UPGRADED_CHEST.get())
			|| helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.GOLD)
			helper.fail("an over-full chest was turned back: " + helper.getBlockState(pos), pos);
		int cobble = helper.getBlockEntity(pos) instanceof net.minecraft.world.Container c ? c.countItem(Items.COBBLESTONE) : -1;
		if (cobble != 27 * 128)
			helper.fail(cobble + " cobblestone left of " + 27 * 128, pos);
		if (upgrades(player, ChestTier.GOLD) != 1)
			helper.fail("the player has " + upgrades(player, ChestTier.GOLD) + " Gold upgrades, not the 1 they held");
		helper.succeed();
	}

	/** A number-key swap brings a fitting upgrade in even when the chest is too full to take its own out alone. */
	@GameTest(template = COURSE)
	public static void pocketNumberKeySwapsWhenTooFull(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.GOLD);
		overfill(chest, 128);
		Opener player = new Opener(helper);
		player.getInventory().setItem(0, new ItemStack(ChestTier.DIAMOND.upgradeItem()));
		UpgradedChestMenu menu = open(helper, player, chest);
		menu.clicked(menu.pocket().slot().index, 0, ClickType.SWAP, player);
		if (helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.DIAMOND)
			helper.fail("tier " + helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) + " after swapping Diamond in", pos);
		if (upgrades(player, ChestTier.GOLD) != 1 || upgrades(player, ChestTier.DIAMOND) != 0)
			helper.fail("the player has " + upgrades(player, ChestTier.GOLD) + " Gold and " + upgrades(player, ChestTier.DIAMOND)
				+ " Diamond upgrades, not 1 and 0");
		helper.succeed();
	}

	/** Several upgrades on the cursor: one goes in, the rest stay, and the old one comes back. */
	@GameTest(template = COURSE)
	public static void pocketSwapsOneFromAStack(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.IRON);
		Opener player = new Opener(helper);
		UpgradedChestMenu menu = open(helper, player, chest);
		menu.setCarried(new ItemStack(ChestTier.DIAMOND.upgradeItem(), 2));
		menu.clicked(menu.pocket().slot().index, 0, ClickType.PICKUP, player);
		if (helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.DIAMOND)
			helper.fail("tier " + helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) + " after putting Diamond in", pos);
		if (upgrades(player, ChestTier.DIAMOND) != 1 || upgrades(player, ChestTier.IRON) != 1)
			helper.fail("the player has " + upgrades(player, ChestTier.DIAMOND) + " Diamond and " + upgrades(player, ChestTier.IRON)
				+ " Iron upgrades, not 1 and 1");
		helper.succeed();
	}

	/**
	 * Outside a click the pocket can't be taken from (JEI's recipe transfer reaches slots directly), and a change made
	 * to it some other way is undone at the next sync rather than applied or lost.
	 */
	@GameTest(template = COURSE)
	public static void pocketOnlyChangesInAClick(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.IRON);
		Opener player = new Opener(helper);
		UpgradedChestMenu menu = open(helper, player, chest);
		Slot slot = menu.pocket().slot();
		if (slot.mayPickup(player) || !slot.safeTake(1, 1, player).isEmpty())
			helper.fail("the pocket gave its upgrade up outside a click");
		menu.broadcastChanges();
		if (helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.IRON || upgrades(player, ChestTier.IRON) != 0)
			helper.fail("the Iron upgrade left the chest outside a click");

		// Emptied behind its back while too full: the chest keeps its tier and every stack
		overfill(chest, 128);
		slot.set(ItemStack.EMPTY);
		menu.broadcastChanges();
		if (!helper.getBlockState(pos).is(ModBlocks.UPGRADED_CHEST.get())
			|| helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.IRON)
			helper.fail("a pocket emptied outside a click turned the chest back: " + helper.getBlockState(pos), pos);
		if (!slot.getItem().is(ChestTier.IRON.upgradeItem()))
			helper.fail("the pocket shows " + slot.getItem() + ", not the chest's Iron upgrade");
		helper.succeed();
	}

	/** Too full for a vanilla chest: the upgrade stays in, and so does the tier. */
	@GameTest(template = COURSE)
	public static void pocketRefusesWhenTooFull(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.GOLD);
		chest.setItem(0, new ItemStack(Items.COBBLESTONE, 300));
		Opener player = new Opener(helper);
		UpgradedChestMenu menu = open(helper, player, chest);
		menu.clicked(menu.pocket().slot().index, 0, ClickType.PICKUP, player);
		menu.clicked(menu.pocket().slot().index, 0, ClickType.QUICK_MOVE, player);
		if (!helper.getBlockState(pos).is(ModBlocks.UPGRADED_CHEST.get())
			|| helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.GOLD)
			helper.fail("an over-full chest gave its upgrade up: " + helper.getBlockState(pos), pos);
		if (!menu.getCarried().isEmpty() || player.getInventory().countItem(ChestTier.GOLD.upgradeItem()) != 0)
			helper.fail("the upgrade left the pocket");
		helper.succeed();
	}

	/** An upgrade item kept in the chest, shift-clicked out, goes to the player and never into the pocket. */
	@GameTest(template = COURSE)
	public static void shiftClickSkipsThePocket(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		UpgradedChestBlockEntity chest = chest(helper, pos, ChestTier.COPPER);
		chest.setItem(0, new ItemStack(ChestTier.IRON.upgradeItem()));
		Opener player = new Opener(helper);
		UpgradedChestMenu menu = open(helper, player, chest);
		menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
		if (helper.getBlockState(pos).getValue(UpgradedChestBlock.TIER) != ChestTier.COPPER)
			helper.fail("shift-clicking an Iron upgrade out of the chest changed its tier", pos);
		if (player.getInventory().countItem(ChestTier.IRON.upgradeItem()) != 1)
			helper.fail("the Iron upgrade didn't reach the player's inventory");
		if (!menu.allowsQuickTransfer(menu.pocket().slot()))
			helper.succeed();
		else
			helper.fail("quick moves can reach the pocket");
	}

	/** A plain Crafting Barrel's pocket is empty and takes its first upgrade. */
	@GameTest(template = COURSE)
	public static void plainCraftingBarrelTakesAnUpgradeInItsPocket(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, facing(ModBlocks.CRAFTING_BARREL.get(), Direction.NORTH));
		if (!(helper.getBlockEntity(pos) instanceof CraftingBarrelBlockEntity barrel)) {
			helper.fail("no Crafting Barrel");
			return;
		}
		Opener player = new Opener(helper);
		CraftingBarrelMenu menu = new CraftingBarrelMenu(1, player.getInventory(), barrel);
		player.containerMenu = menu;
		if (menu.pocket() == null || menu.pocket().slot().hasItem())
			helper.fail("a plain barrel's pocket should be there and empty");
		menu.setCarried(new ItemStack(ChestTier.COPPER.upgradeItem()));
		menu.clicked(menu.pocket().slot().index, 0, ClickType.PICKUP, player);
		if (barrel.getTier() != ChestTier.COPPER)
			helper.fail("tier " + barrel.getTier() + " after putting Copper in", pos);
		if (!menu.getCarried().isEmpty())
			helper.fail("something came back on the cursor: " + menu.getCarried());
		helper.succeed();
	}
}
