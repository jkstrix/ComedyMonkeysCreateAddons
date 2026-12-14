package com.comedymonkey.createaddons.network;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.backpack.BackpackKeys;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: one of the backpack's keys was pressed (backpack spec D42, D65). */
public record BackpackKeyPayload(Action action) implements CustomPacketPayload {
	public enum Action { OPEN, MAGNET, HOTBAR }

	public static final Type<BackpackKeyPayload> TYPE = new Type<>(ComedyMonkeysCreateAddons.asResource("backpack_key"));
	public static final StreamCodec<ByteBuf, BackpackKeyPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT
		.map(i -> new BackpackKeyPayload(Action.values()[Math.floorMod(i, Action.values().length)]), p -> p.action().ordinal());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private static final PayloadCooldown READY = new PayloadCooldown();

	public static void handle(BackpackKeyPayload payload, IPayloadContext context) {
		context.enqueueWork(() -> {
			// keys act from the game itself, never under another screen, and a few times a second at most
			if (!(context.player() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()
				|| player.containerMenu != player.inventoryMenu || !READY.ready(player, 4))
				return;
			switch (payload.action()) {
				case OPEN -> BackpackKeys.open(player);
				case MAGNET -> BackpackKeys.toggleMagnet(player);
				case HOTBAR -> BackpackKeys.swapHotbar(player);
			}
		});
	}
}
