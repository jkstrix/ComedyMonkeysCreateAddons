package com.comedymonkey.createaddons.content.backpack;

import java.util.function.Supplier;

import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModItems;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * The Backpack's tiers (backpack spec D14, D20): Plain, then wrapped in Andesite Alloy, Copper and Brass, finished in
 * Netherite. A tier adds room and upgrade slots, never bigger stacks (D28, D35, D36); tank capacity grows with it (D37).
 */
public enum BackpackTier implements StringRepresentable {
	PLAIN("plain", 27, 9, 2, 4, 0x2E2F33, () -> ModItems.BACKPACK.get(), () -> ModBlocks.BACKPACK.get()),
	ANDESITE("andesite", 45, 9, 3, 8, 0x535B63, () -> ModItems.ANDESITE_BACKPACK.get(), () -> ModBlocks.ANDESITE_BACKPACK.get()),
	COPPER("copper", 63, 9, 4, 16, 0x8A5434, () -> ModItems.COPPER_BACKPACK.get(), () -> ModBlocks.COPPER_BACKPACK.get()),
	BRASS("brass", 81, 9, 6, 32, 0x8F7638, () -> ModItems.BRASS_BACKPACK.get(), () -> ModBlocks.BRASS_BACKPACK.get()),
	NETHERITE("netherite", 108, 12, 8, 64, 0x49393F, () -> ModItems.NETHERITE_BACKPACK.get(), () -> ModBlocks.NETHERITE_BACKPACK.get());

	/** The most upgrade slots any tier has, so storage can be laid out once. */
	public static final int MAX_UPGRADES = 8;

	private final String name;
	private final int slots, columns, upgradeSlots, tankBuckets, metal;
	private final Supplier<Item> item;
	private final Supplier<Block> block;

	BackpackTier(String name, int slots, int columns, int upgradeSlots, int tankBuckets, int metal, Supplier<Item> item,
				 Supplier<Block> block) {
		this.name = name;
		this.slots = slots;
		this.columns = columns;
		this.upgradeSlots = upgradeSlots;
		this.tankBuckets = tankBuckets;
		this.metal = metal;
		this.item = item;
		this.block = block;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	/** Storage slots (D35). */
	public int slots() {
		return slots;
	}

	/** Columns on the screen: 9, Netherite 12 (D87). */
	public int columns() {
		return columns;
	}

	public int rows() {
		return slots / columns;
	}

	/** Upgrade slots (D36). */
	public int upgradeSlots() {
		return upgradeSlots;
	}

	/** Each tank's capacity in buckets, before the config (D37). */
	public int tankBuckets() {
		return tankBuckets;
	}

	/** The tier's metal (brief: Plain carbon, Andesite gunmetal, Copper, Brass, Netherite), for the screen's guards. */
	public int metal() {
		return metal;
	}

	public Item item() {
		return item.get();
	}

	public Block block() {
		return block.get();
	}

	/** The next tier up, or null for Netherite. */
	public BackpackTier next() {
		return this == NETHERITE ? null : values()[ordinal() + 1];
	}

	/** Netherite survives fire and lava, and placed shrugs off blasts (D49). */
	public boolean fireproof() {
		return this == NETHERITE;
	}

	public static BackpackTier byIndex(int index) {
		BackpackTier[] tiers = values();
		return tiers[Math.floorMod(index, tiers.length)];
	}
}
