package com.comedymonkey.createaddons.content.backpack;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

/**
 * The Bedroll Upgrade (spec D58, D69): its panel's Sleep button lies you down where you stand, by vanilla's rules (at
 * night or in a thunderstorm, with no monsters near), never in the Nether or the End, and never sets your spawn. The
 * night passes as in a bed once everyone needed is asleep.
 */
public final class BackpackBedroll {
	/**
	 * Players asleep on a bedroll (server), and where they stood: they may sleep without a bed under them, and wake
	 * where they lay down (lying down lifts a sleeper as onto a bed, which would leave them in a low ceiling).
	 */
	private static final java.util.Map<UUID, Vec3> SLEEPERS = new ConcurrentHashMap<>();

	private BackpackBedroll() {}

	/** Why the player can't sleep here and now, or null if they can (the panel shows it, D87). */
	@Nullable
	public static Component problem(Player player) {
		Level level = player.level();
		if (!level.dimensionType().bedWorks())
			return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.gui.bedroll.not_here");
		if (level.isDay())
			return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.gui.bedroll.not_now");
		if (monstersNear(player))
			return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.gui.bedroll.not_safe");
		if (player.isPassenger() || !player.onGround() || player.isSleeping() || player.isInWater() || player.isInLava())
			return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.gui.bedroll.not_steady");
		return null;
	}

	/** Vanilla's check for a bed: monsters within 8 blocks across and 5 up or down that would stop a rest. */
	private static boolean monstersNear(Player player) {
		Vec3 at = player.position();
		List<Monster> monsters = player.level().getEntitiesOfClass(Monster.class,
			new AABB(at.x - 8, at.y - 5, at.z - 8, at.x + 8, at.y + 5, at.z + 8), m -> m.isPreventingPlayerRest(player));
		return !monsters.isEmpty();
	}

	/** The Sleep button (server): lies down if it can, else says why. Returns whether they're now asleep. */
	public static boolean sleep(ServerPlayer player, List<BackpackData> packs) {
		boolean has = false;
		for (BackpackData data : packs)
			has |= data.active(UpgradeKind.BEDROLL);
		if (!has)
			return false;
		Component problem = problem(player);
		if (problem != null) {
			player.displayClientMessage(problem, true);
			return false;
		}
		BlockPos pos = player.blockPosition();
		// other mods' sleep rules get their say, as for a bed
		var vetoed = net.neoforged.neoforge.event.EventHooks.canPlayerStartSleeping(player, pos,
			com.mojang.datafixers.util.Either.right(net.minecraft.util.Unit.INSTANCE)).left();
		if (vetoed.isPresent()) {
			if (vetoed.get().getMessage() != null)
				player.displayClientMessage(vetoed.get().getMessage(), true);
			return false;
		}
		player.closeContainer();
		SLEEPERS.put(player.getUUID(), player.position());
		player.startSleeping(pos);
		player.awardStat(Stats.SLEEP_IN_BED);
		player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
		if (player.level() instanceof ServerLevel level)
			level.updateSleepingPlayerList();
		return true;
	}

	/** Whether the player is asleep on a bedroll. */
	public static boolean onBedroll(Player player) {
		return SLEEPERS.containsKey(player.getUUID());
	}

	/**
	 * Lying with no bed under them doesn't wake a bedroll sleeper (vanilla wakes anyone whose bed is gone). Day still
	 * does. On the client every sleeper off a bed is let be: the server decides, and wakes them when it should.
	 */
	public static void canContinue(CanContinueSleepingEvent event) {
		if (event.getProblem() != Player.BedSleepingProblem.NOT_POSSIBLE_HERE || !(event.getEntity() instanceof Player player))
			return;
		if (player.level().isClientSide() || SLEEPERS.containsKey(player.getUUID()))
			event.setContinueSleeping(true);
	}

	public static void wokeUp(PlayerWakeUpEvent event) {
		if (event.getEntity().level().isClientSide())
			return;
		// back down where they lay (waking off a bed keeps the position; the server then sends it to the client)
		Vec3 stood = SLEEPERS.remove(event.getEntity().getUUID());
		if (stood != null)
			event.getEntity().setPos(stood.x, stood.y, stood.z);
	}

	public static void forget(Player player) {
		SLEEPERS.remove(player.getUUID());
	}
}
