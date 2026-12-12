package com.comedymonkey.createaddons.content.breeder;

import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.advancement.ModAdvancements;
import com.comedymonkey.createaddons.config.CMConfig;
import com.comedymonkey.createaddons.content.FixedStress;
import com.comedymonkey.createaddons.content.pen.BottledAnimalItem;
import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.comedymonkey.createaddons.registry.ModItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Six rocking cradles where Baby Villager items grow up into jobless Villager items (design/specs/villager-nursery.md).
 * The rules, as vanilla's:
 * <ul>
 * <li>Each baby grows on its own clock, 24,000 ticks (20 minutes), every baby at once, day and night (D3, D13, D15),
 * but only while the shaft turns (D9). Unloaded or moving, nothing grows, and there's no catch-up (D19).</li>
 * <li>Six slots in all, babies and grown Villagers together (D4); a baby becomes a Villager of its type in its own
 * slot (D7). Nothing speeds it up (D20).</li>
 * <li>Automation puts babies in and takes only grown Villagers out (D5, D11). A player can take anything in the screen;
 * a baby taken out comes out fresh, its growth lost (D12): the item holds none.</li>
 * <li>256 SU at any speed while a baby grows; none when it's empty or holds only grown Villagers (D14).</li>
 * </ul>
 * It makes no sound at all (D21). Clients count the growth on between syncs and rock the cradles that hold a baby
 * (D26), each baby drawn as its swaddle; the lantern lights at night.
 */
public class VillagerNurseryBlockEntity extends KineticBlockEntity implements Clearable, MenuProvider {
	public static final int SLOTS = 6;
	/** Vanilla's growing up: a baby villager's age starts at -24,000 and counts up to 0. */
	public static final int GROW_TIME = 24000;
	/** How often a growing Nursery resends its growth (clients count on between) and marks its chunk to be saved. */
	private static final int SYNC_INTERVAL = 10, GROWTH_RESYNC = 200, SAVE_INTERVAL = 20;
	/** Ticks a cradle takes to start or stop rocking, and the lantern to light or go out. */
	public static final float FADE_TICKS = 10;

	private final ItemStackHandler slots;
	private final IItemHandler automation = new AutomationHandler();
	/** Each slot's baby's growth, in ticks (0 with none). */
	private final int[] growth = new int[SLOTS];
	/** When each slot's baby last grew up, for clients to pop the bedroll in. */
	private final long[] grownAt = new long[SLOTS];
	/**
	 * Server: the stack each slot's growth belongs to. Screens briefly empty and refill a slot with the same stack just
	 * to ask how much it holds (SlotItemHandler.getMaxStackSize), so only a different stack going in starts over.
	 */
	private final ItemStack[] growing = new ItemStack[SLOTS];
	private boolean syncQueued;

	// Client: the scene in the window
	private float rockClock, prevRockClock;
	private final float[] rock = new float[SLOTS], prevRock = new float[SLOTS];
	private float lantern, prevLantern;

	public VillagerNurseryBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.VILLAGER_NURSERY.get(), pos, state);
		for (int i = 0; i < SLOTS; i++)
			grownAt[i] = Long.MIN_VALUE / 2;
		slots = new ItemStackHandler(SLOTS) {
			@Override
			public int getSlotLimit(int slot) {
				return 1;
			}

			/** Only babies go in, from the screen or anywhere (D16); grown Villagers are put in place by growing up. */
			@Override
			public boolean isItemValid(int slot, ItemStack stack) {
				return isBaby(stack);
			}

			/**
			 * A different stack in a slot starts from nothing. The same one put back (a screen's probe) keeps its growth;
			 * on a client the growth only ever comes from the server.
			 */
			@Override
			protected void onContentsChanged(int slot) {
				ItemStack now = getStackInSlot(slot);
				if (level != null && !level.isClientSide && !now.isEmpty() && now != growing[slot]) {
					growth[slot] = 0;
					growing[slot] = now;
				}
				setChanged();
				syncQueued = true;
			}

			/** A baby really taken out (by a player or a hopper) loses its growth: put back, it starts over (D12). */
			@Override
			public ItemStack extractItem(int slot, int amount, boolean simulate) {
				ItemStack out = super.extractItem(slot, amount, simulate);
				if (!simulate && !out.isEmpty()) {
					growth[slot] = 0;
					growing[slot] = null;
				}
				return out;
			}
		};
	}

	public static boolean isBaby(ItemStack stack) {
		return stack.getItem() instanceof VillagerItem item && item.isBaby();
	}

	public static boolean isAdult(ItemStack stack) {
		return stack.getItem() instanceof VillagerItem item && !item.isBaby();
	}

	// ---------------------------------------------------------------- using it

	/**
	 * A click with an item (by a player or a Deployer): a baby goes into the first free cradle; a Villager item or a
	 * Capture Bottle is refused with a hint. False for anything else, which opens the screen.
	 */
	boolean use(Player player, InteractionHand hand, ItemStack stack) {
		boolean client = level == null || level.isClientSide;
		String refusal = null;
		if (isAdult(stack))
			refusal = "refuse_adult";
		else if (stack.getItem() instanceof BottledAnimalItem || stack.is(ModItems.CAPTURE_BOTTLE.get()))
			refusal = "refuse_bottle";
		else if (isBaby(stack) && freeSlot() < 0)
			refusal = "refuse_full";
		if (refusal != null) {
			if (!client)
				player.displayClientMessage(lang().translate("gui.villager_nursery." + refusal).component(), true);
			return true;
		}
		if (!isBaby(stack))
			return false;
		if (!client) {
			slots.setStackInSlot(freeSlot(), stack.copyWithCount(1));
			if (!player.getAbilities().instabuild)
				stack.shrink(1);
		}
		return true;
	}

	private int freeSlot() {
		for (int i = 0; i < SLOTS; i++)
			if (slots.getStackInSlot(i).isEmpty())
				return i;
		return -1;
	}

	// ---------------------------------------------------------------- running

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			clientTick();
			return;
		}
		if (FixedStress.keep(this, wantedImpact()))
			sendData();
		boolean anyGrowing = false, anyGrown = false;
		if (isRunning())
			for (int i = 0; i < SLOTS; i++)
				if (isBaby(slots.getStackInSlot(i))) {
					anyGrowing = true;
					if (++growth[i] >= GROW_TIME) {
						growUp(i);
						anyGrown = true;
					}
				}
		// one packet however many grew up this tick
		if (anyGrown)
			sendData();
		long now = level.getGameTime();
		// marks the chunk to be saved without poking comparators every tick
		if (anyGrowing && now % SAVE_INTERVAL == 0)
			level.blockEntityChanged(worldPosition);
		if (anyGrowing && now % GROWTH_RESYNC == 0)
			syncQueued = true;
		if (syncQueued && now % SYNC_INTERVAL == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** A baby grown up: a Villager of its type takes its place, with a few sparkles and no sound (D21). */
	private void growUp(int slot) {
		VillagerType type = VillagerItem.typeOf(slots.getStackInSlot(slot));
		ItemStack adult = VillagerItem.of(ModItems.VILLAGER.get(), type);
		slots.setStackInSlot(slot, adult.copy());
		grownAt[slot] = level.getGameTime();
		if (level instanceof ServerLevel server) {
			Vec3 at = slotPoint(slot, 5.5);
			server.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 5, 0.12, 0.08, 0.12, 0);
		}
		ModAdvancements.awardNearby(level, worldPosition, ModAdvancements.VILLAGER_NURSERY_ADULT, adult, 1);
		setChanged();
	}

	/** The middle of a slot's cradle at this height (model pixels, window to the north), turned to the block's facing. */
	private Vec3 slotPoint(int slot, double y) {
		Direction front = getBlockState().hasProperty(VillagerNurseryBlock.FACING)
			? getBlockState().getValue(VillagerNurseryBlock.FACING) : Direction.NORTH;
		double dx = CRADLE_X[slot] / 16 - 0.5, dz = CRADLE_Z[slot] / 16 - 0.5;
		double rx = dx, rz = dz;
		switch (front) {
			case EAST -> { rx = -dz; rz = dx; }
			case SOUTH -> { rx = -dx; rz = -dz; }
			case WEST -> { rx = dz; rz = -dx; }
			default -> {}
		}
		return new Vec3(worldPosition.getX() + 0.5 + rx, worldPosition.getY() + (CRADLE_Y[slot] + y) / 16,
			worldPosition.getZ() + 0.5 + rz);
	}

	/** Each cradle's pivot (the middle of its rockers' floor contact), model pixels, window to the north (brief). */
	public static final float[] CRADLE_X = {12, 8, 4, 12, 8, 4}, CRADLE_Y = {2.5f, 2.5f, 2.5f, 5, 5, 5},
		CRADLE_Z = {4.375f, 4.375f, 4.375f, 9.875f, 9.875f, 9.875f};

	/** Turning and not overstressed. */
	public boolean isRunning() {
		return getSpeed() != 0 && !isOverStressed();
	}

	public boolean wantsStress() {
		return babies() > 0;
	}

	@Override
	public float calculateStressApplied() {
		float impact = wantedImpact();
		lastStressApplied = impact;
		return impact;
	}

	private float wantedImpact() {
		return FixedStress.impact(this, CMConfig.Server.get(CMConfig.SERVER.nurseryStress), !wantsStress());
	}

	@Override
	public void onSpeedChanged(float previousSpeed) {
		super.onSpeedChanged(previousSpeed);
		if (level != null && !level.isClientSide && FixedStress.keep(this, wantedImpact()))
			sendData();
	}

	// ---------------------------------------------------------------- the window (client)

	private void clientTick() {
		boolean running = isRunning();
		// count on with the server between its syncs, so the screen's bars and the goggles' clock run smoothly
		if (running)
			for (int i = 0; i < SLOTS; i++)
				if (isBaby(slots.getStackInSlot(i)))
					growth[i] = Math.min(growth[i] + 1, GROW_TIME - 1);
		prevRockClock = rockClock;
		if (running)
			rockClock++;
		for (int i = 0; i < SLOTS; i++) {
			prevRock[i] = rock[i];
			// a cradle rocks only with a baby in it (D26), and holds still while the shaft does
			boolean rocking = running && isBaby(slots.getStackInSlot(i));
			rock[i] = Mth.clamp(rock[i] + (rocking ? 1 : -1) / FADE_TICKS, 0, 1);
		}
		prevLantern = lantern;
		lantern = Mth.clamp(lantern + (VillagerBreederBlockEntity.isAwakeTime(level) ? -1 : 1) / FADE_TICKS, 0, 1);
	}

	/** Seconds into the rocking clip (it runs while the shaft turns). */
	public float rockSeconds(float partialTicks) {
		return Mth.lerp(partialTicks, prevRockClock, rockClock) / 20f;
	}

	/** How much a cradle rocks: 0 still, 1 fully (eased in and out over half a second). */
	public float rockAmount(int slot, float partialTicks) {
		float t = Mth.lerp(partialTicks, prevRock[slot], rock[slot]);
		return t * t * (3 - 2 * t);
	}

	/** The lantern's flame, 0 dark to 1 lit (at night). */
	public float lantern(float partialTicks) {
		return Mth.lerp(partialTicks, prevLantern, lantern);
	}

	public long grownAt(int slot) {
		return grownAt[slot];
	}

	// ---------------------------------------------------------------- the screen and readouts

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new VillagerNurseryMenu(containerId, inventory, this);
	}

	/** The screen finds this block by its position, sent with every opening. */
	@Override
	public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
		buffer.writeBlockPos(worldPosition);
	}

	public IItemHandlerModifiable getSlots() {
		return slots;
	}

	public IItemHandler getAutomationHandler() {
		return automation;
	}

	/** A slot's growth so far, 0 to 1 (0 with no baby). */
	public float growthOf(int slot) {
		return isBaby(slots.getStackInSlot(slot)) ? growth[slot] / (float) GROW_TIME : 0;
	}

	/** Ticks until this slot's baby grows up (0 with none). */
	public int growthLeft(int slot) {
		return isBaby(slots.getStackInSlot(slot)) ? Math.max(0, GROW_TIME - growth[slot]) : 0;
	}

	public int babies() {
		int n = 0;
		for (int i = 0; i < SLOTS; i++)
			if (isBaby(slots.getStackInSlot(i)))
				n++;
		return n;
	}

	public int adults() {
		int n = 0;
		for (int i = 0; i < SLOTS; i++)
			if (isAdult(slots.getStackInSlot(i)))
				n++;
		return n;
	}

	/** Ticks until the next baby grows up, or 0 with none growing. */
	public int nextGrownIn() {
		int next = 0;
		for (int i = 0; i < SLOTS; i++)
			if (isBaby(slots.getStackInSlot(i)))
				next = next == 0 ? growthLeft(i) : Math.min(next, growthLeft(i));
		return next;
	}

	/** Whether babies are growing right now (the status reads Growing). */
	public boolean isGrowing() {
		return babies() > 0 && isRunning();
	}

	/** What it's doing (D18). */
	public Component getStatus() {
		if (babies() == 0)
			return lang().translate(adults() > 0 ? "gui.villager_nursery.grown" : "gui.villager_nursery.empty").component();
		if (!isRunning())
			return lang().translate("gui.villager_breeder.needs_rotation").component();
		return lang().translate("gui.villager_nursery.growing", VillagerBreederBlockEntity.clock(nextGrownIn())).component();
	}

	/** "Babies: 3 · Grown: 2" */
	public Component getCountLine() {
		return lang().translate("gui.villager_nursery.count", babies(), adults()).component();
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		lang().translate("gui.goggles.villager_nursery").forGoggles(tooltip);
		lang().add(getStatus().copy()).style(isGrowing() || adults() > 0 ? ChatFormatting.AQUA : ChatFormatting.RED).forGoggles(tooltip, 1);
		lang().add(getCountLine().copy()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	private static LangBuilder lang() {
		return new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID);
	}

	/** How many of the six slots hold grown Villagers, 0 to 15 (D18). */
	int getComparatorOutput() {
		int n = adults();
		return n == 0 ? 0 : Mth.clamp(Math.round(15f * n / SLOTS), 1, 15);
	}

	// ---------------------------------------------------------------- dropping

	/** Broken: every baby (fresh: the items hold no growth) and every grown Villager (D17). */
	void dropContents() {
		if (level == null || level.isClientSide)
			return;
		for (int i = 0; i < SLOTS; i++) {
			ItemStack stack = slots.getStackInSlot(i);
			if (!stack.isEmpty())
				Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
		}
		clearContent();
	}

	/** Called by block movers once they've copied this block entity elsewhere, so nothing is dropped twice. */
	@Override
	public void clearContent() {
		for (int i = 0; i < SLOTS; i++) {
			slots.setStackInSlot(i, ItemStack.EMPTY);
			growth[i] = 0;
			growing[i] = null;
		}
	}

	// ---------------------------------------------------------------- Ponder and tests

	/** Ponder and tests: this slot holds this stack, grown this far (ticks). */
	public void setPonderSlot(int slot, ItemStack stack, int ticks) {
		slots.setStackInSlot(slot, stack.copyWithCount(stack.isEmpty() ? 0 : 1));
		growing[slot] = slots.getStackInSlot(slot);
		growth[slot] = isBaby(stack) ? Mth.clamp(ticks, 0, GROW_TIME - 1) : 0;
	}

	/** Ponder only: this slot's baby grows up now. */
	public void setPonderGrownUp(int slot) {
		if (!isBaby(slots.getStackInSlot(slot)))
			return;
		VillagerType type = VillagerItem.typeOf(slots.getStackInSlot(slot));
		slots.setStackInSlot(slot, VillagerItem.of(ModItems.VILLAGER.get(), type));
		grownAt[slot] = level == null ? 0 : level.getGameTime();
	}

	/** Game tests: each slot's growth as it stands. */
	public int[] getGrowth() {
		return growth.clone();
	}

	// ---------------------------------------------------------------- persistence

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.put("Slots", slots.serializeNBT(registries));
		tag.putIntArray("Growth", growth);
		if (clientPacket)
			tag.putLongArray("GrownAt", grownAt);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		slots.deserializeNBT(registries, tag.getCompound("Slots"));
		int[] saved = tag.getIntArray("Growth");
		for (int i = 0; i < SLOTS; i++) {
			growth[i] = i < saved.length && isBaby(slots.getStackInSlot(i)) ? Mth.clamp(saved[i], 0, GROW_TIME - 1) : 0;
			growing[i] = slots.getStackInSlot(i);
		}
		if (clientPacket) {
			long[] grown = tag.getLongArray("GrownAt");
			for (int i = 0; i < SLOTS; i++)
				grownAt[i] = i < grown.length ? grown[i] : Long.MIN_VALUE / 2;
		}
	}

	// ---------------------------------------------------------------- handlers

	/** Automation, on every face but the back: babies in, only grown Villagers out (D5, D11). */
	private class AutomationHandler implements IItemHandler {
		@Override
		public int getSlots() {
			return SLOTS;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return slots.getStackInSlot(slot);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return isBaby(stack) ? slots.insertItem(slot, stack, simulate) : stack;
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return isAdult(slots.getStackInSlot(slot)) ? slots.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return isBaby(stack);
		}
	}
}
