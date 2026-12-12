package com.comedymonkey.createaddons.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.comedymonkey.createaddons.content.catapult.CatapultRamps;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A formed Spring Catapult's rails are drawn, not blocks, so moving entities are stopped by them here: their boxes join
 * the entity collisions an entity's move is checked against (both sides alike, see {@link CatapultRamps}).
 */
@Mixin(Entity.class)
public abstract class EntityCatapultRampMixin {
	@ModifyExpressionValue(method = "collide", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"),
		require = 1)
	private List<VoxelShape> comedymonkeysaddons$catapultRamps(List<VoxelShape> shapes, @Local(argsOnly = true) Vec3 movement) {
		Entity self = (Entity) (Object) this;
		// the step-up pass checks a box raised by the step height against the same list
		return CatapultRamps.withRamps(self, self.getBoundingBox().expandTowards(movement).expandTowards(0, self.maxUpStep(), 0), movement, shapes);
	}
}
