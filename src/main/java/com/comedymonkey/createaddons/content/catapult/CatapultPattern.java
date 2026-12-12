package com.comedymonkey.createaddons.content.catapult;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModSounds;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Spring Catapult's shape (player-catapult spec D21, D22): a Catapult Base, a Spring Cradle on it, and 4 Launch
 * Track in a straight line from the cradle at its height, in any of the four directions. Complete, it forms: the tracks
 * leave the world and live in the Base's block entity, and the ramp is drawn swinging round the cradle.
 */
public final class CatapultPattern {
	public static final int TRACKS = 4;

	private CatapultPattern() {}

	public static boolean isBase(BlockState state) {
		return state.is(ModBlocks.CATAPULT_BASE.get());
	}

	public static boolean isCradle(BlockState state) {
		return state.is(ModBlocks.SPRING_CRADLE.get());
	}

	public static boolean isTrack(BlockState state) {
		return state.is(ModBlocks.LAUNCH_TRACK.get());
	}

	public static boolean isPart(BlockState state) {
		return isBase(state) || isCradle(state) || isTrack(state);
	}

	/** A part was placed at {@code pos}: forms every catapult it completes. */
	public static void tryFormAround(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (isBase(state))
			tryForm(level, pos);
		else if (isCradle(state))
			tryForm(level, pos.below());
		else if (isTrack(state))
			for (Direction d : Direction.Plane.HORIZONTAL)
				for (int k = 1; k <= TRACKS; k++) {
					BlockPos cradle = pos.relative(d.getOpposite(), k);
					if (isCradle(level.getBlockState(cradle)) && tryForm(level, cradle.below()))
						return;
				}
	}

	/** Forms the catapult on this Base if the pattern is complete; true if it did. */
	public static boolean tryForm(Level level, BlockPos base) {
		if (level.isClientSide || !isBase(level.getBlockState(base)) || !(level.getBlockEntity(base) instanceof CatapultBaseBlockEntity be)
			|| be.formed())
			return false;
		BlockPos cradle = base.above();
		BlockState cradleState = level.getBlockState(cradle);
		if (!isCradle(cradleState) || cradleState.getValue(SpringCradleBlock.FORMED))
			return false;
		Direction towards = completeDirection(level, cradle, cradleState.getValue(SpringCradleBlock.FACING));
		if (towards == null)
			return false;
		for (int i = 1; i <= TRACKS; i++)
			level.setBlock(cradle.relative(towards, i), Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(cradle, cradleState.setValue(SpringCradleBlock.FORMED, true).setValue(SpringCradleBlock.FACING, towards), 3);
		be.form(towards);
		level.playSound(null, cradle, ModSounds.catapult("form"), SoundSource.BLOCKS, 1, 1);
		return true;
	}

	/** The direction 4 tracks run from the cradle, the way it faces first; null if none does. */
	@Nullable
	static Direction completeDirection(BlockGetter level, BlockPos cradle, Direction preferred) {
		if (tracksAlong(level, cradle, preferred) == TRACKS)
			return preferred;
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (tracksAlong(level, cradle, d) == TRACKS)
				return d;
		return null;
	}

	/** How many tracks lie in an unbroken line from the cradle that way. */
	static int tracksAlong(BlockGetter level, BlockPos cradle, Direction d) {
		int n = 0;
		while (n < TRACKS && isTrack(level.getBlockState(cradle.relative(d, n + 1))))
			n++;
		return n;
	}

	/**
	 * D22: a sneaking wrench puts it back into blocks along the nearest of the four directions to where it's aimed, if
	 * there's room for all 4 tracks; otherwise nothing happens. True if it did.
	 */
	public static boolean unform(Level level, BlockPos base) {
		if (!(level.getBlockEntity(base) instanceof CatapultBaseBlockEntity be) || !be.formed())
			return false;
		BlockPos cradle = base.above();
		Direction towards = Direction.fromYRot(be.heading());
		for (int i = 1; i <= TRACKS; i++)
			if (!level.getBlockState(cradle.relative(towards, i)).canBeReplaced())
				return false;
		if (level.isClientSide)
			return true;
		be.unform();
		BlockState track = ModBlocks.LAUNCH_TRACK.get().defaultBlockState().setValue(LaunchTrackBlock.FACING, towards);
		for (int i = 1; i <= TRACKS; i++)
			level.setBlock(cradle.relative(towards, i), track, 3);
		BlockState cradleState = level.getBlockState(cradle);
		if (isCradle(cradleState))
			level.setBlock(cradle, cradleState.setValue(SpringCradleBlock.FORMED, false).setValue(SpringCradleBlock.FACING, towards), 3);
		return true;
	}

	/**
	 * Where the parts still missing from an unformed catapult go, for the ghost (D8): the Cradle above a Base, and the
	 * tracks along the line that has most of them already (else {@code fallback}).
	 */
	public static List<BlockPos> missing(BlockGetter level, BlockPos base, Direction fallback) {
		List<BlockPos> missing = new ArrayList<>();
		BlockPos cradle = base.above();
		BlockState cradleState = level.getBlockState(cradle);
		if (!isCradle(cradleState))
			missing.add(cradle);
		else
			fallback = cradleState.getValue(SpringCradleBlock.FACING);
		if (!isBase(level.getBlockState(base)))
			missing.add(base);
		Direction best = fallback;
		int most = tracksAlong(level, cradle, fallback);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int n = tracksAlong(level, cradle, d);
			if (n > most) {
				most = n;
				best = d;
			}
		}
		for (int i = 1; i <= TRACKS; i++)
			if (!isTrack(level.getBlockState(cradle.relative(best, i))))
				missing.add(cradle.relative(best, i));
		return missing;
	}

	/**
	 * D15: whether the ramp, aimed at {@code heading} (Minecraft yaw), is clear of blocks: a circle of radius 5 round the
	 * cradle, from its height up to 4 above. Cells already found clear this tick are in {@code checked}.
	 */
	public static boolean sweepClear(Level level, BlockPos cradle, float heading, LongOpenHashSet checked) {
		double h = Math.toRadians(heading);
		double dx = -Math.sin(h), dz = Math.cos(h);
		double cx = cradle.getX() + 0.5, cz = cradle.getZ() + 0.5;
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (double r = 0.75; r <= CatapultBaseBlockEntity.SWEEP_RADIUS; r += 0.25)
			for (double side = -0.3; side <= 0.31; side += 0.3) {
				int x = (int) Math.floor(cx + dx * r - dz * side), z = (int) Math.floor(cz + dz * r + dx * side);
				if (x == cradle.getX() && z == cradle.getZ())
					continue;
				for (int k = 0; k <= CatapultBaseBlockEntity.SWEEP_HEIGHT; k++) {
					p.set(x, cradle.getY() + k, z);
					long key = p.asLong();
					if (checked.contains(key))
						continue;
					if (!level.isLoaded(p))
						return false;
					BlockState state = level.getBlockState(p);
					if (!state.getCollisionShape(level, p).isEmpty())
						return false;
					checked.add(key);
				}
			}
		return true;
	}
}
