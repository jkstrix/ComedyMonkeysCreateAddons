package com.comedymonkey.createaddons.network;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to a thrown player: a Spring Catapult's launch velocity for them, or for the boat they steer (player-catapult
 * spec D33). Their client moves them, and vanilla's motion packet can't carry it: it clamps each axis to 3.9 blocks a
 * tick, an eighth of a full throw.
 */
public record CatapultLaunchPayload(int entity, double x, double y, double z, boolean holdSpeed) implements CustomPacketPayload {
	public static final Type<CatapultLaunchPayload> TYPE = new Type<>(ComedyMonkeysCreateAddons.asResource("catapult_launch"));
	public static final StreamCodec<ByteBuf, CatapultLaunchPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, CatapultLaunchPayload::entity,
		ByteBufCodecs.DOUBLE, CatapultLaunchPayload::x,
		ByteBufCodecs.DOUBLE, CatapultLaunchPayload::y,
		ByteBufCodecs.DOUBLE, CatapultLaunchPayload::z,
		ByteBufCodecs.BOOL, CatapultLaunchPayload::holdSpeed,
		CatapultLaunchPayload::new);

	public CatapultLaunchPayload(Entity entity, Vec3 velocity, boolean holdSpeed) {
		this(entity.getId(), velocity.x, velocity.y, velocity.z, holdSpeed);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** Only for what this client moves itself: its own player, or the vehicle it drives. */
	public static void handle(CatapultLaunchPayload payload, IPayloadContext context) {
		context.enqueueWork(() -> {
			Entity entity = context.player().level().getEntity(payload.entity());
			if (entity != null && (entity == context.player() || entity.isControlledByLocalInstance())) {
				entity.setDeltaMovement(payload.x(), payload.y(), payload.z());
				com.comedymonkey.createaddons.content.catapult.CatapultRamps.thrown(entity); // as on the server: clear of its ramp
				entity.setOnGround(false);
				entity.resetFallDistance();
				// a winged player keeps the throw's speed until they open their wings
				if (payload.holdSpeed())
					com.comedymonkey.createaddons.content.catapult.CatapultSpeedHold.hold(entity, entity.getDeltaMovement());
			}
		});
	}
}
