package com.comedymonkey.createaddons.client;

import org.joml.Vector3f;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.client.parts.PartSink;
import com.comedymonkey.createaddons.content.breeder.VillagerNurseryBlock;
import com.comedymonkey.createaddons.content.breeder.VillagerNurseryBlockEntity;
import com.comedymonkey.createaddons.content.tradebot.clip.Clip;
import com.comedymonkey.createaddons.content.tradebot.clip.ClipLibrary;
import com.comedymonkey.createaddons.content.tradebot.clip.Track;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Draws the inside of a Villager Nursery behind its glass (design/briefs/villager-nursery.md): its six walnut cradles,
 * each rocking gently by the approved clip only while it holds a baby (spec D26); in each, the baby's own swaddle (the
 * Baby Villager item, in its type's colours) lying on its back with its head on the pillow, a little smaller when it
 * arrives and full size by the time it grows up (user, 2026-12-12: "should be the swaddled baby models"); a grown
 * Villager's bedroll standing in its cradle; and the lantern's flame, lit at night. Also turns the shaft end in the back.
 * The room is modelled with its window to the north; positions are in its model pixels.
 */
public class VillagerNurseryRenderer extends SafeBlockEntityRenderer<VillagerNurseryBlockEntity> {
	/** One cradle per slot, each with its own wool mattress, all modelled where slot 1's stands. */
	public static final ModelResourceLocation[] CRADLES = new ModelResourceLocation[VillagerNurseryBlockEntity.SLOTS];
	static {
		for (int i = 0; i < CRADLES.length; i++)
			CRADLES[i] = ModelResourceLocation.standalone(ComedyMonkeysCreateAddons.asResource("block/villager_nursery_cradle_" + (i + 1)));
	}
	public static final String CLIPS = "/assets/comedymonkeysaddons/villager_nursery/clips.json";
	/** Each cradle's bone in the rocking clip. */
	private static final String[] BONES = {"cradle_1", "cradle_2", "cradle_3", "cradle_4", "cradle_5", "cradle_6"};
	/** Slot 1's cradle pivot, where the cradle models stand. */
	private static final float BASE_X = 12, BASE_Y = 2.5f, BASE_Z = 4.375f;
	/** The mattress's top above the pivot, and where a lying baby's head ends (on the pillow, in from the headboard). */
	private static final float MATTRESS = 1.25f, HEAD_END = 2.0f;
	/**
	 * A swaddle (the Baby Villager item model: 16 px tall, 8.5 px deep, 7.5 px wide) lies 3.5 px long in its cradle,
	 * so it's about 1.9 px thick and 1.6 px wide, inside the 2.5 px between the cradle's sides.
	 */
	private static final float SWADDLE = 3.5f / 16, SWADDLE_DEPTH = 8.5f;
	/** A baby is drawn this much of full size when it arrives, growing to full by the time it grows up (brief). */
	private static final float NEWBORN_SIZE = 0.8f;
	/** A grown Villager's bedroll stands this tall in its cradle (px). */
	private static final float BEDROLL = 4.5f;
	/** The flame's middle, as the Breeder's lantern (same kit, same place). */
	private static final float FLAME_X = 4.5f, FLAME_Y = 11.5f, FLAME_Z = 8;

	private final Vector3f rotation = new Vector3f();

	public VillagerNurseryRenderer(BlockEntityRendererProvider.Context context) {}

	public static void registerModels(ModelEvent.RegisterAdditional event) {
		for (ModelResourceLocation cradle : CRADLES)
			event.register(cradle);
	}

	@Override
	protected void renderSafe(VillagerNurseryBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		BlockState state = be.getBlockState();
		if (!state.hasProperty(VillagerNurseryBlock.FACING))
			return;
		Direction front = state.getValue(VillagerNurseryBlock.FACING);
		CameraView camera = CameraView.of(be, ms);
		parts(be, partialTicks, ms, PartSink.forRenderer(be, buffer, overlay), light);

		// The inside only shows through the front glass
		if (camera.behindGlass(front))
			return;
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(-(front.toYRot() + 180)));
		ms.translate(-0.5, -0.5, -0.5);
		PartSink sink = PartSink.screen(buffer, state, overlay);
		renderFlame(be.lantern(partialTicks), ms, sink);
		if (camera.items(1) > 0)
			renderCradles(be, partialTicks, ms, buffer, sink, light, overlay);
		else
			renderCradlesOnly(be, partialTicks, ms, sink, light);
		ms.popPose();
	}

	/** The part models: the shaft end in the back (for this renderer, or Flywheel's visual). */
	public static void parts(VillagerNurseryBlockEntity be, float partialTicks, PoseStack ms, PartSink sink, int light) {
		BlockState state = be.getBlockState();
		if (!state.hasProperty(VillagerNurseryBlock.FACING))
			return;
		CobbleGeneratorRenderer.shaft(be, state.getValue(VillagerNurseryBlock.FACING).getOpposite(), ms, sink, light);
	}

	/** The lantern lit at night: lights at once and swells a little, as the Breeder's does. */
	private static void renderFlame(float flame, PoseStack ms, PartSink sink) {
		if (flame < 0.02f)
			return;
		float size = 0.95f + 0.1f * Math.min(flame, 1);
		ms.pushPose();
		ms.translate(FLAME_X / 16, FLAME_Y / 16, FLAME_Z / 16);
		ms.scale(size, size, size);
		ms.translate(-FLAME_X / 16, -FLAME_Y / 16, -FLAME_Z / 16);
		sink.part(VillagerBreederRenderer.LANTERN_LIGHT, ms, LightTexture.FULL_BRIGHT);
		ms.popPose();
	}

	/** Each cradle, rocking while it holds a baby, with its swaddle or its grown Villager's bedroll in it. */
	private void renderCradles(VillagerNurseryBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							   PartSink sink, int light, int overlay) {
		Clip clip = ClipLibrary.of(CLIPS).clip("rocking");
		float at = clip.localTime(be.rockSeconds(partialTicks));
		for (int slot = 0; slot < VillagerNurseryBlockEntity.SLOTS; slot++) {
			ms.pushPose();
			cradleFrame(be, slot, clip, at, partialTicks, ms);
			sink.part(CRADLES[slot], ms, light);
			ItemStack stack = be.getSlots().getStackInSlot(slot);
			if (VillagerNurseryBlockEntity.isBaby(stack))
				renderSwaddle(be, slot, stack, ms, buffer, light, overlay);
			else if (VillagerNurseryBlockEntity.isAdult(stack))
				renderBedroll(be, slot, stack, partialTicks, ms, buffer, light, overlay);
			ms.popPose();
		}
	}

	/** Far away (or past the item budget): the cradles alone, still rocking. */
	private void renderCradlesOnly(VillagerNurseryBlockEntity be, float partialTicks, PoseStack ms, PartSink sink, int light) {
		Clip clip = ClipLibrary.of(CLIPS).clip("rocking");
		float at = clip.localTime(be.rockSeconds(partialTicks));
		for (int slot = 0; slot < VillagerNurseryBlockEntity.SLOTS; slot++) {
			ms.pushPose();
			cradleFrame(be, slot, clip, at, partialTicks, ms);
			sink.part(CRADLES[slot], ms, light);
			ms.popPose();
		}
	}

	/**
	 * Into a cradle's frame: rocked about the middle of its rockers by the clip's angle for it, then moved so slot 1's
	 * coordinates apply (the cradle models, and what's in them, are modelled there).
	 */
	private void cradleFrame(VillagerNurseryBlockEntity be, int slot, Clip clip, float at, float partialTicks, PoseStack ms) {
		float px = VillagerNurseryBlockEntity.CRADLE_X[slot], py = VillagerNurseryBlockEntity.CRADLE_Y[slot],
			pz = VillagerNurseryBlockEntity.CRADLE_Z[slot];
		float amount = be.rockAmount(slot, partialTicks);
		if (amount > 0) {
			Track track = clip.track(BONES[slot], "rotation");
			if (track != null) {
				track.sample(at, rotation);
				ms.translate(px / 16, py / 16, pz / 16);
				ms.mulPose(Axis.ZP.rotationDegrees(rotation.z * amount));
				ms.translate(-px / 16, -py / 16, -pz / 16);
			}
		}
		ms.translate((px - BASE_X) / 16, (py - BASE_Y) / 16, (pz - BASE_Z) / 16);
	}

	/**
	 * The baby's swaddle lying on its back along the cradle, face up, its head on the pillow; it grows from 0.8 to full
	 * size as the baby ages. The item model stands facing north, so turning it about x lays it down head to the back.
	 */
	private static void renderSwaddle(VillagerNurseryBlockEntity be, int slot, ItemStack stack, PoseStack ms,
									  MultiBufferSource buffer, int light, int overlay) {
		float scale = SWADDLE * (NEWBORN_SIZE + (1 - NEWBORN_SIZE) * be.growthOf(slot));
		float length = scale * 16, thickness = SWADDLE_DEPTH * scale;
		ms.pushPose();
		ms.translate(BASE_X / 16, (BASE_Y + MATTRESS + thickness / 2) / 16, (BASE_Z + HEAD_END - length / 2) / 16);
		ms.mulPose(Axis.XP.rotationDegrees(90));
		// renderStatic centres the item model itself
		ms.scale(scale, scale, scale);
		Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light, overlay, ms, buffer,
			be.getLevel(), slot);
		ms.popPose();
	}

	/** A grown Villager: its bedroll stands in the cradle, popping in as it grows up. */
	private static void renderBedroll(VillagerNurseryBlockEntity be, int slot, ItemStack stack, float partialTicks,
									  PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		float pop = 1;
		if (be.getLevel() != null) {
			float age = be.getLevel().getGameTime() - be.grownAt(slot) + partialTicks;
			if (age >= 0 && age < 6) {
				float t = age / 6;
				pop = t < 0.66f ? 1.15f * t / 0.66f : 1.15f - 0.15f * (t - 0.66f) / 0.34f;
			}
		}
		if (pop < 0.02f)
			return;
		float size = BEDROLL / 16 * pop;
		ms.pushPose();
		ms.translate(BASE_X / 16, (BASE_Y + MATTRESS + BEDROLL / 2 * pop) / 16, BASE_Z / 16);
		// renderStatic centres the item model itself
		ms.scale(size, size, size);
		Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light, overlay, ms, buffer,
			be.getLevel(), slot);
		ms.popPose();
	}
}
