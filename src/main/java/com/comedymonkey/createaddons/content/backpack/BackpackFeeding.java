package com.comedymonkey.createaddons.content.backpack;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * The Feeding Upgrade (spec D26, D67, D91): once a second, eats one food from the pack as soon as its whole hunger
 * value fits, so nothing is wasted. Without a filter it eats only safe food (never the feeding blacklist, nor food with a
 * harmful effect, such as raw chicken's Hunger); with a filter, the filter decides. Below 3 hearts it eats the best
 * healing food it has even if some is wasted; an Enchanted Golden Apple only if the filter lets it through.
 */
public final class BackpackFeeding {
	/** Foods Feeding never eats without a filter: rotten flesh, spider eyes, pufferfish, poisonous potatoes... */
	public static final TagKey<Item> BLACKLIST = TagKey.create(net.minecraft.core.registries.Registries.ITEM,
		ComedyMonkeysCreateAddons.asResource("feeding_blacklist"));
	/** Below this health, Feeding eats the best healing food even if some is wasted (D67: 3 hearts). */
	public static final float EMERGENCY_HEALTH = 6;

	private BackpackFeeding() {}

	/** One feeding check over the player's packs, in order (D40): at most one bite. Returns whether they ate. */
	public static boolean feed(Player player, List<BackpackData> packs) {
		Level level = player.level();
		// below 3 hearts, unless what it ate last time is still healing them (one golden apple, not five)
		boolean emergency = player.getHealth() < EMERGENCY_HEALTH
			&& !player.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION) && !player.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION);
		for (BackpackData data : packs) {
			if (!data.active(UpgradeKind.FEEDING))
				continue;
			int slot = emergency ? healingFood(level, data, player) : -1;
			if (slot < 0)
				slot = fittingFood(level, data, player);
			if (slot >= 0) {
				eat(player, data, slot);
				return true;
			}
		}
		return false;
	}

	/** Whether Feeding may eat this: the filter decides if one is fitted; without one, safe food only (D91). */
	public static boolean allowed(Level level, BackpackData data, ItemStack stack) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		if (food == null)
			return false;
		if (!data.filter(UpgradeKind.FEEDING).isEmpty())
			return data.passes(level, UpgradeKind.FEEDING, stack, true);
		return safe(stack, food) && !stack.is(Items.ENCHANTED_GOLDEN_APPLE);
	}

	/** Not on the blacklist, and no harmful effect when eaten. */
	public static boolean safe(ItemStack stack, FoodProperties food) {
		if (stack.is(BLACKLIST))
			return false;
		for (FoodProperties.PossibleEffect effect : food.effects())
			if (effect.effect().getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
				return false;
		return true;
	}

	/** The first allowed food whose whole hunger value fits in the bar, or -1. */
	public static int fittingFood(Level level, BackpackData data, Player player) {
		int room = 20 - player.getFoodData().getFoodLevel();
		if (room <= 0)
			return -1;
		for (int i = 0; i < data.getContainerSize(); i++) {
			ItemStack stack = data.getItem(i);
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (food != null && food.nutrition() > 0 && food.nutrition() <= room && allowed(level, data, stack))
				return i;
		}
		return -1;
	}

	/**
	 * The best healing food (D67): one that gives Regeneration or Absorption first (golden apples), then the most
	 * saturation (a golden carrot); eaten even if some is wasted. Food that can't be eaten when full is skipped then.
	 */
	public static int healingFood(Level level, BackpackData data, Player player) {
		int best = -1;
		float bestScore = 0;
		for (int i = 0; i < data.getContainerSize(); i++) {
			ItemStack stack = data.getItem(i);
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (food == null || !allowed(level, data, stack) || !player.canEat(food.canAlwaysEat()))
				continue;
			float score = food.saturation() + (heals(food) ? 1000 : 0);
			if (score > bestScore) {
				bestScore = score;
				best = i;
			}
		}
		return best;
	}

	private static boolean heals(FoodProperties food) {
		for (FoodProperties.PossibleEffect effect : food.effects()) {
			var type = effect.effect().getEffect();
			if (type.equals(MobEffects.REGENERATION) || type.equals(MobEffects.ABSORPTION))
				return true;
		}
		return false;
	}

	/** Eats one from a storage slot at once, with the eating sound; what's left of it (a bowl) goes back in the pack. */
	private static void eat(Player player, BackpackData data, int slot) {
		ItemStack one = data.removeItem(slot, 1);
		if (one.isEmpty())
			return;
		ItemStack left = one.finishUsingItem(player.level(), player);
		// a bowl or bottle (or, in creative, the food itself) goes back
		if (!left.isEmpty())
			give(player, data, left);
	}

	private static void give(Player player, BackpackData data, @Nullable ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return;
		ItemStack left = data.store(stack, false);
		if (!left.isEmpty() && !player.getInventory().add(left))
			player.drop(left, false);
	}
}
