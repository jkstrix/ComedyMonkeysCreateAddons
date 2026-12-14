package com.comedymonkey.createaddons.content.chest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.anti_ad.mc.ipn.api.IPNIgnore;
import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.QuickTransferMenu;
import com.comedymonkey.createaddons.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * The Crafting Barrel's one screen (spec D18): its storage on the left (3 or 6 rows, oversized stacks as in an
 * upgraded barrel), the shared 3x3 grid and its result on the right, the player's inventory underneath. Taking a
 * result refills the used grid slots from the storage, then from the player (D9); shift-clicking it crafts only what
 * the grid holds, then refills once.
 */
/* Inventory Profiles Next assumes vanilla stack sizes, which the storage's oversized stacks break (see UpgradedChestMenu). */
@IPNIgnore
public final class CraftingBarrelMenu extends AbstractContainerMenu implements UpgradedChestView, QuickTransferMenu, UpgradePocketMenu {
	public static final int WIDTH = 300;
	public static final int GRID_X = 186, GRID_Y = 18;
	public static final int RESULT_X = 272, RESULT_Y = 36;
	/** Shift-clicking the result never crafts more than this many times in one go (a grid of 64s is 64). */
	private static final int MAX_QUICK_CRAFTS = 99;

	private final Container storage;
	private final CraftingContainer grid;
	private final ResultContainer result = new ResultContainer();
	private final Player player;
	/** Server side: the block. Null on the client, which only shows what the server sends. */
	@Nullable
	private final CraftingBarrelBlockEntity barrel;
	private final CraftingBarrelTier tier;
	private final int rows;
	private final int storageSlots;
	private final int gridStart;
	private final int resultIndex;
	private final int playerStart;
	/** One past the player's last slot: the upgrade pocket's slot comes after. */
	private final int playerEnd;
	/** The upgrade slot beside the barrel (a plain barrel's is empty, ready for its first upgrade). */
	@Nullable
	private final UpgradePocket pocket;

	/**
	 * Client side: stack size, tier, rows and the pocket's block come from the open-menu packet, so slot limits and
	 * slots match the server.
	 */
	public CraftingBarrelMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
		this(containerId, inventory, extraData.readVarInt(), CraftingBarrelTier.values()[extraData.readVarInt()],
			extraData.readVarInt(), UpgradePocket.read(extraData));
	}

	private CraftingBarrelMenu(int containerId, Inventory inventory, int multiplier, CraftingBarrelTier tier, int rows,
							   @Nullable BlockPos pocketPos) {
		this(containerId, inventory, new UpgradedChestMenu.ClientChestContainer(rows * 9, multiplier),
			CraftingBarrelGrid.client(), null, tier, rows, pocketPos);
	}

	public CraftingBarrelMenu(int containerId, Inventory inventory, CraftingBarrelBlockEntity barrel) {
		this(containerId, inventory, barrel, barrel.getGrid(), barrel, barrel.craftingTier(), barrel.getContainerSize() / 9,
			barrel.getBlockPos());
	}

	private CraftingBarrelMenu(int containerId, Inventory inventory, Container storage, CraftingContainer grid,
							   @Nullable CraftingBarrelBlockEntity barrel, CraftingBarrelTier tier, int rows,
							   @Nullable BlockPos pocketPos) {
		super(ModMenus.CRAFTING_BARREL.get(), containerId);
		this.storage = storage;
		this.grid = grid;
		this.player = inventory.player;
		this.barrel = barrel;
		this.tier = tier;
		this.rows = rows;
		storageSlots = rows * 9;
		storage.startOpen(player);

		for (int row = 0; row < rows; row++)
			for (int col = 0; col < 9; col++)
				addSlot(new UpgradedChestMenu.BigSlot(storage, col + row * 9, 8 + col * 18, 18 + row * 18));
		gridStart = slots.size();
		for (int row = 0; row < 3; row++)
			for (int col = 0; col < 3; col++)
				addSlot(new Slot(grid, col + row * 3, GRID_X + col * 18, GRID_Y + row * 18));
		resultIndex = slots.size();
		addSlot(new BarrelResultSlot());
		playerStart = slots.size();
		MenuLayout.addPlayerInventory(this::addSlot, inventory, MenuLayout.inventoryLeft(WIDTH),
			MenuLayout.inventoryTop(height(rows)));
		playerEnd = slots.size();
		pocket = pocketPos == null ? null : new UpgradePocket(player, pocketPos, WIDTH);
		if (pocket != null) {
			addSlot(pocket.slot());
			addDataSlot(pocket.fitsData());
		}

		// The grid may already hold a recipe: the first full sync sends its result
		if (player instanceof ServerPlayer serverPlayer)
			result.setItem(0, findResult(serverPlayer));
	}

	/** Height of the top panel for 3 or 6 rows of storage. */
	public static int height(int rows) {
		return 22 + rows * 18;
	}

	public int getRowCount() {
		return rows;
	}

	public CraftingBarrelTier getTier() {
		return tier;
	}

	public int gridStart() {
		return gridStart;
	}

	public int resultIndex() {
		return resultIndex;
	}

	public CraftingContainer getGrid() {
		return grid;
	}

	@Override
	@Nullable
	public UpgradePocket pocket() {
		return pocket;
	}

	@Override
	public Container getChestContainer() {
		return storage;
	}

	@Override
	public int firstPlayerSlot() {
		return playerStart;
	}

	/** Quick moves are for the storage: the grid and result belong to crafting. */
	@Override
	public boolean allowsQuickTransfer(Slot slot) {
		return slot.index < gridStart || slot.index >= playerStart && slot.index < playerEnd;
	}

	@Override
	public boolean stillValid(Player player) {
		return storage.stillValid(player);
	}

	@Override
	public void removed(Player player) {
		if (pocket != null)
			pocket.settle();
		super.removed(player);
		// The grid stays as it is: what is left in it belongs to the block (spec D3)
		storage.stopOpen(player);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return slot.container != result && slot.index < playerEnd && super.canTakeItemForPickAll(stack, slot);
	}

	@Override
	public boolean canDragTo(Slot slot) {
		return slot.index < playerEnd && super.canDragTo(slot);
	}

	@Override
	public void broadcastChanges() {
		if (pocket != null)
			pocket.settle();
		super.broadcastChanges();
	}

	@Override
	public void clicked(int slotId, int button, ClickType clickType, Player player) {
		if (pocket != null)
			pocket.beforeClick(button, clickType, player);
		if ((pocket == null || !pocket.swapFromStack(slotId, clickType, player))
			&& !UpgradedChestMenu.handleOversizedSwap(this, slotId, button, clickType, player, storageSlots))
			super.clicked(slotId, button, clickType, player);
		if (pocket != null)
			pocket.afterClick();
	}

	// ---------------------------------------------------------------- the result

	/** The grid changed (here or in someone else's screen): work out the result again and tell this player at once. */
	@Override
	public void slotsChanged(Container container) {
		if (container != grid || !(player instanceof ServerPlayer serverPlayer))
			return;
		ItemStack made = findResult(serverPlayer);
		result.setItem(0, made);
		setRemoteSlot(resultIndex, made);
		serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), resultIndex, made));
	}

	/** What the grid makes for this player, as at a crafting table (recipe book limits and disabled items included). */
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

	private static List<ItemStack> snapshot(CraftingContainer grid) {
		List<ItemStack> copy = new ArrayList<>(grid.getContainerSize());
		for (int i = 0; i < grid.getContainerSize(); i++)
			copy.add(grid.getItem(i).copy());
		return copy;
	}

	/**
	 * Tops each grid slot back up to what it held {@code before}, with exactly the same item (components included),
	 * from the storage first, then the player's main inventory (spec D9). Slots now holding something else (a crafting
	 * remainder such as a bucket) are left alone. Only fills: nothing is crafted. {@code playerItems} is the player's
	 * main inventory (hotbar included); returns whether anything came out of it.
	 */
	public static boolean refill(Container grid, List<ItemStack> before, Container storage, List<ItemStack> playerItems) {
		boolean storageChanged = false, inventoryChanged = false;
		for (int slot = 0; slot < before.size(); slot++) {
			ItemStack wanted = before.get(slot);
			ItemStack now = grid.getItem(slot);
			if (wanted.isEmpty() || (!now.isEmpty() && !ItemStack.isSameItemSameComponents(now, wanted)))
				continue;
			int missing = wanted.getCount() - now.getCount();
			if (missing <= 0)
				continue;
			int fromStorage = take(storage, wanted, missing);
			storageChanged |= fromStorage > 0;
			int fromPlayer = 0;
			for (int i = 0; i < playerItems.size() && fromStorage + fromPlayer < missing; i++) {
				ItemStack stack = playerItems.get(i);
				if (ItemStack.isSameItemSameComponents(stack, wanted)) {
					int taken = Math.min(stack.getCount(), missing - fromStorage - fromPlayer);
					stack.shrink(taken);
					fromPlayer += taken;
				}
			}
			inventoryChanged |= fromPlayer > 0;
			int got = fromStorage + fromPlayer;
			if (got > 0)
				grid.setItem(slot, wanted.copyWithCount(now.getCount() + got));
		}
		if (storageChanged)
			storage.setChanged();
		return inventoryChanged;
	}

	private static void refill(Container grid, List<ItemStack> before, Container storage, Player player) {
		if (refill(grid, before, storage, player.getInventory().items))
			player.getInventory().setChanged();
	}

	/** Takes up to {@code amount} of exactly {@code wanted} out of a container; returns how many it took. */
	private static int take(Container container, ItemStack wanted, int amount) {
		int taken = 0;
		for (int i = 0; i < container.getContainerSize() && taken < amount; i++) {
			ItemStack stack = container.getItem(i);
			if (ItemStack.isSameItemSameComponents(stack, wanted)) {
				int n = Math.min(stack.getCount(), amount - taken);
				stack.shrink(n);
				if (stack.isEmpty())
					container.setItem(i, ItemStack.EMPTY);
				taken += n;
			}
		}
		return taken;
	}

	/** Room for the whole stack in the player's main inventory (hotbar included). */
	private boolean playerHasRoomFor(ItemStack stack) {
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

	/**
	 * Server: moves the grid into the storage, then the player's inventory (spec D16). What fits nowhere stays in the
	 * grid.
	 */
	public void clearGrid() {
		if (barrel == null)
			return;
		barrel.batch(() -> {
			for (int i = 0; i < grid.getContainerSize(); i++) {
				ItemStack stack = grid.getItem(i).copy();
				if (stack.isEmpty())
					continue;
				moveItemStackTo(stack, 0, storageSlots, false);
				if (!stack.isEmpty())
					moveItemStackTo(stack, playerStart, playerEnd, true);
				grid.setItem(i, stack);
			}
		});
		broadcastChanges();
	}

	// ---------------------------------------------------------------- shift-click

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (index >= playerEnd) {
			if (pocket != null)
				pocket.quickMove(player);
			return ItemStack.EMPTY;
		}
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		if (index == resultIndex) {
			((BarrelResultSlot) slot).craftAll(player);
			// Stops vanilla from shift-clicking again: one click crafts one grid's worth at most
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index < storageSlots) {
			// Storage -> player (a normal stack at most per slot, as in an upgraded barrel)
			if (!moveItemStackTo(stack, playerStart, playerEnd, true))
				return ItemStack.EMPTY;
		} else if (index < resultIndex) {
			// Grid -> storage, then the player
			if (!moveItemStackTo(stack, 0, storageSlots, false) && !moveItemStackTo(stack, playerStart, playerEnd, false))
				return ItemStack.EMPTY;
		} else if (!moveItemStackTo(stack, 0, storageSlots, false)) {
			// Player -> storage
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			slot.setChanged();
		return stack.getCount() == original.getCount() ? ItemStack.EMPTY : original;
	}

	/** The result slot: crafting as at a crafting table, then the refill. */
	public class BarrelResultSlot extends ResultSlot {
		BarrelResultSlot() {
			super(CraftingBarrelMenu.this.player, grid, result, 0, RESULT_X, RESULT_Y);
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			if (barrel == null) {
				// The client's guess; the server sends the real grid back
				super.onTake(player, stack);
				return;
			}
			List<ItemStack> before = snapshot(grid);
			barrel.batch(() -> {
				super.onTake(player, stack);
				refill(grid, before, storage, player);
			});
		}

		/**
		 * Shift-click: crafts as many times as the grid's contents allow (and the player has room for), into the
		 * player's inventory, then refills once (spec D9). Server only.
		 */
		void craftAll(Player player) {
			if (barrel == null || !(player instanceof ServerPlayer serverPlayer))
				return;
			List<ItemStack> before = snapshot(grid);
			barrel.batch(() -> {
				ItemStack first = getItem().copy();
				for (int i = 0; i < MAX_QUICK_CRAFTS; i++) {
					ItemStack made = i == 0 ? getItem().copy() : findResult(serverPlayer);
					if (made.isEmpty() || !ItemStack.isSameItemSameComponents(made, first) || !playerHasRoomFor(made))
						break;
					onQuickCraft(made, made.getCount());
					super.onTake(player, made);
					player.getInventory().placeItemBackInInventory(made);
				}
				refill(grid, before, storage, player);
			});
		}
	}
}
