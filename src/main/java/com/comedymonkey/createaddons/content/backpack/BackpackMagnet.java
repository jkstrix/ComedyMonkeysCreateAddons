package com.comedymonkey.createaddons.content.backpack;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.config.CMConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The Magnet Upgrade (spec D25, D38, D54, D90): every half second, dropped items within 5 blocks (config) that pass its
 * Create filter move into the first carried backpack with room, worn first (D40). It's Create-safe: items on belts and
 * depots, in chutes and machines aren't dropped items at all; of those that are, it leaves alone what an Encased Fan is
 * processing, what a funnel or chute has just put out (anything under a second old), anything still under a pickup
 * delay, what the player dropped in the last 2 s, and anything another mod has marked not to be moved. A placed pack
 * does the same round itself.
 */
public final class BackpackMagnet {
	/** How long the player's own drops are left alone (D38: 2 s). */
	public static final int OWN_DROP_TICKS = 40;
	/** Items younger than this are left alone: a funnel, chute or ejector has only just put them out (D38). */
	public static final int SETTLE_TICKS = 20;

	private BackpackMagnet() {}

	/** One Magnet round for a player's packs. */
	public static void pull(Player player, List<BackpackData> packs) {
		if (player.isSpectator())
			return;
		boolean any = false;
		for (BackpackData data : packs)
			any |= data.active(UpgradeKind.MAGNET);
		if (!any)
			return;
		double r = CMConfig.SERVER.backpackMagnetRadius();
		for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(r),
			e -> pullable(e, player))) {
			int before = item.getItem().getCount();
			ItemStack left = intoPacks(player.level(), packs, item.getItem(), true);
			int taken = before - left.getCount();
			if (taken > 0) {
				player.take(item, taken);
				settle(item, left);
			}
		}
	}

	/** A placed pack's Magnet round, around its block (D54). */
	public static void pull(Level level, BlockPos pos, BackpackData data) {
		if (!data.active(UpgradeKind.MAGNET))
			return;
		double r = CMConfig.SERVER.backpackMagnetRadius();
		boolean took = false;
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(r), e -> pullable(e, null))) {
			int before = item.getItem().getCount();
			ItemStack left = intoPacks(level, List.of(data), item.getItem(), true);
			if (left.getCount() != before) {
				settle(item, left);
				took = true;
			}
		}
		if (took)
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2f,
				((level.random.nextFloat() - level.random.nextFloat()) * 0.7f + 1) * 2);
	}

	/**
	 * Walk-over pickups with a Magnet on (D90): the item goes into the packs first. Returns what's left for the
	 * inventory, or null if no carried pack has its Magnet on.
	 */
	@Nullable
	public static ItemStack pickUp(Player player, List<BackpackData> packs, ItemStack stack) {
		boolean any = false;
		for (BackpackData data : packs)
			any |= data.active(UpgradeKind.MAGNET);
		return any ? intoPacks(player.level(), packs, stack, true) : null;
	}

	/** Offers a stack to each pack with an active Magnet, in order; returns what none took. */
	static ItemStack intoPacks(Level level, List<BackpackData> packs, ItemStack stack, boolean magnetOnly) {
		ItemStack left = stack.copy();
		for (BackpackData data : packs) {
			if (left.isEmpty())
				break;
			if (magnetOnly && !data.active(UpgradeKind.MAGNET))
				continue;
			if (!data.passes(level, UpgradeKind.MAGNET, left, true))
				continue;
			left = data.receive(level, left);
		}
		return left;
	}

	/** Whether the Magnet may take this item (the Create-safe rules, D25, D38). {@code player}: whose own drops wait. */
	public static boolean pullable(ItemEntity item, @Nullable Player player) {
		if (!item.isAlive() || item.getItem().isEmpty() || item.hasPickUpDelay() || item.getAge() < SETTLE_TICKS
			|| item.getTarget() != null && (player == null || !item.getTarget().equals(player.getUUID())))
			return false;
		CompoundTag data = item.getPersistentData();
		// NeoForge's convention for "leave this where it is" (conveyors, item displays)
		if (data.contains("PreventRemoteMovement"))
			return false;
		// an Encased Fan is washing, smoking or blasting it (Create's in-world processing)
		if (data.getCompound("CreateData").contains("Processing"))
			return false;
		if (player != null) {
			Entity thrower = item.getOwner();
			if (thrower == player && item.getAge() < OWN_DROP_TICKS)
				return false;
		}
		return true;
	}

	/** Leaves what's left on the ground, or removes the item if nothing is. */
	private static void settle(ItemEntity item, ItemStack left) {
		if (left.isEmpty())
			item.discard();
		else
			item.setItem(left);
	}
}
