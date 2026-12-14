package com.comedymonkey.createaddons.content.backpack;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.compat.curios.BackpackCurios;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Where an open backpack is: a slot of the player's inventory (hand, off hand, chest slot), Curios' back slot, or set
 * down at a block. The screen stays open only while the pack is still there.
 */
public record BackpackSource(Kind kind, int slot, @Nullable BlockPos pos) {
	public enum Kind { INVENTORY, CURIOS, PLACED }

	public static BackpackSource inventory(int slot) {
		return new BackpackSource(Kind.INVENTORY, slot, null);
	}

	public static BackpackSource curios(int slot) {
		return new BackpackSource(Kind.CURIOS, slot, null);
	}

	public static BackpackSource placed(BlockPos pos) {
		return new BackpackSource(Kind.PLACED, -1, pos);
	}

	/** The backpack item there now (empty for a placed pack, or if it's gone). */
	public ItemStack stack(Player player) {
		return switch (kind) {
			case INVENTORY -> slot >= 0 && slot < player.getInventory().getContainerSize() ? player.getInventory().getItem(slot) : ItemStack.EMPTY;
			case CURIOS -> BackpackCurios.inBackSlot(player, slot);
			case PLACED -> ItemStack.EMPTY;
		};
	}

	/** The inventory slot holding the open pack, locked while it's open; -1 if it isn't in the inventory. */
	public int lockedInventorySlot() {
		return kind == Kind.INVENTORY ? slot : -1;
	}

	public void write(FriendlyByteBuf buf) {
		buf.writeEnum(kind);
		buf.writeVarInt(slot);
		if (kind == Kind.PLACED)
			buf.writeBlockPos(pos);
	}

	public static BackpackSource read(FriendlyByteBuf buf) {
		Kind kind = buf.readEnum(Kind.class);
		int slot = buf.readVarInt();
		return new BackpackSource(kind, slot, kind == Kind.PLACED ? buf.readBlockPos() : null);
	}
}
