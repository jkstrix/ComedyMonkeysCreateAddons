package com.comedymonkey.createaddons.content.chest;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.advancement.ModAdvancements;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Chest upgrades on a Crafting Barrel: the Upgraded Barrel's rules (crafting barrel spec D2), except that it is
 * already its own block, so a plain one just takes a tier and gives it up again. The grid is never touched. All
 * server side.
 */
public final class CraftingBarrelUpgrades {
	private CraftingBarrelUpgrades() {}

	/** Right-click with an upgrade: a plain one takes the tier; a lower tier rises and hands back the old upgrade. */
	static void upgrade(Level level, BlockPos pos, BlockState state, ChestTier tier, Player player, ItemStack upgrade) {
		CraftingBarrelTier current = state.getValue(CraftingBarrelBlock.TIER);
		ChestTier currentChest = current.chestTier();
		CraftingBarrelTier target = CraftingBarrelTier.of(tier);
		if (currentChest != null && !tier.isAbove(currentChest)) {
			player.displayClientMessage(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".chest.already_tier",
				current.displayName()).withStyle(ChatFormatting.GOLD), true);
			return;
		}
		if (!ChestUpgrades.fitsEachPart(level, pos, tier.multiplier(), tier.slots())) {
			// The config can give a higher tier a smaller stack size than these stacks need
			player.displayClientMessage(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".chest.too_full_for_tier",
				target.displayName()).withStyle(ChatFormatting.RED), true);
			return;
		}
		setTier(level, pos, target);
		upgrade.consume(1, player);
		if (currentChest != null)
			player.getInventory().placeItemBackInInventory(new ItemStack(currentChest.upgradeItem()));
		ModAdvancements.award(player, ModAdvancements.BARREL_UPGRADE, new ItemStack(tier.upgradeItem()), tier.ordinal());
		level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6f, 1.2f);
		player.displayClientMessage(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".chest.upgraded",
			target.displayName(), tier.multiplier()).withStyle(ChatFormatting.GOLD), true);
	}

	/**
	 * Changes the tier, keeping storage and grid (the block entity resizes its storage; callers check it fits). Screens
	 * close first when the slot count changes: a screen opened earlier would keep the old slots.
	 */
	static void setTier(Level level, BlockPos pos, CraftingBarrelTier tier) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof CraftingBarrelBlock) || state.getValue(CraftingBarrelBlock.TIER) == tier)
			return;
		if (tier.slots() != state.getValue(CraftingBarrelBlock.TIER).slots()
			&& level.getBlockEntity(pos) instanceof CraftingBarrelBlockEntity barrel)
			UpgradedStorage.closeScreens(level, barrel);
		level.setBlock(pos, state.setValue(CraftingBarrelBlock.TIER, tier), 3);
	}
}
