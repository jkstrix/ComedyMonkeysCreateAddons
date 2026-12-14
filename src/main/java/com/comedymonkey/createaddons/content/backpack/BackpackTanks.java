package com.comedymonkey.createaddons.content.backpack;

import java.util.List;

import com.comedymonkey.createaddons.config.CMConfig;

import net.minecraft.world.entity.player.Player;

/**
 * The Water and Lava Tanks (spec D27, D37, D60). Their buckets go in and out through the panel's slots
 * ({@link BackpackData#workTank}); the Water Tank also fills itself slowly, a bucket every 30 s (config) while its
 * wearer is out in the rain or standing in water.
 */
public final class BackpackTanks {
	private BackpackTanks() {}

	/** Once a second: rain or water around the player tops up each carried Water Tank. */
	public static void rain(Player player, List<BackpackData> packs) {
		int seconds = CMConfig.SERVER.backpackRainSeconds();
		if (seconds <= 0)
			return;
		boolean wet = player.isInWater() || player.level().isRainingAt(player.blockPosition().above());
		for (BackpackData data : packs) {
			if (!data.active(UpgradeKind.WATER_TANK) || !wet)
				continue;
			data.rainTicks += 20;
			if (data.rainTicks < seconds * 20)
				continue;
			data.rainTicks = 0;
			if (data.fluid(0) + BackpackData.BUCKET <= data.capacity()) {
				data.setFluid(0, data.fluid(0) + BackpackData.BUCKET);
				data.workTank(0);
			}
		}
	}
}
