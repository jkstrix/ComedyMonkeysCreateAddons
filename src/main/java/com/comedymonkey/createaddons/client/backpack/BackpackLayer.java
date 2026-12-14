package com.comedymonkey.createaddons.client.backpack;

import com.comedymonkey.createaddons.content.backpack.Backpacks;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws a Backpack worn in the chest slot (without Curios, D41) on any humanoid's back. */
public class BackpackLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
	public BackpackLayer(RenderLayerParent<T, M> parent) {
		super(parent);
	}

	public static void addLayers(EntityRenderersEvent.AddLayers event) {
		for (PlayerSkin.Model skin : event.getSkins())
			add(event.getSkin(skin));
		for (EntityType<?> type : event.getEntityTypes())
			add(event.getRenderer(type));
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void add(EntityRenderer<?> renderer) {
		if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel)
			living.addLayer(new BackpackLayer(living));
	}

	@Override
	public void render(PoseStack ms, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
					   float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		if (Backpacks.isBackpack(chest) && !entity.isInvisible())
			BackpackWorn.render(entity, chest, getParentModel(), ms, buffers, light);
	}
}
