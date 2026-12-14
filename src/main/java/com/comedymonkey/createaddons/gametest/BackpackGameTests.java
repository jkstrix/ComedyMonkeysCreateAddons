package com.comedymonkey.createaddons.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.backpack.BackpackBlockEntity;
import com.comedymonkey.createaddons.content.backpack.BackpackDeposit;
import com.comedymonkey.createaddons.content.backpack.BackpackFeeding;
import com.comedymonkey.createaddons.content.backpack.BackpackKeys;
import com.comedymonkey.createaddons.content.backpack.BackpackMagnet;
import com.comedymonkey.createaddons.content.backpack.BackpackRefill;
import com.comedymonkey.createaddons.content.backpack.BackpackTools;
import com.comedymonkey.createaddons.content.backpack.BackpackData;
import com.comedymonkey.createaddons.content.backpack.BackpackMenu;
import com.comedymonkey.createaddons.content.backpack.BackpackOpening;
import com.comedymonkey.createaddons.content.backpack.BackpackSource;
import com.comedymonkey.createaddons.content.backpack.BackpackStorage;
import com.comedymonkey.createaddons.content.backpack.BackpackTier;
import com.comedymonkey.createaddons.content.backpack.Backpacks;
import com.comedymonkey.createaddons.content.backpack.UpgradeKind;
import com.comedymonkey.createaddons.registry.ModDataComponents;
import com.comedymonkey.createaddons.registry.ModItems;
import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Backpack (design/specs/backpack.md): the storage's rules, the upgrade column's, the dupe guard, the locked slot,
 * picking a placed pack up, recipes that carry a pack's contents, and what each upgrade does. Built on the empty Trade Bot course.
 * Run them headless with {@code ./gradlew runGameTestServer}, or one in game with {@code /test run comedymonkeysaddons:<name>}.
 */
@GameTestHolder(ComedyMonkeysCreateAddons.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BackpackGameTests {
	private static final String COURSE = "trade_bot_course";
	private static final BlockPos AT = new BlockPos(4, 1, 4);

	private BackpackGameTests() {}

	public static void register(RegisterGameTestsEvent event) {
		event.register(BackpackGameTests.class);
	}

	/** No backpacks inside backpacks, at any depth (D47, D79); a shulker box without one is fine (D78). */
	@GameTest(template = COURSE)
	public static void backpackRefusesBackpacksAtAnyDepth(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		ItemStack shulkerWithPack = new ItemStack(Items.SHULKER_BOX);
		shulkerWithPack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(ModItems.BACKPACK.get()))));
		ItemStack shulkerWithStone = new ItemStack(Items.SHULKER_BOX);
		shulkerWithStone.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.STONE))));
		if (data.canPlaceItem(0, new ItemStack(ModItems.COPPER_BACKPACK.get())))
			helper.fail("a backpack went into a backpack");
		if (data.canPlaceItem(0, shulkerWithPack))
			helper.fail("a shulker box holding a backpack went into a backpack");
		if (!data.canPlaceItem(0, shulkerWithStone))
			helper.fail("a shulker box of stone was refused");
		helper.succeed();
	}

	/** Stack Upgrade II: stackable items ×4, tools stay at 1 (D30, D47); switched off, back to 64. */
	@GameTest(template = COURSE)
	public static void backpackStackUpgradeGrowsStackableItemsOnly(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, new ItemStack(ModItems.BACKPACK_UPGRADES.get(UpgradeKind.STACK_2).get()));
		if (data.getMaxStackSize(new ItemStack(Items.COBBLESTONE)) != 256)
			helper.fail("cobblestone stacks to " + data.getMaxStackSize(new ItemStack(Items.COBBLESTONE)) + ", not 256");
		if (data.getMaxStackSize(new ItemStack(Items.IRON_SWORD)) != 1)
			helper.fail("a sword stacks to " + data.getMaxStackSize(new ItemStack(Items.IRON_SWORD)));
		data.setDisabledMask(1);
		if (data.getMaxStackSize(new ItemStack(Items.COBBLESTONE)) != 64)
			helper.fail("a switched-off Stack Upgrade still grows stacks");
		helper.succeed();
	}

	/**
	 * With stacks over 64 in it, the Stack Upgrade can't be taken out or switched off (D30), and the column takes one of
	 * each kind (D36) and the Lava Tank only from Copper (D27).
	 */
	@GameTest(template = COURSE)
	public static void backpackColumnKeepsStacksSafeAndKindsSingle(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, new ItemStack(ModItems.BACKPACK_UPGRADES.get(UpgradeKind.STACK_1).get()));
		data.setItem(0, new ItemStack(Items.COBBLESTONE, 100));
		FakePlayer player = player(helper, "packer");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackMenu menu = new BackpackMenu(1, player.getInventory(), data, BackpackSource.placed(helper.absolutePos(AT)), null);
			Slot stackSlot = upgradeSlot(menu, 0), other = upgradeSlot(menu, 1);
			if (stackSlot.mayPickup(player))
				helper.fail("the Stack Upgrade could be taken out with 100 cobblestone in a slot");
			if (menu.clickMenuButton(player, 0))
				helper.fail("the Stack Upgrade could be switched off with 100 cobblestone in a slot");
			if (other.mayPlace(new ItemStack(ModItems.BACKPACK_UPGRADES.get(UpgradeKind.STACK_2).get())))
				helper.fail("a second Stack Upgrade fitted");
			if (other.mayPlace(new ItemStack(ModItems.BACKPACK_UPGRADES.get(UpgradeKind.LAVA_TANK).get())))
				helper.fail("a Lava Tank fitted a plain backpack");
			if (!other.mayPlace(new ItemStack(ModItems.BACKPACK_UPGRADES.get(UpgradeKind.MAGNET).get())))
				helper.fail("a Magnet was refused");
			data.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
			if (!menu.clickMenuButton(player, 0) || data.enabled(0))
				helper.fail("the Stack Upgrade wouldn't switch off once the stacks fit");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** A copy of a pack (same id) opens empty: it gets an id of its own (Balance: dupe guard). */
	@GameTest(template = COURSE)
	public static void backpackCopyGetsItsOwnId(GameTestHelper helper) {
		ItemStack original = new ItemStack(ModItems.BACKPACK.get());
		UUID id = Backpacks.ensureId(original);
		ItemStack copy = original.copy();
		FakePlayer player = player(helper, "duper");
		player.getInventory().setItem(0, original);
		player.getInventory().setItem(1, copy);
		BackpackOpening.guard(helper.getLevel().getServer(), copy, List.of(player));
		if (id.equals(Backpacks.id(copy)))
			helper.fail("a copy in the same inventory kept the original's id");
		if (!id.equals(Backpacks.id(original)))
			helper.fail("the original lost its id");
		// a pack set down holds its id too
		BackpackBlockEntity pack = place(helper, BackpackTier.PLAIN, id);
		ItemStack second = new ItemStack(ModItems.BACKPACK.get());
		second.set(ModDataComponents.BACKPACK_ID.get(), id);
		BackpackOpening.guard(helper.getLevel().getServer(), second, List.of());
		if (id.equals(Backpacks.id(second)))
			helper.fail("an item copy of a placed pack kept its id");
		if (!id.equals(pack.id()))
			helper.fail("the placed pack lost its id");
		helper.succeed();
	}

	/** The open pack's own slot is locked: no taking it, no number-key swap (it would close on itself). */
	@GameTest(template = COURSE)
	public static void backpackLocksItsOwnSlotWhileOpen(GameTestHelper helper) {
		FakePlayer player = player(helper, "carrier");
		ItemStack pack = new ItemStack(ModItems.BACKPACK.get());
		player.getInventory().selected = 2;
		player.getInventory().setItem(2, pack);
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackData data = Backpacks.data(helper.getLevel().getServer(), pack);
			BackpackMenu menu = new BackpackMenu(1, player.getInventory(), data, BackpackSource.inventory(2), null);
			player.containerMenu = menu;
			Slot locked = null;
			for (Slot slot : menu.slots)
				if (slot.container == player.getInventory() && slot.getContainerSlot() == 2)
					locked = slot;
			if (!(locked instanceof BackpackMenu.LockedSlot) || locked.mayPickup(player))
				helper.fail("the open pack's slot isn't locked");
			menu.clicked(0, 2, ClickType.SWAP, player);
			if (player.getInventory().getItem(2) != pack)
				helper.fail("a number-key swap moved the open pack");
			if (!menu.stillValid(player))
				helper.fail("the screen thinks its pack is gone");
			player.getInventory().setItem(2, ItemStack.EMPTY);
			if (menu.stillValid(player))
				helper.fail("the screen stays open with its pack gone");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Sneak-pick-up (D43): the block goes, the pack (same id, same dye) goes on the back or into the inventory. */
	@GameTest(template = COURSE)
	public static void backpackPickUpKeepsIdAndDye(GameTestHelper helper) {
		UUID id = UUID.randomUUID();
		BackpackBlockEntity pack = place(helper, BackpackTier.COPPER, id);
		ItemStack dyed = new ItemStack(ModItems.COPPER_BACKPACK.get());
		dyed.set(ModDataComponents.BACKPACK_ID.get(), id);
		dyed.set(ModDataComponents.BACKPACK_DYE.get(), DyeColor.BLUE);
		pack.applyComponentsFromItemStack(dyed);
		pack.data().setItem(0, new ItemStack(Items.DIAMOND, 7));
		FakePlayer player = player(helper, "hiker");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackOpening.pickUp(player, pack);
			if (!helper.getLevel().getBlockState(helper.absolutePos(AT)).isAir())
				helper.fail("the placed pack is still there");
			ItemStack got = Backpacks.worn(player);
			if (got.isEmpty())
				for (ItemStack stack : player.getInventory().items)
					if (Backpacks.isBackpack(stack))
						got = stack;
			if (!got.is(ModItems.COPPER_BACKPACK.get()) || !id.equals(Backpacks.id(got)) || Backpacks.dye(got) != DyeColor.BLUE)
				helper.fail("picked up " + got + " with id " + Backpacks.id(got) + " and dye " + Backpacks.dye(got));
			BackpackData data = BackpackStorage.get(helper.getLevel().getServer()).find(id);
			if (data == null || data.getItem(0).getCount() != 7)
				helper.fail("the contents didn't stay with the id");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Breaking a placed pack drops it with its id and dye (loot table copies them). */
	@GameTest(template = COURSE)
	public static void backpackBreakingDropsItWithItsId(GameTestHelper helper) {
		UUID id = UUID.randomUUID();
		BackpackBlockEntity pack = place(helper, BackpackTier.BRASS, id);
		ItemStack dyed = new ItemStack(ModItems.BRASS_BACKPACK.get());
		dyed.set(ModDataComponents.BACKPACK_ID.get(), id);
		dyed.set(ModDataComponents.BACKPACK_DYE.get(), DyeColor.RED);
		pack.applyComponentsFromItemStack(dyed);
		List<ItemStack> drops = Block.getDrops(pack.getBlockState(), helper.getLevel(), helper.absolutePos(AT), pack);
		if (drops.size() != 1 || !drops.get(0).is(ModItems.BRASS_BACKPACK.get()) || !id.equals(Backpacks.id(drops.get(0)))
			|| Backpacks.dye(drops.get(0)) != DyeColor.RED)
			helper.fail("breaking dropped " + drops);
		helper.succeed();
	}

	/** Wrapping in ingots (D15) and dyeing (D48) keep the pack's id, so its contents and upgrades. */
	@GameTest(template = COURSE)
	public static void backpackRecipesKeepTheId(GameTestHelper helper) {
		ItemStack plain = new ItemStack(ModItems.BACKPACK.get());
		UUID id = Backpacks.ensureId(plain);
		plain.set(ModDataComponents.BACKPACK_DYE.get(), DyeColor.GREEN);
		List<ItemStack> cells = new ArrayList<>();
		for (int i = 0; i < 9; i++)
			cells.add(i == 4 ? plain : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "andesite_alloy"))));
		ItemStack andesite = craft(helper, "backpack/andesite_backpack", CraftingInput.of(3, 3, cells));
		if (!andesite.is(ModItems.ANDESITE_BACKPACK.get()) || !id.equals(Backpacks.id(andesite)) || Backpacks.dye(andesite) != DyeColor.GREEN)
			helper.fail("the tier step made " + andesite + " with id " + Backpacks.id(andesite));
		ItemStack dyed = craft(helper, "backpack/dye/orange", CraftingInput.of(2, 1, List.of(andesite, new ItemStack(Items.ORANGE_DYE))));
		if (!dyed.is(ModItems.ANDESITE_BACKPACK.get()) || !id.equals(Backpacks.id(dyed)) || Backpacks.dye(dyed) != DyeColor.ORANGE)
			helper.fail("dyeing made " + dyed + " with id " + Backpacks.id(dyed) + " and dye " + Backpacks.dye(dyed));
		helper.succeed();
	}

	// ---------------------------------------------------------------- upgrades

	/**
	 * The Magnet leaves Create's items alone (D38): fresh from a funnel or chute, marked "don't move", or being washed
	 * by a fan; and a player's own drop waits two seconds (D25). A placed pack's Magnet pulls the rest in (D54).
	 */
	@GameTest(template = COURSE)
	public static void backpackMagnetLeavesCreateItemsAlone(GameTestHelper helper) {
		FakePlayer player = player(helper, "magnet");
		ItemEntity settled = dropped(helper, new ItemStack(Items.IRON_INGOT, 3), 100);
		ItemEntity fresh = dropped(helper, new ItemStack(Items.GOLD_INGOT), 5);
		ItemEntity pinned = dropped(helper, new ItemStack(Items.COPPER_INGOT), 100);
		pinned.getPersistentData().putBoolean("PreventRemoteMovement", true);
		ItemEntity washing = dropped(helper, new ItemStack(Items.GRAVEL), 100);
		CompoundTag create = new CompoundTag();
		create.put("Processing", new CompoundTag());
		washing.getPersistentData().put("CreateData", create);
		ItemEntity own = dropped(helper, new ItemStack(Items.DIAMOND), 30);
		own.setThrower(player);
		if (!BackpackMagnet.pullable(settled, player))
			helper.fail("a settled item wasn't pullable");
		if (BackpackMagnet.pullable(fresh, player))
			helper.fail("an item a funnel just put out was pulled");
		if (BackpackMagnet.pullable(pinned, player))
			helper.fail("an item marked PreventRemoteMovement was pulled");
		if (BackpackMagnet.pullable(washing, player))
			helper.fail("an item an Encased Fan is processing was pulled");
		if (BackpackMagnet.pullable(own, player))
			helper.fail("the player's own drop came straight back");
		if (!BackpackMagnet.pullable(own, null))
			helper.fail("a placed pack wouldn't pull someone's drop");
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.MAGNET));
		BackpackMagnet.pull(helper.getLevel(), helper.absolutePos(AT), data);
		if (data.count(new ItemStack(Items.IRON_INGOT)) != 3 || settled.isAlive())
			helper.fail("the placed Magnet didn't take the settled iron");
		if (!washing.isAlive() || !pinned.isAlive() || !fresh.isAlive())
			helper.fail("the placed Magnet took an item it should have left");
		for (ItemEntity item : List.of(fresh, pinned, washing, own))
			item.discard();
		helper.succeed();
	}

	/**
	 * Feeding (D67, D91): without a filter, the first safe food whose hunger fits the bar (no waste, nothing harmful);
	 * below three hearts, the best healing food; with a filter, the filter decides.
	 */
	@GameTest(template = COURSE)
	public static void backpackFeedingEatsSafeFoodWithoutWaste(GameTestHelper helper) {
		FakePlayer player = player(helper, "hungry");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackData data = fresh(helper, BackpackTier.PLAIN);
			data.setUpgrade(0, upgrade(UpgradeKind.FEEDING));
			data.setItem(0, new ItemStack(Items.ROTTEN_FLESH, 4));
			data.setItem(1, new ItemStack(Items.COOKED_BEEF, 4));
			data.setItem(2, new ItemStack(Items.BREAD, 4));
			data.setItem(3, new ItemStack(Items.GOLDEN_APPLE, 1));
			data.setItem(4, new ItemStack(Items.CHORUS_FRUIT, 4));
			player.getFoodData().setFoodLevel(14);
			if (!BackpackFeeding.feed(player, List.of(data)))
				helper.fail("didn't eat with room for bread");
			if (data.getItem(2).getCount() != 3 || data.getItem(1).getCount() != 4 || data.getItem(0).getCount() != 4)
				helper.fail("ate the wrong food: " + data.getItem(0) + ", " + data.getItem(1) + ", " + data.getItem(2));
			// the blacklist on its own: chorus fruit fits the room and has no harmful effect, but teleports
			player.getFoodData().setFoodLevel(16);
			data.setItem(2, ItemStack.EMPTY);
			data.setItem(3, ItemStack.EMPTY);
			if (BackpackFeeding.feed(player, List.of(data)))
				helper.fail("ate blacklisted food: " + data.getItem(4));
			data.setItem(2, new ItemStack(Items.BREAD, 3));
			data.setItem(3, new ItemStack(Items.GOLDEN_APPLE, 1));
			player.getFoodData().setFoodLevel(19);
			if (player.getFoodData().getFoodLevel() != 19)
				helper.fail("food level " + player.getFoodData().getFoodLevel() + " after bread from 14");
			if (BackpackFeeding.feed(player, List.of(data)))
				helper.fail("ate with only one point of room (waste)");
			player.setHealth(4);
			if (!BackpackFeeding.feed(player, List.of(data)) || !data.getItem(3).isEmpty())
				helper.fail("below three hearts it didn't eat the golden apple");
			player.setHealth(20);
			player.getFoodData().setFoodLevel(14);
			data.filters().set(BackpackData.filterIndex(UpgradeKind.FEEDING), new ItemStack(Items.ROTTEN_FLESH));
			if (!BackpackFeeding.feed(player, List.of(data)) || data.getItem(0).getCount() != 3 || data.getItem(2).getCount() != 3)
				helper.fail("with a rotten flesh filter it didn't eat the rotten flesh");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/**
	 * Compacting (D59, D88): only squeezes that craft straight back (nuggets to ingots to a block), never one-way ones
	 * (sand to sandstone); a filter narrows it.
	 */
	@GameTest(template = COURSE)
	public static void backpackCompactingSqueezesOnlyReversibleRecipes(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.COMPACTING));
		data.setItem(0, new ItemStack(Items.IRON_INGOT, 8));
		ItemStack left = data.receive(helper.getLevel(), new ItemStack(Items.IRON_NUGGET, 9));
		if (!left.isEmpty())
			helper.fail("nuggets were refused: " + left);
		if (count(data.items(), Items.IRON_NUGGET) != 0 || count(data.items(), Items.IRON_INGOT) != 0
			|| count(data.items(), Items.IRON_BLOCK) != 1)
			helper.fail("9 nuggets onto 8 ingots made " + data.items());
		data.receive(helper.getLevel(), new ItemStack(Items.SAND, 4));
		if (count(data.items(), Items.SAND) != 4 || count(data.items(), Items.SANDSTONE) != 0)
			helper.fail("sand was squeezed into sandstone, which doesn't craft back");
		data.filters().set(BackpackData.filterIndex(UpgradeKind.COMPACTING), new ItemStack(Items.GOLD_NUGGET));
		data.receive(helper.getLevel(), new ItemStack(Items.IRON_NUGGET, 9));
		if (count(data.items(), Items.IRON_NUGGET) != 9)
			helper.fail("a gold nugget filter still compacted iron nuggets");
		helper.succeed();
	}

	/** Void (D57): an empty filter voids nothing; with one, only what passes is destroyed. */
	@GameTest(template = COURSE)
	public static void backpackVoidDestroysOnlyWhatItsFilterPasses(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.VOID));
		data.receive(helper.getLevel(), new ItemStack(Items.COBBLESTONE, 5));
		if (data.count(new ItemStack(Items.COBBLESTONE)) != 5)
			helper.fail("an empty Void filter destroyed cobblestone");
		data.filters().set(BackpackData.filterIndex(UpgradeKind.VOID), new ItemStack(Items.COBBLESTONE));
		if (!data.receive(helper.getLevel(), new ItemStack(Items.COBBLESTONE, 5)).isEmpty())
			helper.fail("voided cobblestone came back");
		if (data.count(new ItemStack(Items.COBBLESTONE)) != 5)
			helper.fail("voided cobblestone was stored");
		data.receive(helper.getLevel(), new ItemStack(Items.DIRT, 3));
		if (data.count(new ItemStack(Items.DIRT)) != 3)
			helper.fail("a cobblestone filter voided dirt");
		helper.succeed();
	}

	/** Deposit (D26): what the container already holds, plus what the filter lets through; nothing else. */
	@GameTest(template = COURSE)
	public static void backpackDepositMovesWhatBelongs(GameTestHelper helper) {
		helper.setBlock(AT, Blocks.CHEST.defaultBlockState());
		((Container) helper.getBlockEntity(AT)).setItem(0, new ItemStack(Items.COBBLESTONE));
		IItemHandler chest = BackpackDeposit.target(helper.getLevel(), helper.absolutePos(AT), null);
		if (chest == null) {
			helper.fail("no item handler on a chest");
			return;
		}
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.DEPOSIT));
		data.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
		data.setItem(1, new ItemStack(Items.DIRT, 10));
		int moved = BackpackDeposit.deposit(helper.getLevel(), data, chest);
		if (moved != 64 || !data.getItem(0).isEmpty() || data.getItem(1).getCount() != 10)
			helper.fail("moved " + moved + ", left " + data.getItem(0) + " and " + data.getItem(1));
		data.filters().set(BackpackData.filterIndex(UpgradeKind.DEPOSIT), new ItemStack(Items.DIRT));
		BackpackDeposit.deposit(helper.getLevel(), data, chest);
		if (!data.getItem(1).isEmpty())
			helper.fail("a dirt filter didn't deposit the dirt");
		helper.succeed();
	}

	/**
	 * Refill (D29): a hand used up is topped up from the pack; one emptied by moving the stack elsewhere, or by
	 * throwing it, isn't.
	 */
	@GameTest(template = COURSE)
	public static void backpackRefillTopsUpAUsedUpHand(GameTestHelper helper) {
		FakePlayer player = player(helper, "builder");
		try {
			BackpackData data = fresh(helper, BackpackTier.PLAIN);
			data.setUpgrade(0, upgrade(UpgradeKind.REFILL));
			data.setItem(0, new ItemStack(Items.COBBLESTONE, 30));
			data.setItem(1, new ItemStack(Items.DIRT, 30));
			List<BackpackData> packs = List.of(data);
			player.getInventory().selected = 0;
			player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE));
			BackpackRefill.tick(player, packs);
			player.getInventory().setItem(0, ItemStack.EMPTY); // placed the last one
			BackpackRefill.tick(player, packs);
			if (!player.getMainHandItem().is(Items.COBBLESTONE) || player.getMainHandItem().getCount() != 30)
				helper.fail("a used-up hand was refilled with " + player.getMainHandItem());
			// moved to another slot: not used up
			player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
			BackpackRefill.tick(player, packs);
			player.getInventory().setItem(5, player.getInventory().getItem(0));
			player.getInventory().setItem(0, ItemStack.EMPTY);
			BackpackRefill.tick(player, packs);
			if (!player.getMainHandItem().isEmpty())
				helper.fail("moving a stack out of the hand refilled it");
			// thrown
			player.getInventory().setItem(5, ItemStack.EMPTY);
			player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
			BackpackRefill.tick(player, packs);
			player.getInventory().setItem(0, ItemStack.EMPTY);
			BackpackRefill.tossed(player);
			BackpackRefill.tick(player, packs);
			if (!player.getMainHandItem().isEmpty())
				helper.fail("throwing a stack refilled the hand");
		} finally {
			BackpackRefill.forget(player);
		}
		helper.succeed();
	}

	/**
	 * The tanks (D27, D37): a full bucket empties into the tank and an empty one fills from it, never past the tier's
	 * size; a tank with fluid in it can't be taken out.
	 */
	@GameTest(template = COURSE)
	public static void backpackTankWorksBucketsAndKeepsItsFluid(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.COPPER);
		data.setUpgrade(0, upgrade(UpgradeKind.WATER_TANK));
		data.tankSlots().set(0, new ItemStack(Items.WATER_BUCKET));
		data.workTank(0);
		if (data.fluid(0) != BackpackData.BUCKET || !data.tankSlots().get(0).isEmpty() || !data.tankSlots().get(1).is(Items.BUCKET))
			helper.fail("a water bucket in left " + data.fluid(0) + " mB, " + data.tankSlots());
		data.tankSlots().set(0, new ItemStack(Items.BUCKET));
		data.tankSlots().set(1, ItemStack.EMPTY);
		data.workTank(0);
		if (data.fluid(0) != 0 || !data.tankSlots().get(1).is(Items.WATER_BUCKET))
			helper.fail("an empty bucket in left " + data.fluid(0) + " mB, " + data.tankSlots());
		data.setFluid(0, data.capacity());
		data.tankSlots().set(0, new ItemStack(Items.WATER_BUCKET));
		data.tankSlots().set(1, ItemStack.EMPTY);
		data.workTank(0);
		if (data.fluid(0) != data.capacity() || !data.tankSlots().get(0).is(Items.WATER_BUCKET))
			helper.fail("a full tank took another bucket");
		FakePlayer player = player(helper, "tanker");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackMenu menu = new BackpackMenu(1, player.getInventory(), data, BackpackSource.placed(helper.absolutePos(AT)), null);
			if (upgradeSlot(menu, 0).mayPickup(player))
				helper.fail("a tank with water in it could be taken out");
			data.setFluid(0, 0);
			if (!upgradeSlot(menu, 0).mayPickup(player))
				helper.fail("an empty tank couldn't be taken out");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/**
	 * Taking out an upgrade that holds things (D89): they go into the storage, and what doesn't fit is dropped; a copied
	 * item in a filter slot is only a setting and just goes, a real Create filter is kept.
	 */
	@GameTest(template = COURSE)
	public static void backpackRemovedUpgradeSpillsWhatItHeld(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		for (int i = 0; i < data.getContainerSize() - 1; i++)
			data.setItem(i, new ItemStack(Items.STONE, 64));
		data.setUpgrade(0, upgrade(UpgradeKind.TOOL_HOLDER));
		data.tools().set(0, new ItemStack(Items.IRON_SWORD));
		data.tools().set(3, new ItemStack(Items.IRON_AXE));
		List<ItemStack> spilled = new ArrayList<>();
		data.replaceUpgrade(0, ItemStack.EMPTY, spilled::add);
		int kept = count(data.items(), Items.IRON_SWORD) + count(data.items(), Items.IRON_AXE);
		if (kept != 1 || spilled.size() != 1 || count(data.tools(), Items.IRON_SWORD) + count(data.tools(), Items.IRON_AXE) != 0)
			helper.fail("kept " + kept + ", spilled " + spilled + ", tools left " + data.tools());
		data.setItem(data.getContainerSize() - 1, ItemStack.EMPTY);
		data.setItem(0, ItemStack.EMPTY);
		data.setUpgrade(1, upgrade(UpgradeKind.MAGNET));
		data.filters().set(BackpackData.filterIndex(UpgradeKind.MAGNET), new ItemStack(Items.COBBLESTONE));
		spilled.clear();
		data.replaceUpgrade(1, ItemStack.EMPTY, spilled::add);
		if (count(data.items(), Items.COBBLESTONE) != 0 || !spilled.isEmpty() || !data.filter(UpgradeKind.MAGNET).isEmpty())
			helper.fail("a copied filter item came out as a real item");
		Item filter = item("create", "filter");
		data.setUpgrade(1, upgrade(UpgradeKind.MAGNET));
		data.filters().set(BackpackData.filterIndex(UpgradeKind.MAGNET), new ItemStack(filter));
		data.replaceUpgrade(1, ItemStack.EMPTY, spilled::add);
		if (count(data.items(), filter) != 1)
			helper.fail("a real Create filter was lost when its Magnet came out");
		helper.succeed();
	}

	/** The Crafting grid (D33): shift-clicking the result crafts a grid's worth into the inventory, then refills it from the pack. */
	@GameTest(template = COURSE)
	public static void backpackCraftingGridCraftsAndRefills(GameTestHelper helper) {
		FakePlayer player = player(helper, "crafter");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackData data = fresh(helper, BackpackTier.PLAIN);
			data.setUpgrade(0, upgrade(UpgradeKind.CRAFTING));
			data.setItem(0, new ItemStack(Items.OAK_LOG, 3));
			BackpackMenu menu = new BackpackMenu(1, player.getInventory(), data, BackpackSource.placed(helper.absolutePos(AT)), null);
			player.containerMenu = menu;
			menu.clickMenuButton(player, BackpackMenu.TAB_BUTTON);
			Slot gridSlot = null, resultSlot = null;
			for (Slot slot : menu.slots) {
				if (gridSlot == null && slot.container instanceof CraftingContainer && slot.isActive())
					gridSlot = slot;
				if (slot instanceof BackpackMenu.BackpackResultSlot)
					resultSlot = slot;
			}
			if (gridSlot == null || resultSlot == null) {
				helper.fail("the Crafting panel's slots aren't there with its tab open");
				return;
			}
			gridSlot.set(new ItemStack(Items.OAK_LOG, 2));
			menu.broadcastChanges();
			if (!resultSlot.getItem().is(Items.OAK_PLANKS))
				helper.fail("two oak logs show " + resultSlot.getItem());
			menu.quickMoveStack(player, resultSlot.index);
			int planks = count(player.getInventory().items, Items.OAK_PLANKS);
			if (planks != 8)
				helper.fail("shift-click made " + planks + " planks, not 8");
			if (gridSlot.getItem().getCount() != 2 || data.count(new ItemStack(Items.OAK_LOG)) != 1)
				helper.fail("the grid refilled to " + gridSlot.getItem() + ", the pack kept " + data.count(new ItemStack(Items.OAK_LOG)));
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/**
	 * The Tool Holder's choice (D24, D70): the tool that gets the drops and breaks fastest, Silk Touch on glass, Fortune
	 * on ores, never one about to break; starting to mine swaps it into the hand.
	 */
	@GameTest(template = COURSE)
	public static void backpackToolHolderPicksTheRightTool(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockState stone = Blocks.STONE.defaultBlockState(), glass = Blocks.GLASS.defaultBlockState(),
			ore = Blocks.DIAMOND_ORE.defaultBlockState();
		ItemStack wood = new ItemStack(Items.WOODEN_PICKAXE), iron = new ItemStack(Items.IRON_PICKAXE), shovel = new ItemStack(Items.IRON_SHOVEL);
		if (!(BackpackTools.blockScore(level, iron, stone) > BackpackTools.blockScore(level, wood, stone)
			&& BackpackTools.blockScore(level, wood, stone) > BackpackTools.blockScore(level, shovel, stone)))
			helper.fail("on stone: iron pickaxe, then wooden, then a shovel");
		ItemStack silk = enchanted(helper, Items.IRON_PICKAXE, Enchantments.SILK_TOUCH, 1);
		ItemStack fast = enchanted(helper, Items.DIAMOND_PICKAXE, Enchantments.EFFICIENCY, 5);
		if (BackpackTools.blockScore(level, silk, glass) <= BackpackTools.blockScore(level, fast, glass))
			helper.fail("Silk Touch didn't win on glass");
		ItemStack lucky = enchanted(helper, Items.IRON_PICKAXE, Enchantments.FORTUNE, 3);
		if (BackpackTools.blockScore(level, lucky, ore) <= BackpackTools.blockScore(level, fast, ore))
			helper.fail("Fortune didn't win on diamond ore");
		ItemStack worn = new ItemStack(Items.DIAMOND_PICKAXE);
		worn.setDamageValue(worn.getMaxDamage() - 5);
		if (BackpackTools.blockScore(level, worn, stone) >= 0)
			helper.fail("a pickaxe about to break was still chosen");
		helper.setBlock(new BlockPos(2, 1, 2), stone);
		FakePlayer player = player(helper, "miner");
		level.addNewPlayer(player);
		try {
			BackpackData data = fresh(helper, BackpackTier.PLAIN);
			data.setUpgrade(0, upgrade(UpgradeKind.TOOL_HOLDER));
			data.tools().set(0, shovel.copy());
			data.tools().set(1, iron.copy());
			player.getInventory().selected = 0;
			BackpackTools.startMining(player, List.of(data), helper.absolutePos(new BlockPos(2, 1, 2)));
			if (!player.getMainHandItem().is(Items.IRON_PICKAXE))
				helper.fail("starting to mine stone swapped in " + player.getMainHandItem());
			if (!data.tools().get(1).isEmpty() || !data.tools().get(0).is(Items.IRON_SHOVEL))
				helper.fail("the holder after the swap: " + data.tools());
		} finally {
			BackpackTools.forget(player);
			level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}


	// ---------------------------------------------------------------- keys

	/** B (D42): the worn pack opens, else the first in the inventory; nothing without one. */
	@GameTest(template = COURSE)
	public static void backpackKeyOpensWornElseFirst(GameTestHelper helper) {
		FakePlayer player = player(helper, "opener");
		helper.getLevel().addNewPlayer(player);
		try {
			if (BackpackKeys.toOpen(player) != null)
				helper.fail("would open something with no backpack");
			player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(ModItems.BACKPACK.get()));
			player.getInventory().setItem(7, new ItemStack(ModItems.BACKPACK.get()));
			BackpackSource first = BackpackKeys.toOpen(player);
			if (!BackpackSource.inventory(7).equals(first))
				helper.fail("would open " + first + ", not the pack in slot 7");
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.COPPER_BACKPACK.get()));
			BackpackSource worn = BackpackKeys.toOpen(player);
			if (worn == null || !Backpacks.isBackpack(worn.stack(player)) || !worn.stack(player).is(ModItems.COPPER_BACKPACK.get()))
				helper.fail("would open " + worn + ", not the worn pack");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** The magnet key (D42): switches the first carried pack's Magnet, as its switch does; packs without one are skipped. */
	@GameTest(template = COURSE)
	public static void backpackKeySwitchesTheMagnet(GameTestHelper helper) {
		FakePlayer player = player(helper, "magneto");
		helper.getLevel().addNewPlayer(player);
		try {
			ItemStack plain = new ItemStack(ModItems.BACKPACK.get()), magnet = new ItemStack(ModItems.BACKPACK.get());
			player.getInventory().setItem(0, plain);
			player.getInventory().setItem(1, magnet);
			Backpacks.data(helper.getLevel().getServer(), plain);
			BackpackData data = Backpacks.data(helper.getLevel().getServer(), magnet);
			data.setUpgrade(1, upgrade(UpgradeKind.MAGNET));
			Backpacks.updateLook(magnet, data);
			if (!Backpacks.look(magnet).on(UpgradeKind.MAGNET))
				helper.fail("the item look doesn't show the Magnet on to begin with");
			if (!BackpackKeys.toggleMagnet(player) || data.active(UpgradeKind.MAGNET) || Backpacks.look(magnet).on(UpgradeKind.MAGNET))
				helper.fail("the key didn't switch the Magnet off (pack and item look)");
			if (!BackpackKeys.toggleMagnet(player) || !data.active(UpgradeKind.MAGNET))
				helper.fail("the key didn't switch the Magnet back on");
			data.setUpgrade(1, ItemStack.EMPTY);
			if (BackpackKeys.toggleMagnet(player))
				helper.fail("switched a Magnet that isn't there");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/**
	 * The hotbar key (D65, D69): the hotbar swaps with the pack's top row, but a backpack stays on the hotbar and a
	 * Stack Upgrade's oversized stack stays in the pack.
	 */
	@GameTest(template = COURSE)
	public static void backpackKeySwapsTheHotbar(GameTestHelper helper) {
		FakePlayer player = player(helper, "swapper");
		ItemStack pack = new ItemStack(ModItems.BACKPACK.get());
		player.getInventory().setItem(0, pack);
		player.getInventory().setItem(1, new ItemStack(Items.TORCH, 20));
		player.getInventory().setItem(2, new ItemStack(Items.DIRT, 3));
		BackpackData data = Backpacks.data(helper.getLevel().getServer(), pack);
		data.setUpgrade(0, upgrade(UpgradeKind.STACK_1));
		data.setItem(0, new ItemStack(Items.STONE, 5));
		data.setItem(1, new ItemStack(Items.BREAD, 7));
		data.setItem(2, new ItemStack(Items.COBBLESTONE, 100));
		data.setItem(3, new ItemStack(Items.IRON_PICKAXE));
		BackpackKeys.swapHotbar(player);
		var hotbar = player.getInventory().items;
		if (hotbar.get(0) != pack || !data.getItem(0).is(Items.STONE))
			helper.fail("the pack itself left the hotbar: " + hotbar.get(0) + " / " + data.getItem(0));
		if (!hotbar.get(1).is(Items.BREAD) || !data.getItem(1).is(Items.TORCH) || data.getItem(1).getCount() != 20)
			helper.fail("slot 1 didn't swap: " + hotbar.get(1) + " / " + data.getItem(1));
		if (!hotbar.get(2).is(Items.DIRT) || data.getItem(2).getCount() != 100)
			helper.fail("100 cobblestone came out onto the hotbar: " + hotbar.get(2) + " / " + data.getItem(2));
		if (!hotbar.get(3).is(Items.IRON_PICKAXE) || !data.getItem(3).isEmpty())
			helper.fail("slot 3 didn't swap into an empty hotbar slot: " + hotbar.get(3) + " / " + data.getItem(3));
		BackpackKeys.swapHotbar(player);
		if (!hotbar.get(1).is(Items.TORCH) || !data.getItem(3).is(Items.IRON_PICKAXE))
			helper.fail("swapping twice didn't put things back");
		helper.succeed();
	}

	/** A settings panel left open opens with the pack next time; one whose upgrade is taken out doesn't. */
	@GameTest(template = COURSE)
	public static void backpackRemembersItsOpenPanel(GameTestHelper helper) {
		FakePlayer player = player(helper, "tinkerer");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackData data = fresh(helper, BackpackTier.PLAIN);
			data.setUpgrade(1, upgrade(UpgradeKind.CRAFTING));
			BackpackSource at = BackpackSource.placed(helper.absolutePos(AT));
			BackpackMenu first = new BackpackMenu(1, player.getInventory(), data, at, null);
			first.clickMenuButton(player, BackpackMenu.TAB_BUTTON + 1);
			first.removed(player);
			BackpackMenu again = new BackpackMenu(2, player.getInventory(), data, at, null);
			if (again.openKind() != UpgradeKind.CRAFTING)
				helper.fail("the Crafting panel left open didn't open with the pack: " + again.openKind());
			// saved with the pack
			BackpackData loaded = BackpackData.load(data.id(), data.save(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
			if (loaded.openTab() != 1)
				helper.fail("the open panel wasn't saved: " + loaded.openTab());
			data.setUpgrade(1, ItemStack.EMPTY);
			again.broadcastChanges();
			if (again.openTab() != -1 || data.openTab() != -1)
				helper.fail("the panel stayed open with its upgrade gone");
			again.removed(player);
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	@GameTest(template = COURSE)
	public static void ledDyeUsesOneDye(GameTestHelper helper) {
		FakePlayer player = player(helper, "painter");
		ItemStack led = upgrade(UpgradeKind.LED_LIGHT);
		Slot slot = new Slot(new net.minecraft.world.SimpleContainer(led), 0, 0, 0);
		ItemStack dyes = new ItemStack(Items.BLUE_DYE, 3);
		if (!led.overrideOtherStackedOnMe(dyes, slot, net.minecraft.world.inventory.ClickAction.SECONDARY, player,
			net.minecraft.world.entity.SlotAccess.NULL))
			helper.fail("right-clicking blue dye onto the LED didn't dye it");
		if (led.get(ModDataComponents.BACKPACK_DYE.get()) != DyeColor.BLUE)
			helper.fail("the LED isn't blue: " + led.get(ModDataComponents.BACKPACK_DYE.get()));
		if (dyes.getCount() != 2)
			helper.fail("dyeing the LED used " + (3 - dyes.getCount()) + " dyes, not one");
		// the colour it already is: nothing happens, no dye used
		if (led.overrideOtherStackedOnMe(dyes, slot, net.minecraft.world.inventory.ClickAction.SECONDARY, player,
			net.minecraft.world.entity.SlotAccess.NULL) || dyes.getCount() != 2)
			helper.fail("dyeing the LED its own colour used a dye");
		// creative keeps its dye
		player.getAbilities().instabuild = true;
		ItemStack red = new ItemStack(Items.RED_DYE);
		led.overrideOtherStackedOnMe(red, slot, net.minecraft.world.inventory.ClickAction.SECONDARY, player,
			net.minecraft.world.entity.SlotAccess.NULL);
		if (led.get(ModDataComponents.BACKPACK_DYE.get()) != DyeColor.RED || red.getCount() != 1)
			helper.fail("creative dyeing should recolour the LED and keep the dye");
		helper.succeed();
	}

	/** Broken while someone has it open: it drops as an item still holding its id, and the block doesn't come back. */
	@GameTest(template = COURSE)
	public static void backpackBrokenWhileOpenDropsWithItsId(GameTestHelper helper) {
		UUID id = UUID.randomUUID();
		BackpackData data = BackpackStorage.get(helper.getLevel().getServer()).get(id, BackpackTier.PLAIN);
		data.setItem(0, new ItemStack(Items.DIAMOND, 5));
		place(helper, BackpackTier.PLAIN, id);
		FakePlayer player = player(helper, "looker");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackMenu menu = new BackpackMenu(1, player.getInventory(), data, BackpackSource.placed(helper.absolutePos(AT)), null);
			player.containerMenu = menu;
			helper.getLevel().destroyBlock(helper.absolutePos(AT), true);
			if (!helper.getBlockState(AT).isAir())
				helper.fail("the pack's block came back after it was broken with its screen open: " + helper.getBlockState(AT));
			boolean dropped = false;
			for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(AT)).inflate(2)))
				dropped |= id.equals(item.getItem().get(ModDataComponents.BACKPACK_ID.get()));
			if (!dropped)
				helper.fail("the broken pack didn't drop as an item with its contents' id");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Broken in creative, a pack holding anything still drops (as a shulker box does), keeping its contents. */
	@GameTest(template = COURSE)
	public static void backpackBrokenInCreativeKeepsItsContents(GameTestHelper helper) {
		UUID id = UUID.randomUUID();
		BackpackData data = BackpackStorage.get(helper.getLevel().getServer()).get(id, BackpackTier.PLAIN);
		data.setItem(0, new ItemStack(Items.DIAMOND, 5));
		place(helper, BackpackTier.PLAIN, id);
		FakePlayer player = player(helper, "builder");
		player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
		BlockPos at = helper.absolutePos(AT);
		BlockState state = helper.getLevel().getBlockState(at);
		state.getBlock().playerWillDestroy(helper.getLevel(), at, state, player);
		boolean dropped = false;
		for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(2)))
			dropped |= id.equals(item.getItem().get(ModDataComponents.BACKPACK_ID.get()));
		if (!dropped)
			helper.fail("a full pack broken in creative dropped nothing");
		helper.succeed();
	}

	/** Shift-clicking a Tool Holder out of the column empties its tools into the pack, as taking it out by hand does (D89). */
	@GameTest(template = COURSE)
	public static void shiftClickingAnUpgradeOutEmptiesIt(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.TOOL_HOLDER));
		data.tools().set(0, new ItemStack(Items.IRON_PICKAXE));
		data.setChanged();
		FakePlayer player = player(helper, "shifter");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackMenu menu = new BackpackMenu(1, player.getInventory(), data, BackpackSource.placed(helper.absolutePos(AT)), null);
			menu.quickMoveStack(player, menu.slots.indexOf(upgradeSlot(menu, 0)));
			if (!data.upgrade(0).isEmpty())
				helper.fail("the Tool Holder is still in its slot");
			if (count(player.getInventory().items, upgrade(UpgradeKind.TOOL_HOLDER).getItem()) != 1)
				helper.fail("the Tool Holder didn't reach the inventory");
			if (!data.tools().get(0).isEmpty() || count(data.items(), Items.IRON_PICKAXE) != 1)
				helper.fail("the Tool Holder's pickaxe wasn't emptied into the pack: " + data.tools() + " / " + data.items());
			menu.removed(player);
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** The crafting grid is kept with the pack: no backpack goes in it (D47, D79). */
	@GameTest(template = COURSE)
	public static void craftingGridRefusesBackpacks(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.CRAFTING));
		FakePlayer player = player(helper, "nester");
		helper.getLevel().addNewPlayer(player);
		try {
			BackpackMenu menu = new BackpackMenu(1, player.getInventory(), data, BackpackSource.placed(helper.absolutePos(AT)), null);
			int grids = 0;
			for (Slot slot : menu.slots)
				if (slot instanceof BackpackMenu.PanelSlot panel && panel.kind() == UpgradeKind.CRAFTING) {
					grids++;
					if (slot.mayPlace(new ItemStack(ModItems.BACKPACK.get())))
						helper.fail("a backpack went into the crafting grid");
					if (!slot.mayPlace(new ItemStack(Items.OAK_LOG)))
						helper.fail("the crafting grid refused an oak log");
				}
			if (grids != BackpackData.GRID)
				helper.fail("found " + grids + " grid slots");
			menu.removed(player);
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Two players with one pack's Crafting panel open: one grid's craft is taken once, not by both. */
	@GameTest(template = COURSE)
	public static void sharedCraftingGridCraftsOnce(GameTestHelper helper) {
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.CRAFTING));
		data.grid().set(0, new ItemStack(Items.OAK_LOG));
		FakePlayer a = player(helper, "first"), b = player(helper, "second");
		helper.getLevel().addNewPlayer(a);
		helper.getLevel().addNewPlayer(b);
		try {
			BackpackSource at = BackpackSource.placed(helper.absolutePos(AT));
			BackpackMenu menuA = new BackpackMenu(1, a.getInventory(), data, at, null), menuB = new BackpackMenu(2, b.getInventory(), data, at, null);
			menuA.clickMenuButton(a, BackpackMenu.TAB_BUTTON);
			menuB.clickMenuButton(b, BackpackMenu.TAB_BUTTON);
			menuA.broadcastChanges();
			menuB.broadcastChanges();
			int result = -1;
			for (int i = 0; i < menuA.slots.size(); i++)
				if (menuA.slots.get(i) instanceof BackpackMenu.BackpackResultSlot)
					result = i;
			if (!menuB.slots.get(result).getItem().is(Items.OAK_PLANKS))
				helper.fail("the second player's screen doesn't show the planks: " + menuB.slots.get(result).getItem());
			menuA.clicked(result, 0, ClickType.PICKUP, a);
			if (!menuA.getCarried().is(Items.OAK_PLANKS))
				helper.fail("the first player didn't get the planks: " + menuA.getCarried());
			// the second player's click lands before their screen is brought up to date
			menuB.clicked(result, 0, ClickType.PICKUP, b);
			if (!menuB.getCarried().isEmpty())
				helper.fail("the second player took planks from a grid already used up: " + menuB.getCarried());
			menuA.removed(a);
			menuB.removed(b);
		} finally {
			helper.getLevel().removePlayerImmediately(a, Entity.RemovalReason.DISCARDED);
			helper.getLevel().removePlayerImmediately(b, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Walking over a stack the Magnet's pack only part-takes: the pack's share isn't also put in the inventory (D90). */
	@GameTest(template = COURSE)
	public static void walkOverPickupIsNotDuplicated(GameTestHelper helper) {
		FakePlayer player = player(helper, "walker");
		helper.getLevel().addNewPlayer(player);
		try {
			ItemStack pack = new ItemStack(ModItems.BACKPACK.get());
			player.getInventory().setItem(9, pack);
			BackpackData data = Backpacks.data(helper.getLevel().getServer(), pack);
			data.setUpgrade(0, upgrade(UpgradeKind.MAGNET));
			for (int i = 0; i < data.getContainerSize() - 1; i++)
				data.setItem(i, new ItemStack(Items.DIRT, 64));
			data.setItem(data.getContainerSize() - 1, new ItemStack(Items.DIAMOND, 60));
			ItemEntity diamonds = dropped(helper, new ItemStack(Items.DIAMOND, 64), 100);
			diamonds.playerTouch(player);
			int total = data.count(new ItemStack(Items.DIAMOND)) + count(player.getInventory().items, Items.DIAMOND)
				+ (diamonds.isAlive() ? diamonds.getItem().getCount() : 0);
			if (data.count(new ItemStack(Items.DIAMOND)) != 64)
				helper.fail("the pack didn't take the 4 diamonds it had room for: " + data.count(new ItemStack(Items.DIAMOND)));
			if (total != 124)
				helper.fail("walking over 64 diamonds made " + (total - 60) + " of them");
			// a stack just dropped (still under its pickup delay) isn't taken at all
			ItemEntity thrown = dropped(helper, new ItemStack(Items.EMERALD, 3), 100);
			thrown.setPickUpDelay(40);
			data.setItem(0, ItemStack.EMPTY);
			thrown.playerTouch(player);
			if (data.count(new ItemStack(Items.EMERALD)) != 0 || !thrown.isAlive())
				helper.fail("a stack under its pickup delay went into the pack");
			thrown.discard();
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** After a tool swap, breaking something instantly (a torch) still lets the held item come back (D66). */
	@GameTest(template = COURSE, timeoutTicks = 200)
	public static void toolSwapsBackAfterAnInstantBreak(GameTestHelper helper) {
		FakePlayer player = player(helper, "puncher");
		helper.getLevel().addNewPlayer(player);
		BackpackData data = fresh(helper, BackpackTier.PLAIN);
		data.setUpgrade(0, upgrade(UpgradeKind.TOOL_HOLDER));
		data.tools().set(0, new ItemStack(Items.IRON_PICKAXE));
		data.setChanged();
		List<BackpackData> packs = List.of(data);
		player.getInventory().selected = 0;
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
		helper.setBlock(new BlockPos(3, 1, 2), Blocks.TORCH);
		BackpackTools.startMining(player, packs, helper.absolutePos(new BlockPos(2, 1, 2)));
		if (!player.getMainHandItem().is(Items.IRON_PICKAXE)) {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
			helper.fail("starting on stone didn't swap the pickaxe in");
			return;
		}
		BackpackTools.stopMining(player);
		BackpackTools.startMining(player, packs, helper.absolutePos(new BlockPos(3, 1, 2)));
		helper.runAfterDelay(BackpackTools.SWAP_BACK_TICKS + 10, () -> {
			BackpackTools.tick(player, packs);
			boolean back = player.getMainHandItem().isEmpty() && data.tools().get(0).is(Items.IRON_PICKAXE);
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
			if (!back)
				helper.fail("after punching a torch the pickaxe never went back: hand " + player.getMainHandItem() + ", holder " + data.tools().get(0));
			helper.succeed();
		});
	}

	/** The hotbar key moving the held stack into the pack isn't "used up": Refill leaves the hand empty (D55). */
	@GameTest(template = COURSE)
	public static void refillLeavesAHandTheHotbarKeyEmptied(GameTestHelper helper) {
		FakePlayer player = player(helper, "mover");
		helper.getLevel().addNewPlayer(player);
		try {
			ItemStack pack = new ItemStack(ModItems.BACKPACK.get());
			player.getInventory().setItem(9, pack);
			player.getInventory().selected = 0;
			player.getInventory().setItem(0, new ItemStack(Items.STONE, 5));
			BackpackData data = Backpacks.data(helper.getLevel().getServer(), pack);
			data.setUpgrade(0, upgrade(UpgradeKind.REFILL));
			data.setItem(20, new ItemStack(Items.STONE, 64));
			List<BackpackData> packs = List.of(data);
			com.comedymonkey.createaddons.content.backpack.BackpackRefill.tick(player, packs);
			BackpackKeys.swapHotbar(player);
			com.comedymonkey.createaddons.content.backpack.BackpackRefill.tick(player, packs);
			if (!player.getMainHandItem().isEmpty())
				helper.fail("Refill put " + player.getMainHandItem() + " back in the hand the hotbar key had just emptied");
			if (data.count(new ItemStack(Items.STONE)) != 69)
				helper.fail("the pack should hold all 69 stone: " + data.count(new ItemStack(Items.STONE)));
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	/** Below three hearts, Feeding waits out the Regeneration of what it ate last time rather than eating more (D67). */
	@GameTest(template = COURSE)
	public static void feedingWaitsOutRegeneration(GameTestHelper helper) {
		FakePlayer player = player(helper, "healing");
		helper.getLevel().addNewPlayer(player);
		try {
			player.setHealth(4);
			player.getFoodData().setFoodLevel(20);
			player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 100, 1));
			BackpackData data = fresh(helper, BackpackTier.PLAIN);
			data.setUpgrade(0, upgrade(UpgradeKind.FEEDING));
			data.setItem(0, new ItemStack(Items.GOLDEN_APPLE, 5));
			com.comedymonkey.createaddons.content.backpack.BackpackFeeding.feed(player, List.of(data));
			if (data.count(new ItemStack(Items.GOLDEN_APPLE)) != 5)
				helper.fail("Feeding ate a golden apple while Regeneration was still healing");
			player.removeAllEffects();
			com.comedymonkey.createaddons.content.backpack.BackpackFeeding.feed(player, List.of(data));
			if (data.count(new ItemStack(Items.GOLDEN_APPLE)) != 4)
				helper.fail("Feeding didn't eat a golden apple at 2 hearts once Regeneration was over");
		} finally {
			helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
		}
		helper.succeed();
	}

	// ---------------------------------------------------------------- helpers

	private static BackpackData fresh(GameTestHelper helper, BackpackTier tier) {
		return BackpackStorage.get(helper.getLevel().getServer()).get(UUID.randomUUID(), tier);
	}

	private static BackpackBlockEntity place(GameTestHelper helper, BackpackTier tier, UUID id) {
		helper.setBlock(AT, tier.block().defaultBlockState());
		BackpackBlockEntity pack = (BackpackBlockEntity) helper.getBlockEntity(AT);
		ItemStack stack = new ItemStack(tier.item());
		stack.set(ModDataComponents.BACKPACK_ID.get(), id);
		pack.applyComponentsFromItemStack(stack);
		return pack;
	}

	private static Slot upgradeSlot(BackpackMenu menu, int index) {
		for (Slot slot : menu.slots)
			if (slot instanceof BackpackMenu.UpgradeSlot && slot.getContainerSlot() == index)
				return slot;
		throw new IllegalStateException("no upgrade slot " + index);
	}

	private static ItemStack craft(GameTestHelper helper, String recipe, CraftingInput input) {
		RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(ComedyMonkeysCreateAddons.asResource(recipe)).orElse(null);
		if (holder == null || !(holder.value() instanceof CraftingRecipe crafting)) {
			helper.fail("no crafting recipe " + recipe);
			return ItemStack.EMPTY;
		}
		if (!crafting.matches(input, helper.getLevel()))
			helper.fail(recipe + " doesn't match its own grid");
		return crafting.assemble(input, helper.getLevel().registryAccess());
	}

	private static ItemStack upgrade(UpgradeKind kind) {
		return new ItemStack(ModItems.BACKPACK_UPGRADES.get(kind).get());
	}

	private static Item item(String namespace, String path) {
		return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
	}

	private static ItemStack enchanted(GameTestHelper helper, Item item, ResourceKey<Enchantment> key, int level) {
		ItemStack stack = new ItemStack(item);
		stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), level);
		return stack;
	}

	/** A dropped item that's been on the ground this many ticks. */
	private static ItemEntity dropped(GameTestHelper helper, ItemStack stack, int age) {
		Vec3 at = Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
		ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0, 0, 0);
		CompoundTag tag = item.saveWithoutId(new CompoundTag());
		tag.putShort("Age", (short) age);
		tag.putShort("PickupDelay", (short) 0);
		item.load(tag);
		helper.getLevel().addFreshEntity(item);
		return item;
	}

	private static int count(Iterable<ItemStack> stacks, Item item) {
		int n = 0;
		for (ItemStack stack : stacks)
			if (stack.is(item))
				n += stack.getCount();
		return n;
	}

	private static FakePlayer player(GameTestHelper helper, String name) {
		FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 6)));
		player.moveTo(at.x, at.y, at.z, 0, 0);
		return player;
	}

}
