package com.comedymonkey.createaddons.content.backpack;

import com.comedymonkey.createaddons.registry.ModRecipes;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * Crafting recipes that carry a backpack through (written as vanilla's shaped and shapeless JSON): its id, so its
 * contents and upgrades, and its dye and name come along.
 */
public final class BackpackRecipes {
	private BackpackRecipes() {}

	/** The backpack in the grid (there's one in each of these recipes), or empty. */
	static ItemStack backpackIn(CraftingInput input) {
		for (ItemStack in : input.items())
			if (Backpacks.isBackpack(in))
				return in;
		return ItemStack.EMPTY;
	}

	/** A tier step: the previous tier wrapped in ingots becomes the next, keeping everything (D15). */
	public static class Tier extends ShapedRecipe {
		public Tier(ShapedRecipe recipe) {
			super(recipe.getGroup(), recipe.category(), ((com.simibubi.create.foundation.mixin.accessor.ShapedRecipeAccessor) recipe).create$getPattern(),
				recipe.getResultItem(RegistryAccess.EMPTY), recipe.showNotification());
		}

		@Override
		public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
			ItemStack out = super.assemble(input, registries);
			ItemStack pack = backpackIn(input);
			if (!pack.isEmpty())
				out.applyComponents(pack.getComponentsPatch());
			return out;
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return ModRecipes.BACKPACK_TIER_SERIALIZER.get();
		}

		public static class Serializer implements RecipeSerializer<Tier> {
			@SuppressWarnings("unchecked")
			private static final RecipeSerializer<ShapedRecipe> SHAPED = RecipeSerializer.SHAPED_RECIPE;
			private static final MapCodec<Tier> CODEC = SHAPED.codec().xmap(Tier::new, r -> r);
			private static final StreamCodec<RegistryFriendlyByteBuf, Tier> STREAM_CODEC = SHAPED.streamCodec().map(Tier::new, r -> r);

			@Override
			public MapCodec<Tier> codec() {
				return CODEC;
			}

			@Override
			public StreamCodec<RegistryFriendlyByteBuf, Tier> streamCodec() {
				return STREAM_CODEC;
			}
		}
	}

	/**
	 * A backpack and a dye: the same backpack (any tier) in that colour, a new dye replacing the old (D48). The JSON's
	 * result gives the dye component; the backpack itself comes from the grid.
	 */
	public static class Dye extends ShapelessRecipe {
		public Dye(ShapelessRecipe recipe) {
			super(recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.getIngredients());
		}

		@Override
		public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
			ItemStack pack = backpackIn(input);
			if (pack.isEmpty())
				return ItemStack.EMPTY;
			ItemStack out = pack.copyWithCount(1);
			out.applyComponents(getResultItem(registries).getComponentsPatch());
			return out;
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return ModRecipes.BACKPACK_DYE_SERIALIZER.get();
		}

		public static class Serializer implements RecipeSerializer<Dye> {
			@SuppressWarnings("unchecked")
			private static final RecipeSerializer<ShapelessRecipe> SHAPELESS = RecipeSerializer.SHAPELESS_RECIPE;
			private static final MapCodec<Dye> CODEC = SHAPELESS.codec().xmap(Dye::new, r -> r);
			private static final StreamCodec<RegistryFriendlyByteBuf, Dye> STREAM_CODEC = SHAPELESS.streamCodec().map(Dye::new, r -> r);

			@Override
			public MapCodec<Dye> codec() {
				return CODEC;
			}

			@Override
			public StreamCodec<RegistryFriendlyByteBuf, Dye> streamCodec() {
				return STREAM_CODEC;
			}
		}
	}
}
