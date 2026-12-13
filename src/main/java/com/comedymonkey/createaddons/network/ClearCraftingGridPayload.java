package com.comedymonkey.createaddons.network;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the Crafting Barrel's clear-grid button (grid into the barrel, then the player). */
public record ClearCraftingGridPayload() implements CustomPacketPayload {
	public static final Type<ClearCraftingGridPayload> TYPE = new Type<>(ComedyMonkeysCreateAddons.asResource("clear_crafting_grid"));
	public static final StreamCodec<ByteBuf, ClearCraftingGridPayload> STREAM_CODEC = StreamCodec.unit(new ClearCraftingGridPayload());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(ClearCraftingGridPayload payload, IPayloadContext context) {
		context.enqueueWork(() -> {
			Player player = context.player();
			if (!player.isSpectator() && player.containerMenu instanceof CraftingBarrelMenu menu && menu.stillValid(player))
				menu.clearGrid();
		});
	}
}
