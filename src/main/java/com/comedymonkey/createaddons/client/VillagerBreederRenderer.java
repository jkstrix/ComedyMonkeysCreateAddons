package com.comedymonkey.createaddons.client;

import java.util.ArrayList;
import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.client.parts.PartSink;
import com.comedymonkey.createaddons.content.breeder.BreederStage;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederBlock;
import com.comedymonkey.createaddons.content.breeder.VillagerBreederBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Draws the inside of a Villager Breeder behind its glass (design/briefs/villager-breeder.md): the two parents as real
 * villagers, small, as the pens draw their animals, posed by the approved clips ({@link BreederStage}); the swaddled
 * babies lying in the wicker basket at the front; and the lantern's flame, lit full-bright while they sleep. Also turns
 * the shaft end in the back. The room is modelled with its window to the north; positions are in its model pixels.
 */
public class VillagerBreederRenderer extends SafeBlockEntityRenderer<VillagerBreederBlockEntity> {
	/** The lantern's lit flame: a little larger than the unlit glass in the block model, drawn over it at night. */
	public static final ModelResourceLocation LANTERN_LIGHT =
		ModelResourceLocation.standalone(ComedyMonkeysCreateAddons.asResource("block/villager_breeder_lantern_light"));
	/** The approved preview's heart (five cubes about 8, 8, 8), drawn at each heart of the clips. */
	public static final ModelResourceLocation HEART =
		ModelResourceLocation.standalone(ComedyMonkeysCreateAddons.asResource("block/villager_breeder_heart"));
	/** The flame's middle, which it grows from as it lights. */
	private static final float FLAME_X = 4.5f, FLAME_Y = 11.5f, FLAME_Z = 8;
	/** A villager stands 6.4 px tall, as the pens scale their animals ({@code min(0.26, 0.4 / size)}). */
	private static final float MAX_SCALE = 0.26f, MAX_SIZE = 0.4f;
	/** Where the swaddled babies lie in the basket (its linen bed), as in the approved preview. */
	private static final float[] BABY_X = {5, 8, 11};
	private static final float BABY_BED_Y = 2.75f, BABY_Z = 2.75f;
	/** A baby's item model (16 px tall) lies 2.5 px long in the basket. */
	private static final float BABY_SCALE = 2.5f / 16;

	private final BreederStage.Pose pose = new BreederStage.Pose();
	private final org.joml.Vector3f heartOffset = new org.joml.Vector3f();

	public VillagerBreederRenderer(BlockEntityRendererProvider.Context context) {}

	public static void registerModels(ModelEvent.RegisterAdditional event) {
		event.register(LANTERN_LIGHT);
		event.register(HEART);
	}

	@Override
	protected void renderSafe(VillagerBreederBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		BlockState state = be.getBlockState();
		if (!state.hasProperty(VillagerBreederBlock.FACING))
			return;
		Direction front = state.getValue(VillagerBreederBlock.FACING);
		CameraView camera = CameraView.of(be, ms);
		parts(be, partialTicks, ms, PartSink.forRenderer(be, buffer, overlay), light);

		// The inside only shows through the front glass
		if (camera.behindGlass(front))
			return;
		BreederStage stage = be.getStage();
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(-(front.toYRot() + 180)));
		ms.translate(-0.5, -0.5, -0.5);
		if (stage != null) {
			renderFlame(stage, partialTicks, ms, PartSink.screen(buffer, state, overlay));
			renderHearts(stage, partialTicks, ms, PartSink.screen(buffer, state, overlay), light);
			renderParents(stage, partialTicks, ms, buffer, light, camera.creatures(be.parentCount()));
		}
		if (camera.items(1) > 0)
			renderBabies(be, stage, partialTicks, ms, buffer, light, overlay);
		ms.popPose();
	}

	/** The part models: the shaft end in the back (for this renderer, or Flywheel's visual). */
	public static void parts(VillagerBreederBlockEntity be, float partialTicks, PoseStack ms, PartSink sink, int light) {
		BlockState state = be.getBlockState();
		if (!state.hasProperty(VillagerBreederBlock.FACING))
			return;
		CobbleGeneratorRenderer.shaft(be, state.getValue(VillagerBreederBlock.FACING).getOpposite(), ms, sink, light);
	}

	private static void renderFlame(BreederStage stage, float partialTicks, PoseStack ms, PartSink sink) {
		// The lit flame only just covers the model's dark one, so it can't grow from nothing (it would be hidden
		// inside until nearly full size): it lights at once, as a wick takes, and swells a little with the clip
		float flame = stage.flame(partialTicks);
		if (flame < 0.02f)
			return;
		float size = 0.95f + 0.1f * Math.min(flame, 1.05f);
		ms.pushPose();
		ms.translate(FLAME_X / 16, FLAME_Y / 16, FLAME_Z / 16);
		ms.scale(size, size, size);
		ms.translate(-FLAME_X / 16, -FLAME_Y / 16, -FLAME_Z / 16);
		sink.part(LANTERN_LIGHT, ms, LightTexture.FULL_BRIGHT);
		ms.popPose();
	}

	/** The hearts over the courting couple and the burst at a birth, as the preview has them; a little glow of their own. */
	private void renderHearts(BreederStage stage, float partialTicks, PoseStack ms, PartSink sink, int light) {
		int glow = LightTexture.pack(Math.max(LightTexture.block(light), 8), LightTexture.sky(light));
		for (int i = 0; i < BreederStage.HEARTS.length; i++) {
			float size = stage.heart(i, partialTicks, heartOffset);
			if (size < 0.02f)
				continue;
			float[] at = BreederStage.HEART_AT[i];
			ms.pushPose();
			ms.translate((at[0] - heartOffset.x) / 16, (at[1] + heartOffset.y) / 16, (at[2] + heartOffset.z) / 16);
			ms.scale(size, size, size);
			ms.translate(-0.5, -0.5, -0.5);
			sink.part(HEART, ms, glow);
			ms.popPose();
		}
	}

	/**
	 * The parents, at most {@code shown} of them. The clips key the feet's offset from rest in Blockbench units (x
	 * mirrored) and turn the body x, y, z in Blockbench's order and senses; the villager itself faces north and only
	 * turns its head.
	 */
	private void renderParents(BreederStage stage, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int shown) {
		if (shown <= 0)
			return;
		EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
		dispatcher.setRenderShadow(false);
		try {
			int drawn = 0;
			for (int slot = 0; slot < 2 && drawn < shown; slot++) {
				Villager villager = stage.villager(slot);
				if (villager == null)
					continue;
				drawn++;
				stage.pose(slot, partialTicks, pose);
				float scale = Math.min(MAX_SCALE, MAX_SIZE / Math.max(villager.getBbHeight(), villager.getBbWidth()));
				ms.pushPose();
				ms.translate((BreederStage.REST_X[slot] - pose.position.x) / 16, (BreederStage.REST_Y + pose.position.y) / 16,
					(BreederStage.REST_Z + pose.position.z) / 16);
				ms.mulPose(Axis.ZP.rotationDegrees(pose.rotation.z));
				ms.mulPose(Axis.YP.rotationDegrees(-pose.rotation.y));
				ms.mulPose(Axis.XP.rotationDegrees(-pose.rotation.x));
				ms.scale(scale * pose.scale.x, scale * pose.scale.y, scale * pose.scale.z);
				dispatcher.render(villager, 0, 0, 0, 180, partialTicks, ms, buffer, light);
				ms.popPose();
			}
		} finally {
			dispatcher.setRenderShadow(true);
		}
	}

	/**
	 * The babies waiting, lying in the basket facing the window, each in its own type's swaddle: one once there's any,
	 * two from a third of the output, three from two thirds (as the family's trays). The newest pops in at a birth.
	 */
	private static void renderBabies(VillagerBreederBlockEntity be, BreederStage stage, float partialTicks, PoseStack ms,
									 MultiBufferSource buffer, int light, int overlay) {
		var output = be.getOutput();
		List<ItemStack> waiting = new ArrayList<>(3);
		int used = 0;
		for (int i = 0; i < output.getSlots(); i++) {
			ItemStack stack = output.getStackInSlot(i);
			if (stack.isEmpty())
				continue;
			used++;
			if (waiting.size() < 3)
				waiting.add(stack);
		}
		if (used == 0)
			return;
		int shown = Math.min(waiting.size(), shownFor(used, output.getSlots()));
		// only a birth that adds one to the basket pops it in; otherwise the newborn joins those already drawn
		boolean grew = shown > Math.min(waiting.size(), shownFor(used - 1, output.getSlots()));
		var items = Minecraft.getInstance().getItemRenderer();
		for (int i = 0; i < shown; i++) {
			float pop = stage != null && grew && i == shown - 1 ? stage.babyPop(partialTicks) : 1;
			if (pop < 0.02f)
				continue;
			ms.pushPose();
			ms.translate(BABY_X[i] / 16, (BABY_BED_Y + 0.6f) / 16, BABY_Z / 16);
			// lying along the basket, head to the left as seen through the window, face to the glass
			ms.mulPose(Axis.ZP.rotationDegrees(-90));
			// renderStatic centres the item model itself (its own translate by -0.5)
			ms.scale(BABY_SCALE * pop, BABY_SCALE * pop, BABY_SCALE * pop);
			items.renderStatic(waiting.get(i), ItemDisplayContext.NONE, light, overlay, ms, buffer, be.getLevel(), i);
			ms.popPose();
		}
	}

	/** Babies drawn for this many waiting: one once there's any, two from a third of the output, three from two thirds. */
	private static int shownFor(int used, int slots) {
		if (used <= 0)
			return 0;
		float full = used / (float) slots;
		return full >= 2 / 3f ? 3 : full >= 1 / 3f ? 2 : 1;
	}
}
