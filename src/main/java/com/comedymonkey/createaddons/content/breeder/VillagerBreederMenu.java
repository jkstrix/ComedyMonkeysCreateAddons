package com.comedymonkey.createaddons.content.breeder;

import com.comedymonkey.createaddons.content.MenuLayout;
import com.comedymonkey.createaddons.content.QuickTransferMenu;
import com.comedymonkey.createaddons.content.ScreenBlockEntities;
import com.comedymonkey.createaddons.registry.ModBlockEntities;
import com.comedymonkey.createaddons.registry.ModBlocks;
import com.comedymonkey.createaddons.registry.ModMenus;

import org.anti_ad.mc.ipn.api.IPNIgnore;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * A Villager Breeder's screen (spec D42): the two parents, one above the other, the food underneath, the babies waiting
 * on the right (take only; two rows of three), and the player's inventory.
 */
/* Inventory Profiles Next's sorting would shuffle these machine slots. */
@IPNIgnore
public final class VillagerBreederMenu extends AbstractContainerMenu implements QuickTransferMenu {
	public static final int PARENT_X = 8, PARENT_Y = 18;
	public static final int OUTPUT_X = 62, OUTPUT_Y = 18;
	public static final int FOOD_X = 8, FOOD_Y = 80;
	/** The machine panel (the player's inventory panel sits under it). */
	public static final int WIDTH = 176, HEIGHT = 124;
	private static final int FIRST_PARENT = 0, FIRST_FOOD = VillagerBreederBlockEntity.PARENT_SLOTS;
	private static final int FIRST_OUTPUT = FIRST_FOOD + VillagerBreederBlockEntity.FOOD_SLOTS;

	private final VillagerBreederBlockEntity be;
	private final ContainerLevelAccess access;
	private final int firstPlayer;

	/** Client side: the block position comes from the open-menu packet. */
	public VillagerBreederMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
		this(containerId, inventory, ScreenBlockEntities.find(inventory, extraData.readBlockPos(),
			ModBlockEntities.VILLAGER_BREEDER.get(), ModBlocks.VILLAGER_BREEDER.get()));
	}

	public VillagerBreederMenu(int containerId, Inventory inventory, VillagerBreederBlockEntity be) {
		super(ModMenus.VILLAGER_BREEDER.get(), containerId);
		this.be = be;
		this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());

		var parents = be.getParents();
		for (int i = 0; i < parents.getSlots(); i++)
			addSlot(new SlotItemHandler(parents, i, PARENT_X, PARENT_Y + i * 18));
		var food = be.getFood();
		for (int i = 0; i < food.getSlots(); i++)
			addSlot(new SlotItemHandler(food, i, FOOD_X + i * 18, FOOD_Y));
		var output = be.getOutput();
		for (int i = 0; i < output.getSlots(); i++)
			addSlot(new SlotItemHandler(output, i, OUTPUT_X + (i % 3) * 18, OUTPUT_Y + (i / 3) * 18) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}
			});
		firstPlayer = slots.size();
		MenuLayout.addPlayerInventory(this::addSlot, inventory, MenuLayout.inventoryLeft(WIDTH), MenuLayout.inventoryTop(HEIGHT));
	}

	public VillagerBreederBlockEntity getBlockEntity() {
		return be;
	}

	@Override
	public int firstPlayerSlot() {
		return firstPlayer;
	}

	/** Quick moves only take the babies (into the player's slots): never a parent or the food. */
	@Override
	public boolean allowsQuickTransfer(Slot slot) {
		return slot.index >= FIRST_OUTPUT;
	}

	@Override
	public boolean allowsQuickTransferIn() {
		return false;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		if (index < FIRST_FOOD) {
			// A parent comes out through its handler, which writes its breeding wait into it first
			ItemStack parent = be.getParents().extractItem(index - FIRST_PARENT, 1, true);
			if (!moveItemStackTo(parent.copy(), firstPlayer, slots.size(), true))
				return ItemStack.EMPTY;
			return be.getParents().extractItem(index - FIRST_PARENT, 1, false);
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index < firstPlayer) {
			if (!moveItemStackTo(stack, firstPlayer, slots.size(), true))
				return ItemStack.EMPTY;
		} else if (VillagerBreederBlockEntity.canBeParent(stack)) {
			if (!moveItemStackTo(stack, FIRST_PARENT, FIRST_FOOD, false))
				return ItemStack.EMPTY;
		} else if (!BreederFood.isFood(stack) || !moveItemStackTo(stack, FIRST_FOOD, FIRST_OUTPUT, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty())
			slot.setByPlayer(ItemStack.EMPTY);
		else
			// Through the handler: a SlotItemHandler's setChanged() tells nobody, so a partly moved stack wasn't saved
			slot.set(stack);
		return original;
	}

	@Override
	public boolean stillValid(Player player) {
		return access.evaluate((level, pos) -> level.getBlockEntity(pos) == be
			&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64, true);
	}
}
