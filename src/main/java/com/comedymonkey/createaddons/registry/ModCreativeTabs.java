package com.comedymonkey.createaddons.registry;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.compat.sable.AeronauticsContent;
import com.comedymonkey.createaddons.compat.sable.SableCompat;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
	public static final DeferredRegister<CreativeModeTab> TABS =
		DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ComedyMonkeysCreateAddons.MOD_ID);

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
		() -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup." + ComedyMonkeysCreateAddons.MOD_ID))
			.icon(() -> new ItemStack(ModItems.COMEDYMONKEY_HEAD.get()))
			.displayItems((params, output) -> {
				output.accept(ModItems.WELLSPRING.get());
				output.accept(ModItems.UPGRADE_TEMPLATE.get());
				output.accept(ModItems.DRIP_TEMPLATE.get());
				output.accept(ModItems.WATER_UPGRADE.get());
				output.accept(ModItems.DRIPSTONE_UPGRADE.get());
				output.accept(ModItems.HONEY_UPGRADE.get());
				output.accept(ModItems.CHOCOLATE_UPGRADE.get());
				output.accept(ModItems.CAPACITY_UPGRADE.get());
				output.accept(ModItems.CHEST_UPGRADE_TEMPLATE.get());
				output.accept(ModItems.COPPER_CHEST_UPGRADE.get());
				output.accept(ModItems.IRON_CHEST_UPGRADE.get());
				output.accept(ModItems.GOLD_CHEST_UPGRADE.get());
				output.accept(ModItems.DIAMOND_CHEST_UPGRADE.get());
				output.accept(ModItems.NETHERITE_CHEST_UPGRADE.get());
				output.accept(ModItems.CRAFTING_BARREL.get());
				for (com.comedymonkey.createaddons.content.backpack.BackpackTier tier : com.comedymonkey.createaddons.content.backpack.BackpackTier.values())
					output.accept(tier.item());
				output.accept(ModItems.UPGRADE_BASE.get());
				ModItems.BACKPACK_UPGRADES.values().forEach(upgrade -> output.accept(upgrade.get()));
				output.accept(ModItems.ANDESITE_COBBLE_GENERATOR.get());
				output.accept(ModItems.WIRELESS_ANDESITE_COBBLE_GENERATOR.get());
				output.accept(ModItems.BRASS_COBBLE_GENERATOR.get());
				output.accept(ModItems.WIRELESS_BRASS_COBBLE_GENERATOR.get());
				output.accept(ModItems.ANDESITE_BASALT_GENERATOR.get());
				output.accept(ModItems.WIRELESS_ANDESITE_BASALT_GENERATOR.get());
				output.accept(ModItems.BRASS_BASALT_GENERATOR.get());
				output.accept(ModItems.WIRELESS_BRASS_BASALT_GENERATOR.get());
				output.accept(ModItems.ANDESITE_BLACKSTONE_GENERATOR.get());
				output.accept(ModItems.WIRELESS_ANDESITE_BLACKSTONE_GENERATOR.get());
				output.accept(ModItems.BRASS_BLACKSTONE_GENERATOR.get());
				output.accept(ModItems.WIRELESS_BRASS_BLACKSTONE_GENERATOR.get());
				output.accept(ModItems.TUFF_GENERATOR.get());
				output.accept(ModItems.WIRELESS_TUFF_GENERATOR.get());
				output.accept(ModItems.POINTED_DRIPSTONE_GENERATOR.get());
				output.accept(ModItems.WIRELESS_POINTED_DRIPSTONE_GENERATOR.get());
				output.accept(ModItems.AUTO_HARVESTER.get());
				output.accept(ModItems.ANIMAL_PEN.get());
				output.accept(ModItems.BRASS_ANIMAL_PEN.get());
				output.accept(ModItems.CAPTURE_BOTTLE.get());
				output.accept(ModItems.VILLAGER_BREEDER.get());
				output.accept(ModItems.VILLAGER_NURSERY.get());
				// a baby and an adult of each type with its own look
				for (var item : java.util.List.of(ModItems.BABY_VILLAGER, ModItems.VILLAGER))
					for (String type : com.comedymonkey.createaddons.content.breeder.VillagerItem.TYPES)
						output.accept(com.comedymonkey.createaddons.content.breeder.VillagerItem.of(item.get(),
							net.minecraft.core.registries.BuiltInRegistries.VILLAGER_TYPE.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(type))));
				output.accept(ModItems.MONSTER_CAGE.get());
				output.accept(ModItems.BRASS_MONSTER_CAGE.get());
				output.accept(ModItems.FLOODED_MONSTER_CAGE.get());
				output.accept(ModItems.BRASS_FLOODED_MONSTER_CAGE.get());
				output.accept(ModItems.NETHERITE_MONSTER_CAGE.get());
				output.accept(ModItems.IRON_JAR.get());
				output.accept(ModItems.NETHERITE_JAR.get());
				output.accept(ModItems.MONSTER_CHOW.get());
				output.accept(ModItems.FISH_TANK.get());
				output.accept(ModItems.BRASS_FISH_TANK.get());
				output.accept(ModItems.FISH_FOOD.get());
				output.accept(ModItems.CUCKOO_CLOCK.get());
				output.accept(ModItems.TRADE_BOT.get());
				output.accept(ModItems.TRADE_MASTER.get());
				output.accept(ModItems.TRADE_LEDGER.get());
				output.accept(ModItems.TRADE_BOARD.get());
				output.accept(ModItems.WINDING_KEY.get());
				output.accept(ModItems.MAINSPRING.get());
				output.accept(ModItems.SPRING_ENGINE.get());
				output.accept(ModItems.CLOCKWORK_JETPACK.get());
				output.accept(ModItems.NETHERITE_CLOCKWORK_JETPACK.get());
				output.accept(ModItems.JETPACK_WINDING_STATION.get());
				output.accept(ModItems.CATAPULT_BASE.get());
				output.accept(ModItems.SPRING_CRADLE.get());
				output.accept(ModItems.LAUNCH_TRACK.get());
				output.accept(ModItems.CLOCKWORK_JUGGERNAUT_SPAWN_EGG.get());
				// Helper Bot, plain and in every dye
				output.accept(ModItems.HELPER_BOT.get());
				for (net.minecraft.world.item.DyeColor dye : net.minecraft.world.item.DyeColor.values()) {
					net.minecraft.world.item.ItemStack dyed = new net.minecraft.world.item.ItemStack(ModItems.HELPER_BOT.get());
					dyed.set(ModDataComponents.HELPER_BOT_DYE.get(), dye);
					output.accept(dyed);
				}
				output.accept(ModItems.STRING_TANGLER.get());
				output.accept(ModItems.STONE_INFUSER.get());
				output.accept(ModItems.PRESSURE_CRUCIBLE.get());
				output.accept(ModItems.MAGMA_ENGINE.get());
				output.accept(ModItems.SUPERCHARGED_MAGMA_ENGINE.get());
				output.accept(ModItems.LAVA_GENERATOR.get());
				output.accept(ModItems.BATTERY.get());
				output.accept(ModItems.ELECTRIC_MOTOR.get());
				output.accept(ModItems.CLOCKWORK_DYNAMO.get());
				output.accept(ModItems.CLOCKWORK_RECEIVER.get());
				output.accept(ModItems.CLOCKWORK_TUBE.get());
				output.accept(ModItems.CLOCKWORK_INLET.get());
				output.accept(ModItems.BRASS_CLOCKWORK_INLET.get());
				output.accept(ModItems.FE_COIL.get());
				output.accept(ModItems.NETHERITE_SHEET.get());
				output.accept(ModItems.GEOTHERMAL_CONTROLLER.get());
				output.accept(ModItems.GEOTHERMAL_CASING.get());
				output.accept(ModItems.GEOTHERMAL_CORE.get());
				// the Pipez Covers are retired (Fluid and Power Lines replace them): placed ones keep working, no new ones
				output.accept(ModItems.INCINERATOR.get());
				output.accept(ModItems.COPPER_FLUID_LINE.get());
				output.accept(ModItems.BRASS_FLUID_LINE.get());
				output.accept(ModItems.COPPER_POWER_LINE.get());
				output.accept(ModItems.BRASS_POWER_LINE.get());
				output.accept(ModItems.LINE_POST.get());
				output.accept(ModItems.INTAKE.get());
				output.accept(ModItems.VALVE.get());
				output.accept(ModItems.FILTER.get());
				output.accept(ModItems.METER.get());
				output.accept(ModItems.SPLITTER.get());
				output.accept(ModItems.BREAKER.get());
				output.accept(ModItems.LIGHT_SWITCH.get());
				output.accept(ModItems.LIGHT_ASSEMBLY.get());
				output.accept(ModItems.CAST_IRON_LAMP_POST.get());
				output.accept(ModItems.STEEL_LAMP_POST.get());
				ModItems.LIGHTS.values().forEach(light -> output.accept(light.get()));
				output.accept(ModItems.LIGHT_STRIP.get());
				output.accept(ModItems.EDGE_LIGHT.get());
				output.accept(ModItems.FESTOON_LIGHTS.get());
				if (SableCompat.LOADED)
					AeronauticsContent.addToTab(output);
				output.accept(ModItems.EMERALD_DUST.get());
				output.accept(ModItems.NETHERITE_DUST.get());
				output.accept(ModItems.QUARTZ_DUST.get());
			})
			.build());

	private ModCreativeTabs() {}
}
