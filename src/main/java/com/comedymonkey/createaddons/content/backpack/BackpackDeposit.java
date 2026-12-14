package com.comedymonkey.createaddons.content.backpack;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The Deposit Upgrade (spec D56, D69): sneak-click a container (chest, barrel, Item Vault, Crafting Barrel: anything with
 * an item inventory) with the backpack in hand, and it unloads the items that storage already holds, or that pass the
 * upgrade's Create filter. An empty filter means only what the container already holds.
 */
public final class BackpackDeposit {
	private BackpackDeposit() {}

	/** The container's item inventory at this block, if it has one. */
	@Nullable
	public static IItemHandler target(Level level, BlockPos pos, @Nullable Direction side) {
		return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
	}

	/** Unloads what belongs there; returns how many items moved. */
	public static int deposit(Level level, BackpackData data, IItemHandler target) {
		int moved = 0;
		for (int i = 0; i < data.getContainerSize(); i++) {
			ItemStack stack = data.getItem(i);
			if (stack.isEmpty() || !belongs(level, data, target, stack))
				continue;
			// in normal stacks at most, as a hopper would
			while (!stack.isEmpty()) {
				ItemStack portion = stack.copyWithCount(Math.min(stack.getCount(), stack.getMaxStackSize()));
				ItemStack left = ItemHandlerHelper.insertItemStacked(target, portion, false);
				int put = portion.getCount() - left.getCount();
				if (put <= 0)
					break;
				stack.shrink(put);
				moved += put;
			}
			if (stack.isEmpty())
				data.setItem(i, ItemStack.EMPTY);
		}
		if (moved > 0)
			data.setChanged();
		return moved;
	}

	/** Already in the container, or let through by a fitted filter. */
	private static boolean belongs(Level level, BackpackData data, IItemHandler target, ItemStack stack) {
		if (!data.filter(UpgradeKind.DEPOSIT).isEmpty() && data.passes(level, UpgradeKind.DEPOSIT, stack, false))
			return true;
		for (int i = 0; i < target.getSlots(); i++)
			if (ItemStack.isSameItemSameComponents(target.getStackInSlot(i), stack))
				return true;
		return false;
	}
}
