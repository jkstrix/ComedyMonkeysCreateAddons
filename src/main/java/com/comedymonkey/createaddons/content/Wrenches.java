package com.comedymonkey.createaddons.content;

import com.simibubi.create.content.equipment.wrench.WrenchItem;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Wrench detection: Create's wrench, or anything tagged as a wrench by other mods. */
public final class Wrenches {
	private static final TagKey<Item> WRENCH_TAG = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "tools/wrench"));

	private Wrenches() {}

	public static boolean isWrench(ItemStack stack) {
		return stack.getItem() instanceof WrenchItem || stack.is(WRENCH_TAG);
	}

	/**
	 * A sideways-facing block turned a quarter clockwise, whichever face the wrench hit. Create's own rule only turns
	 * these from the top or bottom, and does nothing on a side, which reads as the wrench not working.
	 */
	public static BlockState turnClockwise(BlockState state) {
		var facing = BlockStateProperties.HORIZONTAL_FACING;
		return state.hasProperty(facing) ? state.setValue(facing, state.getValue(facing).getClockWise()) : state;
	}
}
