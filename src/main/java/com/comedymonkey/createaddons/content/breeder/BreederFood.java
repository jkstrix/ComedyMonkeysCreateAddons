package com.comedymonkey.createaddons.content.breeder;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * What the Villager Breeder's parents eat, and how many food points each is worth (spec D11): vanilla's villager food
 * values, Bread 4 and Carrot, Potato and Beetroot 1 each. It's a data map,
 * {@code data/comedymonkeysaddons/data_maps/item/villager_breeder_food.json}, so a data pack can add foods or change them.
 */
public final class BreederFood {
	/** One food's worth, in points. */
	public record Points(int points) {
		public static final Codec<Points> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ExtraCodecs.POSITIVE_INT.fieldOf("points").forGetter(Points::points)).apply(instance, Points::new));
	}

	public static final DataMapType<Item, Points> FOOD = DataMapType.builder(
			ComedyMonkeysCreateAddons.asResource("villager_breeder_food"), Registries.ITEM, Points.CODEC)
		// the client's screen and goggles count the points too
		.synced(Points.CODEC, false)
		.build();

	private BreederFood() {}

	public static void register(RegisterDataMapTypesEvent event) {
		event.register(FOOD);
	}

	/** Points one of this item is worth; 0 if the parents don't eat it. */
	public static int points(@Nullable ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return 0;
		Points points = stack.getItemHolder().getData(FOOD);
		return points == null ? 0 : points.points();
	}

	public static boolean isFood(@Nullable ItemStack stack) {
		return points(stack) > 0;
	}
}
