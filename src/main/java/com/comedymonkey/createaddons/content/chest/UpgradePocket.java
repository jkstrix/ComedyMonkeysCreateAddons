package com.comedymonkey.createaddons.content.chest;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.advancement.ModAdvancements;
import com.comedymonkey.createaddons.content.MenuLayout;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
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
 * this very screen while the click still has the old upgrade in hand.
 */
public final class UpgradePocket {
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
	 * Server, once a click is over: if it changed the slot, change the block to match and open its screen again (the
	 * new tier can have other slots and stack sizes, and a removed upgrade leaves a vanilla chest). The old upgrade,
	 * on the cursor, goes into the player's inventory as the screen closes.
	 */
	public void afterClick() {
		if (!changed)
			return;
		changed = false;
		if (level.isClientSide || !(level.getBlockState(pos).getBlock() instanceof TieredStorageBlock block))
			return;
		ItemStack stack = container.getItem(0);
		ChestTier before = block.tierOf(level.getBlockState(pos));
		if (stack.isEmpty()) {
			// A plain Crafting Barrel's empty slot was never an upgrade to take out
			if (before == null)
				return;
			block.revertToVanilla(level, pos);
		} else if (stack.getItem() instanceof ChestUpgradeItem upgrade) {
			if (upgrade.getTier() == before)
				return;
			block.setTier(level, pos, upgrade.getTier());
			ModAdvancements.award(player, block instanceof UpgradedBarrelBlock || block instanceof CraftingBarrelBlock
				? ModAdvancements.BARREL_UPGRADE : ModAdvancements.CHEST_UPGRADE, stack, upgrade.getTier().ordinal());
		} else {
			return;
		}
		// As a right-click on it would (opening it closes this screen; a vanilla chest with a block on its lid stays shut,
		// and this screen then closes as its block is gone)
		if (player instanceof ServerPlayer serverPlayer)
			level.getBlockState(pos).useWithoutItem(level, serverPlayer,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/** Shift-click on the pocket: the upgrade straight into the player's inventory. */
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
			return isValidReplacement(stack);
		}

		/**
		 * Taking the upgrade out needs every stack and slot to fit a normal chest. Swapping is also allowed when the
		 * player is holding a replacement that still fits (vanilla checks this before a swap).
		 */
		@Override
		public boolean mayPickup(Player player) {
			return canRemoveUpgrade() || isValidReplacement(player.containerMenu.getCarried());
		}

		@Override
		public void setChanged() {
			super.setChanged();
			if (!level.isClientSide)
				changed = true;
		}
	}
}
