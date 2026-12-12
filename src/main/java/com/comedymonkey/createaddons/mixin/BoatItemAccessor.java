package com.comedymonkey.createaddons.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BoatItem;

/** The kind of boat a boat item makes, for putting one on a Spring Catapult's seat ({@code CatapultSeatEntity}). */
@Mixin(BoatItem.class)
public interface BoatItemAccessor {
	@Accessor("type")
	Boat.Type comedymonkeysaddons$type();

	@Accessor("hasChest")
	boolean comedymonkeysaddons$hasChest();
}
