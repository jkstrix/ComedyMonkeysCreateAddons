package com.comedymonkey.createaddons.content.backpack;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.compat.curios.BackpackCurios;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * The backpack's keys on the server (spec D42, D65): B opens the worn pack, else the first one carried; the magnet key
 * switches a Magnet on or off; the hotbar key swaps the hotbar with the pack's top row.
 */
public final class BackpackKeys {
	private BackpackKeys() {}

	/** B: the worn pack, else the first in the inventory (hotbar and main, then the off hand). False if none. */
	public static boolean open(ServerPlayer player) {
		BackpackSource source = toOpen(player);
		if (source == null)
			return false;
		BackpackOpening.openItem(player, source);
		return true;
	}

	/** Which pack B opens: the worn one (Curios' back slot, else the chest slot), else the first carried; null if none. */
	@Nullable
	public static BackpackSource toOpen(Player player) {
		if (ModList.get().isLoaded(ComedyMonkeysCreateAddons.CURIOS_ID)) {
			ItemStack back = BackpackCurios.findBackpack(player);
			if (!back.isEmpty())
				return BackpackSource.curios(BackpackCurios.backSlotOf(player, back));
		}
		if (Backpacks.isBackpack(player.getItemBySlot(EquipmentSlot.CHEST)))
			return BackpackSource.inventory(Inventory.INVENTORY_SIZE + EquipmentSlot.CHEST.getIndex());
		Inventory inventory = player.getInventory();
		for (int i = 0; i < inventory.items.size(); i++)
			if (Backpacks.isBackpack(inventory.items.get(i)))
				return BackpackSource.inventory(i);
		if (Backpacks.isBackpack(player.getOffhandItem()))
			return BackpackSource.inventory(Inventory.SLOT_OFFHAND);
		return null;
	}

	/**
	 * The magnet key: switches the Magnet of the worn pack, else of the first carried pack with one fitted, as its
	 * switch on the screen does; says which way in the action bar. False if no carried pack has a Magnet.
	 */
	public static boolean toggleMagnet(ServerPlayer player) {
		BackpackStorage storage = BackpackStorage.get(player.server);
		for (ItemStack stack : Backpacks.carried(player)) {
			java.util.UUID id = Backpacks.id(stack);
			BackpackData data = id == null ? null : storage.find(id);
			if (data == null)
				continue;
			int slot = data.find(UpgradeKind.MAGNET);
			if (slot < 0)
				continue;
			data.setDisabledMask(data.disabledMask() ^ 1 << slot);
			Backpacks.updateLook(stack, data);
			player.displayClientMessage(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.magnet."
				+ (data.enabled(slot) ? "on" : "off")), true);
			return true;
		}
		player.displayClientMessage(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.magnet.none"), true);
		return false;
	}

	/**
	 * The hotbar key (D65, D69): each hotbar slot swaps with the same slot of the pack's top row (worn, else the first
	 * carried). A pair is left alone if the hotbar side is or holds a backpack (the pack itself, if it's on the hotbar),
	 * or the pack side is a stack too big for a hotbar slot (a Stack Upgrade's). Returns how many slots swapped.
	 */
	public static int swapHotbar(ServerPlayer player) {
		var carried = Backpacks.carried(player);
		if (carried.isEmpty())
			return 0;
		ItemStack pack = carried.getFirst();
		BackpackOpening.guard(player.server, pack);
		BackpackData data = Backpacks.data(player.server, pack);
		Inventory inventory = player.getInventory();
		int swapped = 0;
		for (int i = 0; i < Inventory.getSelectionSize() && i < data.getContainerSize(); i++) {
			ItemStack hot = inventory.items.get(i), packed = data.getItem(i);
			if (hot.isEmpty() && packed.isEmpty())
				continue;
			if (Backpacks.holdsBackpack(hot) || packed.getCount() > packed.getMaxStackSize())
				continue;
			inventory.items.set(i, packed);
			data.setItem(i, hot);
			swapped++;
		}
		if (swapped > 0) {
			inventory.setChanged();
			BackpackRefill.moved(player);
			// a placeholder: the open rustle, quieter (D50 has no swap sound)
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER,
				SoundSource.PLAYERS, 0.4f, 1.3f);
		}
		return swapped;
	}
}
