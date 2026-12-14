package com.comedymonkey.createaddons.content.backpack;

import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;

import net.minecraft.ChatFormatting;
import com.comedymonkey.createaddons.registry.ModDataComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** One of the thirteen backpack upgrades (D34): fitted in a backpack's upgrade slot. */
public class BackpackUpgradeItem extends Item {
	private final UpgradeKind kind;

	public BackpackUpgradeItem(UpgradeKind kind, Properties properties) {
		super(properties.stacksTo(1));
		this.kind = kind;
	}

	public UpgradeKind kind() {
		return kind;
	}

	/** The kind of upgrade a stack is, or null if it isn't one. */
	@org.jetbrains.annotations.Nullable
	public static UpgradeKind kindOf(ItemStack stack) {
		return stack.getItem() instanceof BackpackUpgradeItem upgrade ? upgrade.kind : null;
	}

	/** The upgrade's item name key ("Magnet Upgrade"). */
	public static String nameKey(UpgradeKind kind) {
		return "item." + ComedyMonkeysCreateAddons.MOD_ID + "." + kind.itemId();
	}

	/**
	 * The LED Light takes a dye like the Electric Lights (D85): right-click it in a screen with a dye on the cursor, and
	 * it shines that colour. The dye isn't used up.
	 */
	@Override
	public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
		if (kind != UpgradeKind.LED_LIGHT || action != ClickAction.SECONDARY || !(other.getItem() instanceof DyeItem dye))
			return false;
		DyeColor colour = dye.getDyeColor();
		if (colour == stack.get(ModDataComponents.BACKPACK_DYE.get()))
			return false;
		stack.set(ModDataComponents.BACKPACK_DYE.get(), colour);
		// one dye per LED (creative keeps it)
		if (!player.hasInfiniteMaterials())
			other.shrink(1);
		slot.setChanged();
		player.playSound(SoundEvents.DYE_USE, 1, 1);
		return true;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.upgrade." + kind.getSerializedName() + ".tooltip")
			.withStyle(ChatFormatting.GRAY));
		if (kind.minTier() != BackpackTier.PLAIN)
			lines.add(Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.upgrade.min_tier",
				Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.tier." + kind.minTier().getSerializedName()))
				.withStyle(ChatFormatting.DARK_GRAY));
		if (kind == UpgradeKind.LED_LIGHT) {
			DyeColor dye = stack.get(ModDataComponents.BACKPACK_DYE.get());
			lines.add((dye == null ? Component.translatable(ComedyMonkeysCreateAddons.MOD_ID + ".backpack.upgrade.led_light.undyed")
				: Component.translatable("color.minecraft." + dye.getName())).withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
