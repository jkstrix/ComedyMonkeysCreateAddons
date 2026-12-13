package com.comedymonkey.createaddons.content.chest;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A block that holds a chest upgrade: upgraded chests (single or double), upgraded barrels and Crafting Barrels. */
public interface TieredStorageBlock {
	/** The upgrade it holds; null for a plain Crafting Barrel, which takes upgrades but has none yet. */
	@Nullable
	ChestTier tierOf(BlockState state);

	/** The positions sharing the one upgrade: just {@code pos}, or both halves of a double chest. */
	List<BlockPos> parts(Level level, BlockPos pos, BlockState state);

	/** Changes the tier of every part. Callers check the contents fit first. */
	void setTier(Level level, BlockPos pos, ChestTier tier);

	/**
	 * Turns every part back into its vanilla block (a Crafting Barrel into a plain one), keeping the contents. Callers
	 * check they fit first.
	 */
	void revertToVanilla(Level level, BlockPos pos);
}
