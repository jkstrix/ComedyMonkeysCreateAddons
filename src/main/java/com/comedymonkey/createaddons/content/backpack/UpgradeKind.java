package com.comedymonkey.createaddons.content.backpack;

import net.minecraft.util.StringRepresentable;

/**
 * The thirteen backpack upgrades (backpack spec D2, D29, D55–D59, D85). One of each kind per backpack (D36); the two Stack
 * Upgrades count as one kind (D30). Each fits an upgrade slot and has an on/off switch beside it (D23, D87); those with
 * settings get a tab and a panel (D87).
 */
public enum UpgradeKind implements StringRepresentable {
	CRAFTING("crafting", true, false),
	FEEDING("feeding", true, true),
	MAGNET("magnet", true, true),
	TOOL_HOLDER("tool_holder", true, false),
	WATER_TANK("water_tank", true, false),
	LAVA_TANK("lava_tank", true, false),
	STACK_1("stack_1", false, false),
	STACK_2("stack_2", false, false),
	REFILL("refill", false, false),
	DEPOSIT("deposit", true, true),
	VOID("void", true, true),
	COMPACTING("compacting", true, true),
	BEDROLL("bedroll", true, false),
	LED_LIGHT("led_light", false, false);

	private final String name;
	private final boolean settings, filtered;

	UpgradeKind(String name, boolean settings, boolean filtered) {
		this.name = name;
		this.settings = settings;
		this.filtered = filtered;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	/** Its item's id: magnet_upgrade, stack_upgrade_1... */
	public String itemId() {
		return this == STACK_1 ? "stack_upgrade_1" : this == STACK_2 ? "stack_upgrade_2" : name + "_upgrade";
	}

	/** Whether it has a settings panel, so a tab on the upgrade column (D87). */
	public boolean hasSettings() {
		return settings;
	}

	/** Whether its panel is a Create filter slot (D25, D26, D56, D57, D59). */
	public boolean filtered() {
		return filtered;
	}

	/** Kinds that count as one: Stack I and II (D30). */
	public boolean sameKind(UpgradeKind other) {
		return this == other || isStack() && other.isStack();
	}

	public boolean isStack() {
		return this == STACK_1 || this == STACK_2;
	}

	/** Stack size multiplier: Stack I ×2, II ×4 (D30). */
	public int stackMultiplier() {
		return this == STACK_1 ? 2 : this == STACK_2 ? 4 : 1;
	}

	/** The lowest tier it fits: the Lava Tank needs Copper (D27). */
	public BackpackTier minTier() {
		return this == LAVA_TANK ? BackpackTier.COPPER : BackpackTier.PLAIN;
	}
}
