package com.comedymonkey.createaddons.client.catapult;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.client.parts.PartSink;
import com.comedymonkey.createaddons.content.catapult.CatapultBaseBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The formed Spring Catapult (player-catapult brief, the approved ModelMaker rig): the turret slewing on the Base to
 * its heading, the boom tilting to its angle on the strut pair, the spring compressed by the charge with the shuttle
 * drawn back, and on a shot the release: the spring snaps, the shuttle flies up the boom into the rubber buffers, the
 * boom dips, and the shuttle rolls back down.
 * <p>
 * Every part is posed in the cradle's block (one above the Base), in pixels, about the rig's pivots; parts exported
 * further along the boom are moved back by their export offset.
 */
public class SpringCatapultRenderer extends SafeBlockEntityRenderer<CatapultBaseBlockEntity> {
	private static final ModelResourceLocation TURRET = part("spring_catapult_turret"), BOOM_FRONT = part("spring_catapult_boom_front"),
		BOOM_REAR = part("spring_catapult_boom_rear"), SHUTTLE = part("spring_catapult_shuttle"), SPRING = part("spring_catapult_spring"),
		BUFFER_L = part("spring_catapult_buffer_l"), BUFFER_R = part("spring_catapult_buffer_r"),
		STRUT_OUTER = part("spring_catapult_strut_outer"), STRUT_INNER = part("spring_catapult_strut_inner");

	/** Export offsets (pixels along z) of the parts exported further along the boom. */
	private static final float FRONT_OFFSET = -41, REAR_OFFSET = -5;
	/** Pivots, pixels in the cradle's block. */
	private static final float BOOM_Y = 14, BOOM_Z = 8, STRUT_OUTER_Y = 4.25f, STRUT_OUTER_Z = 2.75f, STRUT_INNER_Y = 10.37f,
		STRUT_INNER_Z = -12.03f, SPRING_Y = 16.5f, SPRING_Z = 14, BUFFER_Y = 18.5f, BUFFER_Z = -55.5f, BUFFER_LX = 10.25f, BUFFER_RX = 5.75f;
	/** How far back the shuttle is drawn at full charge, and how far up the boom a shot throws it (pixels). */
	private static final float SHUTTLE_BACK = 5.7f, SHUTTLE_THROWN = -50;

	public SpringCatapultRenderer(BlockEntityRendererProvider.Context context) {}

	private static ModelResourceLocation part(String name) {
		return ModelResourceLocation.standalone(ComedyMonkeysCreateAddons.asResource("block/" + name));
	}

	/** None of the parts is a blockstate's model, so they're loaded explicitly. */
	public static void registerModels(ModelEvent.RegisterAdditional event) {
		for (ModelResourceLocation model : new ModelResourceLocation[] {TURRET, BOOM_FRONT, BOOM_REAR, SHUTTLE, SPRING, BUFFER_L, BUFFER_R,
			STRUT_OUTER, STRUT_INNER})
			event.register(model);
	}

	@Override
	protected void renderSafe(CatapultBaseBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		if (be.formed())
			parts(be, partialTicks, ms, PartSink.forRenderer(be, buffer, overlay), light);
	}

	@Override
	public boolean shouldRenderOffScreen(CatapultBaseBlockEntity be) {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 96;
	}

	/** Its part models (for this renderer, or Flywheel's visual), about the Base's corner. */
	public static void parts(CatapultBaseBlockEntity be, float partialTicks, PoseStack ms, PartSink sink, int blockLight) {
		if (!be.formed())
			return;
		float heading = be.renderHeading(partialTicks);
		float pitch = be.renderPitch(partialTicks);
		float charge = Mth.clamp(be.charge(), 0, 1);
		Shot shot = Shot.at(be.secondsSinceFired(partialTicks), be.firedCharge(), charge);
		// lit as the cradle's block is: the ramp is above the Base, which may be sunk in a floor
		int light = be.getLevel() != null ? net.minecraft.client.renderer.LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above()) : blockLight;
		float boomPitch = pitch - shot.dip;

		ms.pushPose();
		ms.translate(0, 1, 0); // the cradle's block
		// the turret slews about the centre of its ring (the model faces north)
		pivot(ms, 8, 0, 8, Axis.YP.rotationDegrees(180 - heading));
		sink.part(TURRET, ms, light);

		// the strut pair: the outer one hinged on the turret, the inner one on the boom, kept in line
		float outer = strutAngle(boomPitch);
		ms.pushPose();
		pivot(ms, 8, STRUT_OUTER_Y, STRUT_OUTER_Z, Axis.XP.rotationDegrees(outer));
		sink.part(STRUT_OUTER, ms, light);
		ms.popPose();

		// the boom and everything on it
		ms.pushPose();
		pivot(ms, 8, BOOM_Y, BOOM_Z, Axis.XP.rotationDegrees(boomPitch));
		at(ms, REAR_OFFSET, () -> sink.part(BOOM_REAR, ms, light));
		at(ms, FRONT_OFFSET, () -> sink.part(BOOM_FRONT, ms, light));
		ms.pushPose();
		pivot(ms, 8, STRUT_INNER_Y, STRUT_INNER_Z, Axis.XP.rotationDegrees(outer - boomPitch));
		sink.part(STRUT_INNER, ms, light);
		ms.popPose();

		// the spring, squeezed towards its back end by the charge
		float springScale = shot.active ? shot.spring : 1 - 0.6f * charge;
		ms.pushPose();
		ms.translate(8 / 16f, SPRING_Y / 16f, SPRING_Z / 16f);
		ms.scale(1, 1, Math.max(0.05f, springScale));
		ms.translate(-8 / 16f, -SPRING_Y / 16f, -SPRING_Z / 16f);
		sink.part(SPRING, ms, light);
		ms.popPose();

		// the shuttle, drawn back by the charge or thrown up the boom
		float shuttle = shot.active ? shot.shuttle : SHUTTLE_BACK * charge;
		ms.pushPose();
		ms.translate(0, 0, shuttle / 16f);
		sink.part(SHUTTLE, ms, light);
		ms.popPose();

		// the rubber buffers at the tip, squashed as the shuttle hits them
		buffer(ms, sink, BUFFER_L, BUFFER_LX, shot.buffer, light);
		buffer(ms, sink, BUFFER_R, BUFFER_RX, shot.buffer, light);
		ms.popPose();

		ms.popPose();
	}

	private static void buffer(PoseStack ms, PartSink sink, ModelResourceLocation part, float x, float squash, int light) {
		ms.pushPose();
		ms.translate(x / 16f, BUFFER_Y / 16f, BUFFER_Z / 16f);
		ms.scale(1, 1, squash);
		ms.translate(-x / 16f, -BUFFER_Y / 16f, -BUFFER_Z / 16f);
		ms.translate(0, 0, FRONT_OFFSET / 16f);
		sink.part(part, ms, light);
		ms.popPose();
	}

	/** Rotates about a pivot given in pixels. */
	private static void pivot(PoseStack ms, float px, float py, float pz, org.joml.Quaternionf rotation) {
		ms.translate(px / 16f, py / 16f, pz / 16f);
		ms.mulPose(rotation);
		ms.translate(-px / 16f, -py / 16f, -pz / 16f);
	}

	/** Draws a part exported {@code offset} pixels further along z. */
	private static void at(PoseStack ms, float offset, Runnable draw) {
		ms.pushPose();
		ms.translate(0, 0, offset / 16f);
		draw.run();
		ms.popPose();
	}

	/**
	 * The outer strut's turn for a boom pitch: its far end follows the inner strut's hinge on the boom, which swings
	 * about the boom's pivot (checked against the rig: 45 degrees of boom is 39.2 of strut).
	 */
	static float strutAngle(float boomPitch) {
		double p = Math.toRadians(boomPitch);
		double y0 = STRUT_INNER_Y - BOOM_Y, z0 = STRUT_INNER_Z - BOOM_Z;
		// the hinge on the boom, turned with it about the boom's pivot (+x turn lifts the tip at -z)
		double y = y0 * Math.cos(p) - z0 * Math.sin(p) + BOOM_Y, z = y0 * Math.sin(p) + z0 * Math.cos(p) + BOOM_Z;
		double now = Math.atan2(y - STRUT_OUTER_Y, -(z - STRUT_OUTER_Z));
		double rest = Math.atan2(STRUT_INNER_Y - STRUT_OUTER_Y, -(STRUT_INNER_Z - STRUT_OUTER_Z));
		return (float) Math.toDegrees(now - rest);
	}

	/** The release animation at {@code t} seconds after a shot fired with {@code charge} (the approved fire clip). */
	record Shot(boolean active, float shuttle, float spring, float buffer, float dip) {
		static final Shot IDLE = new Shot(false, 0, 1, 1, 0);

		static Shot at(float t, float charge, float chargeNow) {
			if (t < 0 || t >= 1.3f)
				return IDLE;
			float back = SHUTTLE_BACK * charge;
			float shuttle;
			if (t < 0.03f)
				shuttle = back;
			else if (t < 0.2f) {
				float u = (t - 0.03f) / 0.17f;
				shuttle = Mth.lerp(u * u, back, SHUTTLE_THROWN); // accelerating up the boom
			} else if (t < 0.5f)
				shuttle = SHUTTLE_THROWN;
			else {
				float u = (t - 0.5f) / 0.8f;
				shuttle = Mth.lerp(u * u * (3 - 2 * u), SHUTTLE_THROWN, SHUTTLE_BACK * chargeNow); // rolls back down
			}
			float spring;
			if (t < 0.03f)
				spring = 1 - 0.6f * charge;
			else {
				// snaps open, overshoots and settles
				float tau = t - 0.03f;
				float rest = 1 - 0.6f * chargeNow;
				spring = rest - 0.6f * (charge - chargeNow) * Mth.cos(26 * tau) * (float) Math.exp(-8 * tau);
			}
			float strength = Math.min(1, charge * 1.5f);
			float buffer = t >= 0.2f && t < 0.35f ? 1 - 0.4f * strength * Mth.sin(Mth.PI * (t - 0.2f) / 0.15f) : 1;
			float dip = t >= 0.22f && t < 0.4f ? 2 * strength * Mth.sin(Mth.PI * (t - 0.22f) / 0.18f) : 0;
			return new Shot(true, shuttle, spring, buffer, dip);
		}
	}
}
