package com.comedymonkey.createaddons.content.backpack;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.content.Wrenches;
import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Backpack set down in the world (spec D43): it faces whoever placed it and can stand in water. Right-click opens it
 * (with a zip, D50); sneak-right-click with an empty hand picks it up and puts it on if the back slot is free. The
 * face swings open like a clamshell while anyone has it open (brief, Builder Notes 1). Drawn by its renderer, so the
 * dye and tier tint the one model.
 */
public final class BackpackBlock extends BaseEntityBlock implements SimpleWaterloggedBlock, IWrenchable {
	public static final MapCodec<BackpackBlock> CODEC = simpleCodec(properties -> new BackpackBlock(BackpackTier.PLAIN, properties));
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	/** An LED Light Upgrade switched on: a placed pack is a level 15 light (D85). */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	/** The pack standing on its base, straps included: 10 × 12 × 7 px (brief, Forms). */
	private static final VoxelShape NORTH_SOUTH = box(3, 0, 4.5, 13, 12, 11.5);
	private static final VoxelShape EAST_WEST = box(4.5, 0, 3, 11.5, 12, 13);

	private final BackpackTier tier;

	public BackpackBlock(BackpackTier tier, Properties properties) {
		super(properties);
		this.tier = tier;
		registerDefaultState(stateDefinition.any()
			.setValue(FACING, Direction.NORTH)
			.setValue(WATERLOGGED, false)
			.setValue(OPEN, false)
			.setValue(LIT, false));
	}

	public BackpackTier tier() {
		return tier;
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, WATERLOGGED, OPEN, LIT);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
		return defaultBlockState()
			.setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(WATERLOGGED, water)
			.setValue(LIT, Backpacks.look(context.getItemInHand()).on(UpgradeKind.LED_LIGHT));
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
									 BlockPos pos, BlockPos neighbourPos) {
		if (state.getValue(WATERLOGGED))
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(FACING).getAxis() == Direction.Axis.X ? EAST_WEST : NORTH_SOUTH;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BackpackBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, ModBlockEntities.BACKPACK.get(), level.isClientSide ? BackpackBlockEntity::clientTick : BackpackBlockEntity::serverTick);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation") // BlockState.rotate inside mirror() is vanilla's own pattern
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** Scheduled by the opener counter: drops viewers that walked away and closes the face. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof BackpackBlockEntity pack)
			pack.recheckOpen();
	}

	/** A wrench turns it from any face, as every block of ours (sneaking, it's picked up as a wrench would). */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
											  Player player, InteractionHand hand, BlockHitResult hit) {
		if (Wrenches.isWrench(stack))
			return Wrenches.useWrench(this, stack, state, level, player, hand, hit);
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/** Right-click opens it; sneaking with an empty hand picks it up (D43). */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof BackpackBlockEntity pack) {
			if (player.isSecondaryUseActive())
				BackpackOpening.pickUp(serverPlayer, pack);
			else
				BackpackOpening.openPlaced(serverPlayer, pack);
		}
		return InteractionResult.CONSUME;
	}

	/** Its contents stay in the server's store under its id: breaking it drops only the pack (loot table). */
	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BackpackBlockEntity pack)
			pack.closeScreens();
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	/**
	 * Broken in creative, a pack holding anything still drops, as a shulker box does: there's no loot in creative, and its
	 * contents would be stranded under an id no item carries.
	 */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof BackpackBlockEntity pack
			&& pack.id() != null && level.getServer() != null) {
			BackpackData data = BackpackStorage.get(level.getServer()).find(pack.id());
			if (data != null && (!data.isEmpty() || data.fittedMask() != 0)) {
				net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(level,
					pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, pack.toItem());
				drop.setDefaultPickUpDelay();
				level.addFreshEntity(drop);
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	/** Creative pick-block: a fresh pack of this tier and colour, never a second key to this one's contents. */
	@Override
	@SuppressWarnings("deprecation")
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
		ItemStack stack = new ItemStack(tier.item());
		if (level.getBlockEntity(pos) instanceof BackpackBlockEntity pack && pack.dye() != null)
			stack.set(com.comedymonkey.createaddons.registry.ModDataComponents.BACKPACK_DYE.get(), pack.dye());
		return stack;
	}

	/** The Netherite pack shrugs off explosions (D49). */
	@Override
	public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
		return tier.fireproof() ? 1200 : super.getExplosionResistance(state, level, pos, explosion);
	}

	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		return Wrenches.turnClockwise(originalState);
	}
}
