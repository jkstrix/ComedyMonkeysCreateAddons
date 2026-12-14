package com.comedymonkey.createaddons.client.backpack;

import com.comedymonkey.createaddons.client.parts.PartSink;
import com.comedymonkey.createaddons.content.backpack.BackpackBlock;
import com.comedymonkey.createaddons.content.backpack.BackpackBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/**
 * A placed Backpack: the pack standing on its base, facing its FACING, tinted by its dye and tier, its face swung open
 * while someone has it open. Its parts go to Flywheel when it's on (see MachineVisuals).
 */
public class BackpackRenderer implements BlockEntityRenderer<BackpackBlockEntity> {
	public BackpackRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(BackpackBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		parts(be, partialTicks, ms, PartSink.forRenderer(be, buffers, overlay), light);
	}

	public static void parts(BackpackBlockEntity be, float partialTicks, PoseStack ms, PartSink sink, int light) {
		Direction facing = be.getBlockState().getValue(BackpackBlock.FACING);
		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		// the model's face is at +z (south): turn it to face where the block does
		ms.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
		BackpackModel.draw(BackpackModel.PLACED, ms, sink, light, RenderType.cutout(), be.tier(), be.dye(), be.look(),
			be.openness(partialTicks), true);
		ms.popPose();
	}
}
