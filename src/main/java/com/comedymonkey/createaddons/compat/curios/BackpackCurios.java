package com.comedymonkey.createaddons.compat.curios;

import java.util.function.Consumer;

import com.comedymonkey.createaddons.content.backpack.BackpackTier;
import com.comedymonkey.createaddons.content.backpack.Backpacks;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Backpacks in Curios' {@code back} slot (backpack spec D41): the tag {@code curios:back} lets them in, this gives them
 * the leather equip sound. Right-click opens a backpack, so it never equips from use. Only loaded with Curios installed.
 */
public final class BackpackCurios {
	public static final String BACK = JetpackCurios.BACK;

	private BackpackCurios() {}

	public static void init() {
		ICurioItem curio = new ICurioItem() {
			@Override
			public ICurio.SoundInfo getEquipSound(SlotContext slot, ItemStack stack) {
				return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 1);
			}

			@Override
			public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
				return false;
			}
		};
		for (BackpackTier tier : BackpackTier.values())
			CuriosApi.registerCurio(tier.item(), curio);
	}

	/** The backpack in this entity's back slot, or empty. */
	public static ItemStack findBackpack(LivingEntity entity) {
		return CuriosApi.getCuriosInventory(entity).flatMap(inventory -> inventory.getStacksHandler(BACK)).map(handler -> {
			for (int i = 0; i < handler.getSlots(); i++) {
				ItemStack stack = handler.getStacks().getStackInSlot(i);
				if (Backpacks.isBackpack(stack))
					return stack;
			}
			return ItemStack.EMPTY;
		}).orElse(ItemStack.EMPTY);
	}

	/** The back slot holding this very stack, or -1. */
	public static int backSlotOf(LivingEntity entity, ItemStack stack) {
		return CuriosApi.getCuriosInventory(entity).flatMap(inventory -> inventory.getStacksHandler(BACK)).map(handler -> {
			for (int i = 0; i < handler.getSlots(); i++)
				if (handler.getStacks().getStackInSlot(i) == stack)
					return i;
			return -1;
		}).orElse(-1);
	}

	/** What's in this back slot now (empty if it's gone). */
	public static ItemStack inBackSlot(LivingEntity entity, int slot) {
		return CuriosApi.getCuriosInventory(entity).flatMap(inventory -> inventory.getStacksHandler(BACK))
			.map(handler -> slot >= 0 && slot < handler.getSlots() ? handler.getStacks().getStackInSlot(slot) : ItemStack.EMPTY)
			.orElse(ItemStack.EMPTY);
	}

	/** Puts this backpack in an empty back slot; false if there's none free. */
	public static boolean tryWear(LivingEntity entity, ItemStack stack) {
		return CuriosApi.getCuriosInventory(entity).flatMap(inventory -> inventory.getStacksHandler(BACK)).map(handler -> {
			for (int i = 0; i < handler.getSlots(); i++)
				if (handler.getStacks().getStackInSlot(i).isEmpty()) {
					handler.getStacks().setStackInSlot(i, stack);
					return true;
				}
			return false;
		}).orElse(false);
	}

	/** Every stack in any of this entity's Curios slots (the dupe guard looks there too). */
	public static void forEachCurio(LivingEntity entity, Consumer<ItemStack> action) {
		CuriosApi.getCuriosInventory(entity).ifPresent(inventory -> inventory.getCurios().values().forEach(handler -> {
			for (int i = 0; i < handler.getSlots(); i++)
				action.accept(handler.getStacks().getStackInSlot(i));
		}));
	}

	/** Whether the back slot's model is shown (Curios' own render toggle, D81). */
	public static boolean shown(LivingEntity entity) {
		return JetpackCurios.wearsOnBack(entity);
	}
}
