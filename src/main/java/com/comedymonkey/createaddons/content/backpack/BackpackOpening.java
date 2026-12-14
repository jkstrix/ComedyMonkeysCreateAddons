package com.comedymonkey.createaddons.content.backpack;

import java.util.UUID;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.compat.curios.BackpackCurios;
import com.comedymonkey.createaddons.registry.ModDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Opening a backpack (from the hand, the back or the ground), and picking a placed one up (spec D42, D43, D44, D50).
 * Before an item pack opens, the dupe guard checks no other pack shares its id: a copy (creative, a dupe) gets an id of
 * its own and opens empty, so contents are never in two places.
 */
public final class BackpackOpening {
	private BackpackOpening() {}

	/** Opens the backpack in this hand. */
	public static void openHeld(ServerPlayer player, InteractionHand hand) {
		int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
		openItem(player, BackpackSource.inventory(slot));
	}

	/** Opens the backpack worn on the back: the Curios back slot, else the chest slot (D41). False if none is worn. */
	public static boolean openWorn(ServerPlayer player) {
		if (ModList.get().isLoaded(ComedyMonkeysCreateAddons.CURIOS_ID)) {
			ItemStack back = BackpackCurios.findBackpack(player);
			if (!back.isEmpty()) {
				openItem(player, BackpackSource.curios(BackpackCurios.backSlotOf(player, back)));
				return true;
			}
		}
		if (Backpacks.isBackpack(player.getItemBySlot(EquipmentSlot.CHEST))) {
			openItem(player, BackpackSource.inventory(Inventory.INVENTORY_SIZE + EquipmentSlot.CHEST.getIndex()));
			return true;
		}
		return false;
	}

	/** Opens an item backpack wherever the player carries it (rustle and clink, D50). */
	public static void openItem(ServerPlayer player, BackpackSource source) {
		ItemStack stack = source.stack(player);
		if (!Backpacks.isBackpack(stack))
			return;
		guard(player.server, stack);
		BackpackData data = Backpacks.data(player.server, stack);
		Backpacks.updateLook(stack, data);
		open(player, data, source, stack.getHoverName(), Backpacks.dye(stack));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.6f, 1.2f);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.35f, 1.6f);
	}

	/** Opens a placed backpack: anyone may (D44). A zip as it opens (D50). */
	public static void openPlaced(ServerPlayer player, BackpackBlockEntity pack) {
		BackpackData data = pack.data();
		pack.updateLook(data);
		BlockPos pos = pack.getBlockPos();
		open(player, data, BackpackSource.placed(pos), pack.getName(), pack.dye());
		player.level().playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 0.7f, 1.5f);
	}

	private static void open(ServerPlayer player, BackpackData data, BackpackSource source, net.minecraft.network.chat.Component title,
							 @org.jetbrains.annotations.Nullable net.minecraft.world.item.DyeColor dye) {
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BackpackMenu(id, inventory, data, source, dye), title),
			buf -> BackpackMenu.writeClientData(buf, data, source, dye));
	}

	/**
	 * Sneak-right-click with an empty hand (D43): the pack comes off the ground and goes on the back if that slot is
	 * free (Curios' back slot, the chest slot without Curios), with the leather equip sound; else into the inventory.
	 */
	public static void pickUp(ServerPlayer player, BackpackBlockEntity pack) {
		Level level = player.level();
		BlockPos pos = pack.getBlockPos();
		BlockState state = pack.getBlockState();
		if (!player.mayBuild() || !level.mayInteract(player, pos)
			|| NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled())
			return;
		ItemStack stack = pack.toItem();
		pack.closeScreens();
		level.setBlock(pos, state.getValue(BackpackBlock.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
		if (wear(player, stack)) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1, 1);
			return;
		}
		if (!player.getInventory().add(stack))
			player.drop(stack, false);
	}

	/** Puts the pack on the back if that slot is empty. */
	public static boolean wear(LivingEntity entity, ItemStack stack) {
		if (ModList.get().isLoaded(ComedyMonkeysCreateAddons.CURIOS_ID))
			return BackpackCurios.tryWear(entity, stack);
		if (!entity.getItemBySlot(EquipmentSlot.CHEST).isEmpty())
			return false;
		entity.setItemSlot(EquipmentSlot.CHEST, stack);
		return true;
	}

	// ---------------------------------------------------------------- the dupe guard

	/**
	 * If another backpack shares this one's id (a loaded placed pack, or any stack on any online player other than this
	 * very one), this one gets a new id: it is the copy, and opens empty.
	 */
	static void guard(MinecraftServer server, ItemStack stack) {
		guard(server, stack, server.getPlayerList().getPlayers());
	}

	/** As above, looking only at these players (game tests pass their fake players). */
	public static void guard(MinecraftServer server, ItemStack stack, Iterable<? extends Player> players) {
		UUID id = Backpacks.id(stack);
		if (id == null)
			return;
		if (BackpackBlockEntity.placedElsewhere(server.overworld(), id, (GlobalPos) null) || heldElsewhere(players, id, stack))
			stack.set(ModDataComponents.BACKPACK_ID.get(), UUID.randomUUID());
	}

	private static boolean heldElsewhere(Iterable<? extends Player> players, UUID id, ItemStack self) {
		boolean[] found = { false };
		for (Player other : players) {
			forEachHeld(other, stack -> {
				if (stack != self && Backpacks.isBackpack(stack) && id.equals(Backpacks.id(stack)))
					found[0] = true;
			});
			if (found[0])
				return true;
		}
		return false;
	}

	/** Every stack a player holds: inventory, armour, off hand, cursor and Curios. */
	private static void forEachHeld(Player player, java.util.function.Consumer<ItemStack> action) {
		Inventory inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++)
			action.accept(inventory.getItem(i));
		action.accept(player.containerMenu.getCarried());
		if (ModList.get().isLoaded(ComedyMonkeysCreateAddons.CURIOS_ID))
			BackpackCurios.forEachCurio(player, action);
	}
}
