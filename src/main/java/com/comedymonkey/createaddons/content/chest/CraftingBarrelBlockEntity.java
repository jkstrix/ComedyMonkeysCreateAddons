package com.comedymonkey.createaddons.content.chest;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Crafting Barrel: an upgradable barrel's storage (the Upgraded Barrel's tiers, oversized stacks saved safely) plus a
 * 3x3 crafting grid that keeps its items when the screen closes and is drawn on top of the block. The block entity
 * itself is the storage (what funnels, comparators and the sort button see); the grid is a separate container that
 * only the screen reaches (crafting barrel spec D12).
 */
public final class CraftingBarrelBlockEntity extends BaseContainerBlockEntity implements IHaveGoggleInformation, UpgradedStorage,
	com.simibubi.create.api.schematic.nbt.PartialSafeNBT {
	private NonNullList<ItemStack> items;
	private final CraftingBarrelGrid grid = new CraftingBarrelGrid(this::onGridChanged,
		player -> Container.stillValidBlockEntity(this, player));
	/** Nested crafts and refills: the grid reports one change when the outermost batch ends. */
	private int batch;
	private boolean changedInBatch;
	/** Set (not saved) once the upgrade has been taken out, just before the barrel turns back into a plain one. */
	private boolean upgradeTaken;
	/** Slots in use, as last sent to clients (for the goggles); -1 before the first send. */
	private int sentUsed = -1;
	/** Client side: the slots in use, from the server. */
	private int clientUsed;
	/** What the grid makes, worked out once per change (goggles); null until asked. */
	@Nullable
	private ItemStack cachedResult;
	private final UpgradedChestItemHandler itemHandler = new UpgradedChestItemHandler(this);
	private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level level, BlockPos pos, BlockState state) {
			playSound(SoundEvents.BARREL_OPEN);
			setOpen(state, true);
		}

		@Override
		protected void onClose(Level level, BlockPos pos, BlockState state) {
			playSound(SoundEvents.BARREL_CLOSE);
			setOpen(state, false);
		}

		@Override
		protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int count, int openCount) {
		}

		@Override
		protected boolean isOwnContainer(Player player) {
			return isOpenIn(player);
		}
	};

	public CraftingBarrelBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CRAFTING_BARREL.get(), pos, state);
		items = NonNullList.withSize(craftingTierOf(state).slots(), ItemStack.EMPTY);
	}

	static CraftingBarrelTier craftingTierOf(BlockState state) {
		return state.hasProperty(CraftingBarrelBlock.TIER) ? state.getValue(CraftingBarrelBlock.TIER) : CraftingBarrelTier.PLAIN;
	}

	public CraftingBarrelTier craftingTier() {
		return craftingTierOf(getBlockState());
	}

	@Override
	@Nullable
	public ChestTier getTier() {
		return craftingTier().chestTier();
	}

	@Override
	public boolean isOpenIn(Player player) {
		return player.containerMenu instanceof CraftingBarrelMenu menu && menu.getChestContainer() == this;
	}

	public CraftingBarrelGrid getGrid() {
		return grid;
	}

	public UpgradedChestItemHandler getItemHandler() {
		return itemHandler;
	}

	boolean upgradeTaken() {
		return upgradeTaken;
	}

	void takeUpgrade() {
		upgradeTaken = true;
	}

	/** Diamond doubles the slots, so the storage grows or (compacting, already checked to fit) shrinks with the tier. */
	@Override
	@SuppressWarnings("deprecation") // override-only API: overriding it is the intended use
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		int slots = craftingTierOf(state).slots();
		if (items.size() != slots)
			items = ChestStacks.resize(items, slots);
	}

	// ---------------------------------------------------------------- the grid

	/**
	 * Runs {@code action} as one change of the grid: the screens, the block's look and the result are brought up to
	 * date once at the end rather than after every slot the craft and refill touch.
	 */
	void batch(Runnable action) {
		batch++;
		try {
			action.run();
		} finally {
			if (--batch == 0 && changedInBatch) {
				changedInBatch = false;
				onGridChanged();
			}
		}
	}

	private void onGridChanged() {
		cachedResult = null;
		if (batch > 0) {
			changedInBatch = true;
			return;
		}
		if (level == null || level.isClientSide)
			return;
		setChanged();
		// Every open screen shares the one grid (spec D13): each works out its result again
		for (Player player : List.copyOf(level.players()))
			if (player.containerMenu instanceof CraftingBarrelMenu menu && menu.getChestContainer() == this)
				menu.slotsChanged(grid);
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** What the grid makes right now (empty if nothing); worked out once per change. */
	public ItemStack gridResult() {
		if (cachedResult == null) {
			cachedResult = ItemStack.EMPTY;
			if (level != null && !grid.isEmpty()) {
				CraftingInput input = grid.asCraftInput();
				cachedResult = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
					.map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
			}
		}
		return cachedResult;
	}

	// ---------------------------------------------------------------- opening

	void recheckOpen() {
		if (!remove && level != null)
			openersCounter.recheckOpeners(level, worldPosition, getBlockState());
	}

	private void setOpen(BlockState state, boolean open) {
		if (level != null && state.hasProperty(CraftingBarrelBlock.OPEN))
			level.setBlock(worldPosition, state.setValue(CraftingBarrelBlock.OPEN, open), Block.UPDATE_ALL);
	}

	/** The lid is the top, under the grid. */
	private void playSound(SoundEvent sound) {
		if (level != null)
			level.playSound(null, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, sound,
				SoundSource.BLOCKS, 0.5f, level.random.nextFloat() * 0.1f + 0.9f);
	}

	@Override
	public void startOpen(Player player) {
		if (!remove && !player.isSpectator() && level != null)
			openersCounter.incrementOpeners(player, level, worldPosition, getBlockState());
	}

	@Override
	public void stopOpen(Player player) {
		if (!remove && !player.isSpectator() && level != null)
			openersCounter.decrementOpeners(player, level, worldPosition, getBlockState());
	}

	// ---------------------------------------------------------------- storage

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	public int getMaxStackSize() {
		return 64 * multiplier();
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return ChestStacks.limit(stack, multiplier());
	}

	@Override
	public NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = ChestStacks.resize(items, craftingTier().slots());
	}

	@Override
	public void fill(List<ItemStack> contents) {
		items = ChestStacks.resize(contents, craftingTier().slots());
		setChanged();
	}

	/** Also tells clients how full the storage is when that changes (the goggles show it). */
	@Override
	public void setChanged() {
		super.setChanged();
		if (level != null && !level.isClientSide) {
			int used = usedSlots();
			if (used != sentUsed) {
				sentUsed = used;
				level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	private int usedSlots() {
		int used = 0;
		for (ItemStack stack : items)
			if (!stack.isEmpty())
				used++;
		return used;
	}

	@Override
	protected Component getDefaultName() {
		return craftingTier().displayName();
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new CraftingBarrelMenu(containerId, inventory, this);
	}

	/** What the screen needs to know before any slot arrives: stack size, tier (for the colour), rows and its pocket. */
	@Override
	public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
		buffer.writeVarInt(multiplier());
		buffer.writeVarInt(craftingTier().ordinal());
		buffer.writeVarInt(getContainerSize() / 9);
		UpgradePocket.write(buffer, worldPosition);
	}

	// ---------------------------------------------------------------- persistence

	/** What a Schematicannon prints with it: its name (not its contents). */
	@Override
	public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
		if (getCustomName() != null)
			tag.putString("CustomName", Component.Serializer.toJson(getCustomName(), registries));
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.put("Items", ChestStacks.save(items, registries));
		tag.put("Grid", saveGrid(registries));
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		ListTag saved = tag.getList("Items", Tag.TAG_COMPOUND);
		int size = craftingTier().slots();
		for (Tag entry : saved)
			if ((((CompoundTag) entry).getByte("Slot") & 255) >= size)
				size = ChestStacks.SLOTS * 2;
		items = NonNullList.withSize(size, ItemStack.EMPTY);
		ChestStacks.load(items, saved, registries);
		loadGrid(tag.getCompound("Grid"), registries);
	}

	private CompoundTag saveGrid(HolderLookup.Provider registries) {
		return ContainerHelper.saveAllItems(new CompoundTag(), grid.raw(), true, registries);
	}

	private void loadGrid(CompoundTag tag, HolderLookup.Provider registries) {
		grid.raw().clear();
		ContainerHelper.loadAllItems(tag, grid.raw(), registries);
		cachedResult = null;
	}

	/** Clients get the grid (drawn on top) and how full the storage is (goggles), never the storage itself. */
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.put("Grid", saveGrid(registries));
		tag.putInt("Used", usedSlots());
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
		readClientTag(tag, registries);
	}

	@Override
	public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
		readClientTag(packet.getTag(), registries);
	}

	private void readClientTag(CompoundTag tag, HolderLookup.Provider registries) {
		if (tag.contains("Grid"))
			loadGrid(tag.getCompound("Grid"), registries);
		clientUsed = tag.getInt("Used");
	}

	/** Keeps oversized stacks out of item components, which cannot store more than 99 per stack. */
	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(DataComponents.CONTAINER, null);
	}

	// ---------------------------------------------------------------- goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		LangBuilder lang = new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID);
		lang.add(craftingTier().displayName().copy()).forGoggles(tooltip);
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID).translate("gui.goggles.chest_stack_size")
			.style(ChatFormatting.GRAY)
			.forGoggles(tooltip, 1);
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID)
			.text("x" + multiplier() + " ")
			.style(ChatFormatting.GOLD)
			.add(new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID)
				.translate("gui.goggles.chest_per_slot", 64 * multiplier())
				.style(ChatFormatting.DARK_GRAY))
			.forGoggles(tooltip, 2);
		int used = level != null && level.isClientSide ? clientUsed : usedSlots();
		new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID).translate("gui.goggles.crafting_barrel_slots_used", used, getContainerSize())
			.style(ChatFormatting.GRAY)
			.forGoggles(tooltip, 1);
		ItemStack result = gridResult();
		if (!result.isEmpty())
			new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID).translate("gui.goggles.crafting_barrel_makes")
				.style(ChatFormatting.GRAY)
				.space()
				.add(result.getHoverName().copy().withStyle(ChatFormatting.GOLD))
				.text(result.getCount() > 1 ? " x" + result.getCount() : "")
				.forGoggles(tooltip, 1);
		return true;
	}
}
