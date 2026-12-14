package com.comedymonkey.createaddons.registry;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.crucible.CrucibleRecipe;
import com.comedymonkey.createaddons.content.helperbot.HelperBotDyeRecipe;
import com.comedymonkey.createaddons.content.machine.MachineKind;
import com.comedymonkey.createaddons.content.machine.TwoInputRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
	public static final DeferredRegister<RecipeType<?>> TYPES =
		DeferredRegister.create(Registries.RECIPE_TYPE, ComedyMonkeysCreateAddons.MOD_ID);
	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
		DeferredRegister.create(Registries.RECIPE_SERIALIZER, ComedyMonkeysCreateAddons.MOD_ID);

	public static final DeferredHolder<RecipeType<?>, RecipeType<CrucibleRecipe>> CRUCIBLE = TYPES.register(
		"pressure_crucible", () -> RecipeType.simple(ComedyMonkeysCreateAddons.asResource("pressure_crucible")));

	public static final DeferredHolder<RecipeSerializer<?>, CrucibleRecipe.Serializer> CRUCIBLE_SERIALIZER =
		SERIALIZERS.register("pressure_crucible", CrucibleRecipe.Serializer::new);

	public static final DeferredHolder<RecipeType<?>, RecipeType<TwoInputRecipe>> TANGLING = TYPES.register(
		"tangling", () -> RecipeType.simple(ComedyMonkeysCreateAddons.asResource("tangling")));
	public static final DeferredHolder<RecipeSerializer<?>, TwoInputRecipe.Serializer> TANGLING_SERIALIZER =
		SERIALIZERS.register("tangling", () -> new TwoInputRecipe.Serializer(MachineKind.TANGLING));

	public static final DeferredHolder<RecipeType<?>, RecipeType<TwoInputRecipe>> INFUSING = TYPES.register(
		"infusing", () -> RecipeType.simple(ComedyMonkeysCreateAddons.asResource("infusing")));
	public static final DeferredHolder<RecipeSerializer<?>, TwoInputRecipe.Serializer> INFUSING_SERIALIZER =
		SERIALIZERS.register("infusing", () -> new TwoInputRecipe.Serializer(MachineKind.INFUSING));

	/** Helper Bot's dyeing: vanilla shapeless, keeping his name. */
	public static final DeferredHolder<RecipeSerializer<?>, HelperBotDyeRecipe.Serializer> HELPER_BOT_DYE_SERIALIZER =
		SERIALIZERS.register("helper_bot_dye", HelperBotDyeRecipe.Serializer::new);

	/** The Trade Master from a Trade Bot: Create's mechanical crafting, keeping the Trade Bot's data. */
	public static final DeferredHolder<RecipeSerializer<?>, com.comedymonkey.createaddons.content.tradebot.TradeMasterUpgradeRecipe.Serializer> TRADE_MASTER_UPGRADE_SERIALIZER =
		SERIALIZERS.register("trade_master_upgrade", com.comedymonkey.createaddons.content.tradebot.TradeMasterUpgradeRecipe.Serializer::new);

	/** Backpack tier steps and dyeing: vanilla shaped and shapeless, carrying the pack's id, dye and name. */
	public static final DeferredHolder<RecipeSerializer<?>, com.comedymonkey.createaddons.content.backpack.BackpackRecipes.Tier.Serializer> BACKPACK_TIER_SERIALIZER =
		SERIALIZERS.register("backpack_tier", com.comedymonkey.createaddons.content.backpack.BackpackRecipes.Tier.Serializer::new);
	public static final DeferredHolder<RecipeSerializer<?>, com.comedymonkey.createaddons.content.backpack.BackpackRecipes.Dye.Serializer> BACKPACK_DYE_SERIALIZER =
		SERIALIZERS.register("backpack_dye", com.comedymonkey.createaddons.content.backpack.BackpackRecipes.Dye.Serializer::new);

	private ModRecipes() {}
}
