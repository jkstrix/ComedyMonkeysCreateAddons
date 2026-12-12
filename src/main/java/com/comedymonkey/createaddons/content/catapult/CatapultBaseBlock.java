package com.comedymonkey.createaddons.content.catapult;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.comedymonkey.createaddons.registry.ModItems;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Catapult Base (player-catapult spec D21): the turntable under the Spring Cradle. A shaft into any side winds the
 * spring (it passes rotation on, like a gearbox); a shaft from below turns the ramp, read without being joined.
 */
public class CatapultBaseBlock extends KineticBlock implements IBE<CatapultBaseBlockEntity> {
	/** Block event: it fired, so clients play the release. */
	static final int EVENT_FIRED = 1;

	public CatapultBaseBlock(Properties properties) {
		super(properties);
	}

	@Override
	public Direction.Axis getRotationAxis(BlockState state) {
		return Direction.Axis.Y;
	}

	/** The charging shaft fits any side; the aiming shaft below is never joined (CatapultBaseBlockEntity.aimSpeed). */
	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis().isHorizontal();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		CatapultPattern.tryFormAround(level, pos);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
		super.neighborChanged(state, level, pos, block, fromPos, moving);
		withBlockEntityDo(level, pos, CatapultBaseBlockEntity::checkRedstone);
	}

	/**
	 * D22: broken (not moved), a formed catapult drops its tracks once, here, and the Cradle on it goes too. Pistons
	 * can't move it; a Create contraption can, and then nothing is dropped.
	 */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!level.isClientSide && !moving && !newState.is(this) && level.getBlockEntity(pos) instanceof CatapultBaseBlockEntity be
			&& be.formed()) {
			int tracks = be.tracks();
			be.unform();
			BlockPos cradle = pos.above();
			if (tracks > 0)
				Block.popResource(level, cradle, new ItemStack(ModItems.LAUNCH_TRACK.get(), tracks));
			if (CatapultPattern.isCradle(level.getBlockState(cradle)))
				level.destroyBlock(cradle, true);
		}
		super.onRemove(state, level, pos, newState, moving);
	}

	/** In Creative nothing drops: the catapult is taken apart quietly, then the Base breaks as any block does. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.player.Player player) {
		if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof CatapultBaseBlockEntity be && be.formed()) {
			be.unform();
			if (CatapultPattern.isCradle(level.getBlockState(pos.above())))
				level.removeBlock(pos.above(), false);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	/** D22: a sneaking wrench unforms a formed catapult back into blocks (if there's room), else picks the Base up. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof CatapultBaseBlockEntity be && be.formed())
			return CatapultPattern.unform(context.getLevel(), context.getClickedPos()) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
		return super.onSneakWrenched(state, context);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	/** The shot's block event goes on to the block entity, so clients play the release. */
	@Override
	protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
		super.triggerEvent(state, level, pos, id, param);
		return level.getBlockEntity(pos) instanceof CatapultBaseBlockEntity be && be.triggerEvent(id, param);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof CatapultBaseBlockEntity be ? be.comparatorLevel() : 0;
	}

	@Override
	public Class<CatapultBaseBlockEntity> getBlockEntityClass() {
		return CatapultBaseBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CatapultBaseBlockEntity> getBlockEntityType() {
		return ModBlockEntities.CATAPULT_BASE.get();
	}
}
