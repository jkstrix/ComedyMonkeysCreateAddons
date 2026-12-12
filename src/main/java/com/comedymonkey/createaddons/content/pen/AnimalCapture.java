package com.comedymonkey.createaddons.content.pen;

import java.util.UUID;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.registry.ModItems;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Catching animals for the Animal Pen: use a Capture Bottle on any animal (anything that breeds, modded ones too)
 * to get it as a Bottled Animal. Done in the interact event so it comes before the animal's own use (a horse would
 * otherwise be mounted). Someone else's tamed animal (pets, and horses, donkeys, llamas and camels) can't be taken,
 * nor one that is being ridden, and the entity type tag {@code comedymonkeysaddons:pen_blacklist} rules out any others.
 * Villagers too, adults and babies, kept whole (job, trades, level, name), for the Villager Breeder; never wandering
 * traders or zombie villagers, which aren't villagers to the game (villager breeder spec D12, D20).
 */
public final class AnimalCapture {
	public static final TagKey<EntityType<?>> BLACKLIST =
		TagKey.create(Registries.ENTITY_TYPE, ComedyMonkeysCreateAddons.asResource("pen_blacklist"));

	private AnimalCapture() {}

	public static boolean canCapture(@org.jetbrains.annotations.Nullable Player player, net.minecraft.world.entity.Entity target) {
		// Fish, squid and the like, for the Fish Tanks (axolotls are animals, and caught as one)
		if (target != null && !(target instanceof Animal) && target.isAlive() && !target.isVehicle()
			&& com.comedymonkey.createaddons.content.tank.TankRules.isTankCreature(target))
			return true;
		if (target instanceof net.minecraft.world.entity.npc.Villager villager)
			return villager.isAlive() && !villager.isVehicle() && !villager.isTrading() && !villager.getType().is(BLACKLIST);
		if (!(target instanceof Animal animal) || !animal.isAlive() || animal.getType().is(BLACKLIST) || animal.isVehicle())
			return false;
		// Horses and the like aren't TamableAnimals, but they have owners too
		UUID owner = animal instanceof OwnableEntity ownable ? ownable.getOwnerUUID() : null;
		// no player (a Dispenser): never someone's pet
		return owner == null || player != null && owner.equals(player.getUUID());
	}

	public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
		Player player = event.getEntity();
		ItemStack held = event.getItemStack();
		if (!held.is(ModItems.CAPTURE_BOTTLE.get()) || !canCapture(player, event.getTarget()))
			return;
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
		if (event.getLevel().isClientSide)
			return;
		ItemStack bottle = bottle(event.getLevel(), event.getTarget());
		if (!player.getAbilities().instabuild)
			held.shrink(1);
		player.getInventory().placeItemBackInInventory(bottle);
	}

	/** Takes the animal out of the world into a bottle (by hand or a Dispenser). */
	public static ItemStack bottle(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity animal) {
		// A villager gets out of bed and gives up its bed, job site and meeting point first, as dying would: a
		// discarded entity keeps them claimed for good
		if (animal instanceof net.minecraft.world.entity.npc.Villager villager) {
			if (villager.isSleeping())
				villager.stopSleeping();
			for (var memory : java.util.List.of(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME,
				net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE,
				net.minecraft.world.entity.ai.memory.MemoryModuleType.POTENTIAL_JOB_SITE,
				net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT))
				villager.releasePoi(memory);
		}
		ItemStack bottle = BottledAnimalItem.of(animal);
		// A removed animal never ticks its lead again, so it would just vanish
		if (animal instanceof net.minecraft.world.entity.Leashable leashable && leashable.isLeashed())
			leashable.dropLeash(true, true);
		animal.discard();
		level.playSound(null, animal.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1, 1);
		return bottle;
	}
}
