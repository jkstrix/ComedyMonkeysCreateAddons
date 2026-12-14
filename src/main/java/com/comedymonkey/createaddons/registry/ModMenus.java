package com.comedymonkey.createaddons.registry;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.chest.LargeUpgradedChestMenu;
import com.comedymonkey.createaddons.content.chest.UpgradedChestMenu;
import com.comedymonkey.createaddons.content.harvester.AutoHarvesterMenu;
import com.comedymonkey.createaddons.content.pen.AnimalPenMenu;
import com.comedymonkey.createaddons.content.wellspring.WellspringMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
	public static final DeferredRegister<MenuType<?>> MENUS =
		DeferredRegister.create(Registries.MENU, ComedyMonkeysCreateAddons.MOD_ID);

	public static final DeferredHolder<MenuType<?>, MenuType<WellspringMenu>> WELLSPRING =
		MENUS.register("wellspring", () -> IMenuTypeExtension.create(WellspringMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<UpgradedChestMenu>> UPGRADED_CHEST =
		MENUS.register("upgraded_chest", () -> IMenuTypeExtension.create(UpgradedChestMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<LargeUpgradedChestMenu>> LARGE_UPGRADED_CHEST =
		MENUS.register("large_upgraded_chest", () -> IMenuTypeExtension.create(LargeUpgradedChestMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu>> CRAFTING_BARREL =
		MENUS.register("crafting_barrel", () -> IMenuTypeExtension.create(com.comedymonkey.createaddons.content.chest.CraftingBarrelMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<AutoHarvesterMenu>> AUTO_HARVESTER =
		MENUS.register("auto_harvester", () -> IMenuTypeExtension.create(AutoHarvesterMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<AnimalPenMenu>> ANIMAL_PEN =
		MENUS.register("animal_pen", () -> IMenuTypeExtension.create(AnimalPenMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<com.comedymonkey.createaddons.content.cage.MonsterCageMenu>> MONSTER_CAGE =
		MENUS.register("monster_cage", () -> IMenuTypeExtension.create(com.comedymonkey.createaddons.content.cage.MonsterCageMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<com.comedymonkey.createaddons.content.breeder.VillagerBreederMenu>> VILLAGER_BREEDER =
		MENUS.register("villager_breeder", () -> IMenuTypeExtension.create(com.comedymonkey.createaddons.content.breeder.VillagerBreederMenu::new));
	public static final DeferredHolder<MenuType<?>, MenuType<com.comedymonkey.createaddons.content.breeder.VillagerNurseryMenu>> VILLAGER_NURSERY =
		MENUS.register("villager_nursery", () -> IMenuTypeExtension.create(com.comedymonkey.createaddons.content.breeder.VillagerNurseryMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<com.comedymonkey.createaddons.content.tank.FishTankMenu>> FISH_TANK =
		MENUS.register("fish_tank", () -> IMenuTypeExtension.create(com.comedymonkey.createaddons.content.tank.FishTankMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<com.comedymonkey.createaddons.content.dripstone.PointedDripstoneGeneratorMenu>> POINTED_DRIPSTONE_GENERATOR =
		MENUS.register("pointed_dripstone_generator", () -> IMenuTypeExtension.create(com.comedymonkey.createaddons.content.dripstone.PointedDripstoneGeneratorMenu::new));

	public static final DeferredHolder<MenuType<?>, MenuType<com.comedymonkey.createaddons.content.backpack.BackpackMenu>> BACKPACK =
		MENUS.register("backpack", () -> IMenuTypeExtension.create(com.comedymonkey.createaddons.content.backpack.BackpackMenu::new));

	private ModMenus() {}
}
