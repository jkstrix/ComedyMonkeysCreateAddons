package com.comedymonkey.createaddons.content.backpack;

import java.util.List;

import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

/**
 * Containers over the lists a backpack's upgrades hold (the grid, the tools, the filters, the tanks' bucket slots), for
 * the screen's settings panels. On the client they're plain copies the server fills in.
 */
final class BackpackLists {
	private BackpackLists() {}

	/** A container over a live list; {@code changed} runs after every change. */
	static class Of implements Container {
		private final NonNullList<ItemStack> items;
		private final Runnable changed;
		private final int maxStack;

		Of(NonNullList<ItemStack> items, Runnable changed, int maxStack) {
			this.items = items;
			this.changed = changed;
			this.maxStack = maxStack;
		}

		@Override
		public int getContainerSize() {
			return items.size();
		}

		@Override
		public boolean isEmpty() {
			return items.stream().allMatch(ItemStack::isEmpty);
		}

		@Override
		public ItemStack getItem(int slot) {
			return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
			if (!taken.isEmpty())
				setChanged();
			return taken;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return ContainerHelper.takeItem(items, slot);
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			items.set(slot, stack);
			setChanged();
		}

		@Override
		public int getMaxStackSize() {
			return maxStack;
		}

		@Override
		public void setChanged() {
			changed.run();
		}

		@Override
		public boolean stillValid(Player player) {
			return true;
		}

		@Override
		public void clearContent() {
			for (int i = 0; i < items.size(); i++)
				items.set(i, ItemStack.EMPTY);
			setChanged();
		}
	}

	/** The Crafting Upgrade's grid, as a crafting table's (D33). */
	static final class Grid extends Of implements CraftingContainer {
		private final NonNullList<ItemStack> items;

		Grid(NonNullList<ItemStack> items, Runnable changed) {
			super(items, changed, 64);
			this.items = items;
		}

		@Override
		public int getWidth() {
			return 3;
		}

		@Override
		public int getHeight() {
			return 3;
		}

		@Override
		public List<ItemStack> getItems() {
			return List.copyOf(items);
		}

		@Override
		public void fillStackedContents(StackedContents contents) {
			for (ItemStack stack : items)
				contents.accountSimpleStack(stack);
		}
	}
}
