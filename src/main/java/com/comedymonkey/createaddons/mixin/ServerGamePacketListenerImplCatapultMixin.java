package com.comedymonkey.createaddons.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.comedymonkey.createaddons.content.catapult.CatapultLaunches;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * A Spring Catapult throws players at up to 30 blocks a tick (player-catapult spec D7, D33). The server's "moved too
 * quickly" checks only allow for the speed the server itself thinks the player (or the boat they steer) has, and a
 * client-steered boat's speed is zeroed on the server every tick, so a throw would be snapped back. Until a thrown player
 * lands (or a minute passes), the speed allowed for is raised to a little over the launch speed, and no further
 * ({@link CatapultLaunches#allowance}). Each method has exactly one {@code Vec3.lengthSqr()} call: the one in that check.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplCatapultMixin {
	@Shadow
	public ServerPlayer player;

	@ModifyExpressionValue(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;lengthSqr()D", ordinal = 0),
		require = 1)
	private double comedymonkeysaddons$catapultPlayerSpeed(double original) {
		return Math.max(original, CatapultLaunches.allowance(player));
	}

	@ModifyExpressionValue(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;lengthSqr()D", ordinal = 0),
		require = 1)
	private double comedymonkeysaddons$catapultVehicleSpeed(double original) {
		return Math.max(original, Math.max(CatapultLaunches.allowance(player.getRootVehicle()), CatapultLaunches.allowance(player)));
	}
}
