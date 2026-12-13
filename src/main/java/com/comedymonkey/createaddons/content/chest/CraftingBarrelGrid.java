package com.comedymonkey.createaddons.content.chest;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

/**
 * A Crafting Barrel's 3x3 grid. It belongs to the block, not to a screen: what is left in it stays when the screen
 * closes (crafting barrel spec D3), and every open screen shares it (D13). {@code onChange} runs after every change.
 */
public class CraftingBarrelGrid implements CraftingContainer {
	public static final int SIZE = 3;

	private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE * SIZE, ItemStack.EMPTY);
	private final Runnable onChange;
	private final Predicate<Player> stillValid;

	public CraftingBarrelGrid(Runnable onChange, Predicate<Player> stillValid) {
		this.onChange = onChange;
		this.stillValid = stillValid;
	}

	/** The client's copy in a screen: the server sends its contents, so it needs no checks of its own. */
	public static CraftingBarrelGrid client() {
		return new CraftingBarrelGrid(() -> {}, player -> true);
	}

	@Override
	public int getWidth() {
		return SIZE;
	}

	@Override
	public int getHeight() {
		return SIZE;
	}

	@Override
	public List<ItemStack> getItems() {
		return List.copyOf(items);
	}

	/** The live list, for saving and loading (no change is reported). */
	NonNullList<ItemStack> raw() {
		return items;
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
			onChange.run();
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		onChange.run();
	}

	@Override
	public void setChanged() {
		onChange.run();
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid.test(player);
	}

	@Override
	public void clearContent() {
		items.clear();
		onChange.run();
	}

	@Override
	public void fillStackedContents(StackedContents contents) {
		for (ItemStack stack : items)
			contents.accountSimpleStack(stack);
	}
}
