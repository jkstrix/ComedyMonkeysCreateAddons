package com.comedymonkey.createaddons.content.backpack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.comedymonkey.createaddons.registry.ModDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A placed Backpack: it carries the pack's id, dye and look, as the item did, and hands them back when picked up or
 * broken (loot table, Carry On). The contents stay in {@link BackpackStorage}. Every loaded placed pack is known by id,
 * so an item copy of it (creative, a dupe) opens empty instead of sharing its contents (spec, Balance: dupe guard).
 */
public class BackpackBlockEntity extends BlockEntity implements Nameable {
	/** Server side: the placed packs loaded now, by id. */
	private static final Map<UUID, GlobalPos> LOADED = new HashMap<>();

	@Nullable
	private UUID id;
	@Nullable
	private DyeColor dye;
	private BackpackLook look = BackpackLook.NONE;
	@Nullable
	private Component customName;

	/** Client side: how far the face is open (0..1), now and last tick. */
	private float openness, lastOpenness;

	private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(Level level, BlockPos pos, BlockState state) {
			setOpen(state, true);
		}

		@Override
		protected void onClose(Level level, BlockPos pos, BlockState state) {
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

	public BackpackBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.BACKPACK.get(), pos, state);
	}

	public BackpackTier tier() {
		return getBlockState().getBlock() instanceof BackpackBlock block ? block.tier() : BackpackTier.PLAIN;
	}

	@Nullable
	public UUID id() {
		return id;
	}

	/** Its id, given one now if it has none (placed from a creative pick-block, or by a command). */
	public UUID ensureId() {
		if (id == null) {
			id = UUID.randomUUID();
			track();
			setChanged();
		}
		return id;
	}

	@Nullable
	public DyeColor dye() {
		return dye;
	}

	public BackpackLook look() {
		return look;
	}

	/** The pack's contents (server side). */
	public BackpackData data() {
		if (level == null || level.getServer() == null)
			throw new IllegalStateException("Backpack contents are only on the server");
		return BackpackStorage.get(level.getServer()).get(ensureId(), tier());
	}

	/** Copies the look from the contents, telling clients if it changed (the renderer draws the bedroll and the light). */
	public void updateLook(BackpackData data) {
		BackpackLook now = BackpackLook.of(data);
		if (!now.equals(look)) {
			look = now;
			setChanged();
			if (level != null)
				level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
		// an LED Light switched on makes it a light (D85)
		BlockState state = getBlockState();
		boolean lit = look.on(UpgradeKind.LED_LIGHT);
		if (level != null && state.hasProperty(BackpackBlock.LIT) && state.getValue(BackpackBlock.LIT) != lit)
			level.setBlock(worldPosition, state.setValue(BackpackBlock.LIT, lit), Block.UPDATE_ALL);
	}

	/** The pack as an item, carrying everything this block carries. */
	public ItemStack toItem() {
		ItemStack stack = new ItemStack(tier().item());
		stack.applyComponents(collectComponents());
		return stack;
	}

	// ---------------------------------------------------------------- the dupe guard

	/** Whether a loaded placed pack, other than one at {@code except}, holds this id. */
	public static boolean placedElsewhere(@Nullable Level level, UUID id, @Nullable GlobalPos except) {
		GlobalPos at = LOADED.get(id);
		if (at == null || at.equals(except))
			return false;
		if (level == null || level.getServer() == null)
			return true;
		Level there = level.getServer().getLevel(at.dimension());
		// A stale entry (its block gone without telling us) doesn't count
		return there != null && there.isLoaded(at.pos()) && there.getBlockEntity(at.pos()) instanceof BackpackBlockEntity pack
			&& id.equals(pack.id);
	}

	private void track() {
		if (level == null || level.isClientSide || id == null)
			return;
		GlobalPos here = GlobalPos.of(level.dimension(), worldPosition);
		if (placedElsewhere(level, id, here)) {
			// A copy of a pack that's already set down somewhere: it becomes a new, empty one
			id = UUID.randomUUID();
			setChanged();
		}
		LOADED.put(id, here);
	}

	private void untrack() {
		if (level != null && !level.isClientSide && id != null)
			LOADED.remove(id, GlobalPos.of(level.dimension(), worldPosition));
	}

	/** Server stopped: forget every placed pack. */
	public static void clearLoaded() {
		LOADED.clear();
	}

	/** Client: told when a placed pack loads, changes its look or goes (the LED Light's Veil light follows, D85). */
	@Nullable
	public static java.util.function.Consumer<BackpackBlockEntity> clientLooks;

	private void lookChanged() {
		if (level != null && level.isClientSide() && clientLooks != null)
			clientLooks.accept(this);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		track();
		lookChanged();
	}

	@Override
	public void setRemoved() {
		untrack();
		super.setRemoved();
		lookChanged();
	}

	@Override
	public void onChunkUnloaded() {
		untrack();
		super.onChunkUnloaded();
	}

	// ---------------------------------------------------------------- opening

	public boolean isOpenIn(Player player) {
		return player.containerMenu instanceof BackpackMenu menu && menu.isPlaced(worldPosition);
	}

	public void startOpen(Player player) {
		if (!remove && !player.isSpectator() && level != null)
			openers.incrementOpeners(player, level, worldPosition, getBlockState());
	}

	public void stopOpen(Player player) {
		if (!remove && !player.isSpectator() && level != null)
			openers.decrementOpeners(player, level, worldPosition, getBlockState());
	}

	void recheckOpen() {
		if (!remove && level != null)
			openers.recheckOpeners(level, worldPosition, getBlockState());
	}

	private void setOpen(BlockState state, boolean open) {
		// only while the pack is still here: a screen shut because it's being broken mustn't set the block back over the air
		if (level != null && state.hasProperty(BackpackBlock.OPEN) && level.getBlockState(worldPosition).is(state.getBlock()))
			level.setBlock(worldPosition, state.setValue(BackpackBlock.OPEN, open), Block.UPDATE_ALL);
	}

	/** Shuts everyone's screen of this pack (it's being picked up or broken). */
	public void closeScreens() {
		if (level == null)
			return;
		for (Player player : List.copyOf(level.players()))
			if (isOpenIn(player))
				player.closeContainer();
	}

	/** A placed pack keeps running its Magnet (D54): every half second, only while one is on. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, BackpackBlockEntity pack) {
		if (!pack.look.on(UpgradeKind.MAGNET) || (level.getGameTime() + pos.asLong()) % 10 != 0 || pack.id == null)
			return;
		BackpackData data = pack.data();
		BackpackMagnet.pull(level, pos, data);
		pack.updateLook(data);
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, BackpackBlockEntity pack) {
		pack.lastOpenness = pack.openness;
		float target = state.getValue(BackpackBlock.OPEN) ? 1 : 0;
		// Opens briskly, settles shut a little slower
		pack.openness = target > pack.openness ? Math.min(target, pack.openness + 0.2f) : Math.max(target, pack.openness - 0.12f);
	}

	/** Client: how far the face is open, eased, for this frame. */
	public float openness(float partialTick) {
		float t = lastOpenness + (openness - lastOpenness) * partialTick;
		return 1 - (1 - t) * (1 - t);
	}

	// ---------------------------------------------------------------- Nameable

	@Override
	public Component getName() {
		return customName != null ? customName : tier().item().getDescription();
	}

	@Nullable
	@Override
	public Component getCustomName() {
		return customName;
	}

	// ---------------------------------------------------------------- saving and components

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		writeLook(tag);
		if (id != null)
			tag.putUUID("Id", id);
		if (customName != null)
			tag.putString("CustomName", Component.Serializer.toJson(customName, registries));
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		readLook(tag);
		lookChanged();
		UUID loaded = tag.hasUUID("Id") ? tag.getUUID("Id") : null;
		if (loaded != null && !loaded.equals(id)) {
			untrack();
			id = loaded;
			track();
		}
		customName = tag.contains("CustomName", 8) ? parseCustomNameSafe(tag.getString("CustomName"), registries) : null;
	}

	private void writeLook(CompoundTag tag) {
		if (dye != null)
			tag.putString("Dye", dye.getSerializedName());
		BackpackLook.CODEC.encodeStart(NbtOps.INSTANCE, look).result().ifPresent(encoded -> tag.put("Look", encoded));
	}

	private void readLook(CompoundTag tag) {
		dye = tag.contains("Dye", 8) ? DyeColor.byName(tag.getString("Dye"), null) : null;
		look = tag.contains("Look") ? BackpackLook.CODEC.parse(NbtOps.INSTANCE, tag.get("Look")).result().orElse(BackpackLook.NONE)
			: BackpackLook.NONE;
	}

	/** Clients get the dye and look (the renderer), never the id. */
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		writeLook(tag);
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput components) {
		super.applyImplicitComponents(components);
		dye = components.get(ModDataComponents.BACKPACK_DYE.get());
		BackpackLook fromItem = components.get(ModDataComponents.BACKPACK_LOOK.get());
		look = fromItem != null ? fromItem : BackpackLook.NONE;
		customName = components.get(DataComponents.CUSTOM_NAME);
		UUID fromItemId = components.get(ModDataComponents.BACKPACK_ID.get());
		if (fromItemId != null && !fromItemId.equals(id)) {
			untrack();
			id = fromItemId;
			track();
		}
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (id != null)
			components.set(ModDataComponents.BACKPACK_ID.get(), id);
		if (dye != null)
			components.set(ModDataComponents.BACKPACK_DYE.get(), dye);
		if (!look.equals(BackpackLook.NONE))
			components.set(ModDataComponents.BACKPACK_LOOK.get(), look);
		if (customName != null)
			components.set(DataComponents.CUSTOM_NAME, customName);
	}

	@Override
	@SuppressWarnings("deprecation") // vanilla's own way to keep components out of the block entity data copy
	public void removeComponentsFromTag(CompoundTag tag) {
		tag.remove("Id");
		tag.remove("Dye");
		tag.remove("Look");
		tag.remove("CustomName");
	}
}
