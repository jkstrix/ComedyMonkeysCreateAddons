package com.comedymonkey.createaddons.content.backpack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.compat.curios.BackpackCurios;
import com.comedymonkey.createaddons.registry.ModDataComponents;
import com.simibubi.create.content.logistics.box.PackageItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Backpack items: their id, tier, dye and contents, and where a player carries them. */
public final class Backpacks {
	private Backpacks() {}

	public static boolean isBackpack(ItemStack stack) {
		return stack.getItem() instanceof BackpackItem;
	}

	@Nullable
	public static BackpackTier tierOf(ItemStack stack) {
		return stack.getItem() instanceof BackpackItem item ? item.tier() : null;
	}

	@Nullable
	public static UUID id(ItemStack stack) {
		return stack.get(ModDataComponents.BACKPACK_ID.get());
	}

	/** The backpack's id, given one now if it has none yet (a newly crafted one). */
	public static UUID ensureId(ItemStack stack) {
		UUID id = id(stack);
		if (id == null) {
			id = UUID.randomUUID();
			stack.set(ModDataComponents.BACKPACK_ID.get(), id);
		}
		return id;
	}

	@Nullable
	public static DyeColor dye(ItemStack stack) {
		return stack.get(ModDataComponents.BACKPACK_DYE.get());
	}

	public static BackpackLook look(ItemStack stack) {
		BackpackLook look = stack.get(ModDataComponents.BACKPACK_LOOK.get());
		return look != null ? look : BackpackLook.NONE;
	}

	/** This backpack item's contents on the server (given an id if it had none). */
	public static BackpackData data(MinecraftServer server, ItemStack stack) {
		BackpackTier tier = tierOf(stack);
		return BackpackStorage.get(server).get(ensureId(stack), tier != null ? tier : BackpackTier.PLAIN);
	}

	/** Copies the backpack's look into its item, if it changed (so the worn model and tooltip follow its upgrades). */
	public static void updateLook(ItemStack stack, BackpackData data) {
		BackpackLook look = BackpackLook.of(data);
		if (!look.equals(look(stack)))
			stack.set(ModDataComponents.BACKPACK_LOOK.get(), look);
	}

	/**
	 * Whether a stack is a backpack, or a container item (shulker box, bundle, Create package) holding one at any depth:
	 * none of these go inside a backpack (D47, D79).
	 */
	public static boolean holdsBackpack(ItemStack stack) {
		return holdsBackpack(stack, 0);
	}

	private static boolean holdsBackpack(ItemStack stack, int depth) {
		if (stack.isEmpty())
			return false;
		if (isBackpack(stack))
			return true;
		if (depth > 8)
			return false;
		ItemContainerContents container = stack.get(DataComponents.CONTAINER);
		if (container != null)
			for (ItemStack inside : container.nonEmptyItems())
				if (holdsBackpack(inside, depth + 1))
					return true;
		BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
		if (bundle != null)
			for (ItemStack inside : bundle.items())
				if (holdsBackpack(inside, depth + 1))
					return true;
		if (PackageItem.isPackage(stack)) {
			ItemStackHandler contents = PackageItem.getContents(stack);
			for (int i = 0; i < contents.getSlots(); i++)
				if (holdsBackpack(contents.getStackInSlot(i), depth + 1))
					return true;
		}
		return false;
	}

	/** The backpack worn on the back: Curios' back slot first, else the chest slot (D41). Empty if none. */
	public static ItemStack worn(LivingEntity entity) {
		if (ModList.get().isLoaded(ComedyMonkeysCreateAddons.CURIOS_ID)) {
			ItemStack back = BackpackCurios.findBackpack(entity);
			if (!back.isEmpty())
				return back;
		}
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		return isBackpack(chest) ? chest : ItemStack.EMPTY;
	}

	/** Every backpack a player has on them that runs: the worn one first, then the inventory in slot order (D40, D80). */
	public static List<ItemStack> carried(Player player) {
		List<ItemStack> packs = new ArrayList<>();
		ItemStack worn = worn(player);
		if (!worn.isEmpty())
			packs.add(worn);
		for (ItemStack stack : player.getInventory().items)
			if (isBackpack(stack) && stack != worn)
				packs.add(stack);
		ItemStack offhand = player.getOffhandItem();
		if (isBackpack(offhand) && offhand != worn)
			packs.add(offhand);
		return packs;
	}
}
