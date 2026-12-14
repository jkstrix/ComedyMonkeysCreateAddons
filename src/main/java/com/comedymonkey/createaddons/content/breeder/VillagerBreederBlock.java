package com.comedymonkey.createaddons.content.breeder;

import com.comedymonkey.createaddons.content.Wrenches;
import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Villager Breeder (design/specs/villager-breeder.md): a sealed process box, sister of the Animal Pen, where two parent
 * villagers make Baby Villager items from food. The shaft goes into the back. Using a Capture Bottle with a villager, a
 * Villager item or food on it puts it straight in; anything else (an empty hand included) opens its screen, like a
 * chest (D42). The wrench only turns it and picks it up. See {@link VillagerBreederBlockEntity}.
 */
public final class VillagerBreederBlock extends KineticBlock implements IBE<VillagerBreederBlockEntity> {
	/** The front, with the window. The shaft goes into the opposite face. */
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

	public VillagerBreederBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	/** Window towards the player, like a furnace; power then has to come in from behind. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	/** Only the back takes a shaft. */
	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face == state.getValue(FACING).getOpposite();
	}

	@Override
	public Direction.Axis getRotationAxis(BlockState state) {
		return state.getValue(FACING).getAxis();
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

	/**
	 * A parent (bottled villager or Villager item) or food goes in; a wrench does its usual thing (it turns the block
	 * from any face); anything else is left to the item. An empty hand opens the screen ({@link #useWithoutItem}).
	 */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		if (Wrenches.isWrench(stack))
			return Wrenches.useWrench(this, stack, state, level, player, hand, hit);
		if (!(level.getBlockEntity(pos) instanceof VillagerBreederBlockEntity be) || !be.use(player, hand, stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * An empty hand opens the screen. Also called after an item that didn't use the block, hence the check; not for a
	 * Deployer's fake player, which would hold the screen open forever. Something in the off hand that the block takes
	 * is used on it first.
	 */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty() || player instanceof FakePlayer
			|| !(level.getBlockEntity(pos) instanceof VillagerBreederBlockEntity be))
			return InteractionResult.PASS;
		ItemInteractionResult offhand = useItemOn(player.getOffhandItem(), state, level, pos, player, InteractionHand.OFF_HAND, hit);
		if (offhand.consumesAction())
			return offhand.result();
		if (player instanceof ServerPlayer serverPlayer)
			serverPlayer.openMenu(be);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		// Moved blocks (contraptions, Aeronautics physics objects) keep their villagers
		if (!movedByPiston && !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof VillagerBreederBlockEntity be)
			be.dropContents();
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	/** How full of babies the output is (D33). */
	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof VillagerBreederBlockEntity be ? be.getComparatorOutput() : 0;
	}

	@Override
	public Class<VillagerBreederBlockEntity> getBlockEntityClass() {
		return VillagerBreederBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends VillagerBreederBlockEntity> getBlockEntityType() {
		return ModBlockEntities.VILLAGER_BREEDER.get();
	}

	/** The wrench turns it a quarter clockwise from any face (see {@link Wrenches#turnClockwise}). */
	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		return Wrenches.turnClockwise(originalState);
	}
}
