package com.comedymonkey.createaddons.content.chest;

import org.jetbrains.annotations.Nullable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.comedymonkey.createaddons.advancement.ModAdvancements;
import com.comedymonkey.createaddons.content.MenuLayout;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The upgrade slot of an upgraded chest, barrel or Crafting Barrel, in a small pocket panel to the right of the block's
 * own screen (it replaced the separate upgrade screen). It holds the block's one upgrade (a double chest shares one):
 * taking it out turns the block back into a vanilla one, and putting another tier in swaps it. Anything that would
 * leave stacks or slots that no longer fit is refused, and the server tells the client which tiers still fit so the
 * slot never pretends otherwise.
 * <p>
 * Only for a screen opened on a block: a chest riding a contraption has no pocket. The slot is the menu's last, after
 * the player's inventory, so the menu keeps it out of shift-clicks, quick moves, double-click collecting and drags.
 * A change is held until the click that made it is over ({@link #afterClick}): changing the block mid-click can close
 * this very screen while the click still has the old upgrade in hand. The slot only changes inside a click
 * ({@link #beforeClick}), never through other mods' slot packets (JEI's recipe transfer), and every change is checked
 * again before it's applied, and undone if it no longer fits.
 */
public final class UpgradePocket {
	private static final Logger LOGGER = LogUtils.getLogger();
	/** The pocket panel, beside the block's panel with the kit's gap. */
	public static final int WIDTH = 26, HEIGHT = 40;
	/** The slot inside the pocket. */
	public static final int SLOT_X = 5, SLOT_Y = 18;
	/** In {@link #fittingTiers()}: a plain vanilla chest (or barrel) would do. Each tier has bit {@code ordinal()}. */
	public static final int VANILLA_BIT = 1 << ChestTier.values().length;

	private final Level level;
	private final Player player;
	private final BlockPos pos;
	/** The pocket's left edge, in the screen's coordinates. */
	private final int left;
	private final SimpleContainer container = new SimpleContainer(1);
	private final UpgradeSlot slot;
	/** Client copy of {@link #fittingTiers()}. */
	private int syncedFits;
	/** The slot changed in this click: apply it once the click is over. */
	private boolean changed;
	/** Inside a click ({@link #beforeClick} to {@link #afterClick}): the only time the slot may change. */
	private boolean inClick;
	/**
	 * In this click, the stack that may be swapped in while the upgrade can't come out on its own: the cursor's for a
	 * plain click, the hotbar or off-hand item for a number-key or F swap. Empty for anything else.
	 */
	private ItemStack swapIn = ItemStack.EMPTY;

	/** {@code panelWidth}: the block's own panel, which the pocket sits beside. */
	public UpgradePocket(Player player, BlockPos pos, int panelWidth) {
		this.level = player.level();
		this.player = player;
		this.pos = pos.immutable();
		this.left = panelWidth + MenuLayout.GAP;
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof TieredStorageBlock block)
			container.setItem(0, upgradeOf(block.tierOf(state)));
		slot = new UpgradeSlot();
	}

	/** For the open-menu packet: the block's position, or none (no pocket). */
	public static void write(RegistryFriendlyByteBuf buffer, @Nullable BlockPos pos) {
		buffer.writeBoolean(pos != null);
		if (pos != null)
			buffer.writeBlockPos(pos);
	}

	/** Client: the pocket the server's menu has, if any (see {@link #write}). */
	@Nullable
	public static BlockPos read(RegistryFriendlyByteBuf buffer) {
		return buffer.readBoolean() ? buffer.readBlockPos() : null;
	}

	public Slot slot() {
		return slot;
	}

	/** Syncs {@link #fittingTiers()} to the client, for the slot's tooltip and its click prediction. */
	public DataSlot fitsData() {
		return new DataSlot() {
			@Override
			public int get() {
				return fittingTiers();
			}

			@Override
			public void set(int value) {
				syncedFits = value;
			}
		};
	}

	/** The pocket's left edge, in the screen's coordinates (its top is the screen's top). */
	public int left() {
		return left;
	}

	public BlockPos pos() {
		return pos;
	}

	/** 1 for a single chest or a barrel, 2 for a double chest (which still holds just one upgrade). */
	public int halves() {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof TieredStorageBlock block ? block.parts(level, pos, state).size() : 1;
	}

	/** Current tier (null if the block is no longer upgraded, or is a plain Crafting Barrel). */
	@Nullable
	public ChestTier tier() {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof TieredStorageBlock block ? block.tierOf(state) : null;
	}

	/**
	 * Which tiers every part's contents would fit, as bits ({@code 1 << tier.ordinal()}), plus {@link #VANILLA_BIT} if
	 * a plain chest would. Checked tier by tier: the config can give a higher tier a smaller stack size. Synced.
	 */
	public int fittingTiers() {
		if (level.isClientSide)
			return syncedFits;
		int fits = ChestUpgrades.fitsEachPart(level, pos, 1, ChestStacks.SLOTS) ? VANILLA_BIT : 0;
		for (ChestTier tier : ChestTier.values())
			if (ChestUpgrades.fitsEachPart(level, pos, tier.multiplier(), tier.slots()))
				fits |= 1 << tier.ordinal();
		return fits;
	}

	public boolean canRemoveUpgrade() {
		return (fittingTiers() & VANILLA_BIT) != 0;
	}

	public boolean tierFits(ChestTier tier) {
		return (fittingTiers() & 1 << tier.ordinal()) != 0;
	}

	private boolean isValidReplacement(ItemStack stack) {
		return stack.getItem() instanceof ChestUpgradeItem upgrade && tierFits(upgrade.getTier());
	}

	/** The upgrade item for a tier; nothing for a plain Crafting Barrel, which takes upgrades but holds none. */
	private static ItemStack upgradeOf(@Nullable ChestTier tier) {
		return tier == null ? ItemStack.EMPTY : new ItemStack(tier.upgradeItem());
	}

	/**
	 * Puts the block's current upgrade back in the slot, before every click and every sync. Someone else (or a
	 * right-click with an upgrade) may have changed the tier since, and the slot must never hand out an upgrade the
	 * block no longer has.
	 */
	public void refresh() {
		if (level.isClientSide || changed)
			return;
		ItemStack current = upgradeOf(tier());
		if (!ItemStack.isSameItem(current, container.getItem(0)))
			container.setItem(0, current);
	}

	/**
	 * Both sides, as a click starts (before {@link #refresh}): the slot may change until {@link #afterClick}. Notes what
	 * the click could swap in (see {@link #swapIn}).
	 */
	public void beforeClick(int button, ClickType clickType, Player player) {
		refresh();
		inClick = true;
		swapIn = switch (clickType) {
			case PICKUP -> player.containerMenu.getCarried();
			case SWAP -> button >= 0 && button < player.getInventory().getContainerSize()
				? player.getInventory().getItem(button) : ItemStack.EMPTY;
			default -> ItemStack.EMPTY;
		};
	}

	/**
	 * Server, once a click is over: if it changed the slot, change the block to match and open its screen again (the
	 * new tier can have other slots and stack sizes, and a removed upgrade leaves a vanilla chest). The old upgrade,
	 * on the cursor, goes into the player's inventory as the screen closes.
	 */
	public void afterClick() {
		inClick = false;
		swapIn = ItemStack.EMPTY;
		if (apply())
			// As a right-click on it would (opening it closes this screen; a vanilla chest with a block on its lid stays
			// shut, and this screen then closes as its block is gone)
			if (player instanceof ServerPlayer serverPlayer)
				level.getBlockState(pos).useWithoutItem(level, serverPlayer,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/**
	 * Server, every sync and as the screen closes: a change that got in some other way than a click (there should be
	 * none) is applied, or undone, then and there, never left for the slot to be refreshed over.
	 */
	public void settle() {
		if (changed && !inClick)
			apply();
		refresh();
	}

	/**
	 * Server: makes the block match a changed slot. Checked again first, whatever let the change through: taking the
	 * upgrade out needs every stack to fit a vanilla block, and a new tier needs them to fit it. A change that doesn't
	 * fit is undone instead. Returns whether the block changed.
	 */
	private boolean apply() {
		if (!changed)
			return false;
		changed = false;
		if (level.isClientSide || !(level.getBlockState(pos).getBlock() instanceof TieredStorageBlock block))
			return false;
		ItemStack stack = container.getItem(0);
		ChestTier before = block.tierOf(level.getBlockState(pos));
		if (stack.isEmpty()) {
			// A plain Crafting Barrel's empty slot was never an upgrade to take out
			if (before == null)
				return false;
			if (!canRemoveUpgrade())
				return undo(before);
			block.revertToVanilla(level, pos);
			return true;
		}
		if (!(stack.getItem() instanceof ChestUpgradeItem upgrade))
			return undo(before);
		if (upgrade.getTier() == before)
			return false;
		if (!tierFits(upgrade.getTier()))
			return undo(before);
		block.setTier(level, pos, upgrade.getTier());
		// Only a step up earns the upgrade advancement, not a swap down
		if (before == null || upgrade.getTier().ordinal() > before.ordinal())
			ModAdvancements.award(player, block instanceof UpgradedBarrelBlock || block instanceof CraftingBarrelBlock
				? ModAdvancements.BARREL_UPGRADE : ModAdvancements.CHEST_UPGRADE, stack, upgrade.getTier().ordinal());
		return true;
	}

	/**
	 * Puts the block's own upgrade back in the slot after a change that mustn't happen: whatever went in goes back to
	 * the player, and the upgrade that came out is taken back from the cursor or the inventory.
	 */
	private boolean undo(@Nullable ChestTier before) {
		ItemStack wrong = container.getItem(0);
		ItemStack own = upgradeOf(before);
		if (!own.isEmpty() && !takeBack(own)) {
			// Nowhere to be found: leave the block as it is rather than hand out a second upgrade
			LOGGER.warn("Upgrade pocket at {}: couldn't take back {} from {}", pos, own,
				player.getName().getString());
			own = ItemStack.EMPTY;
		}
		container.setItem(0, own);
		if (!wrong.isEmpty())
			player.getInventory().placeItemBackInInventory(wrong);
		return false;
	}

	private boolean takeBack(ItemStack upgrade) {
		ItemStack carried = player.containerMenu.getCarried();
		if (ItemStack.isSameItem(carried, upgrade)) {
			carried.shrink(1);
			return true;
		}
		Inventory inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++)
			if (ItemStack.isSameItem(inventory.getItem(i), upgrade)) {
				inventory.removeItem(i, 1);
				return true;
			}
		return false;
	}

	/**
	 * A plain click on the pocket with several upgrades on the cursor: swaps one of them in (vanilla only swaps a
	 * cursor stack that fits the slot whole). The old upgrade goes into the inventory. Returns whether it did.
	 */
	public boolean swapFromStack(int slotId, ClickType clickType, Player player) {
		ItemStack carried = player.containerMenu.getCarried();
		if (slotId != slot.index || clickType != ClickType.PICKUP || carried.getCount() < 2 || !slot.hasItem()
			|| ItemStack.isSameItem(carried, slot.getItem()) || !slot.mayPickup(player) || !slot.mayPlace(carried))
			return false;
		ItemStack old = slot.getItem();
		slot.set(carried.split(1));
		player.getInventory().placeItemBackInInventory(old);
		return true;
	}

	/** Shift-click on the pocket: the upgrade straight into the player's inventory, only if it may come out. */
	public void quickMove(Player player) {
		if (!slot.hasItem() || !slot.mayPickup(player))
			return;
		ItemStack taken = slot.remove(1);
		slot.setChanged();
		player.getInventory().placeItemBackInInventory(taken);
	}

	public final class UpgradeSlot extends Slot {
		UpgradeSlot() {
			super(UpgradePocket.this.container, 0, left + SLOT_X, SLOT_Y);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return 1;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return inClick && isValidReplacement(stack);
		}

		/**
		 * Only in a click. Taking the upgrade out needs every stack and slot to fit a normal chest. A swap is also
		 * allowed when the click brings a replacement that still fits (vanilla checks this before swapping), but a
		 * shift-click or a throw with one on the cursor is still a take-out.
		 */
		@Override
		public boolean mayPickup(Player player) {
			return inClick && (canRemoveUpgrade() || isValidReplacement(swapIn));
		}

		@Override
		public void setChanged() {
			super.setChanged();
			if (!level.isClientSide)
				changed = true;
		}
	}
}
