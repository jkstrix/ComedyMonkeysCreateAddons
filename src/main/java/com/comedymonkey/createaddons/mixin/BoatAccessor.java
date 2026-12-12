package com.comedymonkey.createaddons.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.vehicle.Boat;

/** A boat held on a Spring Catapult's seat doesn't turn: its driver's steering is cleared each tick ({@code CatapultSeatEntity}). */
@Mixin(Boat.class)
public interface BoatAccessor {
	@Accessor("deltaRotation")
	void comedymonkeysaddons$setDeltaRotation(float rotation);
}
