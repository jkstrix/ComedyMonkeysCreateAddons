package com.comedymonkey.createaddons.content.catapult;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Spring Cradle (player-catapult spec D21): sits on a Catapult Base and holds what's thrown. Formed, it's drawn by
 * the Base's renderer as the turret and ramp, so its own model is hidden; it stays solid to stand on. {@code facing} is
 * the way its tracks run.
 */
public class SpringCradleBlock extends HorizontalDirectionalBlock implements IWrenchable {
	public static final com.mojang.serialization.MapCodec<SpringCradleBlock> CODEC = simpleCodec(SpringCradleBlock::new);
	public static final BooleanProperty FORMED = BooleanProperty.create("formed");
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);
	/** Formed, up to the top of the shuttle (the seat), which sits 4 px over the block. */
	private static final VoxelShape FORMED_SHAPE = Block.box(1, 0, 1, 15, 20, 15);

	public SpringCradleBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(FORMED, false));
	}

	@Override
	protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, FORMED);
	}

	/** Its tracks run away from whoever places it. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		CatapultPattern.tryFormAround(level, pos);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return state.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(FORMED) ? FORMED_SHAPE : SHAPE;
	}

	/** Empty-handed on a formed catapult: sit on the shuttle, to be thrown from the seat. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		// not a fake player (a Deployer): it never gets up again, and Create keeps them off its seats for good reason
		if (!state.getValue(FORMED) || formedBase(level, pos) == null || player.isShiftKeyDown() || player.isPassenger()
			|| !player.getMainHandItem().isEmpty() || player instanceof net.neoforged.neoforge.common.util.FakePlayer)
			return InteractionResult.PASS;
		if (CatapultSeatEntity.at(level, pos) != null)
			return InteractionResult.FAIL; // someone's on it, or a boat is
		if (!level.isClientSide)
			CatapultSeatEntity.sit(level, pos, player);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** A boat on a formed catapult goes onto its seat, facing down the ramp, held there till it's thrown. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		CatapultBaseBlockEntity base = state.getValue(FORMED) ? formedBase(level, pos) : null;
		// vanilla boats only: a mod's boat item makes its own boat, which this can't
		if (base == null || stack.getItem().getClass() != BoatItem.class)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		// taken: the click is swallowed, so the boat isn't placed loose on the cradle instead
		if (CatapultSeatEntity.at(level, pos) != null)
			return ItemInteractionResult.CONSUME;
		if (level instanceof ServerLevel server) {
			CatapultSeatEntity.putBoat(server, pos, stack, player, base.heading());
			stack.consume(1, player);
			level.gameEvent(player, GameEvent.ENTITY_PLACE, pos.above());
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
		super.neighborChanged(state, level, pos, block, fromPos, moving);
		if (level.getBlockEntity(pos.below()) instanceof CatapultBaseBlockEntity be)
			be.checkRedstone();
	}

	/** D22: breaking a formed cradle breaks the whole catapult (the Base drops the tracks). */
	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (!level.isClientSide && !moving && !newState.is(this) && state.getValue(FORMED) && formedBase(level, pos) != null)
			level.destroyBlock(pos.below(), true);
		super.onRemove(state, level, pos, newState, moving);
	}

	/** The formed catapult this cradle sits on, or null. */
	@Nullable
	static CatapultBaseBlockEntity formedBase(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos.below()) instanceof CatapultBaseBlockEntity be && be.formed() ? be : null;
	}

	/** A formed cradle left without its formed Base (a contraption took the Base alone) shows as a plain cradle again. */
	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, net.minecraft.world.level.LevelAccessor level,
								  BlockPos pos, BlockPos neighbourPos) {
		if (direction == Direction.DOWN && state.getValue(FORMED) && !CatapultPattern.isBase(neighbour))
			return state.setValue(FORMED, false);
		return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
	}

	/** In Creative nothing drops: the catapult is taken apart quietly, then the cradle breaks as any block does. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		CatapultBaseBlockEntity be = state.getValue(FORMED) ? formedBase(level, pos) : null;
		if (!level.isClientSide && player.isCreative() && be != null) {
			be.unform();
			level.removeBlock(pos.below(), false);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		if (state.getValue(FORMED))
			return CatapultPattern.unform(context.getLevel(), context.getClickedPos().below()) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
		return IWrenchable.super.onSneakWrenched(state, context);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos.below()) instanceof CatapultBaseBlockEntity be ? be.comparatorLevel() : 0;
	}

}
