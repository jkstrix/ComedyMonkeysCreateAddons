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
 * A Villager Nursery's screen (spec D10): its six cradles as two rows of three, in the room's order (front row on top,
 * left to right as seen through the window), and the player's inventory. Babies go in; anything can be taken out, and a
 * baby taken out comes out fresh (D12).
 */
/* Inventory Profiles Next's sorting would shuffle these machine slots. */
@IPNIgnore
public final class VillagerNurseryMenu extends AbstractContainerMenu implements QuickTransferMenu {
	public static final int SLOTS_X = 62, SLOTS_Y = 18;
	/** The machine panel (the player's inventory panel sits under it), as the Breeder's. */
	public static final int WIDTH = 176, HEIGHT = 124;

	private final VillagerNurseryBlockEntity be;
	private final ContainerLevelAccess access;
	private final int firstPlayer;

	/** Client side: the block position comes from the open-menu packet. */
	public VillagerNurseryMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
		this(containerId, inventory, ScreenBlockEntities.find(inventory, extraData.readBlockPos(),
			ModBlockEntities.VILLAGER_NURSERY.get(), ModBlocks.VILLAGER_NURSERY.get()));
	}

	public VillagerNurseryMenu(int containerId, Inventory inventory, VillagerNurseryBlockEntity be) {
		super(ModMenus.VILLAGER_NURSERY.get(), containerId);
		this.be = be;
		this.access = ContainerLevelAccess.create(be.getLevel(), be.getBlockPos());
		var slots = be.getSlots();
		for (int i = 0; i < slots.getSlots(); i++)
			addSlot(new SlotItemHandler(slots, i, SLOTS_X + (i % 3) * 18, SLOTS_Y + (i / 3) * 18));
		firstPlayer = this.slots.size();
		MenuLayout.addPlayerInventory(this::addSlot, inventory, MenuLayout.inventoryLeft(WIDTH), MenuLayout.inventoryTop(HEIGHT));
	}

	public VillagerNurseryBlockEntity getBlockEntity() {
		return be;
	}

	@Override
	public int firstPlayerSlot() {
		return firstPlayer;
	}

	/** Quick moves work on every slot: babies in, anything out. */
	@Override
	public boolean allowsQuickTransfer(Slot slot) {
		return true;
	}

	@Override
	public boolean allowsQuickTransferIn() {
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index < firstPlayer) {
			if (!moveItemStackTo(stack, firstPlayer, slots.size(), true))
				return ItemStack.EMPTY;
		} else if (!VillagerNurseryBlockEntity.isBaby(stack) || !moveItemStackTo(stack, 0, firstPlayer, false)) {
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
