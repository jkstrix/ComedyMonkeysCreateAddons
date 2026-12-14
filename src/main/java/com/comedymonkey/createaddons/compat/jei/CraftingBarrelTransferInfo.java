package com.comedymonkey.createaddons.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu;
import com.comedymonkey.createaddons.registry.ModMenus;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * JEI's "+" on a crafting recipe, in a Crafting Barrel: fills the grid from the barrel's storage first, then the
 * player's inventory (crafting barrel spec D16). The storage has 3 or 6 rows, so the slots come from the open menu.
 */
public class CraftingBarrelTransferInfo implements IRecipeTransferInfo<CraftingBarrelMenu, RecipeHolder<CraftingRecipe>> {
	@Override
	public Class<? extends CraftingBarrelMenu> getContainerClass() {
		return CraftingBarrelMenu.class;
	}

	@Override
	public Optional<MenuType<CraftingBarrelMenu>> getMenuType() {
		return Optional.of(ModMenus.CRAFTING_BARREL.get());
	}

	@Override
	public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
		return RecipeTypes.CRAFTING;
	}

	@Override
	public boolean canHandle(CraftingBarrelMenu container, RecipeHolder<CraftingRecipe> recipe) {
		return true;
	}

	@Override
	public List<Slot> getRecipeSlots(CraftingBarrelMenu container, RecipeHolder<CraftingRecipe> recipe) {
		return container.slots.subList(container.gridStart(), container.gridStart() + 9);
	}

	/** The barrel's storage, then the player's inventory. */
	@Override
	public List<Slot> getInventorySlots(CraftingBarrelMenu container, RecipeHolder<CraftingRecipe> recipe) {
		List<Slot> slots = new ArrayList<>(container.slots.subList(0, container.gridStart()));
		// The player's 36 slots, not the upgrade pocket after them
		slots.addAll(container.slots.subList(container.firstPlayerSlot(), container.firstPlayerSlot() + 36));
		return slots;
	}
}
