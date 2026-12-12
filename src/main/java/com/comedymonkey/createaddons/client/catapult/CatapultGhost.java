package com.comedymonkey.createaddons.client.catapult;

import java.util.List;

import com.comedymonkey.createaddons.content.catapult.CatapultBaseBlockEntity;
import com.comedymonkey.createaddons.content.catapult.CatapultPattern;
import com.comedymonkey.createaddons.content.catapult.SpringCradleBlock;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Player-catapult spec D8: looking at a Catapult Base or Spring Cradle that isn't a catapult yet outlines where the
 * missing parts go: the Cradle on the Base, the Base under the Cradle, and the 4 Launch Track in a line from the cradle
 * (along the line that has most of them already, else the way the cradle faces or you look).
 */
public final class CatapultGhost {
	private static final int COLOUR = 0x8A9AAA;
	private static final String KEY = "comedymonkeysaddons_catapult_ghost_";

	private CatapultGhost() {}

	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.isPaused())
			return;
		HitResult hit = mc.hitResult;
		if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK)
			return;
		BlockPos pos = blockHit.getBlockPos();
		BlockState state = mc.level.getBlockState(pos);
		BlockPos base;
		if (CatapultPattern.isBase(state))
			base = pos;
		else if (CatapultPattern.isCradle(state) && !state.getValue(SpringCradleBlock.FORMED))
			base = pos.below();
		else
			return;
		if (mc.level.getBlockEntity(base) instanceof CatapultBaseBlockEntity be && be.formed())
			return;
		Direction facing = mc.player.getDirection();
		List<BlockPos> missing = CatapultPattern.missing(mc.level, base, facing);
		Direction tracks = trackDirection(missing, base.above());
		for (int i = 0; i < missing.size(); i++) {
			BlockPos p = missing.get(i);
			boolean track = !p.equals(base) && !p.equals(base.above());
			AABB box = track ? trackBox(p, tracks) : new AABB(p);
			Outliner.getInstance().showAABB(KEY + i, box).colored(COLOUR).lineWidth(1 / 16f);
		}
	}

	private static Direction trackDirection(List<BlockPos> missing, BlockPos cradle) {
		for (BlockPos p : missing)
			for (Direction d : Direction.Plane.HORIZONTAL)
				for (int i = 1; i <= CatapultPattern.TRACKS; i++)
					if (p.equals(cradle.relative(d, i)))
						return d;
		return Direction.NORTH;
	}

	/** A track's own shape, a flat deck in the top of its block. */
	private static AABB trackBox(BlockPos p, Direction along) {
		double x = p.getX(), y = p.getY(), z = p.getZ();
		return along.getAxis() == Direction.Axis.Z ? new AABB(x + 3 / 16.0, y + 10 / 16.0, z, x + 13 / 16.0, y + 1, z + 1)
			: new AABB(x, y + 10 / 16.0, z + 3 / 16.0, x + 1, y + 1, z + 13 / 16.0);
	}
}
