package com.comedymonkey.createaddons.client.line;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.comedymonkey.createaddons.content.line.LineBlock;
import com.comedymonkey.createaddons.content.line.LineBlockEntity;
import com.comedymonkey.createaddons.content.line.LineColors;
import com.comedymonkey.createaddons.content.line.LineTier;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModDataComponents;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The lines' client hooks: their colours (tier or dye), their encasing, and the goggles' view of hidden lines. */
public final class LineClient {
	/** Hidden lines show within this many blocks of a player wearing Engineer's Goggles. */
	private static final int OUTLINE_RANGE = 16;

	private LineClient() {}

	/** The line's body is tinted its tier's colour or its dye; an encased line takes its block's colours instead. */
	public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register((state, level, pos, tint) -> {
			if (level == null || pos == null || !(level.getBlockEntity(pos) instanceof LineBlockEntity be)) {
				if (!(state.getBlock() instanceof LineBlock))
					return -1;
				LineTier tier = tierOf(state.getBlock());
				// (2: a Fluid Line's hubs and flanges)
				if (tint == 2)
					return LineColors.joint(tier, null);
				// (1: a Breaker's arm towards the other tier, even without its block entity to hand)
				return LineColors.tier(tint == 1 ? (tier == LineTier.BRASS ? LineTier.COPPER : LineTier.BRASS) : tier);
			}
			if (be.encasing() != null)
				return event.getBlockColors().getColor(be.encasing(), level, pos, tint);
			// (2: a Fluid Line's hubs and flanges, a shade darker than the pipe)
			if (tint == 2)
				return LineColors.joint(be.tier(), be.dye());
			// (1: a Breaker's arm towards a wire of the other tier, drawn in that tier's colour)
			if (tint == 1)
				return LineColors.of(be.tier() == LineTier.BRASS ? LineTier.COPPER : LineTier.BRASS, be.dye());
			return tint == 0 ? LineColors.of(be.tier(), be.dye()) : -1;
		}, lineBlocks());
	}

	public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
		event.register((stack, tint) -> tint == 0 ? 0xFF000000 | LineColors.of(tierOf(stack), stack.get(ModDataComponents.LINE_DYE.get())) : -1,
			ModItems.COPPER_FLUID_LINE.get(), ModItems.BRASS_FLUID_LINE.get(), ModItems.COPPER_POWER_LINE.get(), ModItems.BRASS_POWER_LINE.get());
	}

	private static LineTier tierOf(ItemStack stack) {
		return stack.is(ModItems.BRASS_FLUID_LINE.get()) || stack.is(ModItems.BRASS_POWER_LINE.get()) ? LineTier.BRASS : LineTier.COPPER;
	}

	private static LineTier tierOf(Block block) {
		return block == ModBlocks.BRASS_FLUID_LINE.get() || block == ModBlocks.BRASS_POWER_LINE.get() ? LineTier.BRASS : LineTier.COPPER;
	}

	private static Block[] lineBlocks() {
		return BuiltInRegistries.BLOCK.stream().filter(b -> b instanceof LineBlock).toArray(Block[]::new);
	}

	/** Wraps every line block model so an encased line draws as its block. */
	public static void wrapModels(ModelEvent.ModifyBakingResult event) {
		wrap(event, ModBlocks.COPPER_FLUID_LINE.get(), EncasedLineModel::new);
		wrap(event, ModBlocks.BRASS_FLUID_LINE.get(), EncasedLineModel::new);
		wrap(event, ModBlocks.COPPER_POWER_LINE.get(), PowerLineModel::new);
		wrap(event, ModBlocks.BRASS_POWER_LINE.get(), PowerLineModel::new);
	}

	static void wrap(ModelEvent.ModifyBakingResult event, Block block, Function<BakedModel, BakedModel> wrapper) {
		for (BlockState state : block.getStateDefinition().getPossibleStates()) {
			ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
			BakedModel model = event.getModels().get(location);
			if (model != null && !(model instanceof EncasedLineModel))
				event.getModels().put(location, wrapper.apply(model));
		}
	}

	/** A Fluid Line or Power Line in either hand. */
	static boolean holdingLine(net.minecraft.world.entity.player.Player player) {
		for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()})
			if (stack.is(ModItems.COPPER_FLUID_LINE.get()) || stack.is(ModItems.BRASS_FLUID_LINE.get()) || stack.is(ModItems.COPPER_POWER_LINE.get())
				|| stack.is(ModItems.BRASS_POWER_LINE.get()))
				return true;
		return false;
	}

	/**
	 * Wearing Engineer's Goggles and holding a line, every encased line nearby shows whole, as a faint cyan outline seen
	 * through its encasing and anything in front of it.
	 */
	public static void drawHiddenLines(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)
			return;
		Minecraft mc = Minecraft.getInstance();
		List<BlockPos> hidden = hiddenLines();
		if (!hidden.isEmpty())
			drawLines(event.getPoseStack(), event.getCamera().getPosition(), mc.level, hidden);
	}

	/**
	 * The encased lines the player's goggles show now, nearest chunks first; none unless the goggles are worn and a line
	 * held. Dailies' recordings keep these (client/dailies). Not in a recording's playback, which draws the recorder's.
	 */
	public static List<BlockPos> hiddenLines() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || !GogglesItem.isWearingGoggles(mc.player) || !holdingLine(mc.player)
			|| com.comedymonkey.createaddons.client.DailiesPlayback.active())
			return List.of();
		BlockPos centre = mc.player.blockPosition();
		List<BlockPos> hidden = new ArrayList<>();
		int cx = centre.getX() >> 4, cz = centre.getZ() >> 4;
		for (int x = cx - 1; x <= cx + 1; x++)
			for (int z = cz - 1; z <= cz + 1; z++) {
				LevelChunk chunk = mc.level.getChunkSource().getChunkNow(x, z);
				if (chunk == null)
					continue;
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (!(be instanceof LineBlockEntity line) || line.encasing() == null)
						continue;
					BlockPos pos = be.getBlockPos();
					if (pos.distSqr(centre) <= OUTLINE_RANGE * OUTLINE_RANGE && be.getBlockState().getBlock() instanceof LineBlock)
						hidden.add(pos);
				}
			}
		return hidden;
	}

	/** Outlines these lines through everything, each as its block in this level is shaped now (a gone one is skipped). */
	public static void drawLines(PoseStack ms, Vec3 cam, Level level, List<BlockPos> lines) {
		MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
		VertexConsumer outlines = buffers.getBuffer(XrayLines.TYPE);
		for (BlockPos pos : lines) {
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof LineBlock block))
				continue;
			VoxelShape shape = block.lineShape(state, level, pos);
			LevelRenderer.renderVoxelShape(ms, outlines, shape, pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z,
				// one colour, the whole line's outline (true would colour each box of the shape differently)
				0x6f / 255f, 0xb7 / 255f, 0xc4 / 255f, 0.5f, false);
		}
		buffers.endBatch(XrayLines.TYPE);
	}
}
