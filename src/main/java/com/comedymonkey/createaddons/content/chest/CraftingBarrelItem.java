package com.comedymonkey.createaddons.content.chest;

import com.comedymonkey.createaddons.registry.ModItems;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;

/**
 * The Crafting Barrel's item. Crafted plain; an upgraded one (pick-block, Carry On) keeps its tier in the block-state
 * component, which also places it with that tier.
 */
public class CraftingBarrelItem extends BlockItem {
	public CraftingBarrelItem(CraftingBarrelBlock block, Properties properties) {
		super(block, properties);
	}

	public static ItemStack of(CraftingBarrelTier tier) {
		ItemStack stack = new ItemStack(ModItems.CRAFTING_BARREL.get());
		if (tier != CraftingBarrelTier.PLAIN)
			stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(CraftingBarrelBlock.TIER, tier));
		return stack;
	}

	public static CraftingBarrelTier tierOf(ItemStack stack) {
		BlockItemStateProperties properties = stack.get(DataComponents.BLOCK_STATE);
		CraftingBarrelTier tier = properties == null ? null : properties.get(CraftingBarrelBlock.TIER);
		return tier == null ? CraftingBarrelTier.PLAIN : tier;
	}

	/** "Crafting Barrel", "Copper Crafting Barrel"... */
	@Override
	public Component getName(ItemStack stack) {
		return tierOf(stack).displayName();
	}
}
