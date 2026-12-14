package com.comedymonkey.createaddons.content;

import com.simibubi.create.content.equipment.wrench.WrenchItem;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Wrench detection: Create's wrench, or anything tagged as a wrench by other mods. */
public final class Wrenches {
	private static final TagKey<Item> WRENCH_TAG = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "tools/wrench"));

	private Wrenches() {}

	public static boolean isWrench(ItemStack stack) {
		return stack.getItem() instanceof WrenchItem || stack.is(WRENCH_TAG);
	}

	/**
	 * For a block's useItemOn when {@link #isWrench} says yes. Create's wrench is left to itself (its useOn calls the
	 * block's onWrenched, or onSneakWrenched). Another mod's wrench turns the block just as Create's would, instead of
	 * its own useOn, which may turn one half of a double chest or leave a kinetic block unlinked. Sneaking, the other
	 * wrench does its own thing (dismantling, usually).
	 */
	public static ItemInteractionResult useWrench(IWrenchable block, ItemStack stack, BlockState state, Level level,
												  Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.getItem() instanceof WrenchItem || player.isShiftKeyDown())
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		InteractionResult result = block.onWrenched(state, new UseOnContext(player, hand, hit));
		return result.consumesAction() ? ItemInteractionResult.sidedSuccess(level.isClientSide)
			: ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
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
