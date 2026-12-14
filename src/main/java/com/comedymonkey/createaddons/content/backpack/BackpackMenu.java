package com.comedymonkey.createaddons.content.backpack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

import org.anti_ad.mc.ipn.api.IPNIgnore;
import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.QuickTransferMenu;
import com.comedymonkey.createaddons.content.chest.ChestStacks;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu;
import com.comedymonkey.createaddons.content.chest.UpgradedChestMenu;
import com.comedymonkey.createaddons.content.chest.UpgradedChestView;
import com.comedymonkey.createaddons.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * The backpack screen's slots (spec D87): the storage panel (9 wide, Netherite 12), the player's inventory under it,
 * the upgrade column to the left of the storage panel, each upgrade slot with an on/off switch (D23), and the settings
 * panel to the right, showing the open tab's upgrade: its filter slot, its tank's bucket slots, the crafting grid and
 * result, or the tool slots. Panel slots are only live while their panel is open. Slot positions are relative to the
 * storage panel's top left; the column sits at negative x.
 * <p>
 * The storage takes oversized stacks under a Stack Upgrade (D30) and never a backpack, at any depth (D47, D79). While an
 * item pack is open, its own inventory slot is locked. An upgrade that would leave stacks too big for the storage (a
 * Stack Upgrade taken out, swapped down or switched off) is refused, as is a tank with fluid in it; an upgrade that held
 * things empties them into the storage as it comes out, the rest dropping (D89).
 */
/* Inventory Profiles Next assumes vanilla stack sizes; the pack has its own sort button (D53). */
@IPNIgnore
public final class BackpackMenu extends AbstractContainerMenu implements UpgradedChestView, QuickTransferMenu {
	public static final int COLUMN_WIDTH = 30, TAB = 5;
	/** The column's left edge, relative to the storage panel. */
	public static final int COLUMN_X = -(MenuLayout.GAP + COLUMN_WIDTH);
	public static final int UPGRADE_X = COLUMN_X + 5, UPGRADE_Y = MenuLayout.HEADER + 4;
	/** The switch beside each upgrade slot (D23): 4 × 9. */
	public static final int SWITCH_X = UPGRADE_X + 19, SWITCH_DY = 4, SWITCH_W = 4, SWITCH_H = 9;
	/** Buttons: 0–7 the switches, 100–107 the tabs, the Bedroll's Sleep. */
	public static final int TAB_BUTTON = 100, SLEEP_BUTTON = 200;
	/** Where things sit in a settings panel, from its top left (the GUI preview's layout). */
	public static final int FILTER_X = 8, FILTER_Y = 18, BUCKET_X = 47, BUCKET_IN_Y = 18, BUCKET_OUT_Y = 54,
		GRID_X = 8, GRID_Y = 18, RESULT_X = 95, RESULT_Y = 37, TOOLS_X = 10, TOOLS_Y = 18;

	private final BackpackTier tier;
	@Nullable
	private final DyeColor dye;
	private final BackpackSource source;
	/** Server side only. */
	@Nullable
	private final BackpackData data;
	private final Container storage;
	private final Container upgrades;
	private final Container filters, tankSlots, tools;
	private final BackpackLists.Grid grid;
	private final ResultContainer result = new ResultContainer();
	private final DataSlot disabled = DataSlot.standalone();
	private final DataSlot multiplier = DataSlot.standalone();
	/** The tanks' millibuckets, in two halves each (a data slot carries a short), and their size in buckets. */
	private final DataSlot[] fluid = { DataSlot.standalone(), DataSlot.standalone(), DataSlot.standalone(), DataSlot.standalone() };
	private final DataSlot capacity = DataSlot.standalone();
	private final int storageEnd, playerEnd, upgradeEnd, panelEnd;
	private final int resultIndex;
	private final int lockedSlot;
	private final Player player;
	/** The upgrade slot whose settings panel is open, or -1. */
	/** The upgrade slot whose settings panel is open, or -1: kept by the pack, so a panel left open opens with it. */
	private final DataSlot openTab = DataSlot.standalone();
	private int gridVersion = -1;

	/** Client side: tier, dye, where the pack is and its multiplier come from the open-menu packet. */
	public BackpackMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
		this(containerId, inventory, null, BackpackTier.byIndex(buf.readVarInt()), readDye(buf.readVarInt()),
			BackpackSource.read(buf), buf.readVarInt(), buf.readVarInt());
	}

	/** Server side. */
	public BackpackMenu(int containerId, Inventory inventory, BackpackData data, BackpackSource source, @Nullable DyeColor dye) {
		this(containerId, inventory, data, data.tier(), dye, source, data.multiplier(), data.openTab());
	}

	private BackpackMenu(int containerId, Inventory inventory, @Nullable BackpackData data, BackpackTier tier,
						 @Nullable DyeColor dye, BackpackSource source, int startMultiplier, int startTab) {
		super(ModMenus.BACKPACK.get(), containerId);
		this.tier = tier;
		this.dye = dye;
		this.source = source;
		this.data = data;
		this.player = inventory.player;
		multiplier.set(startMultiplier);
		openTab.set(startTab);
		if (data != null) {
			disabled.set(data.disabledMask());
			storage = data;
			upgrades = new UpgradeContainer(data, this::spill);
			filters = new BackpackLists.Of(data.filters(), data::setChanged, 1);
			tankSlots = new BackpackLists.Of(data.tankSlots(), () -> {
				data.workTank(0);
				data.workTank(1);
				data.setChanged();
			}, 64);
			tools = new BackpackLists.Of(data.tools(), data::setChanged, 1);
			grid = new BackpackLists.Grid(data.grid(), () -> {
				data.gridChanged();
				updateResult();
			});
		} else {
			storage = new ClientStorage(tier.slots(), multiplier::get);
			upgrades = new SimpleContainer(tier.upgradeSlots());
			filters = new SimpleContainer(BackpackData.FILTERED.length);
			tankSlots = new SimpleContainer(4);
			tools = new SimpleContainer(BackpackData.TOOLS);
			grid = new BackpackLists.Grid(NonNullList.withSize(BackpackData.GRID, ItemStack.EMPTY), () -> {});
		}
		lockedSlot = source.lockedInventorySlot();

		int columns = tier.columns();
		for (int i = 0; i < tier.slots(); i++)
			addSlot(new StorageSlot(storage, i, 8 + i % columns * 18, 18 + i / columns * 18));
		storageEnd = slots.size();

		List<Slot> player = new ArrayList<>();
		MenuLayout.addPlayerInventory(player::add, inventory, MenuLayout.inventoryLeft(width()), MenuLayout.inventoryTop(height()));
		for (Slot slot : player)
			addSlot(slot.getContainerSlot() == lockedSlot ? new LockedSlot(inventory, slot.getContainerSlot(), slot.x, slot.y) : slot);
		playerEnd = slots.size();

		for (int i = 0; i < tier.upgradeSlots(); i++)
			addSlot(new UpgradeSlot(upgrades, i, UPGRADE_X, UPGRADE_Y + i * 18));
		upgradeEnd = slots.size();

		// the settings panels: one set of slots per upgrade, each live only while its panel is open
		int px = panelX();
		for (int i = 0; i < BackpackData.FILTERED.length; i++)
			addSlot(new FilterSlot(filters, i, px + FILTER_X, FILTER_Y, BackpackData.FILTERED[i]));
		for (int tank = 0; tank < 2; tank++) {
			UpgradeKind kind = tank == 0 ? UpgradeKind.WATER_TANK : UpgradeKind.LAVA_TANK;
			addSlot(new BucketSlot(tankSlots, tank * 2, px + BUCKET_X, BUCKET_IN_Y, kind, true));
			addSlot(new BucketSlot(tankSlots, tank * 2 + 1, px + BUCKET_X, BUCKET_OUT_Y, kind, false));
		}
		for (int i = 0; i < BackpackData.GRID; i++)
			addSlot(new PanelSlot(grid, i, px + GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18, UpgradeKind.CRAFTING));
		resultIndex = slots.size();
		addSlot(new BackpackResultSlot(inventory.player, px + RESULT_X, RESULT_Y));
		for (int i = 0; i < BackpackData.TOOLS; i++)
			addSlot(new ToolSlot(tools, i, px + TOOLS_X + i % 3 * 18, TOOLS_Y + i / 3 * 18));
		panelEnd = slots.size();

		addDataSlot(disabled);
		addDataSlot(multiplier);
		for (DataSlot slot : fluid)
			addDataSlot(slot);
		addDataSlot(capacity);
		addDataSlot(openTab);
		syncData();

		if (data != null && source.kind() == BackpackSource.Kind.PLACED && inventory.player.level().getBlockEntity(source.pos()) instanceof BackpackBlockEntity pack)
			pack.startOpen(inventory.player);
	}

	public static void writeClientData(RegistryFriendlyByteBuf buf, BackpackData data, BackpackSource source, @Nullable DyeColor dye) {
		buf.writeVarInt(data.tier().ordinal());
		buf.writeVarInt(dye == null ? -1 : dye.getId());
		source.write(buf);
		buf.writeVarInt(data.multiplier());
		buf.writeVarInt(data.openTab());
	}

	@Nullable
	private static DyeColor readDye(int id) {
		return id < 0 ? null : DyeColor.byId(id);
	}

	// ---------------------------------------------------------------- layout

	/** The storage panel's width: 9 or 12 columns. */
	public int width() {
		return 14 + tier.columns() * 18;
	}

	/** The storage panel's height. */
	public int height() {
		return 22 + tier.rows() * 18;
	}

	/** The settings panel's left edge, relative to the storage panel. */
	public int panelX() {
		return width() + MenuLayout.GAP;
	}

	public BackpackTier tier() {
		return tier;
	}

	@Nullable
	public DyeColor dye() {
		return dye;
	}

	public int upgradeSlotCount() {
		return tier.upgradeSlots();
	}

	/** The upgrade in this slot of the column. */
	public ItemStack upgrade(int slot) {
		return upgrades.getItem(slot);
	}

	public boolean enabled(int slot) {
		return (disabled.get() & 1 << slot) == 0;
	}

	public int multiplier() {
		return multiplier.get();
	}

	/** Millibuckets in a tank (0 water, 1 lava). */
	public int fluid(int tank) {
		return fluid[tank * 2].get() & 0xFFFF | (fluid[tank * 2 + 1].get() & 0xFFFF) << 16;
	}

	/** A tank's size, in buckets. */
	public int capacityBuckets() {
		return capacity.get();
	}

	/** Whether this filtered upgrade's filter slot is empty (the panel then says what an empty filter does). */
	public boolean filterEmpty(UpgradeKind kind) {
		int i = BackpackData.filterIndex(kind);
		return i < 0 || filters.getItem(i).isEmpty();
	}

	/** Server: whether this menu shows the pack set down here. */
	public boolean isPlaced(BlockPos pos) {
		return source.kind() == BackpackSource.Kind.PLACED && pos.equals(source.pos());
	}

	public int openTab() {
		return openTab.get();
	}

	/** The open settings panel's upgrade, or null. */
	@Nullable
	public UpgradeKind openKind() {
		int tab = openTab.get();
		if (tab < 0 || tab >= tier.upgradeSlots())
			return null;
		UpgradeKind kind = BackpackUpgradeItem.kindOf(upgrades.getItem(tab));
		return kind != null && kind.hasSettings() ? kind : null;
	}

	/** Client: the screen opened or closed a tab (the server hears it as a button). */
	public void setOpenTab(int tab) {
		openTab.set(tab);
	}

	// ---------------------------------------------------------------- buttons

	/** The switches (D23), the tabs, and the Bedroll's Sleep button (D69). */
	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (data == null)
			return false;
		if (id >= TAB_BUTTON && id < TAB_BUTTON + tier.upgradeSlots()) {
			int tab = id - TAB_BUTTON;
			openTab.set(openTab.get() == tab ? -1 : tab);
			if (data != null)
				data.setOpenTab(openTab.get());
			return true;
		}
		if (id == SLEEP_BUTTON)
			return player instanceof ServerPlayer serverPlayer && data.active(UpgradeKind.BEDROLL)
				&& BackpackBedroll.sleep(serverPlayer, List.of(data));
		if (id < 0 || id >= tier.upgradeSlots() || upgrades.getItem(id).isEmpty())
			return false;
		int mask = data.disabledMask() ^ 1 << id;
		if (!storageFits(multiplierWith(-1, ItemStack.EMPTY, mask)))
			return false;
		data.setDisabledMask(mask);
		return true;
	}

	/** The multiplier the column would give with one slot's upgrade replaced (-1: none) and these switches. */
	private int multiplierWith(int replaceSlot, ItemStack replacement, int mask) {
		int result = 1;
		for (int i = 0; i < tier.upgradeSlots(); i++) {
			UpgradeKind kind = BackpackUpgradeItem.kindOf(i == replaceSlot ? replacement : upgrades.getItem(i));
			if (kind != null && (mask & 1 << i) == 0)
				result = Math.max(result, kind.stackMultiplier());
		}
		return result;
	}

	private boolean storageFits(int multiplier) {
		for (int i = 0; i < storage.getContainerSize(); i++) {
			ItemStack stack = storage.getItem(i);
			if (!stack.isEmpty() && stack.getCount() > ChestStacks.limit(stack, multiplier))
				return false;
		}
		return true;
	}

	/** What an upgrade taken out held and the storage had no room for: on the floor (D89). */
	private void spill(ItemStack stack) {
		if (stack.isEmpty())
			return;
		if (source.kind() == BackpackSource.Kind.PLACED)
			Containers.dropItemStack(player.level(), source.pos().getX() + 0.5, source.pos().getY() + 0.5, source.pos().getZ() + 0.5, stack);
		else
			player.drop(stack, false);
	}

	// ---------------------------------------------------------------- staying open

	@Override
	public boolean stillValid(Player player) {
		if (data == null)
			return true;
		if (source.kind() == BackpackSource.Kind.PLACED)
			return player.level().getBlockEntity(source.pos()) instanceof BackpackBlockEntity pack && data.id().equals(pack.id())
				&& player.canInteractWithBlock(source.pos(), 4);
		ItemStack stack = source.stack(player);
		return Backpacks.isBackpack(stack) && data.id().equals(Backpacks.id(stack));
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (data != null && source.kind() == BackpackSource.Kind.PLACED && player.level().getBlockEntity(source.pos()) instanceof BackpackBlockEntity pack)
			pack.stopOpen(player);
	}

	/** Keeps the switches, multiplier and tanks in step, the crafting result, and the item's or block's look. */
	@Override
	public void broadcastChanges() {
		if (data != null) {
			syncData();
			// An upgrade taken out while its panel was open closes the panel (the screen does the same)
			if (openTab.get() >= 0 && openKind() == null) {
				openTab.set(-1);
				data.setOpenTab(-1);
			}
			if (gridVersion != data.gridVersion())
				updateResult();
			if (source.kind() == BackpackSource.Kind.PLACED) {
				if (player.level().getBlockEntity(source.pos()) instanceof BackpackBlockEntity pack)
					pack.updateLook(data);
			} else {
				ItemStack stack = source.stack(player);
				if (Backpacks.isBackpack(stack) && data.id().equals(Backpacks.id(stack)))
					Backpacks.updateLook(stack, data);
			}
		}
		super.broadcastChanges();
	}

	private void syncData() {
		if (data == null)
			return;
		disabled.set(data.disabledMask());
		multiplier.set(data.multiplier());
		for (int tank = 0; tank < 2; tank++) {
			int amount = data.fluid(tank);
			fluid[tank * 2].set(amount & 0xFFFF);
			fluid[tank * 2 + 1].set(amount >>> 16);
		}
		capacity.set(data.capacity() / BackpackData.BUCKET);
	}

	// ---------------------------------------------------------------- crafting (D33, the Crafting Barrel's rules)

	private void updateResult() {
		if (data == null || !(player instanceof ServerPlayer serverPlayer))
			return;
		gridVersion = data.gridVersion();
		result.setItem(0, findResult(serverPlayer));
	}

	/** Works the result out again if the shared grid changed since (another viewer crafted or moved items). */
	private void refreshResult() {
		if (data != null && gridVersion != data.gridVersion())
			updateResult();
	}

	/** What the grid makes for this player, as at a crafting table. */
	private ItemStack findResult(ServerPlayer serverPlayer) {
		Level level = serverPlayer.level();
		CraftingInput input = grid.asCraftInput();
		if (input.isEmpty())
			return ItemStack.EMPTY;
		Optional<RecipeHolder<CraftingRecipe>> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
		if (recipe.isEmpty() || !result.setRecipeUsed(level, serverPlayer, recipe.get()))
			return ItemStack.EMPTY;
		ItemStack made = recipe.get().value().assemble(input, level.registryAccess());
		return made.isItemEnabled(level.enabledFeatures()) ? made : ItemStack.EMPTY;
	}

	private List<ItemStack> gridSnapshot() {
		List<ItemStack> copy = new ArrayList<>(grid.getContainerSize());
		for (int i = 0; i < grid.getContainerSize(); i++)
			copy.add(grid.getItem(i).copy());
		return copy;
	}

	private void refillGrid(List<ItemStack> before) {
		if (CraftingBarrelMenu.refill(grid, before, storage, player.getInventory().items))
			player.getInventory().setChanged();
	}

	/** Shift-click on the result: one grid's worth at most, into the player's inventory, then a refill. */
	private void craftAll() {
		if (data == null || !(player instanceof ServerPlayer serverPlayer))
			return;
		refreshResult();
		Slot slot = slots.get(resultIndex);
		List<ItemStack> before = gridSnapshot();
		ItemStack first = slot.getItem().copy();
		for (int i = 0; i < 64; i++) {
			ItemStack made = i == 0 ? slot.getItem().copy() : findResult(serverPlayer);
			if (made.isEmpty() || !ItemStack.isSameItemSameComponents(made, first) || !roomFor(made))
				break;
			((BackpackResultSlot) slot).craft(made);
			player.getInventory().placeItemBackInInventory(made);
		}
		refillGrid(before);
		updateResult();
	}

	private boolean roomFor(ItemStack stack) {
		int room = 0;
		for (ItemStack held : player.getInventory().items) {
			if (held.isEmpty())
				room += stack.getMaxStackSize();
			else if (ItemStack.isSameItemSameComponents(held, stack))
				room += Math.max(0, held.getMaxStackSize() - held.getCount());
			if (room >= stack.getCount())
				return true;
		}
		return false;
	}

	// ---------------------------------------------------------------- clicks

	@Override
	public void clicked(int slotId, int button, ClickType clickType, Player player) {
		// Number keys and the off-hand key never move the open pack
		if (clickType == ClickType.SWAP && lockedSlot >= 0 && button == lockedSlot)
			return;
		if (slotId >= upgradeEnd && slotId < panelEnd) {
			Slot slot = slots.get(slotId);
			// a closed panel's slots aren't there
			if (!slot.isActive())
				return;
			if (slot instanceof FilterSlot filter) {
				clickFilter(filter, clickType, player);
				return;
			}
			if (clickType == ClickType.SWAP && slot instanceof BackpackResultSlot)
				return;
		}
		if (!UpgradedChestMenu.handleOversizedSwap(this, slotId, button, clickType, player, storageEnd))
			super.clicked(slotId, button, clickType, player);
	}

	/**
	 * A filter slot, as Create's own: a List or Attribute Filter goes in (and comes back out) for real; any other item
	 * leaves a copy to match, the item staying in hand; an empty click clears it.
	 */
	private void clickFilter(FilterSlot slot, ClickType clickType, Player player) {
		if (clickType != ClickType.PICKUP && clickType != ClickType.QUICK_MOVE)
			return;
		ItemStack carried = getCarried();
		ItemStack there = slot.getItem();
		if (carried.isEmpty() || clickType == ClickType.QUICK_MOVE) {
			slot.set(ItemStack.EMPTY);
			if (BackpackData.isFilterItem(there)) {
				if (clickType == ClickType.PICKUP)
					setCarried(there);
				else if (!player.level().isClientSide())
					player.getInventory().placeItemBackInInventory(there);
			}
			return;
		}
		if (Backpacks.holdsBackpack(carried))
			return;
		slot.set(BackpackData.isFilterItem(carried) ? carried.split(1) : carried.copyWithCount(1));
		if (BackpackData.isFilterItem(there)) {
			if (carried.isEmpty())
				setCarried(there);
			else if (!player.level().isClientSide())
				player.getInventory().placeItemBackInInventory(there);
		}
	}

	/**
	 * Storage to the inventory; the inventory to an upgrade slot (upgrades), the open panel (a tool to the Tool Holder, a
	 * bucket to a tank) or the storage; upgrades and panel slots back out; the result crafts a grid's worth.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (index == resultIndex) {
			craftAll();
			return ItemStack.EMPTY;
		}
		if (!slot.hasItem() || !slot.mayPickup(player) || slot instanceof FilterSlot)
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index < storageEnd) {
			if (!moveItemStackTo(stack, storageEnd, playerEnd, true))
				return ItemStack.EMPTY;
		} else if (index < playerEnd) {
			boolean moved = BackpackUpgradeItem.kindOf(stack) != null && moveItemStackTo(stack, playerEnd, upgradeEnd, false);
			if (!moved)
				moved = intoOpenPanel(stack);
			if (!moved && !moveItemStackTo(stack, 0, storageEnd, false))
				return ItemStack.EMPTY;
		} else if (index < upgradeEnd) {
			// move a copy: the slot must still hold the upgrade as it's cleared, so what it held is emptied out (D89)
			ItemStack moving = stack.copy();
			if (!moveItemStackTo(moving, storageEnd, playerEnd, false) || !moving.isEmpty())
				return ItemStack.EMPTY;
			slot.setByPlayer(ItemStack.EMPTY);
			return original;
		} else if (!moveItemStackTo(stack, 0, storageEnd, false) && !moveItemStackTo(stack, storageEnd, playerEnd, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			slot.setChanged();
		return stack.getCount() == original.getCount() ? ItemStack.EMPTY : original;
	}

	/** Shift-click from the inventory into the open panel, where it fits: tools to the Tool Holder, buckets to a tank. */
	private boolean intoOpenPanel(ItemStack stack) {
		UpgradeKind open = openKind();
		if (open == null)
			return false;
		for (int i = upgradeEnd; i < panelEnd; i++) {
			Slot slot = slots.get(i);
			if (slot.isActive() && !(slot instanceof FilterSlot) && i != resultIndex && slot.mayPlace(stack)
				&& (open == UpgradeKind.TOOL_HOLDER || open == UpgradeKind.WATER_TANK || open == UpgradeKind.LAVA_TANK)
				&& moveItemStackTo(stack, i, i + 1, false))
				return true;
		}
		return false;
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return slot.index < playerEnd && super.canTakeItemForPickAll(stack, slot);
	}

	@Override
	public boolean canDragTo(Slot slot) {
		return (slot.index < playerEnd || slot instanceof PanelSlot && !(slot instanceof FilterSlot) && slot.isActive())
			&& super.canDragTo(slot);
	}

	// ---------------------------------------------------------------- UpgradedChestView, QuickTransferMenu

	@Override
	public Container getChestContainer() {
		return storage;
	}

	@Override
	public int firstPlayerSlot() {
		return storageEnd;
	}

	@Override
	public boolean allowsQuickTransfer(Slot slot) {
		return slot.index < playerEnd && !(slot instanceof LockedSlot);
	}

	// ---------------------------------------------------------------- slots

	/** A storage slot: oversized stacks, and never a backpack (D47, D79). */
	public static class StorageSlot extends UpgradedChestMenu.BigSlot {
		StorageSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return !Backpacks.holdsBackpack(stack) && super.mayPlace(stack);
		}
	}

	/** The inventory slot holding the open pack: it can't be taken or swapped while open. */
	public static class LockedSlot extends Slot {
		LockedSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y);
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}
	}

	/**
	 * An upgrade slot (D36): upgrades only, one of each kind (the two Stack Upgrades count as one, D30), the Lava Tank
	 * from Copper up (D27). Nothing goes in or out that would leave the storage's stacks too big, nor a tank with fluid.
	 */
	public class UpgradeSlot extends Slot {
		UpgradeSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			UpgradeKind kind = BackpackUpgradeItem.kindOf(stack);
			if (kind == null || tier.ordinal() < kind.minTier().ordinal())
				return false;
			for (int i = 0; i < tier.upgradeSlots(); i++) {
				UpgradeKind fitted = BackpackUpgradeItem.kindOf(upgrades.getItem(i));
				if (i != getContainerSlot() && fitted != null && fitted.sameKind(kind))
					return false;
			}
			return storageFits(multiplierWith(getContainerSlot(), stack, disabled.get()));
		}

		@Override
		public boolean mayPickup(Player player) {
			UpgradeKind kind = BackpackUpgradeItem.kindOf(getItem());
			int tank = kind == null ? -1 : BackpackData.tankIndex(kind);
			// the server asks the pack itself; the client has the synced amount
			if (tank >= 0 && (data != null ? !data.canRemove(kind) : fluid(tank) > 0))
				return false;
			return storageFits(multiplierWith(getContainerSlot(), ItemStack.EMPTY, disabled.get()));
		}
	}

	/** A slot in a settings panel: live only while its upgrade's panel is open. */
	public class PanelSlot extends Slot {
		private final UpgradeKind kind;

		PanelSlot(Container container, int slot, int x, int y, UpgradeKind kind) {
			super(container, slot, x, y);
			this.kind = kind;
		}

		public UpgradeKind kind() {
			return kind;
		}

		@Override
		public boolean isActive() {
			return openKind() == kind;
		}

		/** The panels' lists are kept with the pack: never a backpack inside them either (D47, D79). */
		@Override
		public boolean mayPlace(ItemStack stack) {
			return !Backpacks.holdsBackpack(stack) && super.mayPlace(stack);
		}
	}

	/** A filtered upgrade's Create filter slot (D25): handled by its own clicks, never by vanilla's. */
	public class FilterSlot extends PanelSlot {
		FilterSlot(Container container, int slot, int x, int y, UpgradeKind kind) {
			super(container, slot, x, y, kind);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}
	}

	/** A tank's bucket-in (a full bucket of its fluid, or an empty one) or bucket-out slot (D27). */
	public class BucketSlot extends PanelSlot {
		private final boolean in;

		BucketSlot(Container container, int slot, int x, int y, UpgradeKind kind, boolean in) {
			super(container, slot, x, y, kind);
			this.in = in;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return in && (stack.is(Items.BUCKET) || stack.is(kind() == UpgradeKind.WATER_TANK ? Items.WATER_BUCKET : Items.LAVA_BUCKET));
		}
	}

	/** One of the Tool Holder's six slots (D39): tools and weapons, one each. */
	public class ToolSlot extends PanelSlot {
		ToolSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y, UpgradeKind.TOOL_HOLDER);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return BackpackData.isTool(stack);
		}
	}

	/** The Crafting Upgrade's result: crafting as at a crafting table, then the grid refills (D33). */
	public class BackpackResultSlot extends ResultSlot {
		BackpackResultSlot(Player player, int x, int y) {
			super(player, grid, result, 0, x, y);
		}

		@Override
		public boolean isActive() {
			return openKind() == UpgradeKind.CRAFTING;
		}

		/**
		 * Another viewer may have crafted from the shared grid since this screen's result was worked out: brought up to
		 * date before anything takes it, so two players can't both take one grid's craft.
		 */
		@Override
		public boolean mayPickup(Player player) {
			refreshResult();
			return !getItem().isEmpty() && super.mayPickup(player);
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			if (data == null) {
				super.onTake(player, stack);
				return;
			}
			List<ItemStack> before = gridSnapshot();
			super.onTake(player, stack);
			refillGrid(before);
			updateResult();
		}

		/** One craft for shift-click: the grid used up as a take would, without the refill. */
		void craft(ItemStack made) {
			onQuickCraft(made, made.getCount());
			super.onTake(player, made);
		}
	}

	/** The column's slots, kept in the pack's contents (server side). */
	private static final class UpgradeContainer implements Container {
		private final BackpackData data;
		private final Consumer<ItemStack> spill;

		UpgradeContainer(BackpackData data, Consumer<ItemStack> spill) {
			this.data = data;
			this.spill = spill;
		}

		@Override
		public int getContainerSize() {
			return data.tier().upgradeSlots();
		}

		@Override
		public boolean isEmpty() {
			for (int i = 0; i < getContainerSize(); i++)
				if (!data.upgrade(i).isEmpty())
					return false;
			return true;
		}

		@Override
		public ItemStack getItem(int slot) {
			return data.upgrade(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			ItemStack stack = data.upgrade(slot);
			if (stack.isEmpty() || amount <= 0)
				return ItemStack.EMPTY;
			data.replaceUpgrade(slot, ItemStack.EMPTY, spill);
			return stack;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return removeItem(slot, 1);
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			data.replaceUpgrade(slot, stack, spill);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public void setChanged() {
			data.setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return true;
		}

		@Override
		public void clearContent() {
			for (int i = 0; i < getContainerSize(); i++)
				data.replaceUpgrade(i, ItemStack.EMPTY, spill);
		}
	}

	/** Client copy of the storage: the same limits as the server's, so click prediction agrees. */
	private static final class ClientStorage extends SimpleContainer {
		private final IntSupplier multiplier;

		ClientStorage(int size, IntSupplier multiplier) {
			super(size);
			this.multiplier = multiplier;
		}

		@Override
		public int getMaxStackSize() {
			return 64 * Math.max(1, multiplier.getAsInt());
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return ChestStacks.limit(stack, Math.max(1, multiplier.getAsInt()));
		}

		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return !Backpacks.holdsBackpack(stack);
		}
	}
}
