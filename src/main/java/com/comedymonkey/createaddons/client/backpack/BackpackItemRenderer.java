package com.comedymonkey.createaddons.client.backpack;

import com.comedymonkey.createaddons.content.backpack.BackpackTier;
import com.comedymonkey.createaddons.content.backpack.Backpacks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The Backpack item: the bare placed pack (tier and dye only, never its upgrades), drawn from its parts so 5 tiers × 17
 * colours need no item models of their own (brief, Forms). Turned as a placed pack facing north, so the inventory shows
 * its face on the left like a furnace's.
 */
public class BackpackItemRenderer extends BlockEntityWithoutLevelRenderer {
	public BackpackItemRenderer() {
		super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		BackpackTier tier = Backpacks.tierOf(stack);
		if (tier == null)
			return;
		ms.pushPose();
		ms.translate(0.5, 0.125, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180));
		RenderType type = Sheets.cutoutBlockSheet();
		BackpackModel.draw(BackpackModel.PLACED, ms, BackpackWorn.sink(buffers, overlay), light, type, tier, Backpacks.dye(stack),
			Backpacks.look(stack), 0, false);
		ms.popPose();
	}
}
