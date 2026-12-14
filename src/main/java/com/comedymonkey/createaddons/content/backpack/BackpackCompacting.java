package com.comedymonkey.createaddons.content.backpack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * The Compacting Upgrade (spec D59, D88): as items come in, squeezes them with a 3x3 or 2x2 crafting recipe of that one
 * item, but only a reversible one, whose result crafts straight back into the same items (nuggets ↔ ingots ↔ blocks,
 * wheat ↔ hay bale). Sand never becomes sandstone. Its filter narrows which items it squeezes; empty, it squeezes every
 * reversible one. What it makes is squeezed again (nuggets on to blocks).
 */
public final class BackpackCompacting {
	/** A recipe found for an item: how many go in, and what comes out. */
	public record Squeeze(int count, ItemStack result) {}

	private static final Squeeze NONE = new Squeeze(0, ItemStack.EMPTY);
	/** Per recipe manager (a reload makes a new one): the squeeze found for each plain item, or NONE. */
	private static final Map<RecipeManager, Map<Item, Squeeze>> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

	private BackpackCompacting() {}

	/** Squeezes this item in the pack as far as it goes, then what that made. */
	public static void compact(Level level, BackpackData data, ItemStack arrived) {
		ItemStack like = arrived.copyWithCount(1);
		for (int depth = 0; depth < 4 && !like.isEmpty(); depth++) {
			if (!data.passes(level, UpgradeKind.COMPACTING, like, true))
				return;
			Squeeze squeeze = squeeze(level, like);
			if (squeeze == null)
				return;
			boolean made = false;
			while (data.count(like) >= squeeze.count()) {
				ItemStack result = squeeze.result().copy();
				data.take(like, squeeze.count());
				ItemStack left = data.store(result, false);
				if (!left.isEmpty()) {
					// no room for the result: put the items back as they were
					data.take(result, result.getCount() - left.getCount());
					data.store(like.copyWithCount(squeeze.count()), false);
					break;
				}
				made = true;
			}
			if (!made)
				return;
			like = squeeze.result().copyWithCount(1);
		}
	}

	/** The reversible squeeze for an item (no components), or null. 3x3 is tried before 2x2. */
	@Nullable
	public static Squeeze squeeze(Level level, ItemStack like) {
		if (!like.getComponentsPatch().isEmpty())
			return null;
		RecipeManager recipes = level.getRecipeManager();
		Squeeze found = CACHE.computeIfAbsent(recipes, r -> new ConcurrentHashMap<>()).computeIfAbsent(like.getItem(), item -> find(level, like));
		return found == NONE ? null : found;
	}

	private static Squeeze find(Level level, ItemStack like) {
		for (int side = 3; side >= 2; side--) {
			int n = side * side;
			List<ItemStack> cells = new ArrayList<>(n);
			for (int i = 0; i < n; i++)
				cells.add(like.copyWithCount(1));
			ItemStack result = craft(level, CraftingInput.of(side, side, cells));
			if (result.isEmpty() || result.getCount() != 1 || !result.getComponentsPatch().isEmpty())
				continue;
			// reversible: the result alone crafts back into exactly those items
			ItemStack back = craft(level, CraftingInput.of(1, 1, List.of(result.copy())));
			if (back.is(like.getItem()) && back.getCount() == n && back.getComponentsPatch().isEmpty())
				return new Squeeze(n, result);
		}
		return NONE;
	}

	private static ItemStack craft(Level level, CraftingInput input) {
		return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
			.map(r -> r.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
	}
}
