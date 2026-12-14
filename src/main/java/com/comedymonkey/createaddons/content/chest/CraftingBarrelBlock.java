package com.comedymonkey.createaddons.content.chest;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.content.Wrenches;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A barrel with a crafting grid on its lid (crafting barrel spec). Always upright and turned to face the player, so
 * the grid and the items lying on it read the right way round (D11). Plain when crafted; chest upgrades make it a
 * Copper (Iron...) Crafting Barrel, and taking the upgrade out makes it plain again (D10).
 */
public final class CraftingBarrelBlock extends BaseEntityBlock implements IWrenchable, TieredStorageBlock,
	com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement {
	public static final MapCodec<CraftingBarrelBlock> CODEC = simpleCodec(CraftingBarrelBlock::new);
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<CraftingBarrelTier> TIER = EnumProperty.create("tier", CraftingBarrelTier.class);
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	public CraftingBarrelBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any()
			.setValue(FACING, Direction.NORTH)
			.setValue(TIER, CraftingBarrelTier.PLAIN)
			.setValue(OPEN, false));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, TIER, OPEN);
	}

	/** Faces the player; the tier comes from the item's block-state component when it has one. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CraftingBarrelBlockEntity(pos, state);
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

	/** Scheduled by the opener counter: drops viewers that walked away and closes the lid. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof CraftingBarrelBlockEntity barrel)
			barrel.recheckOpen();
	}

	/** A wrench is left to the wrench: it turns the barrel from any face (sneaking, it dismantles). */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
											  Player player, InteractionHand hand, BlockHitResult hit) {
		if (Wrenches.isWrench(stack))
			return Wrenches.useWrench(this, stack, state, level, player, hand, hit);
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/** Right-click anywhere: storage, grid and result in one screen (spec D18). */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof CraftingBarrelBlockEntity barrel)
			serverPlayer.openMenu(barrel, buf -> barrel.writeClientSideData(null, buf));
		return InteractionResult.CONSUME;
	}

	/** Breaking drops the barrel (loot table), its upgrade, its storage and its grid (spec D14). */
	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		// Moved blocks (contraptions, physics objects) and Carry On keep their contents in the block entity data
		if (!movedByPiston && !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CraftingBarrelBlockEntity barrel) {
			UpgradedStorage.closeScreens(level, barrel);
			Containers.dropContents(level, pos, barrel);
			Containers.dropContents(level, pos, barrel.getGrid().raw());
			ChestTier tier = state.getValue(TIER).chestTier();
			if (tier != null && !barrel.upgradeTaken())
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(tier.upgradeItem()));
			level.updateNeighbourForOutputSignal(pos, this);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** The storage only, never the grid (spec D17). */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	@Override
	@SuppressWarnings("deprecation") // NeoForge's pick-block asks this one, and Create's Display Link screen calls it directly
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
		return CraftingBarrelItem.of(state.getValue(TIER));
	}

	/** Printed by a Schematicannon: what breaking it gives back, a plain Crafting Barrel and its upgrade. */
	@Override
	public com.simibubi.create.content.schematics.requirement.ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity be) {
		com.comedymonkey.createaddons.content.PrintCost cost = new com.comedymonkey.createaddons.content.PrintCost()
			.add(CraftingBarrelItem.of(CraftingBarrelTier.PLAIN));
		ChestTier tier = state.getValue(TIER).chestTier();
		if (tier != null)
			cost.add(new ItemStack(tier.upgradeItem()));
		return cost.build();
	}

	/** Netherite ones shrug off explosions. */
	@Override
	public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
		return state.getValue(TIER).blastProof() ? 1200 : super.getExplosionResistance(state, level, pos, explosion);
	}

	// ---------------------------------------------------------------- TieredStorageBlock

	@Override
	@Nullable
	public ChestTier tierOf(BlockState state) {
		return state.getValue(TIER).chestTier();
	}

	@Override
	public List<BlockPos> parts(Level level, BlockPos pos, BlockState state) {
		return List.of(pos);
	}

	@Override
	public void setTier(Level level, BlockPos pos, ChestTier tier) {
		CraftingBarrelUpgrades.setTier(level, pos, CraftingBarrelTier.of(tier));
	}

	/** A Crafting Barrel's "vanilla" form is the plain Crafting Barrel. */
	@Override
	public void revertToVanilla(Level level, BlockPos pos) {
		CraftingBarrelUpgrades.setTier(level, pos, CraftingBarrelTier.PLAIN);
		level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_REMOVE_ITEM, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 0.9f);
	}

	/** The wrench turns it a quarter clockwise from any face (see {@link Wrenches#turnClockwise}). */
	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		return Wrenches.turnClockwise(originalState);
	}
}
