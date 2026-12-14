package com.comedymonkey.createaddons.content.backpack;

import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/**
 * A Backpack of one tier (spec D17, D43): right-click opens it, sneak-right-click on a surface sets it down as a block.
 * Worn in Curios' back slot, or in the chest slot without Curios (D41). Its contents live on the server under its id
 * ({@link BackpackStorage}); the item carries only the id, its dye and the upgrades it shows.
 */
public class BackpackItem extends BlockItem {
	private final BackpackTier tier;

	public BackpackItem(BackpackBlock block, BackpackTier tier, Properties properties) {
		super(block, properties);
		this.tier = tier;
	}

	public BackpackTier tier() {
		return tier;
	}

	/** Right-click in the air opens it (D43). */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide && player instanceof ServerPlayer serverPlayer)
			BackpackOpening.openHeld(serverPlayer, hand);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	/** On a surface: sneaking sets it down (D43), otherwise it opens as in the air. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player != null && player.isSecondaryUseActive() && Backpacks.look(context.getItemInHand()).on(UpgradeKind.DEPOSIT)
			&& !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof BackpackBlockEntity)) {
			var target = BackpackDeposit.target(context.getLevel(), context.getClickedPos(), context.getClickedFace());
			if (target != null) {
				// With a Deposit Upgrade on, sneak-clicking a container unloads into it instead of placing (D69)
				if (player instanceof ServerPlayer serverPlayer) {
					BackpackData data = Backpacks.data(serverPlayer.server, context.getItemInHand());
					int moved = BackpackDeposit.deposit(context.getLevel(), data, target);
					serverPlayer.displayClientMessage(net.minecraft.network.chat.Component.translatable(
						ComedyMonkeysCreateAddons.MOD_ID + ".backpack.deposit." + (moved > 0 ? "moved" : "none"), moved), true);
					if (moved > 0)
						context.getLevel().playSound(null, context.getClickedPos(), net.minecraft.sounds.SoundEvents.BUNDLE_INSERT,
							net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.9f);
				}
				return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
			}
		}
		if (player == null || player.isSecondaryUseActive())
			return super.useOn(context);
		if (!context.getLevel().isClientSide && player instanceof ServerPlayer serverPlayer)
			BackpackOpening.openHeld(serverPlayer, context.getHand());
		return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
	}

	/** The chest slot, only when Curios isn't there to give it a back slot (D41). */
	@Override
	public EquipmentSlot getEquipmentSlot(ItemStack stack) {
		return ModList.get().isLoaded(ComedyMonkeysCreateAddons.CURIOS_ID) ? null : EquipmentSlot.CHEST;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		String prefix = ComedyMonkeysCreateAddons.MOD_ID + ".backpack.";
		tooltip.add(Component.translatable(prefix + "slots", tier.slots(), tier.upgradeSlots()).withStyle(ChatFormatting.GRAY));
		DyeColor dye = Backpacks.dye(stack);
		if (dye != null)
			tooltip.add(Component.translatable("color.minecraft." + dye.getName()).withStyle(ChatFormatting.DARK_GRAY));
		BackpackLook look = Backpacks.look(stack);
		for (UpgradeKind kind : UpgradeKind.values())
			if (look.has(kind))
				tooltip.add(Component.literal(" ").append(Component.translatable(BackpackUpgradeItem.nameKey(kind)))
					.withStyle(look.on(kind) ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
	}

	/** A backpack's contents aren't in its item data: nothing to lose when it's reset. */
	@Override
	public boolean canFitInsideContainerItems() {
		return true;
	}
}
