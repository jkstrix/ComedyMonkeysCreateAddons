package com.comedymonkey.createaddons.content.backpack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Game events for backpacks: picking a placed pack up, and the upgrades of every pack a player carries (worn first,
 * then the inventory in slot order, D40; only packs worn or directly in the inventory, D80). Magnet every 10 ticks,
 * Feeding and the rain-fed Water Tank every 20, Refill and the Tool Holder's swap-back every tick.
 */
public final class BackpackEvents {
	private BackpackEvents() {}

	public static void register(IEventBus bus) {
		bus.addListener(BackpackEvents::onRightClickBlock);
		bus.addListener(BackpackEvents::onPlayerTick);
		bus.addListener(BackpackEvents::onPickup);
		bus.addListener(BackpackEvents::onToss);
		bus.addListener(BackpackEvents::onLeftClickBlock);
		bus.addListener(BackpackEvents::onAttack);
		bus.addListener(BackpackBedroll::canContinue);
		bus.addListener(BackpackBedroll::wokeUp);
		bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
			BackpackTools.forget(event.getEntity());
			BackpackRefill.forget(event.getEntity());
			BackpackBedroll.forget(event.getEntity());
		});
	}

	/** The contents of every pack the player carries that has any (server), in the order their upgrades run (D40). */
	public static List<BackpackData> packs(ServerPlayer player) {
		List<BackpackData> packs = new ArrayList<>();
		BackpackStorage storage = BackpackStorage.get(player.server);
		for (ItemStack stack : Backpacks.carried(player)) {
			UUID id = Backpacks.id(stack);
			BackpackData data = id == null ? null : storage.find(id);
			if (data != null && !packs.contains(data))
				packs.add(data);
		}
		return packs;
	}

	/**
	 * Sneak-right-click with an empty main hand picks a placed pack up (D43) even with something in the off hand, which
	 * would otherwise skip the block's own use.
	 */
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		if (event.getHand() != InteractionHand.MAIN_HAND || !player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty()
			|| player.getOffhandItem().isEmpty() || player.isSpectator())
			return;
		if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof BackpackBlockEntity pack))
			return;
		if (player instanceof ServerPlayer serverPlayer)
			BackpackOpening.pickUp(serverPlayer, pack);
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
	}

	private static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive())
			return;
		List<BackpackData> packs = packs(player);
		BackpackRefill.tick(player, packs);
		if (packs.isEmpty())
			return;
		BackpackTools.tick(player, packs);
		long time = player.level().getGameTime() + player.getId();
		if (time % 10 == 0)
			BackpackMagnet.pull(player, packs);
		if (time % 20 == 0) {
			BackpackFeeding.feed(player, packs);
			BackpackTanks.rain(player, packs);
			// the worn model and tooltip follow what changed on its own (a wrench swapped in or out)
			for (ItemStack stack : Backpacks.carried(player)) {
				UUID id = Backpacks.id(stack);
				for (BackpackData data : packs)
					if (data.id().equals(id))
						Backpacks.updateLook(stack, data);
			}
		}
	}

	/** Walk-over pickups go into the packs first while a Magnet is on (D90). */
	private static void onPickup(ItemEntityPickupEvent.Pre event) {
		if (!(event.getPlayer() instanceof ServerPlayer player) || event.canPickup() == TriState.FALSE)
			return;
		ItemEntity item = event.getItemEntity();
		ItemStack stack = item.getItem();
		// only what vanilla would let this player pick up now: not under a pickup delay (a stack just dropped), nor
		// meant for someone else
		if (stack.isEmpty() || event.canPickup() != TriState.TRUE
			&& (item.hasPickUpDelay() || item.getTarget() != null && !item.getTarget().equals(player.getUUID())))
			return;
		ItemStack left = BackpackMagnet.pickUp(player, packs(player), stack);
		if (left == null || left.getCount() == stack.getCount())
			return;
		player.take(item, stack.getCount() - left.getCount());
		if (left.isEmpty()) {
			item.discard();
			event.setCanPickup(TriState.FALSE);
		} else {
			// shrunk in place: vanilla goes on to put this same stack in the inventory, so only the rest is added
			stack.setCount(left.getCount());
		}
	}

	private static void onToss(ItemTossEvent event) {
		BackpackRefill.tossed(event.getPlayer());
	}

	/** Starting to break a block swaps in the holder's best tool; stopping starts the swap-back clock (D24, D66). */
	private static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator())
			return;
		switch (event.getAction()) {
			case START -> BackpackTools.startMining(player, packs(player), event.getPos());
			case STOP, ABORT -> BackpackTools.stopMining(player);
			default -> {}
		}
	}

	/** Hitting a mob swaps in the holder's best weapon (D24). */
	private static void onAttack(AttackEntityEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator() && event.getTarget().isAttackable())
			BackpackTools.attack(player, packs(player), event.getTarget());
	}
}
