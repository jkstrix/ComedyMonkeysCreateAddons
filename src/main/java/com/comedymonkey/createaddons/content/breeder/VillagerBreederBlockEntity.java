package com.comedymonkey.createaddons.content.breeder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.advancement.ModAdvancements;
import com.comedymonkey.createaddons.config.CMConfig;
import com.comedymonkey.createaddons.content.FixedStress;
import com.comedymonkey.createaddons.content.pen.BottledAnimalItem;
import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.comedymonkey.createaddons.registry.ModDataComponents;
import com.comedymonkey.createaddons.registry.ModItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Two parent villagers (in their Capture Bottles, or as Villager items) who make Baby Villager items from food
 * (design/specs/villager-breeder.md). The rules, as vanilla's:
 * <ul>
 * <li>Each parent keeps vanilla's breeding wait, 6,000 ticks after a birth, counted down day and night, turning or not,
 * whenever the Breeder is loaded with both (D22). It's the villager's own: written back into its bottle (its age) or
 * Villager item when it comes out, and read again when it goes in, so swapping parents never skips it (D30).</li>
 * <li>Once both have waited, a birth is ready when they're awake (day clock 10 to 12,000, the Overworld's clock in other
 * dimensions, D36-D39), there are 24 food points (D11) and room in the output, and the shaft turns. They court for
 * vanilla's 275 ticks; then the food is eaten and a fresh Baby Villager of either parent's type goes into the output
 * (D26, D28). Going to bed, or the food or room going, calls the courtship off with nothing spent (D47).</li>
 * <li>256 SU at any speed while it has both parents, food for a baby and room, asleep too (D23, D37); none otherwise.</li>
 * </ul>
 * Nothing speeds it up: no enchantments, no config for the wait. Clients get only what the parents look like, never
 * their whole villager (trades, gossip), and play the window's scenes from the synced state ({@link BreederStage}).
 */
public class VillagerBreederBlockEntity extends KineticBlockEntity implements Clearable, MenuProvider {
	public static final int PARENT_SLOTS = 2, FOOD_SLOTS = 2, OUTPUT_SLOTS = 6;
	/** Vanilla's wait after breeding: both parents' age is set to 6,000 and counts down to 0. */
	public static final int BREEDING_WAIT = 6000;
	/** Vanilla's courtship: VillagerMakeLove runs 275 ticks before the baby comes. */
	public static final int COURTSHIP = 275;
	/** Vanilla villager hours (Schedule.VILLAGER_DEFAULT): awake from 10 to 12,000 by the day clock. */
	public static final int WAKE_TIME = 10, SLEEP_TIME = 12000;
	private static final int SYNC_INTERVAL = 10;
	/** How often the counting waits mark the chunk to be saved. */
	private static final int SAVE_INTERVAL = 20;
	/** The parents' own mutters: this quiet (as the Monster Cages' grumbles), every 10 to 30 s. */
	private static final float MUTTER_VOLUME = 0.35f, CHEER_VOLUME = 0.6f;

	private final ItemStack[] parents = {ItemStack.EMPTY, ItemStack.EMPTY};
	/** Each parent's breeding wait left, in ticks. */
	private final int[] wait = new int[PARENT_SLOTS];
	private final ParentHandler parentHandler = new ParentHandler();
	private final ItemStackHandler food;
	private final ItemStackHandler output;
	private final IItemHandler automation = new AutomationHandler();
	/** Points already eaten towards the next baby: what's left of a food worth more than was needed (Bread's 4). */
	private int foodCredit;
	/** Ticks into a courtship, or -1 when they aren't courting. */
	private int courtTicks = -1;
	private boolean asleep;
	/** When they last went to bed or got up, for clients to play it; long ago when they've been that way a while. */
	private long sleepChangedAt = Long.MIN_VALUE / 2;
	/** When the last baby came, for clients to play the birth. */
	private long birthAt = Long.MIN_VALUE / 2;
	/** Server: its first tick has run (it takes up the day or night it was loaded into without acting it out). */
	private boolean started;
	private boolean syncQueued;
	private int mutterIn = 200;

	/** Client: what each parent looks like (type, job and level), or null with none in that slot. */
	private final VillagerData[] views = new VillagerData[PARENT_SLOTS];
	/** Client: the parents in the window. */
	@Nullable
	private BreederStage stage;

	public VillagerBreederBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.VILLAGER_BREEDER.get(), pos, state);
		food = new ItemStackHandler(FOOD_SLOTS) {
			/** A normal stack (vanilla's default would allow 99). */
			@Override
			public int getSlotLimit(int slot) {
				return 64;
			}

			@Override
			public boolean isItemValid(int slot, ItemStack stack) {
				return BreederFood.isFood(stack);
			}

			@Override
			protected void onContentsChanged(int slot) {
				onInventoryChanged();
			}
		};
		output = new ItemStackHandler(OUTPUT_SLOTS) {
			@Override
			public int getSlotLimit(int slot) {
				return 1;
			}

			@Override
			protected void onContentsChanged(int slot) {
				onInventoryChanged();
			}
		};
	}

	// ---------------------------------------------------------------- parents

	/** Why this can't be a parent (a lang key under gui.villager_breeder), or null if it can (D21, D40). */
	@Nullable
	public static String refusal(ItemStack stack) {
		if (stack.getItem() instanceof VillagerItem item)
			return item.isBaby() ? "refuse_baby" : null;
		if (stack.getItem() instanceof BottledAnimalItem) {
			if (BottledAnimalItem.typeOf(stack) != EntityType.VILLAGER)
				return "refuse_not_villager";
			return bottledAge(stack) < 0 ? "refuse_baby" : null;
		}
		return "refuse_not_villager";
	}

	public static boolean canBeParent(ItemStack stack) {
		return !stack.isEmpty() && refusal(stack) == null;
	}

	/** A bottle or a Villager item, parent or not: the Breeder answers for it rather than opening its screen. */
	private static boolean isParentLike(ItemStack stack) {
		return stack.getItem() instanceof BottledAnimalItem || stack.getItem() instanceof VillagerItem;
	}

	@SuppressWarnings("deprecation") // getUnsafe: read, never changed
	private static int bottledAge(ItemStack stack) {
		CustomData data = stack.get(DataComponents.ENTITY_DATA);
		return data == null ? 0 : data.getUnsafe().getInt("Age");
	}

	/** The breeding wait this parent brings with it: a villager's age, or what its Villager item kept. */
	static int waitOf(ItemStack stack) {
		if (stack.getItem() instanceof VillagerItem)
			return Math.max(0, stack.getOrDefault(ModDataComponents.BREEDING_WAIT.get(), 0));
		return stack.getItem() instanceof BottledAnimalItem ? Math.max(0, bottledAge(stack)) : 0;
	}

	/** Writes the wait it has left back into the parent leaving, as a villager keeps it in its age. */
	static void stampWait(ItemStack stack, int ticks) {
		if (stack.getItem() instanceof VillagerItem) {
			if (ticks > 0)
				stack.set(ModDataComponents.BREEDING_WAIT.get(), ticks);
			else
				stack.remove(ModDataComponents.BREEDING_WAIT.get());
		} else if (stack.getItem() instanceof BottledAnimalItem && bottledAge(stack) != ticks) {
			CompoundTag tag = stack.getOrDefault(DataComponents.ENTITY_DATA, CustomData.EMPTY).copyTag();
			tag.putInt("Age", ticks);
			stack.set(DataComponents.ENTITY_DATA, CustomData.of(tag));
		}
	}

	/** What a parent looks like: its type, job and level. */
	@SuppressWarnings("deprecation") // getUnsafe: read, never changed
	public static VillagerData lookOf(ItemStack stack) {
		if (stack.getItem() instanceof VillagerItem)
			return new VillagerData(VillagerItem.typeOf(stack), VillagerProfession.NONE, 1);
		CustomData data = stack.get(DataComponents.ENTITY_DATA);
		if (data != null && data.getUnsafe().contains("VillagerData"))
			return VillagerData.CODEC.parse(NbtOps.INSTANCE, data.getUnsafe().get("VillagerData")).result()
				.orElse(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
		return new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1);
	}

	private boolean client() {
		return level != null && level.isClientSide;
	}

	/** Whether there's a parent in this slot (on a client, from what it was sent). */
	public boolean hasParent(int slot) {
		return client() ? views[slot] != null : !parents[slot].isEmpty();
	}

	public int parentCount() {
		return (hasParent(0) ? 1 : 0) + (hasParent(1) ? 1 : 0);
	}

	public boolean hasTwoParents() {
		return hasParent(0) && hasParent(1);
	}

	/** What the parent in this slot looks like, or null. */
	@Nullable
	public VillagerData parentLook(int slot) {
		if (client())
			return views[slot];
		return parents[slot].isEmpty() ? null : lookOf(parents[slot]);
	}

	/** The longer of the parents' waits left, in ticks. */
	public int waitLeft() {
		int left = 0;
		for (int i = 0; i < PARENT_SLOTS; i++)
			if (hasParent(i))
				left = Math.max(left, wait[i]);
		return left;
	}

	private void parentChanged(int slot) {
		if (level == null || level.isClientSide)
			return;
		wait[slot] = parents[slot].isEmpty() ? 0 : waitOf(parents[slot]);
		if (!hasTwoParents())
			courtTicks = -1;
		setChanged();
		sendData();
	}

	/** The first empty parent slot, or -1. */
	private int freeParentSlot() {
		for (int i = 0; i < PARENT_SLOTS; i++)
			if (parents[i].isEmpty())
				return i;
		return -1;
	}

	// ---------------------------------------------------------------- food

	public int foodPerBaby() {
		return CMConfig.Server.get(CMConfig.SERVER.breederFoodPerBaby);
	}

	/** Food points stored: what's in the slots and what's already eaten towards the next baby. */
	public int foodPoints() {
		int points = foodCredit;
		for (int i = 0; i < food.getSlots(); i++)
			points += food.getStackInSlot(i).getCount() * BreederFood.points(food.getStackInSlot(i));
		return points;
	}

	/**
	 * Eats food, one at a time, until a baby's worth is eaten: each time the biggest food that doesn't go over, or if
	 * none fits the smallest. So the points come out exact wherever the food allows (Bread, then vegetables for the
	 * rest), and anything over stays as credit for the next baby.
	 */
	private void eatForBaby() {
		int need = foodPerBaby();
		while (foodCredit < need) {
			int left = need - foodCredit, best = -1, bestPoints = 0;
			for (int i = 0; i < food.getSlots(); i++) {
				int each = food.getStackInSlot(i).isEmpty() ? 0 : BreederFood.points(food.getStackInSlot(i));
				if (each <= 0)
					continue;
				boolean fits = each <= left, bestFits = bestPoints <= left;
				if (best < 0 || fits && (!bestFits || each > bestPoints) || !fits && !bestFits && each < bestPoints) {
					best = i;
					bestPoints = each;
				}
			}
			if (best < 0)
				break;
			food.extractItem(best, 1, false);
			foodCredit += bestPoints;
		}
		foodCredit = Math.max(0, foodCredit - need);
	}

	// ---------------------------------------------------------------- using it

	/**
	 * A click with an item (by a player or a Deployer): a parent or food goes in. Something else that looks like a parent
	 * (a baby, another animal) is refused with a hint. False for anything else, which opens the screen.
	 */
	boolean use(Player player, InteractionHand hand, ItemStack stack) {
		boolean client = level == null || level.isClientSide;
		if (isParentLike(stack)) {
			String refusal = refusal(stack);
			int slot = freeParentSlot();
			if (refusal == null && !client && slot < 0)
				refusal = "refuse_full";
			if (refusal != null) {
				if (!client)
					player.displayClientMessage(lang().translate("gui.villager_breeder." + refusal).component(), true);
				return true;
			}
			if (!client) {
				var sound = stack.getItem() instanceof VillagerItem ? SoundEvents.VILLAGER_YES : SoundEvents.BOTTLE_EMPTY;
				parentHandler.setStackInSlot(slot, stack.split(1));
				level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.6f, 1);
			}
			return true;
		}
		if (BreederFood.isFood(stack)) {
			if (!client) {
				ItemStack left = ItemHandlerHelper.insertItemStacked(food, stack.copy(), false);
				if (!player.getAbilities().instabuild)
					stack.setCount(left.getCount());
			}
			return true;
		}
		return false;
	}

	// ---------------------------------------------------------------- running

	/** Vanilla villager hours by the day clock (a derived dimension reads the Overworld's). */
	public static boolean isAwakeTime(Level level) {
		long time = level.getDayTime() % 24000;
		return time >= WAKE_TIME && time < SLEEP_TIME;
	}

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
		followTheClock();
		if (hasTwoParents()) {
			boolean counting = false;
			for (int i = 0; i < PARENT_SLOTS; i++)
				if (wait[i] > 0) {
					wait[i]--;
					counting = true;
				}
			// marks the chunk to be saved without poking comparators every tick
			if (counting && level.getGameTime() % SAVE_INTERVAL == 0)
				level.blockEntityChanged(worldPosition);
		}
		breed();
		mutter();
		if (syncQueued && level.getGameTime() % SYNC_INTERVAL == 0) {
			syncQueued = false;
			sendData();
		}
	}

	/** To bed at dusk, up at dawn; loaded in the middle of either, they're simply already that way. */
	private void followTheClock() {
		boolean awake = isAwakeTime(level);
		boolean first = !started;
		started = true;
		if (asleep != awake)
			return;
		asleep = !awake;
		if (asleep)
			courtTicks = -1;
		sleepChangedAt = first ? Long.MIN_VALUE / 2 : level.getGameTime();
		setChanged();
		sendData();
	}

	/** Everything for a birth but the turning shaft (which only pauses a courtship). */
	private boolean readyToBreed() {
		return hasTwoParents() && waitLeft() == 0 && !asleep && foodPoints() >= foodPerBaby() && hasRoom();
	}

	private void breed() {
		if (courtTicks < 0) {
			if (readyToBreed() && isRunning()) {
				courtTicks = 0;
				setChanged();
				sendData();
			}
			return;
		}
		if (!readyToBreed()) {
			// Called off, nothing spent: they went to bed (D47), a parent was taken out, the food or room went
			courtTicks = -1;
			setChanged();
			sendData();
			return;
		}
		// The shaft stopped: they wait where they are
		if (!isRunning())
			return;
		if (++courtTicks >= COURTSHIP)
			birth();
	}

	private void birth() {
		courtTicks = -1;
		eatForBaby();
		VillagerData look = lookOf(parents[level.random.nextInt(PARENT_SLOTS)]);
		ItemStack baby = VillagerItem.of(ModItems.BABY_VILLAGER.get(), look.getType());
		ItemHandlerHelper.insertItem(output, baby.copy(), false);
		for (int i = 0; i < PARENT_SLOTS; i++)
			wait[i] = BREEDING_WAIT;
		birthAt = level.getGameTime();
		level.playSound(null, worldPosition, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, CHEER_VOLUME,
			0.95f + 0.1f * level.random.nextFloat());
		particles(ParticleTypes.HAPPY_VILLAGER, 4, 8, 4.5, 2.75, 0.2);
		ModAdvancements.awardNearby(level, worldPosition, ModAdvancements.VILLAGER_BREEDER_BABY, baby, 1);
		setChanged();
		sendData();
	}

	/** Particles at a point in the room (model pixels, window to the north), turned with the block. */
	private void particles(ParticleOptions particle, int count, double x, double y, double z, double spread) {
		if (!(level instanceof ServerLevel server))
			return;
		Vec3 at = roomPoint(x, y, z);
		server.sendParticles(particle, at.x, at.y, at.z, count, spread, spread * 0.5, spread, 0);
	}

	/** A point in the room in world space: model pixels with the window to the north, turned to the block's facing. */
	private Vec3 roomPoint(double x, double y, double z) {
		Direction front = getBlockState().hasProperty(VillagerBreederBlock.FACING)
			? getBlockState().getValue(VillagerBreederBlock.FACING) : Direction.NORTH;
		double dx = x / 16 - 0.5, dz = z / 16 - 0.5;
		// the model faces north; turn it as the blockstates do (y 90 per step clockwise)
		double rx = dx, rz = dz;
		switch (front) {
			case EAST -> { rx = -dz; rz = dx; }
			case SOUTH -> { rx = -dx; rz = -dz; }
			case WEST -> { rx = dz; rz = -dx; }
			default -> {}
		}
		return new Vec3(worldPosition.getX() + 0.5 + rx, worldPosition.getY() + y / 16, worldPosition.getZ() + 0.5 + rz);
	}

	/** Shared quiet: the last mutter near each place, so a row of Breeders never talks over itself. */
	private static final Map<ResourceKey<Level>, List<long[]>> RECENT_MUTTERS = new HashMap<>();

	/** Now and then, while they're awake, one of them mutters (vanilla's villager ambient sound, quietly; D48). */
	private void mutter() {
		if (asleep || parentCount() == 0 || --mutterIn > 0)
			return;
		mutterIn = 200 + level.random.nextInt(400);
		List<long[]> recent = RECENT_MUTTERS.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
		long now = level.getGameTime();
		recent.removeIf(e -> now - e[1] > 200 || now < e[1]);
		for (long[] e : recent)
			if (BlockPos.of(e[0]).distSqr(worldPosition) <= 64)
				return;
		recent.add(new long[] {worldPosition.asLong(), now});
		level.playSound(null, worldPosition, SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, MUTTER_VOLUME,
			0.9f + 0.2f * level.random.nextFloat());
	}

	/** Turning and not overstressed. */
	public boolean isRunning() {
		return getSpeed() != 0 && !isOverStressed();
	}

	/** Stress is wanted with both parents, food for a baby and room for it, awake or asleep (D23, D37). */
	public boolean wantsStress() {
		return hasTwoParents() && foodPoints() >= foodPerBaby() && hasRoom();
	}

	@Override
	public float calculateStressApplied() {
		float impact = wantedImpact();
		lastStressApplied = impact;
		return impact;
	}

	private float wantedImpact() {
		return FixedStress.impact(this, CMConfig.Server.get(CMConfig.SERVER.breederStress), !wantsStress());
	}

	@Override
	public void onSpeedChanged(float previousSpeed) {
		super.onSpeedChanged(previousSpeed);
		if (level != null && !level.isClientSide && FixedStress.keep(this, wantedImpact()))
			sendData();
	}

	// ---------------------------------------------------------------- the window (client)

	private void clientTick() {
		// Count down with the server between its syncs, so the screen's gauge and the goggles' clock run smoothly
		if (hasTwoParents())
			for (int i = 0; i < PARENT_SLOTS; i++)
				wait[i] = Math.max(0, wait[i] - 1);
		if (courtTicks >= 0 && isRunning())
			courtTicks = Math.min(courtTicks + 1, COURTSHIP - 1);
		if (stage == null)
			stage = new BreederStage();
		stage.tick(this, level);
	}

	/** Client: the parents in the window, or null before its first tick. */
	@Nullable
	public BreederStage getStage() {
		return stage;
	}

	public boolean isAsleep() {
		return asleep;
	}

	public long sleepChangedAt() {
		return sleepChangedAt;
	}

	public long birthAt() {
		return birthAt;
	}

	public int courtTicks() {
		return courtTicks;
	}

	// ---------------------------------------------------------------- the screen and readouts

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new VillagerBreederMenu(containerId, inventory, this);
	}

	/** The screen finds this block by its position, sent with every opening. */
	@Override
	public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
		buffer.writeBlockPos(worldPosition);
	}

	public IItemHandlerModifiable getParents() {
		return parentHandler;
	}

	public IItemHandlerModifiable getFood() {
		return food;
	}

	public IItemHandlerModifiable getOutput() {
		return output;
	}

	public IItemHandler getAutomationHandler() {
		return automation;
	}

	public boolean hasRoom() {
		for (int i = 0; i < output.getSlots(); i++)
			if (output.getStackInSlot(i).isEmpty())
				return true;
		return false;
	}

	public int babiesWaiting() {
		int babies = 0;
		for (int i = 0; i < output.getSlots(); i++)
			if (!output.getStackInSlot(i).isEmpty())
				babies++;
		return babies;
	}

	/** Whether everything for a birth is there (the status reads Ready). */
	public boolean isReady() {
		return hasTwoParents() && isRunning() && !asleep && waitLeft() == 0 && foodPoints() >= foodPerBaby() && hasRoom();
	}

	/** What it's waiting for, or Ready (D33). */
	public Component getStatus() {
		if (!hasTwoParents())
			return lang().translate("gui.villager_breeder.needs_parents").component();
		if (!isRunning())
			return lang().translate("gui.villager_breeder.needs_rotation").component();
		if (asleep)
			return lang().translate("gui.villager_breeder.asleep").component();
		int left = waitLeft();
		if (left > 0)
			return lang().translate("gui.villager_breeder.cooldown", clock(left)).component();
		if (foodPoints() < foodPerBaby())
			return lang().translate("gui.villager_breeder.needs_food").component();
		if (!hasRoom())
			return lang().translate("gui.villager_breeder.output_full").component();
		return lang().translate("gui.villager_breeder.ready").component();
	}

	/** "Farmer + Librarian", "Farmer", or "No parents". */
	public Component getParentsLine() {
		List<Component> names = new ArrayList<>();
		for (int i = 0; i < PARENT_SLOTS; i++) {
			VillagerData look = parentLook(i);
			if (look != null)
				names.add(jobName(look));
		}
		if (names.isEmpty())
			return lang().translate("gui.villager_breeder.no_parents").component();
		return names.size() == 1 ? names.get(0) : lang().translate("gui.villager_breeder.parents", names.get(0), names.get(1)).component();
	}

	/** A villager's job as vanilla names it ("Farmer", "Nitwit"; "Villager" with none). */
	public static Component jobName(VillagerData look) {
		ResourceKey<?> key = BuiltInRegistries.VILLAGER_PROFESSION.getResourceKey(look.getProfession()).orElse(null);
		String path = key == null ? "none" : key.location().getPath();
		return Component.translatable(EntityType.VILLAGER.getDescriptionId() + "." + path);
	}

	/** "Babies: 2 / 6" */
	public Component getBabiesLine() {
		return lang().translate("gui.villager_breeder.babies", babiesWaiting(), OUTPUT_SLOTS).component();
	}

	public static String clock(int ticks) {
		int seconds = (ticks + 19) / 20;
		return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		lang().translate("gui.goggles.villager_breeder").forGoggles(tooltip);
		lang().add(getParentsLine().copy()).style(parentCount() > 0 ? ChatFormatting.GOLD : ChatFormatting.RED).forGoggles(tooltip, 1);
		lang().add(getStatus().copy()).style(isReady() ? ChatFormatting.AQUA : ChatFormatting.RED).forGoggles(tooltip, 1);
		int left = waitLeft();
		if (left > 0 && (asleep || !isRunning()))
			lang().translate("gui.villager_breeder.cooldown", clock(left)).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		lang().translate("gui.villager_breeder.food_points", foodPoints()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		lang().add(getBabiesLine().copy()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	private static LangBuilder lang() {
		return new LangBuilder(ComedyMonkeysCreateAddons.MOD_ID);
	}

	int getComparatorOutput() {
		int babies = babiesWaiting();
		return babies == 0 ? 0 : Mth.clamp(Math.round(15f * babies / OUTPUT_SLOTS), 1, 15);
	}

	// ---------------------------------------------------------------- dropping

	/** Broken: both parents (with their waits), the food and the babies (D35). */
	void dropContents() {
		if (level == null || level.isClientSide)
			return;
		List<ItemStack> all = new ArrayList<>();
		for (int i = 0; i < PARENT_SLOTS; i++) {
			if (!parents[i].isEmpty())
				stampWait(parents[i], wait[i]);
			all.add(parents[i]);
		}
		for (int i = 0; i < food.getSlots(); i++)
			all.add(food.getStackInSlot(i));
		for (int i = 0; i < output.getSlots(); i++)
			all.add(output.getStackInSlot(i));
		for (ItemStack stack : all)
			if (!stack.isEmpty())
				Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
		clearContent();
	}

	private void onInventoryChanged() {
		setChanged();
		syncQueued = true;
	}

	/** Called by block movers once they've copied this block entity elsewhere, so nothing is dropped twice. */
	@Override
	public void clearContent() {
		for (int i = 0; i < PARENT_SLOTS; i++) {
			parents[i] = ItemStack.EMPTY;
			wait[i] = 0;
			views[i] = null;
		}
		for (int i = 0; i < food.getSlots(); i++)
			food.setStackInSlot(i, ItemStack.EMPTY);
		for (int i = 0; i < output.getSlots(); i++)
			output.setStackInSlot(i, ItemStack.EMPTY);
		foodCredit = 0;
		courtTicks = -1;
	}

	// ---------------------------------------------------------------- Ponder and tests

	/** Ponder only: these parents (bottles or Villager items; empty for none), as if put in. */
	public void setPonderParents(ItemStack a, ItemStack b) {
		ItemStack[] given = {a, b};
		for (int i = 0; i < PARENT_SLOTS; i++) {
			parents[i] = given[i].copyWithCount(given[i].isEmpty() ? 0 : 1);
			views[i] = parents[i].isEmpty() ? null : lookOf(parents[i]);
			wait[i] = 0;
		}
	}

	/** Ponder only: what's in the food slots. */
	public void setPonderFood(ItemStack stack) {
		food.setStackInSlot(0, stack.copy());
		food.setStackInSlot(1, ItemStack.EMPTY);
	}

	/** Ponder only: the parents start courting. */
	public void setPonderCourting() {
		courtTicks = 0;
	}

	/** Ponder only: a baby of this type is born now. */
	public void setPonderBirth(VillagerType type) {
		courtTicks = -1;
		birthAt = level == null ? 0 : level.getGameTime();
		ItemHandlerHelper.insertItem(output, VillagerItem.of(ModItems.BABY_VILLAGER.get(), type), false);
	}

	/** Ponder only: they go to bed (or get up) now. */
	public void setPonderAsleep(boolean asleep) {
		this.asleep = asleep;
		courtTicks = -1;
		sleepChangedAt = level == null ? 0 : level.getGameTime();
	}

	/** Ponder only: the output emptied (a chute took the babies). */
	public void setPonderOutputTaken() {
		for (int i = 0; i < output.getSlots(); i++)
			output.setStackInSlot(i, ItemStack.EMPTY);
	}

	/** Game tests: the parents' waits as they stand. */
	public int[] getWaits() {
		return wait.clone();
	}

	/** Game tests: start the parents' waits over at this many ticks. */
	public void setWaits(int ticks) {
		for (int i = 0; i < PARENT_SLOTS; i++)
			wait[i] = ticks;
	}

	// ---------------------------------------------------------------- persistence

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		for (int i = 0; i < PARENT_SLOTS; i++) {
			if (clientPacket) {
				// clients only see what the parents look like, never their whole villager (trades, gossip...)
				VillagerData look = parentLook(i);
				if (look != null) {
					int slot = i;
					VillagerData.CODEC.encodeStart(NbtOps.INSTANCE, look).ifSuccess(encoded -> tag.put("Look" + slot, encoded));
				}
			} else if (!parents[i].isEmpty()) {
				tag.put("Parent" + i, parents[i].save(registries));
			}
		}
		tag.putIntArray("Wait", wait);
		tag.put("Food", food.serializeNBT(registries));
		tag.put("Output", output.serializeNBT(registries));
		tag.putInt("FoodCredit", foodCredit);
		tag.putInt("Court", courtTicks);
		tag.putBoolean("Asleep", asleep);
		if (clientPacket) {
			tag.putLong("SleepChangedAt", sleepChangedAt);
			tag.putLong("BirthAt", birthAt);
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		for (int i = 0; i < PARENT_SLOTS; i++) {
			if (clientPacket)
				views[i] = tag.contains("Look" + i)
					? VillagerData.CODEC.parse(NbtOps.INSTANCE, tag.get("Look" + i)).result().orElse(null) : null;
			else
				parents[i] = ItemStack.parseOptional(registries, tag.getCompound("Parent" + i));
		}
		int[] saved = tag.getIntArray("Wait");
		for (int i = 0; i < PARENT_SLOTS; i++)
			wait[i] = i < saved.length ? Math.max(0, saved[i]) : 0;
		food.deserializeNBT(registries, tag.getCompound("Food"));
		output.deserializeNBT(registries, tag.getCompound("Output"));
		foodCredit = Math.max(0, tag.getInt("FoodCredit"));
		courtTicks = tag.contains("Court") ? tag.getInt("Court") : -1;
		asleep = tag.getBoolean("Asleep");
		if (clientPacket) {
			sleepChangedAt = tag.getLong("SleepChangedAt");
			birthAt = tag.getLong("BirthAt");
		}
	}

	// ---------------------------------------------------------------- handlers

	/**
	 * The two parent slots. A parent going in brings its breeding wait; one coming out (taken in the screen, swapped,
	 * broken out) takes what's left of it, written into its bottle or item first, so the stack in hand has it.
	 */
	private class ParentHandler implements IItemHandlerModifiable {
		@Override
		public int getSlots() {
			return PARENT_SLOTS;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return parents[slot];
		}

		@Override
		public void setStackInSlot(int slot, ItemStack stack) {
			ItemStack old = parents[slot];
			if (old == stack)
				return;
			if (!old.isEmpty() && !client())
				stampWait(old, wait[slot]);
			parents[slot] = stack;
			parentChanged(slot);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (stack.isEmpty() || !parents[slot].isEmpty() || !isItemValid(slot, stack))
				return stack;
			if (!simulate)
				setStackInSlot(slot, stack.copyWithCount(1));
			return stack.copyWithCount(stack.getCount() - 1);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			ItemStack held = parents[slot];
			if (amount <= 0 || held.isEmpty())
				return ItemStack.EMPTY;
			if (simulate) {
				ItemStack copy = held.copy();
				stampWait(copy, wait[slot]);
				return copy;
			}
			if (!client())
				stampWait(held, wait[slot]);
			parents[slot] = ItemStack.EMPTY;
			parentChanged(slot);
			return held;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return canBeParent(stack);
		}
	}

	/**
	 * Automation, on every face but the back: parents and food in, babies out (D43). Parents never come out this way, so
	 * a hopper can't empty the Breeder.
	 */
	private class AutomationHandler implements IItemHandler {
		private static final int FIRST_FOOD = PARENT_SLOTS, FIRST_OUTPUT = PARENT_SLOTS + FOOD_SLOTS;

		@Override
		public int getSlots() {
			return FIRST_OUTPUT + OUTPUT_SLOTS;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			if (slot < FIRST_FOOD)
				return parents[slot];
			return slot < FIRST_OUTPUT ? food.getStackInSlot(slot - FIRST_FOOD) : output.getStackInSlot(slot - FIRST_OUTPUT);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (slot < FIRST_FOOD)
				return parentHandler.insertItem(slot, stack, simulate);
			return slot < FIRST_OUTPUT ? food.insertItem(slot - FIRST_FOOD, stack, simulate) : stack;
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return slot < FIRST_OUTPUT ? ItemStack.EMPTY : output.extractItem(slot - FIRST_OUTPUT, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return slot < FIRST_FOOD || slot >= FIRST_OUTPUT ? 1 : 64;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			if (slot < FIRST_FOOD)
				return canBeParent(stack);
			return slot < FIRST_OUTPUT && BreederFood.isFood(stack);
		}
	}
}
