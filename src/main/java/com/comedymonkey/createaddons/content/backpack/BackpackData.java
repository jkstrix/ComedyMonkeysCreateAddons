package com.comedymonkey.createaddons.content.backpack;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.config.CMConfig;
import com.comedymonkey.createaddons.content.Wrenches;
import com.comedymonkey.createaddons.content.chest.ChestStacks;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * One backpack's contents, kept on the server by its id (backpack spec, Technical Notes): its storage, its fitted
 * upgrades and which of them are switched off, and what the upgrades hold: the Crafting grid (D33), the Tool Holder's
 * tools (D39), each filtered upgrade's Create filter (D25), the two tanks and their bucket slots (D27). The item and a
 * placed block carry only the id, so a backpack's 108 × 256 stacks never travel in item data, and a copied item can be
 * told apart (Balance: dupe guard).
 * <p>
 * As a {@link Container} it is the storage alone: what menus, sorting and automation see.
 */
public class BackpackData implements Container {
	public static final int GRID = 9, TOOLS = 6, BUCKET = 1000;
	/** The filtered upgrades, in the order of their filter slots. */
	public static final UpgradeKind[] FILTERED = { UpgradeKind.FEEDING, UpgradeKind.MAGNET, UpgradeKind.DEPOSIT, UpgradeKind.VOID,
		UpgradeKind.COMPACTING };

	private final UUID id;
	private BackpackTier tier;
	private NonNullList<ItemStack> items;
	private final NonNullList<ItemStack> upgrades = NonNullList.withSize(BackpackTier.MAX_UPGRADES, ItemStack.EMPTY);
	/** Upgrade slots switched off, one bit each (D23). */
	private int disabled;
	/** The upgrade slot whose settings panel was open when the pack was last closed, or -1. */
	private int openTab = -1;
	private final NonNullList<ItemStack> grid = NonNullList.withSize(GRID, ItemStack.EMPTY);
	private final NonNullList<ItemStack> tools = NonNullList.withSize(TOOLS, ItemStack.EMPTY);
	private final NonNullList<ItemStack> filters = NonNullList.withSize(FILTERED.length, ItemStack.EMPTY);
	/** Millibuckets in the Water and Lava Tanks. */
	private final int[] fluid = new int[2];
	/** Each tank's bucket-in and bucket-out slot: water in, water out, lava in, lava out. */
	private final NonNullList<ItemStack> tankSlots = NonNullList.withSize(4, ItemStack.EMPTY);
	/** Bumped whenever the grid changes, so open screens work its result out again. */
	private int gridVersion;
	/** Ticks of rain (or standing in water) towards the Water Tank's next bucket (D60). Not saved. */
	int rainTicks;
	@Nullable
	private Runnable onChange;

	public BackpackData(UUID id, BackpackTier tier) {
		this.id = id;
		this.tier = tier;
		items = NonNullList.withSize(tier.slots(), ItemStack.EMPTY);
	}

	public UUID id() {
		return id;
	}

	public BackpackTier tier() {
		return tier;
	}

	/** Grows the storage to a higher tier's (D15: contents carry over). Never shrinks. */
	public void raiseTier(BackpackTier to) {
		if (to.ordinal() <= tier.ordinal())
			return;
		tier = to;
		items = ChestStacks.resize(items, to.slots());
		setChanged();
	}

	/** Called whenever anything changes, so the store is saved (set by {@link BackpackStorage}). */
	void onChange(Runnable onChange) {
		this.onChange = onChange;
	}

	public NonNullList<ItemStack> items() {
		return items;
	}

	// ---------------------------------------------------------------- upgrades

	public NonNullList<ItemStack> upgrades() {
		return upgrades;
	}

	public ItemStack upgrade(int slot) {
		return upgrades.get(slot);
	}

	/** Fits (or clears) an upgrade slot as it is: nothing the old upgrade held is moved. See {@link #replaceUpgrade}. */
	public void setUpgrade(int slot, ItemStack stack) {
		upgrades.set(slot, stack);
		if (stack.isEmpty())
			disabled &= ~(1 << slot);
		setChanged();
	}

	/**
	 * Fits (or clears) an upgrade slot from the screen. If the upgrade taken out held things (tools, the grid, a filter
	 * item, buckets), they go into the storage, and what doesn't fit to {@code spill}, to be dropped (D89).
	 */
	public void replaceUpgrade(int slot, ItemStack stack, Consumer<ItemStack> spill) {
		UpgradeKind old = BackpackUpgradeItem.kindOf(upgrades.get(slot));
		UpgradeKind now = BackpackUpgradeItem.kindOf(stack);
		setUpgrade(slot, stack);
		if (old != null && (now == null || !now.sameKind(old)))
			empty(old, spill);
	}

	public boolean enabled(int slot) {
		return (disabled & 1 << slot) == 0;
	}

	public int disabledMask() {
		return disabled;
	}

	public void setDisabledMask(int mask) {
		disabled = mask;
		setChanged();
	}

	/** The upgrade slot whose settings panel opens with the pack, or -1 (left open when it was closed). */
	public int openTab() {
		return openTab;
	}

	public void setOpenTab(int tab) {
		if (tab == openTab)
			return;
		openTab = tab;
		setChanged();
	}

	/** The fitted upgrade slot holding this kind (Stack I or II for either), or -1. */
	public int find(UpgradeKind kind) {
		for (int i = 0; i < tier.upgradeSlots(); i++) {
			UpgradeKind fitted = BackpackUpgradeItem.kindOf(upgrades.get(i));
			if (fitted != null && fitted.sameKind(kind))
				return i;
		}
		return -1;
	}

	/** Whether this kind is fitted and switched on. */
	public boolean active(UpgradeKind kind) {
		int slot = find(kind);
		return slot >= 0 && enabled(slot);
	}

	/** The fitted upgrade item of this kind, or empty. */
	public ItemStack fitted(UpgradeKind kind) {
		int slot = find(kind);
		return slot < 0 ? ItemStack.EMPTY : upgrades.get(slot);
	}

	/** Bits of the kinds fitted (by ordinal), for the worn model and the tooltip. */
	public int fittedMask() {
		int mask = 0;
		for (int i = 0; i < tier.upgradeSlots(); i++) {
			UpgradeKind kind = BackpackUpgradeItem.kindOf(upgrades.get(i));
			if (kind != null)
				mask |= 1 << kind.ordinal();
		}
		return mask;
	}

	/** Bits of the kinds fitted and switched on. */
	public int activeMask() {
		int mask = 0;
		for (int i = 0; i < tier.upgradeSlots(); i++) {
			UpgradeKind kind = BackpackUpgradeItem.kindOf(upgrades.get(i));
			if (kind != null && enabled(i))
				mask |= 1 << kind.ordinal();
		}
		return mask;
	}

	/** The stack multiplier from a fitted, switched-on Stack Upgrade (D30): 1, 2 or 4. */
	public int multiplier() {
		return multiplierWith(upgrades, disabled);
	}

	/** The multiplier these upgrades and switches would give. */
	public int multiplierWith(List<ItemStack> upgrades, int disabled) {
		int multiplier = 1;
		for (int i = 0; i < tier.upgradeSlots(); i++) {
			UpgradeKind kind = BackpackUpgradeItem.kindOf(upgrades.get(i));
			if (kind != null && (disabled & 1 << i) == 0)
				multiplier = Math.max(multiplier, kind.stackMultiplier());
		}
		return multiplier;
	}

	/** Whether the storage still fits under this multiplier (each stack at or under its limit). */
	public boolean fitsMultiplier(int multiplier) {
		for (ItemStack stack : items)
			if (!stack.isEmpty() && stack.getCount() > ChestStacks.limit(stack, multiplier))
				return false;
		return true;
	}

	/** Whether this fitted upgrade can come out: not a tank with fluid in it (rule 3). */
	public boolean canRemove(UpgradeKind kind) {
		int tank = tankIndex(kind);
		return tank < 0 || fluid[tank] == 0;
	}

	// ---------------------------------------------------------------- what the upgrades hold

	/** The Crafting Upgrade's 3x3 grid (D33): it keeps its items while the screen is closed. */
	public NonNullList<ItemStack> grid() {
		return grid;
	}

	public int gridVersion() {
		return gridVersion;
	}

	void gridChanged() {
		gridVersion++;
		setChanged();
	}

	/** The Tool Holder's six tool slots (D39). */
	public NonNullList<ItemStack> tools() {
		return tools;
	}

	/** What a Tool Holder takes: tools and weapons (anything that wears out, armour aside), and a Create Wrench (D71). */
	public static boolean isTool(ItemStack stack) {
		if (stack.isEmpty() || Backpacks.isBackpack(stack))
			return false;
		if (Wrenches.isWrench(stack) || stack.is(net.neoforged.neoforge.common.Tags.Items.TOOLS)
			|| stack.getItem() instanceof net.minecraft.world.item.TieredItem)
			return true;
		return stack.isDamageableItem() && !(stack.getItem() instanceof net.minecraft.world.item.Equipable);
	}

	/** Whether the Tool Holder holds a Create Wrench (it hangs from the worn pack, D71). */
	public boolean holdsWrench() {
		if (find(UpgradeKind.TOOL_HOLDER) < 0)
			return false;
		for (ItemStack tool : tools)
			if (Wrenches.isWrench(tool))
				return true;
		return false;
	}

	public static int filterIndex(UpgradeKind kind) {
		for (int i = 0; i < FILTERED.length; i++)
			if (FILTERED[i] == kind)
				return i;
		return -1;
	}

	/** The filter slots, in {@link #FILTERED} order. */
	public NonNullList<ItemStack> filters() {
		return filters;
	}

	public ItemStack filter(UpgradeKind kind) {
		int i = filterIndex(kind);
		return i < 0 ? ItemStack.EMPTY : filters.get(i);
	}

	/**
	 * Whether a stack passes a filtered upgrade's Create filter (its own allow or deny mode decides, D25). An empty filter
	 * gives {@code empty}: everything for the Magnet, nothing for Void (D57).
	 */
	public boolean passes(Level level, UpgradeKind kind, ItemStack stack, boolean empty) {
		ItemStack filter = filter(kind);
		if (filter.isEmpty())
			return empty;
		return FilterItemStack.of(filter).test(level, stack);
	}

	/** Whether a filter slot holds a real filter item (a List or Attribute Filter), not a copy of an item to match. */
	public static boolean isFilterItem(ItemStack stack) {
		return stack.getItem() instanceof FilterItem;
	}

	/** The tank (0 water, 1 lava) a kind is, or -1. */
	public static int tankIndex(UpgradeKind kind) {
		return kind == UpgradeKind.WATER_TANK ? 0 : kind == UpgradeKind.LAVA_TANK ? 1 : -1;
	}

	/** Millibuckets in a tank (0 water, 1 lava). */
	public int fluid(int tank) {
		return fluid[tank];
	}

	public void setFluid(int tank, int amount) {
		fluid[tank] = Math.max(0, Math.min(amount, capacity()));
		setChanged();
	}

	/** One tank's size at this tier, in millibuckets (D37, config). */
	public int capacity() {
		return CMConfig.SERVER.backpackTankBuckets(tier.ordinal(), tier.tankBuckets()) * BUCKET;
	}

	/** The tanks' bucket slots: water in, water out, lava in, lava out. */
	public NonNullList<ItemStack> tankSlots() {
		return tankSlots;
	}

	/**
	 * Works a tank's bucket-in slot (D27): a full bucket of its fluid empties into the tank, an empty bucket fills from it,
	 * one at a time while there's room in the tank and in the bucket-out slot.
	 */
	public void workTank(int tank) {
		ItemStack full = new ItemStack(tank == 0 ? Items.WATER_BUCKET : Items.LAVA_BUCKET);
		int in = tank * 2, out = in + 1;
		boolean changed = false;
		for (int guard = 0; guard < 64; guard++) {
			ItemStack input = tankSlots.get(in), output = tankSlots.get(out);
			if (input.isEmpty())
				break;
			ItemStack made;
			int delta;
			if (input.is(full.getItem()) && fluid[tank] + BUCKET <= capacity()) {
				made = new ItemStack(Items.BUCKET);
				delta = BUCKET;
			} else if (input.is(Items.BUCKET) && fluid[tank] >= BUCKET) {
				made = full.copy();
				delta = -BUCKET;
			} else {
				break;
			}
			if (!output.isEmpty() && (!ItemStack.isSameItemSameComponents(output, made) || output.getCount() >= output.getMaxStackSize()))
				break;
			fluid[tank] += delta;
			input.shrink(1);
			if (input.isEmpty())
				tankSlots.set(in, ItemStack.EMPTY);
			if (output.isEmpty())
				tankSlots.set(out, made);
			else
				output.grow(1);
			changed = true;
		}
		if (changed)
			setChanged();
	}

	/**
	 * Empties what an upgrade held into the storage (D89): the grid, the tools, a real filter item (a copied item to
	 * match is only a setting, so it just goes), the tank's buckets. What doesn't fit goes to {@code spill}.
	 */
	private void empty(UpgradeKind kind, Consumer<ItemStack> spill) {
		List<ItemStack> held = switch (kind) {
			case CRAFTING -> grid;
			case TOOL_HOLDER -> tools;
			case WATER_TANK -> tankSlots.subList(0, 2);
			case LAVA_TANK -> tankSlots.subList(2, 4);
			default -> List.of();
		};
		for (int i = 0; i < held.size(); i++) {
			ItemStack stack = held.get(i);
			if (stack.isEmpty())
				continue;
			held.set(i, ItemStack.EMPTY);
			ItemStack left = store(stack, false);
			if (!left.isEmpty())
				spill.accept(left);
		}
		int filter = filterIndex(kind);
		if (filter >= 0 && !filters.get(filter).isEmpty()) {
			ItemStack stack = filters.get(filter);
			filters.set(filter, ItemStack.EMPTY);
			if (isFilterItem(stack)) {
				ItemStack left = store(stack, false);
				if (!left.isEmpty())
					spill.accept(left);
			}
		}
		if (kind == UpgradeKind.CRAFTING)
			gridVersion++;
		setChanged();
	}

	// ---------------------------------------------------------------- items coming in

	/**
	 * Puts a stack into the storage as a player would: onto matching stacks first, then into empty slots, up to the
	 * Stack Upgrade's limits, never a backpack. Returns what didn't fit.
	 */
	public ItemStack store(ItemStack stack, boolean simulate) {
		if (stack.isEmpty() || Backpacks.holdsBackpack(stack))
			return stack;
		int multiplier = multiplier();
		ItemStack left = stack;
		for (int pass = 0; pass < 2 && !left.isEmpty(); pass++)
			for (int i = 0; i < items.size() && !left.isEmpty(); i++) {
				ItemStack there = items.get(i);
				if (pass == 0 ? there.isEmpty() || !ItemStack.isSameItemSameComponents(there, left) : !there.isEmpty())
					continue;
				left = ChestStacks.insert(items, i, left, simulate, multiplier);
			}
		if (!simulate && left.getCount() != stack.getCount())
			setChanged();
		return left;
	}

	/**
	 * Items arriving on their own (the Magnet's pulls, walk-over pickups, automation; never by hand, D69): the Void
	 * Upgrade destroys what passes its filter (D57), the rest goes into the storage, and the Compacting Upgrade squeezes
	 * what came in (D59, D88). Returns what didn't fit; empty if it was voided.
	 */
	public ItemStack receive(Level level, ItemStack stack) {
		if (stack.isEmpty())
			return stack;
		if (active(UpgradeKind.VOID) && passes(level, UpgradeKind.VOID, stack, false))
			return ItemStack.EMPTY;
		ItemStack left = store(stack, false);
		if (left.getCount() != stack.getCount() && active(UpgradeKind.COMPACTING))
			BackpackCompacting.compact(level, this, stack);
		return left;
	}

	/** How many of exactly this item (components included) the storage holds. */
	public int count(ItemStack like) {
		int n = 0;
		for (ItemStack stack : items)
			if (ItemStack.isSameItemSameComponents(stack, like))
				n += stack.getCount();
		return n;
	}

	/** Takes up to {@code amount} of exactly this item out of the storage; returns how many it took. */
	public int take(ItemStack like, int amount) {
		int taken = 0;
		for (int i = 0; i < items.size() && taken < amount; i++) {
			ItemStack stack = items.get(i);
			if (ItemStack.isSameItemSameComponents(stack, like)) {
				int n = Math.min(stack.getCount(), amount - taken);
				stack.shrink(n);
				if (stack.isEmpty())
					items.set(i, ItemStack.EMPTY);
				taken += n;
			}
		}
		if (taken > 0)
			setChanged();
		return taken;
	}

	// ---------------------------------------------------------------- Container: the storage

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack stack : items)
			if (!stack.isEmpty())
				return false;
		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack taken = ChestStacks.extract(items, slot, amount, false);
		if (!taken.isEmpty())
			setChanged();
		return taken;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack stack = items.get(slot);
		items.set(slot, ItemStack.EMPTY);
		return stack;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		setChanged();
	}

	@Override
	public int getMaxStackSize() {
		return 64 * multiplier();
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return ChestStacks.limit(stack, multiplier());
	}

	/** No backpacks inside backpacks, at any depth (D47, D79). */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return !Backpacks.holdsBackpack(stack);
	}

	@Override
	public void setChanged() {
		if (onChange != null)
			onChange.run();
	}

	/** Menus check their own source (the item still in place, or the block still there). */
	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		for (int i = 0; i < items.size(); i++)
			items.set(i, ItemStack.EMPTY);
		setChanged();
	}

	// ---------------------------------------------------------------- saving

	public CompoundTag save(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putString("Tier", tier.getSerializedName());
		tag.put("Items", ChestStacks.save(items, registries));
		tag.put("Upgrades", ChestStacks.save(upgrades, registries));
		tag.putInt("Disabled", disabled);
		tag.putInt("OpenTab", openTab);
		tag.put("Grid", ChestStacks.save(grid, registries));
		tag.put("Tools", ChestStacks.save(tools, registries));
		tag.put("Filters", ChestStacks.save(filters, registries));
		tag.put("TankSlots", ChestStacks.save(tankSlots, registries));
		tag.putInt("Water", fluid[0]);
		tag.putInt("Lava", fluid[1]);
		return tag;
	}

	public static BackpackData load(UUID id, CompoundTag tag, HolderLookup.Provider registries) {
		BackpackTier tier = BackpackTier.PLAIN;
		for (BackpackTier t : BackpackTier.values())
			if (t.getSerializedName().equals(tag.getString("Tier")))
				tier = t;
		BackpackData data = new BackpackData(id, tier);
		ChestStacks.load(data.items, tag.getList("Items", 10), registries);
		ChestStacks.load(data.upgrades, tag.getList("Upgrades", 10), registries);
		data.disabled = tag.getInt("Disabled");
		data.openTab = tag.contains("OpenTab") ? tag.getInt("OpenTab") : -1;
		ChestStacks.load(data.grid, tag.getList("Grid", 10), registries);
		ChestStacks.load(data.tools, tag.getList("Tools", 10), registries);
		ChestStacks.load(data.filters, tag.getList("Filters", 10), registries);
		ChestStacks.load(data.tankSlots, tag.getList("TankSlots", 10), registries);
		data.fluid[0] = tag.getInt("Water");
		data.fluid[1] = tag.getInt("Lava");
		return data;
	}
}
