package com.comedymonkey.createaddons.content.chest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.testutil.TestConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/** The Crafting Barrel's storage tiers, its saved grid, and the refill rules (crafting barrel spec D2, D3, D9). */
class CraftingBarrelBlockEntityTest {
	private static HolderLookup.Provider registries;

	@BeforeAll
	static void setUpRegistries() {
		registries = VanillaRegistries.createLookup();
	}

	@BeforeEach
	void loadConfig() {
		TestConfig.loadDefaults();
	}

	private static BlockState state(CraftingBarrelTier tier) {
		return ModBlocks.CRAFTING_BARREL.get().defaultBlockState().setValue(CraftingBarrelBlock.TIER, tier);
	}

	private static CraftingBarrelBlockEntity barrel(CraftingBarrelTier tier) {
		return ModBlockEntities.CRAFTING_BARREL.get().create(BlockPos.ZERO, state(tier));
	}

	@Test
	void plainIsAVanillaBarrelsSize() {
		CraftingBarrelBlockEntity barrel = barrel(CraftingBarrelTier.PLAIN);
		assertNull(barrel.getTier());
		assertEquals(27, barrel.getContainerSize());
		assertEquals(64, barrel.getMaxStackSize(new ItemStack(Items.STONE)));
		assertEquals(16, barrel.getMaxStackSize(new ItemStack(Items.ENDER_PEARL)));
	}

	@Test
	void upgradedTiersFollowTheChestTiers() {
		for (ChestTier tier : ChestTier.values()) {
			CraftingBarrelBlockEntity barrel = barrel(CraftingBarrelTier.of(tier));
			assertEquals(tier, barrel.getTier());
			assertEquals(tier.slots(), barrel.getContainerSize(), tier.name());
			assertEquals(64 * tier.multiplier(), barrel.getMaxStackSize(new ItemStack(Items.STONE)), tier.name());
		}
	}

	@Test
	void saveAndLoadKeepTheGridAndOversizedStacks() {
		CraftingBarrelBlockEntity barrel = barrel(CraftingBarrelTier.NETHERITE);
		barrel.getItems().set(0, new ItemStack(Items.STONE, 1024));
		barrel.getItems().set(53, new ItemStack(Items.ENDER_PEARL, 256));
		barrel.getGrid().raw().set(0, new ItemStack(Items.IRON_INGOT));
		barrel.getGrid().raw().set(8, new ItemStack(Items.STICK, 3));

		CompoundTag tag = barrel.saveWithoutMetadata(registries);
		CraftingBarrelBlockEntity loaded = barrel(CraftingBarrelTier.NETHERITE);
		loaded.loadWithComponents(tag, registries);
		for (int i = 0; i < 54; i++)
			assertTrue(ItemStack.matches(barrel.getItem(i), loaded.getItem(i)), "slot " + i);
		for (int i = 0; i < 9; i++)
			assertTrue(ItemStack.matches(barrel.getGrid().getItem(i), loaded.getGrid().getItem(i)), "grid " + i);
	}

	@Test
	void clientsGetTheGridButNotTheStorage() {
		CraftingBarrelBlockEntity barrel = barrel(CraftingBarrelTier.GOLD);
		barrel.getItems().set(0, new ItemStack(Items.STONE, 500));
		barrel.getGrid().raw().set(4, new ItemStack(Items.DIAMOND));
		CompoundTag tag = barrel.getUpdateTag(registries);
		assertTrue(tag.contains("Grid"));
		assertFalse(tag.contains("Items"));
		assertEquals(1, tag.getInt("Used"));

		CraftingBarrelBlockEntity client = barrel(CraftingBarrelTier.GOLD);
		client.handleUpdateTag(tag, registries);
		assertTrue(client.getGrid().getItem(4).is(Items.DIAMOND));
	}

	@Test
	void contentsStayOutOfItemComponents() {
		CraftingBarrelBlockEntity barrel = barrel(CraftingBarrelTier.GOLD);
		barrel.getItems().set(0, new ItemStack(Items.STONE, 500));
		assertFalse(barrel.collectComponents().has(DataComponents.CONTAINER));
	}

	@Test
	void downgradeToPlainCompactsTheStorage() {
		CraftingBarrelBlockEntity barrel = barrel(CraftingBarrelTier.DIAMOND);
		barrel.getItems().set(40, new ItemStack(Items.DIRT, 10));
		barrel.getGrid().raw().set(0, new ItemStack(Items.STICK));
		barrel.setBlockState(state(CraftingBarrelTier.PLAIN));
		assertEquals(27, barrel.getContainerSize());
		assertTrue(barrel.getItem(0).is(Items.DIRT));
		assertTrue(barrel.getGrid().getItem(0).is(Items.STICK));
	}

	// ---------------------------------------------------------------- refill

	private static CraftingBarrelGrid grid() {
		return new CraftingBarrelGrid(() -> {}, player -> true);
	}

	private static List<ItemStack> before(ItemStack... stacks) {
		List<ItemStack> list = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		for (int i = 0; i < stacks.length; i++)
			list.set(i, stacks[i]);
		return list;
	}

	@Test
	void refillTakesFromTheBarrelFirstThenThePlayer() {
		CraftingBarrelGrid grid = grid();
		SimpleContainer storage = new SimpleContainer(27);
		storage.setItem(5, new ItemStack(Items.OAK_PLANKS, 1));
		NonNullList<ItemStack> player = NonNullList.withSize(36, ItemStack.EMPTY);
		player.set(0, new ItemStack(Items.OAK_PLANKS, 10));

		// Two slots held 2 planks each and are now empty: 1 from the barrel, then 3 from the player
		boolean fromPlayer = CraftingBarrelMenu.refill(grid,
			before(new ItemStack(Items.OAK_PLANKS, 2), new ItemStack(Items.OAK_PLANKS, 2)), storage, player);
		assertTrue(fromPlayer);
		assertEquals(2, grid.getItem(0).getCount());
		assertEquals(2, grid.getItem(1).getCount());
		assertTrue(storage.getItem(5).isEmpty());
		assertEquals(7, player.get(0).getCount());
	}

	@Test
	void refillMatchesComponentsExactly() {
		CraftingBarrelGrid grid = grid();
		SimpleContainer storage = new SimpleContainer(27);
		ItemStack named = new ItemStack(Items.IRON_INGOT, 5);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
		storage.setItem(0, named);
		storage.setItem(1, new ItemStack(Items.IRON_INGOT, 5));

		CraftingBarrelMenu.refill(grid, before(new ItemStack(Items.IRON_INGOT)), storage,
			NonNullList.withSize(36, ItemStack.EMPTY));
		assertTrue(ItemStack.isSameItemSameComponents(grid.getItem(0), new ItemStack(Items.IRON_INGOT)));
		assertEquals(5, storage.getItem(0).getCount(), "the named ingots were used");
		assertEquals(4, storage.getItem(1).getCount());
	}

	@Test
	void refillLeavesARemainderAloneAndOnlyTopsUp() {
		CraftingBarrelGrid grid = grid();
		grid.raw().set(0, new ItemStack(Items.BUCKET));
		grid.raw().set(1, new ItemStack(Items.SUGAR, 1));
		SimpleContainer storage = new SimpleContainer(27);
		storage.setItem(0, new ItemStack(Items.MILK_BUCKET));
		storage.setItem(1, new ItemStack(Items.SUGAR, 10));

		CraftingBarrelMenu.refill(grid, before(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.SUGAR, 3)), storage,
			NonNullList.withSize(36, ItemStack.EMPTY));
		assertTrue(grid.getItem(0).is(Items.BUCKET), "the bucket left by the craft stays");
		assertTrue(storage.getItem(0).is(Items.MILK_BUCKET));
		assertEquals(3, grid.getItem(1).getCount());
		assertEquals(8, storage.getItem(1).getCount());
	}

	@Test
	void refillWithNothingToTakeLeavesTheSlotEmpty() {
		CraftingBarrelGrid grid = grid();
		assertFalse(CraftingBarrelMenu.refill(grid, before(new ItemStack(Items.STICK)), new SimpleContainer(27),
			NonNullList.withSize(36, ItemStack.EMPTY)));
		assertTrue(grid.getItem(0).isEmpty());
	}
}
