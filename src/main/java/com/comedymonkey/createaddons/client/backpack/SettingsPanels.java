package com.comedymonkey.createaddons.client.backpack;

import com.comedymonkey.createaddons.content.backpack.UpgradeKind;

/** The settings panels' sizes, as approved at the GUI preview (D87). Their contents come with each upgrade. */
final class SettingsPanels {
	private SettingsPanels() {}

	/** Width and height of this upgrade's panel. */
	static int[] size(UpgradeKind kind) {
		return switch (kind) {
			case CRAFTING -> new int[] { 124, 22 + 54 };
			case WATER_TANK, LAVA_TANK -> new int[] { 72, 22 + 54 + 12 };
			case MAGNET -> new int[] { 80, 22 + 18 + 16 };
			case FEEDING, DEPOSIT, VOID, COMPACTING -> new int[] { 80, 22 + 18 + 4 };
			case TOOL_HOLDER -> new int[] { 72, 22 + 36 };
			case BEDROLL -> new int[] { 80, 22 + 30 };
			default -> new int[] { 80, 22 };
		};
	}
}
