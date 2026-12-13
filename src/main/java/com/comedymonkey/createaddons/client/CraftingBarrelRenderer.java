package com.comedymonkey.createaddons.client;

import com.comedymonkey.createaddons.content.chest.CraftingBarrelBlock;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelBlockEntity;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelGrid;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws what is left in a Crafting Barrel's grid lying flat on its work board, one item per cell, turned with the
 * block so the recipe reads the right way round from its front (crafting barrel spec D4, D11). Placed as in the
 * approved preview ({@code design/models/crafting-barrel.gen.js --preview}): cell centres at 13, 8 and 3 px, row 0
 * on the far side, 1 px above the board, 3.5 px across. Also drawn on moving contraptions, from the block's data (D15).
 */
public class CraftingBarrelRenderer implements BlockEntityRenderer<CraftingBarrelBlockEntity> {
	/** Cell centres in pixels, facing north: column 0 is on the east (the viewer's left), row 0 on the south. */
	private static final float[] CELL = { 13, 8, 3 };
	private static final float HEIGHT = 16 / 16f;
	private static final float SIZE = 3.5f / 16;

	private final ItemRenderer items;

	public CraftingBarrelRenderer(BlockEntityRendererProvider.Context context) {
		items = context.getItemRenderer();
	}

	@Override
	public void render(CraftingBarrelBlockEntity barrel, float partialTick, PoseStack pose, MultiBufferSource buffers,
					   int packedLight, int packedOverlay) {
		CraftingBarrelGrid grid = barrel.getGrid();
		if (grid.isEmpty())
			return;
		BlockState state = barrel.getBlockState();
		Direction facing = state.hasProperty(CraftingBarrelBlock.FACING) ? state.getValue(CraftingBarrelBlock.FACING) : Direction.NORTH;
		Level level = barrel.getLevel();
		// The block is solid, so its own light is dark: light the items as the air above them. On a contraption Create
		// passes the light of where the block is now, which is right as it is.
		int light = level != null && level == Minecraft.getInstance().level
			? LevelRenderer.getLightColor(level, barrel.getBlockPos().above()) : packedLight;
		int seed = (int) barrel.getBlockPos().asLong();

		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		pose.translate(-0.5, 0, -0.5);
		for (int slot = 0; slot < grid.getContainerSize(); slot++) {
			ItemStack stack = grid.getItem(slot);
			if (stack.isEmpty())
				continue;
			pose.pushPose();
			pose.translate(CELL[slot % 3] / 16, HEIGHT, CELL[slot / 3] / 16);
			// Lying on its back, its top towards the far side
			pose.mulPose(Axis.XP.rotationDegrees(90));
			pose.scale(SIZE, SIZE, SIZE);
			items.renderStatic(stack, ItemDisplayContext.FIXED, light, packedOverlay, pose, buffers, level, seed + slot);
			pose.popPose();
		}
		pose.popPose();
	}
}
