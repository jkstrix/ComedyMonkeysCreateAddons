package com.comedymonkey.createaddons.network;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.backpack.BackpackEvents;
import com.comedymonkey.createaddons.content.backpack.BackpackTools;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: sneak and scroll, cycling the Tool Holder's tools into the hand (backpack spec D74). */
public record BackpackToolCyclePayload(boolean forward) implements CustomPacketPayload {
	public static final Type<BackpackToolCyclePayload> TYPE = new Type<>(ComedyMonkeysCreateAddons.asResource("backpack_tool_cycle"));
	public static final StreamCodec<ByteBuf, BackpackToolCyclePayload> STREAM_CODEC = ByteBufCodecs.BOOL
		.map(BackpackToolCyclePayload::new, BackpackToolCyclePayload::forward);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private static final PayloadCooldown READY = new PayloadCooldown();

	public static void handle(BackpackToolCyclePayload payload, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (context.player() instanceof ServerPlayer player && player.isShiftKeyDown() && !player.isSpectator() && player.isAlive()
				&& player.containerMenu == player.inventoryMenu && READY.ready(player, 1))
				BackpackTools.cycle(player, BackpackEvents.packs(player), payload.forward());
		});
	}
}
