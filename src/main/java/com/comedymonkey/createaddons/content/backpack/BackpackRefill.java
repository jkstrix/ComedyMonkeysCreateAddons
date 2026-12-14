package com.comedymonkey.createaddons.content.backpack;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The Refill Upgrade (spec D55, D75): when a stack in hand runs out (the last block placed, the last pearl thrown, the
 * last bite eaten), a matching stack (same item and components) moves in from the backpack; when a tool breaks in hand,
 * the same kind of tool (same item) takes its place. Watched tick by tick: the hand went empty while that item's count
 * on the player fell by what the hand held, and nothing was thrown, so it was used up rather than moved or dropped.
 */
public final class BackpackRefill {
	/** What each hand held last tick, per player: main hand slot, main hand, off hand. */
	private record Seen(int slot, ItemStack main, int mainTotal, ItemStack off, int offTotal) {}

	private static final Map<UUID, Seen> SEEN = new ConcurrentHashMap<>();
	/** Players who threw an item this tick (Q, or out of a screen): their emptied hand isn't refilled. */
	private static final Map<UUID, Boolean> TOSSED = new ConcurrentHashMap<>();

	private BackpackRefill() {}

	/** The player threw something this tick. */
	public static void tossed(Player player) {
		TOSSED.put(player.getUUID(), true);
	}

	/** The pack itself moved the held stack this tick (the hotbar swap, a tool swapped back): not used up. */
	public static void moved(Player player) {
		TOSSED.put(player.getUUID(), true);
	}

	public static void forget(Player player) {
		SEEN.remove(player.getUUID());
		TOSSED.remove(player.getUUID());
	}

	/** Every tick, after the player's actions: refill an emptied hand, then remember both hands. */
	public static void tick(Player player, List<BackpackData> packs) {
		boolean any = false;
		for (BackpackData data : packs)
			any |= data.active(UpgradeKind.REFILL);
		if (!any) {
			forget(player);
			return;
		}
		Inventory inventory = player.getInventory();
		Seen seen = SEEN.get(player.getUUID());
		boolean tossed = TOSSED.remove(player.getUUID()) != null;
		// with a screen open, a hand that empties was moved by hand (into a chest, into the pack), not used up
		if (seen != null && !tossed && inventory.selected == seen.slot() && player.containerMenu == player.inventoryMenu) {
			refill(player, packs, InteractionHand.MAIN_HAND, seen.main(), seen.mainTotal());
			refill(player, packs, InteractionHand.OFF_HAND, seen.off(), seen.offTotal());
		}
		ItemStack main = player.getMainHandItem(), off = player.getOffhandItem();
		SEEN.put(player.getUUID(), new Seen(inventory.selected, main.copy(), total(player, main), off.copy(), total(player, off)));
	}

	private static void refill(Player player, List<BackpackData> packs, InteractionHand hand, ItemStack was, int wasTotal) {
		if (was.isEmpty() || !player.getItemInHand(hand).isEmpty())
			return;
		// moved elsewhere (into another slot, onto the cursor) rather than used up
		if (wasTotal - total(player, was) < was.getCount())
			return;
		boolean tool = was.isDamageableItem();
		for (BackpackData data : packs) {
			if (!data.active(UpgradeKind.REFILL))
				continue;
			for (int i = 0; i < data.getContainerSize(); i++) {
				ItemStack stack = data.getItem(i);
				if (stack.isEmpty() || (tool ? !stack.is(was.getItem()) : !ItemStack.isSameItemSameComponents(stack, was)))
					continue;
				ItemStack taken = data.removeItem(i, Math.min(stack.getCount(), stack.getMaxStackSize()));
				player.setItemInHand(hand, taken);
				return;
			}
		}
	}

	/** How many of exactly this item (any damage, for tools) the player has: inventory and cursor. */
	private static int total(Player player, ItemStack like) {
		if (like.isEmpty())
			return 0;
		boolean tool = like.isDamageableItem();
		int n = 0;
		Inventory inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++)
			n += matching(inventory.getItem(i), like, tool);
		n += matching(player.containerMenu.getCarried(), like, tool);
		return n;
	}

	private static int matching(ItemStack stack, ItemStack like, boolean tool) {
		if (stack.isEmpty())
			return 0;
		return (tool ? stack.is(like.getItem()) : ItemStack.isSameItemSameComponents(stack, like)) ? stack.getCount() : 0;
	}
}
