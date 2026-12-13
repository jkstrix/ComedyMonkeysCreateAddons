package com.comedymonkey.createaddons.content.chest;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * A Crafting Barrel's tier: plain (no upgrade, a vanilla barrel's 27 slots) or one of the chest upgrades, with the
 * Upgraded Barrel's rules (crafting barrel spec D2, D10).
 */
public enum CraftingBarrelTier implements StringRepresentable {
	PLAIN("plain", null),
	COPPER("copper", ChestTier.COPPER),
	IRON("iron", ChestTier.IRON),
	GOLD("gold", ChestTier.GOLD),
	DIAMOND("diamond", ChestTier.DIAMOND),
	NETHERITE("netherite", ChestTier.NETHERITE);

	private final String name;
	@Nullable
	private final ChestTier chest;

	CraftingBarrelTier(String name, @Nullable ChestTier chest) {
		this.name = name;
		this.chest = chest;
	}

	/** The chest upgrade it holds, or null when plain. */
	@Nullable
	public ChestTier chestTier() {
		return chest;
	}

	public static CraftingBarrelTier of(@Nullable ChestTier tier) {
		if (tier == null)
			return PLAIN;
		for (CraftingBarrelTier value : values())
			if (value.chest == tier)
				return value;
		return PLAIN;
	}

	public int slots() {
		return chest == null ? ChestStacks.SLOTS : chest.slots();
	}

	public int multiplier() {
		return chest == null ? 1 : chest.multiplier();
	}

	public boolean blastProof() {
		return chest != null && chest.blastProof();
	}

	/** "Crafting Barrel", "Copper Crafting Barrel"... (spec D20). */
	public Component displayName() {
		return Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".crafting_barrel." + name);
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
