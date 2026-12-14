package com.comedymonkey.createaddons.client.backpack;

import com.comedymonkey.createaddons.client.parts.PartSink;
import com.comedymonkey.createaddons.content.backpack.BackpackTier;
import com.comedymonkey.createaddons.content.backpack.Backpacks;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * A Backpack on its wearer's back (spec D41): in Curios' back slot (Curios' own render toggle hides it, D81) or the
 * chest slot. 0.25 px off a chestplate's back, or the body's without one (brief, Builder Notes).
 */
public final class BackpackWorn {
	/** The worn model's shoulder line: the body bone's pivot, in the model's pixels. */
	private static final float NECK_Y = 24;

	private BackpackWorn() {}

	public static void render(LivingEntity entity, ItemStack pack, HumanoidModel<?> model, PoseStack ms, MultiBufferSource buffers, int light) {
		BackpackTier tier = Backpacks.tierOf(pack);
		if (tier == null)
			return;
		boolean chestplate = entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem;
		ms.pushPose();
		model.body.translateAndRotate(ms);
		// the entity model's space is upside down and mirrored; back to the worn model's own (feet at 0, the back at +z)
		ms.scale(-1, -1, 1);
		ms.translate(0, -NECK_Y / 16, chestplate ? 0 : -1 / 16f);
		PartSink sink = sink(buffers, OverlayTexture.NO_OVERLAY);
		BackpackModel.draw(BackpackModel.WORN, ms, sink, light, Sheets.cutoutBlockSheet(), tier, Backpacks.dye(pack),
			Backpacks.look(pack), 0, true);
		sink.part(BackpackModel.HARNESS, ms, light, Sheets.cutoutBlockSheet(), BackpackModel.fabricTint(Backpacks.dye(pack)));
		com.comedymonkey.createaddons.content.backpack.BackpackLook look = Backpacks.look(pack);
		if (look.wrench() && look.has(com.comedymonkey.createaddons.content.backpack.UpgradeKind.TOOL_HOLDER))
			wrench(entity, ms, buffers, light);
		ms.popPose();
	}

	/** The wrench loop on the face's lower-left corner, in the worn model's pixels (brief: the hanging wrench). */
	private static final float LOOP_X = -4.1f, LOOP_Y = 13.3f, LOOP_Z = 9.1f;
	/** Create's wrench is 15 px long; it hangs about 6 px here. */
	private static final float WRENCH_SCALE = 0.42f, SWAY_DEGREES = 8;
	@org.jetbrains.annotations.Nullable
	private static ItemStack wrench;

	/**
	 * A Create Wrench in the Tool Holder hangs from its loop, head down (D71): Create's own wrench model, drawn at
	 * runtime. It sways side to side as its wearer walks, a little behind their step, and hangs still at rest.
	 */
	private static void wrench(LivingEntity entity, PoseStack ms, MultiBufferSource buffers, int light) {
		if (wrench == null)
			wrench = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
				net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("create", "wrench")));
		float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
		float walk = entity.walkAnimation.position(pt), speed = Math.min(1, entity.walkAnimation.speed(pt));
		float sway = net.minecraft.util.Mth.sin(walk * 0.6662f - 0.9f) * SWAY_DEGREES * speed;
		ms.pushPose();
		ms.translate(LOOP_X / 16, LOOP_Y / 16, LOOP_Z / 16);
		ms.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(sway));
		// head down, its jaw still opening the same way
		ms.mulPose(com.mojang.math.Axis.XP.rotationDegrees(180));
		ms.scale(WRENCH_SCALE, WRENCH_SCALE, WRENCH_SCALE);
		// the handle's end (Create's model: x 8.1, y 0, z 8) at the loop; the item renderer centres the model itself
		ms.translate(0.5f - 8.1f / 16, 0.5f, 0);
		Minecraft.getInstance().getItemRenderer().renderStatic(entity, wrench, net.minecraft.world.item.ItemDisplayContext.NONE, false, ms,
			buffers, entity.level(), light, OverlayTexture.NO_OVERLAY, entity.getId());
		ms.popPose();
	}

	/** Part models drawn off a block (worn, as an item): the block atlas, tinted faces taking the colour. */
	static PartSink sink(MultiBufferSource buffers, int overlay) {
		return (model, ms, light, type, rgb) -> Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(ms.last(),
			buffers.getBuffer(type), null, Minecraft.getInstance().getModelManager().getModel(model),
			(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, light, overlay, ModelData.EMPTY, net.minecraft.client.renderer.RenderType.cutout());
	}
}
