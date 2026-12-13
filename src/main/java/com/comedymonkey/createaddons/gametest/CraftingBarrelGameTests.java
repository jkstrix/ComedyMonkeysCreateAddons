package com.comedymonkey.createaddons.gametest;

import java.util.UUID;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.chest.ChestTier;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelBlock;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelBlockEntity;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelTier;
import com.comedymonkey.createaddons.content.chest.TieredStorageBlock;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Crafting Barrel (design/specs/crafting-barrel.md): refill order, the shift-click cap, one grid shared by every
 * screen, what breaking it drops, and upgrades that leave the grid alone. Built on the empty Trade Bot course. Run them
 * headless with {@code ./gradlew runGameTestServer}, or one in game with {@code /test run comedymonkeysaddons:<name>}.
 */
@GameTestHolder(ComedyMonkeysCreateAddons.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CraftingBarrelGameTests {
	private static final String COURSE = "trade_bot_course";
	private static final BlockPos AT = new BlockPos(4, 1, 4);

	private CraftingBarrelGameTests() {}

	public static void register(RegisterGameTestsEvent event) {
		event.register(CraftingBarrelGameTests.class);
	}

	/** Taking the result refills the grid from the barrel first, then the player (D9). */
	@GameTest(template = COURSE)
	public static void craftingBarrelRefillsFromBarrelThenPlayer(GameTestHelper helper) {
		CraftingBarrelBlockEntity barrel = place(helper, CraftingBarrelTier.PLAIN);
		sticksRecipe(barrel, 1);
		barrel.setItem(0, new ItemStack(Items.OAK_PLANKS, 1));
		FakePlayer player = player(helper, "crafter");
		player.getInventory().add(new ItemStack(Items.OAK_PLANKS, 5));
		helper.getLevel().addNewPlayer(player);
		try {
			CraftingBarrelMenu menu = open(player, barrel);
			if (!menu.getSlot(menu.resultIndex()).getItem().is(Items.STICK))
				helper.fail("the grid's recipe shows no sticks when the screen opens");
			menu.clicked(menu.resultIndex(), 0, ClickType.PICKUP, player);
			if (!menu.getCarried().is(Items.STICK) || menu.getCarried().getCount() != 4)
				helper.fail("took " + menu.getCarried() + " instead of 4 sticks");
			if (barrel.getGrid().getItem(0).getCount() != 1 || barrel.getGrid().getItem(3).getCount() != 1)
				helper.fail("the grid wasn't refilled: " + barrel.getGrid().getItems());
			if (!barrel.getItem(0).isEmpty())
				helper.fail("the barrel's plank wasn't used first");
			if (player.getInventory().countItem(Items.OAK_PLANKS) != 4)
				helper.fail("the player gave " + (5 - player.getInventory().countItem(Items.OAK_PLANKS)) + " planks, not 1");
			if (!menu.getSlot(menu.resultIndex()).getItem().is(Items.STICK))
				helper.fail("the refilled grid shows no result");
			menu.setCarried(ItemStack.EMPTY);
			menu.removed(player);
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Shift-clicking the result crafts what the grid holds, refills once and stops, however much is stored (D9). */
	@GameTest(template = COURSE)
	public static void craftingBarrelShiftClickCraftsOneGridsWorth(GameTestHelper helper) {
		CraftingBarrelBlockEntity barrel = place(helper, CraftingBarrelTier.PLAIN);
		sticksRecipe(barrel, 2);
		barrel.setItem(0, new ItemStack(Items.OAK_PLANKS, 10));
		FakePlayer player = player(helper, "crafter");
		helper.getLevel().addNewPlayer(player);
		try {
			CraftingBarrelMenu menu = open(player, barrel);
			menu.clicked(menu.resultIndex(), 0, ClickType.QUICK_MOVE, player);
			int sticks = player.getInventory().countItem(Items.STICK);
			if (sticks != 8)
				helper.fail("shift-click made " + sticks + " sticks, not one grid's worth (8)");
			if (barrel.getGrid().getItem(0).getCount() != 2 || barrel.getGrid().getItem(3).getCount() != 2)
				helper.fail("the grid wasn't refilled once: " + barrel.getGrid().getItems());
			if (barrel.getItem(0).getCount() != 6)
				helper.fail("the barrel has " + barrel.getItem(0).getCount() + " planks left, not 6");
			menu.removed(player);
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Two players share one live grid: one fills it, the other sees the result; one crafts, both see it gone (D13). */
	@GameTest(template = COURSE)
	public static void craftingBarrelPlayersShareOneGrid(GameTestHelper helper) {
		CraftingBarrelBlockEntity barrel = place(helper, CraftingBarrelTier.PLAIN);
		FakePlayer first = player(helper, "first");
		FakePlayer second = player(helper, "second");
		helper.getLevel().addNewPlayer(first);
		helper.getLevel().addNewPlayer(second);
		try {
			CraftingBarrelMenu a = open(first, barrel);
			CraftingBarrelMenu b = open(second, barrel);
			a.getSlot(a.gridStart()).set(new ItemStack(Items.OAK_PLANKS));
			a.getSlot(a.gridStart() + 3).set(new ItemStack(Items.OAK_PLANKS));
			if (!b.getSlot(b.resultIndex()).getItem().is(Items.STICK))
				helper.fail("the second screen didn't see the first player's recipe");
			b.clicked(b.resultIndex(), 0, ClickType.PICKUP, second);
			if (!b.getCarried().is(Items.STICK))
				helper.fail("the second player couldn't take the result");
			if (!a.getSlot(a.resultIndex()).getItem().isEmpty())
				helper.fail("the first screen still offers a result after the grid was used up");
			b.setCarried(ItemStack.EMPTY);
			a.removed(first);
			b.removed(second);
		} finally {
			helper.getLevel().removePlayerImmediately(first, Entity.RemovalReason.DISCARDED);
			helper.getLevel().removePlayerImmediately(second, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Clearing the grid moves it into the barrel; what doesn't fit goes to the player (D16). */
	@GameTest(template = COURSE)
	public static void craftingBarrelClearGridFillsTheBarrel(GameTestHelper helper) {
		CraftingBarrelBlockEntity barrel = place(helper, CraftingBarrelTier.PLAIN);
		for (int i = 0; i < barrel.getContainerSize(); i++)
			barrel.setItem(i, new ItemStack(Items.COBBLESTONE, i == 0 ? 63 : 64));
		barrel.getGrid().setItem(0, new ItemStack(Items.COBBLESTONE, 2));
		barrel.getGrid().setItem(4, new ItemStack(Items.DIAMOND));
		FakePlayer player = player(helper, "crafter");
		helper.getLevel().addNewPlayer(player);
		try {
			CraftingBarrelMenu menu = open(player, barrel);
			menu.clearGrid();
			if (!barrel.getGrid().isEmpty())
				helper.fail("the grid still holds " + barrel.getGrid().getItems());
			if (barrel.getItem(0).getCount() != 64)
				helper.fail("the barrel didn't take the cobblestone it had room for");
			if (player.getInventory().countItem(Items.COBBLESTONE) != 1 || player.getInventory().countItem(Items.DIAMOND) != 1)
				helper.fail("the overflow didn't go to the player");
			menu.removed(player);
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Breaking it drops the barrel, its upgrade, its storage and its grid (D14). */
	@GameTest(template = COURSE)
	public static void craftingBarrelBreakingDropsEverything(GameTestHelper helper) {
		CraftingBarrelBlockEntity barrel = place(helper, CraftingBarrelTier.COPPER);
		barrel.setItem(0, new ItemStack(Items.COBBLESTONE, 100));
		barrel.getGrid().setItem(4, new ItemStack(Items.DIAMOND));
		// As a player breaks it: the loot table drops the block itself (helper.destroyBlock drops nothing)
		helper.getLevel().destroyBlock(helper.absolutePos(AT), true);
		helper.assertItemEntityPresent(ModItems.CRAFTING_BARREL.get(), AT, 2);
		helper.assertItemEntityPresent(ModItems.COPPER_CHEST_UPGRADE.get(), AT, 2);
		helper.assertItemEntityPresent(Items.DIAMOND, AT, 2);
		helper.assertItemEntityCountIs(Items.COBBLESTONE, AT, 2, 100);
		helper.succeed();
	}

	/** Chest upgrades raise its tier and hand back the old one; taking it out leaves a plain one. The grid stays (D2, D10). */
	@GameTest(template = COURSE)
	public static void craftingBarrelUpgradesKeepTheGrid(GameTestHelper helper) {
		CraftingBarrelBlockEntity barrel = place(helper, CraftingBarrelTier.PLAIN);
		barrel.getGrid().setItem(0, new ItemStack(Items.IRON_INGOT));
		barrel.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
		FakePlayer player = player(helper, "upgrader");

		use(helper, player, new ItemStack(ModItems.COPPER_CHEST_UPGRADE.get()));
		if (tier(helper) != CraftingBarrelTier.COPPER)
			helper.fail("a Copper upgrade made it " + tier(helper));
		use(helper, player, new ItemStack(ModItems.DIAMOND_CHEST_UPGRADE.get()));
		if (tier(helper) != CraftingBarrelTier.DIAMOND)
			helper.fail("a Diamond upgrade made it " + tier(helper));
		if (player.getInventory().countItem(ModItems.COPPER_CHEST_UPGRADE.get()) != 1)
			helper.fail("the Copper upgrade wasn't handed back");
		CraftingBarrelBlockEntity upgraded = (CraftingBarrelBlockEntity) helper.getBlockEntity(AT);
		if (upgraded.getContainerSize() != ChestTier.DIAMOND.slots())
			helper.fail("Diamond didn't double the slots");

		((TieredStorageBlock) ModBlocks.CRAFTING_BARREL.get()).revertToVanilla(helper.getLevel(), helper.absolutePos(AT));
		if (tier(helper) != CraftingBarrelTier.PLAIN)
			helper.fail("taking the upgrade out made it " + tier(helper));
		CraftingBarrelBlockEntity plain = (CraftingBarrelBlockEntity) helper.getBlockEntity(AT);
		if (!plain.getGrid().getItem(0).is(Items.IRON_INGOT) || !plain.getItem(0).is(Items.COBBLESTONE))
			helper.fail("the grid or the storage was lost on the way");
		helper.succeed();
	}

	// ---------------------------------------------------------------- helpers

	private static CraftingBarrelBlockEntity place(GameTestHelper helper, CraftingBarrelTier tier) {
		helper.setBlock(AT, ModBlocks.CRAFTING_BARREL.get().defaultBlockState()
			.setValue(CraftingBarrelBlock.TIER, tier));
		return (CraftingBarrelBlockEntity) helper.getBlockEntity(AT);
	}

	/** Planks in the left column's top two cells: sticks. */
	private static void sticksRecipe(CraftingBarrelBlockEntity barrel, int count) {
		barrel.getGrid().setItem(0, new ItemStack(Items.OAK_PLANKS, count));
		barrel.getGrid().setItem(3, new ItemStack(Items.OAK_PLANKS, count));
	}

	private static CraftingBarrelTier tier(GameTestHelper helper) {
		return helper.getBlockState(AT).getValue(CraftingBarrelBlock.TIER);
	}

	private static FakePlayer player(GameTestHelper helper, String name) {
		FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 6)));
		player.moveTo(at.x, at.y, at.z, 0, 0);
		return player;
	}

	private static CraftingBarrelMenu open(FakePlayer player, CraftingBarrelBlockEntity barrel) {
		CraftingBarrelMenu menu = new CraftingBarrelMenu(1, player.getInventory(), barrel);
		player.containerMenu = menu;
		return menu;
	}

	private static void use(GameTestHelper helper, FakePlayer player, ItemStack upgrade) {
		player.setItemInHand(InteractionHand.MAIN_HAND, upgrade);
		BlockPos pos = helper.absolutePos(AT);
		upgrade.getItem().onItemUseFirst(upgrade, new UseOnContext(player, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
	}
}
