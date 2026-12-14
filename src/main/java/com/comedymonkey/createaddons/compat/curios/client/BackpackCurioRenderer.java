package com.comedymonkey.createaddons.compat.curios.client;

import com.comedymonkey.createaddons.client.backpack.BackpackWorn;
import com.comedymonkey.createaddons.content.backpack.BackpackTier;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Draws a Backpack worn in Curios' back slot (see {@link BackpackWorn}); Curios skips it when its render toggle is off (D81). */
public class BackpackCurioRenderer implements ICurioRenderer {
	/** Only called with Curios installed. */
	public static void register() {
		for (BackpackTier tier : BackpackTier.values())
			CuriosRendererRegistry.register(tier.item(), BackpackCurioRenderer::new);
	}

	@Override
	public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slotContext, PoseStack poseStack,
		RenderLayerParent<T, M> renderLayerParent, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
		float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
		if (renderLayerParent.getModel() instanceof HumanoidModel<?> model && !slotContext.entity().isInvisible())
			BackpackWorn.render(slotContext.entity(), stack, model, poseStack, buffers, light);
	}
}
