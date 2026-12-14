package com.comedymonkey.createaddons.content.backpack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Tool Holder (spec D24, D39, D66, D70, D74). Starting to break a block, or hitting a mob, with a tool or an empty
 * hand swaps the holder's best tool or weapon into the hand, the held one going into its place; never while holding
 * anything else. "Best" for a block: never a tool with 10 durability or less; Silk Touch for blocks that want it (glass,
 * ice: {@code silk_touch_preferred}); Fortune for ores; else the fastest, so long as it gets the block's drops. For a mob,
 * the most damage. It swaps only if the holder's tool beats the one in hand. Two seconds after the mining or fighting
 * stops, the item you held comes back. Sneak and scroll cycles the holder's tools into the hand by hand.
 */
public final class BackpackTools {
	public static final TagKey<Block> SILK_TOUCH_PREFERRED = TagKey.create(Registries.BLOCK, ComedyMonkeysCreateAddons.asResource("silk_touch_preferred"));
	public static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "ores"));
	/** Never swapped in with this much durability left or less (D70). */
	public static final int DURABILITY_GUARD = 10;
	/** How long after the last swing the held item comes back (D66: 2 s). */
	public static final int SWAP_BACK_TICKS = 40;

	/** A swap to undo: which pack, which holder slot holds the item that was in hand, and which inventory slot. */
	private static final class Swap {
		final UUID pack;
		final int holderSlot, inventorySlot;
		final ItemStack original;
		ItemStack swappedIn;
		long lastUsed;
		boolean mining;

		Swap(UUID pack, int holderSlot, int inventorySlot, ItemStack original, ItemStack swappedIn, long now) {
			this.pack = pack;
			this.holderSlot = holderSlot;
			this.inventorySlot = inventorySlot;
			this.original = original;
			this.swappedIn = swappedIn;
			this.lastUsed = now;
		}
	}

	private static final Map<UUID, Swap> SWAPS = new ConcurrentHashMap<>();

	private BackpackTools() {}

	/** Whether the hand allows a swap: a tool (anything the holder takes) or nothing (D24). */
	public static boolean handAllowsSwap(ItemStack held) {
		return held.isEmpty() || BackpackData.isTool(held);
	}

	// ---------------------------------------------------------------- choosing

	/** How good a tool is for breaking this block (D70); -1 if it must not be used (worn out). Higher is better. */
	public static double blockScore(Level level, ItemStack tool, BlockState state) {
		if (worn(tool))
			return -1;
		boolean drops = !state.requiresCorrectToolForDrops() || !tool.isEmpty() && tool.isCorrectToolForDrops(state);
		double speed = tool.isEmpty() ? 1 : tool.getDestroySpeed(state);
		if (speed > 1) {
			int efficiency = level(level, tool, Enchantments.EFFICIENCY);
			if (efficiency > 0)
				speed += efficiency * efficiency + 1;
		}
		double score = speed;
		if (drops)
			score += 1_000;
		if (state.is(SILK_TOUCH_PREFERRED) && level(level, tool, Enchantments.SILK_TOUCH) > 0)
			score += 100_000;
		if (state.is(ORES) && drops)
			score += 10_000 * level(level, tool, Enchantments.FORTUNE);
		return score;
	}

	/** How much damage a weapon does to this target (its attack damage, with Sharpness, Smite and the like). */
	public static double attackScore(ServerLevel level, Player player, ItemStack weapon, Entity target) {
		if (worn(weapon))
			return -1;
		double[] damage = { player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) };
		weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
			if (attribute.equals(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE)
				damage[0] += modifier.amount();
		});
		return EnchantmentHelper.modifyDamage(level, weapon, target, player.damageSources().playerAttack(player), (float) damage[0]);
	}

	private static boolean worn(ItemStack tool) {
		return tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= DURABILITY_GUARD;
	}

	private static int level(Level level, ItemStack tool, net.minecraft.resources.ResourceKey<Enchantment> key) {
		if (tool.isEmpty())
			return 0;
		Holder<Enchantment> enchantment = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
		return tool.getEnchantmentLevel(enchantment);
	}

	// ---------------------------------------------------------------- swapping

	/** Starting to break a block (D24): swap in the best tool for it. */
	public static void startMining(ServerPlayer player, List<BackpackData> packs, BlockPos pos) {
		Level level = player.level();
		BlockState state = level.getBlockState(pos);
		Swap swap = SWAPS.get(player.getUUID());
		if (swap != null)
			swap.lastUsed = level.getGameTime();
		// instant blocks (grass, torches) need no tool
		if (state.isAir() || state.getDestroySpeed(level, pos) == 0) {
			if (swap != null)
				swap.mining = false;
			return;
		}
		swapBest(player, packs, tool -> blockScore(level, tool, state));
		// still mining only if it takes more than a tick with what's now in hand: an instant break sends no "stopped",
		// and the swap-back would wait for it forever
		swap = SWAPS.get(player.getUUID());
		if (swap != null) {
			swap.lastUsed = level.getGameTime();
			swap.mining = state.getDestroyProgress(player, level, pos) < 1;
		}
	}

	/** Mining stopped or finished: the swap-back clock starts. */
	public static void stopMining(ServerPlayer player) {
		Swap swap = SWAPS.get(player.getUUID());
		if (swap != null) {
			swap.mining = false;
			swap.lastUsed = player.level().getGameTime();
		}
	}

	/** Hitting a mob (D24): swap in the best weapon for it, its damage counting on this very hit. */
	public static void attack(ServerPlayer player, List<BackpackData> packs, Entity target) {
		ServerLevel level = player.serverLevel();
		Swap swap = SWAPS.get(player.getUUID());
		if (swap != null)
			swap.lastUsed = level.getGameTime();
		ItemStack before = player.getMainHandItem();
		if (swapBest(player, packs, tool -> attackScore(level, player, tool, target)))
			applyHandModifiers(player, before, player.getMainHandItem());
	}

	private interface Score {
		double of(ItemStack tool);
	}

	/** Swaps in the holder's best tool if it beats the hand's. Returns whether it swapped. */
	private static boolean swapBest(ServerPlayer player, List<BackpackData> packs, Score score) {
		ItemStack held = player.getMainHandItem();
		if (!handAllowsSwap(held))
			return false;
		double best = score.of(held);
		BackpackData bestPack = null;
		int bestSlot = -1;
		for (BackpackData data : packs) {
			if (!data.active(UpgradeKind.TOOL_HOLDER))
				continue;
			for (int i = 0; i < BackpackData.TOOLS; i++) {
				ItemStack tool = data.tools().get(i);
				if (tool.isEmpty())
					continue;
				double s = score.of(tool);
				if (s > best) {
					best = s;
					bestPack = data;
					bestSlot = i;
				}
			}
			// the first holder with a better tool swaps (D40)
			if (bestPack != null)
				break;
		}
		if (bestPack == null)
			return false;
		int handSlot = player.getInventory().selected;
		ItemStack tool = bestPack.tools().get(bestSlot);
		Swap swap = SWAPS.get(player.getUUID());
		if (swap != null && (!swap.pack.equals(bestPack.id()) || swap.inventorySlot != handSlot))
			swap = null;
		bestPack.tools().set(bestSlot, held);
		bestPack.setChanged();
		player.getInventory().setItem(handSlot, tool);
		long now = player.level().getGameTime();
		if (swap == null)
			SWAPS.put(player.getUUID(), new Swap(bestPack.id(), bestSlot, handSlot, held.copy(), tool.copy(), now));
		else if (swap.holderSlot == bestSlot)
			// the item first held was the best this time: it's back in hand, nothing to undo
			SWAPS.remove(player.getUUID());
		else {
			// swapping again (a different block): the item first held stays where it is, in the holder
			swap.swappedIn = tool.copy();
			swap.lastUsed = now;
		}
		clink(player);
		return true;
	}

	/**
	 * Puts the new weapon's attack modifiers on at once, as vanilla does a tick later, so the hit that swapped it in
	 * counts with it (vanilla removes then adds, so doing it early is harmless).
	 */
	private static void applyHandModifiers(Player player, ItemStack before, ItemStack after) {
		before.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
			AttributeInstance instance = player.getAttributes().getInstance(attribute);
			if (instance != null)
				instance.removeModifier(modifier.id());
		});
		after.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
			AttributeInstance instance = player.getAttributes().getInstance(attribute);
			if (instance != null) {
				instance.removeModifier(modifier.id());
				instance.addTransientModifier(modifier);
			}
		});
	}

	/** Every tick: two seconds after the last swing, the item first held comes back (D66). */
	public static void tick(ServerPlayer player, List<BackpackData> packs) {
		Swap swap = SWAPS.get(player.getUUID());
		// never mid-use (a trident being charged, a bow drawn)
		if (swap == null || swap.mining || player.isUsingItem() || player.level().getGameTime() - swap.lastUsed < SWAP_BACK_TICKS)
			return;
		SWAPS.remove(player.getUUID());
		BackpackData pack = null;
		for (BackpackData data : packs)
			if (data.id().equals(swap.pack))
				pack = data;
		if (pack == null || pack.find(UpgradeKind.TOOL_HOLDER) < 0)
			return;
		ItemStack inHand = player.getInventory().getItem(swap.inventorySlot);
		ItemStack inHolder = pack.tools().get(swap.holderSlot);
		boolean handIsTool = !inHand.isEmpty() && inHand.is(swap.swappedIn.getItem());
		boolean holderIsOriginal = swap.original.isEmpty() ? inHolder.isEmpty() : ItemStack.isSameItemSameComponents(inHolder, swap.original);
		if (!holderIsOriginal || !handIsTool && !inHand.isEmpty())
			return;
		// the tool goes back (unless it broke), the original comes out
		pack.tools().set(swap.holderSlot, inHand);
		pack.setChanged();
		player.getInventory().setItem(swap.inventorySlot, inHolder);
		// the hand may empty here: moved back by the holder, not used up, so Refill leaves it
		BackpackRefill.moved(player);
		clink(player);
	}

	/** Sneak and scroll (D74): the next (or previous) holder tool into the hand, the held one to the end of the line. */
	public static void cycle(ServerPlayer player, List<BackpackData> packs, boolean forward) {
		ItemStack held = player.getMainHandItem();
		if (!handAllowsSwap(held))
			return;
		for (BackpackData data : packs) {
			if (!data.active(UpgradeKind.TOOL_HOLDER))
				continue;
			List<ItemStack> line = new ArrayList<>();
			for (ItemStack tool : data.tools())
				if (!tool.isEmpty())
					line.add(tool);
			if (line.isEmpty())
				continue;
			ItemStack next = forward ? line.removeFirst() : line.removeLast();
			if (!held.isEmpty()) {
				if (forward)
					line.addLast(held);
				else
					line.addFirst(held);
			}
			for (int i = 0; i < BackpackData.TOOLS; i++)
				data.tools().set(i, i < line.size() ? line.get(i) : ItemStack.EMPTY);
			data.setChanged();
			player.getInventory().setItem(player.getInventory().selected, next);
			SWAPS.remove(player.getUUID());
			clink(player);
			return;
		}
	}

	/** A soft clink for every swap (D50); a placeholder until the sound stage. */
	private static void clink(Player player) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN.value(),
			SoundSource.PLAYERS, 0.3f, 1.6f);
	}

	/** Forgets a player's swap (logging out). */
	public static void forget(Player player) {
		SWAPS.remove(player.getUUID());
	}

	/** For tests: whether a swap-back is waiting. */
	@Nullable
	public static ItemStack pendingOriginal(Player player) {
		Swap swap = SWAPS.get(player.getUUID());
		return swap == null ? null : swap.original;
	}
}
