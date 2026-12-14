package com.comedymonkey.createaddons.registry;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.chest.ChestTier;
import com.comedymonkey.createaddons.content.chest.ChestUpgradeItem;
import com.comedymonkey.createaddons.content.chest.UpgradedBarrelItem;
import com.comedymonkey.createaddons.content.chest.CraftingBarrelItem;
import com.comedymonkey.createaddons.content.chest.UpgradedChestItem;
import com.comedymonkey.createaddons.content.line.Fitting;
import com.comedymonkey.createaddons.content.line.FittingItem;
import com.comedymonkey.createaddons.content.line.IntakeItem;
import com.comedymonkey.createaddons.content.line.LineTier;
import com.comedymonkey.createaddons.content.line.LineItem;
import com.comedymonkey.createaddons.content.line.PowerLineItem;
import com.comedymonkey.createaddons.content.pen.BottledAnimalItem;
import com.comedymonkey.createaddons.content.wellspring.WellspringUpgrade;
import com.comedymonkey.createaddons.content.wellspring.WellspringUpgradeItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.comedymonkey.createaddons.compat.pipez.cover.PipeCover;
import com.comedymonkey.createaddons.compat.pipez.cover.PipeCoverItem;
import com.comedymonkey.createaddons.content.tradebot.TradeBotItem;

public final class ModItems {
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ComedyMonkeysCreateAddons.MOD_ID);

	public static final DeferredItem<BlockItem> WELLSPRING = ITEMS.registerSimpleBlockItem(ModBlocks.WELLSPRING);

	/** Pick-block / carried form of an upgraded chest (tier in its block-state component). */
	public static final DeferredItem<UpgradedChestItem> UPGRADED_CHEST = ITEMS.register("upgraded_chest",
		() -> new UpgradedChestItem(ModBlocks.UPGRADED_CHEST.get(), new Item.Properties()));

	/** Creative tab icon only: ComedyMonkey's head, from their Minecraft skin. Not obtainable. */
	public static final DeferredItem<Item> COMEDYMONKEY_HEAD = ITEMS.registerSimpleItem("comedymonkey_head");

	/** Pick-block / carried form of an upgraded barrel (tier in its block-state component). */
	public static final DeferredItem<UpgradedBarrelItem> UPGRADED_BARREL = ITEMS.register("upgraded_barrel",
		() -> new UpgradedBarrelItem(ModBlocks.UPGRADED_BARREL.get(), new Item.Properties()));

	/** The Crafting Barrel (an upgraded one keeps its tier in its block-state component). */
	public static final DeferredItem<CraftingBarrelItem> CRAFTING_BARREL = ITEMS.register("crafting_barrel",
		() -> new CraftingBarrelItem(ModBlocks.CRAFTING_BARREL.get(), new Item.Properties()));

	public static final DeferredItem<BlockItem> PRESSURE_CRUCIBLE = ITEMS.registerSimpleBlockItem(ModBlocks.PRESSURE_CRUCIBLE);

	public static final DeferredItem<BlockItem> ANDESITE_COBBLE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.ANDESITE_COBBLE_GENERATOR);
	public static final DeferredItem<BlockItem> BRASS_COBBLE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_COBBLE_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_ANDESITE_COBBLE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_ANDESITE_COBBLE_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_BRASS_COBBLE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_BRASS_COBBLE_GENERATOR);
	public static final DeferredItem<BlockItem> ANDESITE_BASALT_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.ANDESITE_BASALT_GENERATOR);
	public static final DeferredItem<BlockItem> BRASS_BASALT_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_BASALT_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_ANDESITE_BASALT_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_ANDESITE_BASALT_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_BRASS_BASALT_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_BRASS_BASALT_GENERATOR);
	public static final DeferredItem<BlockItem> ANDESITE_BLACKSTONE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.ANDESITE_BLACKSTONE_GENERATOR);
	public static final DeferredItem<BlockItem> BRASS_BLACKSTONE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_BLACKSTONE_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_ANDESITE_BLACKSTONE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_ANDESITE_BLACKSTONE_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_BRASS_BLACKSTONE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_BRASS_BLACKSTONE_GENERATOR);
	public static final DeferredItem<BlockItem> AUTO_HARVESTER = ITEMS.registerSimpleBlockItem(ModBlocks.AUTO_HARVESTER);
	public static final DeferredItem<BlockItem> ANIMAL_PEN = ITEMS.registerSimpleBlockItem(ModBlocks.ANIMAL_PEN);
	public static final DeferredItem<BlockItem> BRASS_ANIMAL_PEN = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_ANIMAL_PEN);
	public static final DeferredItem<BlockItem> MONSTER_CAGE = ITEMS.registerSimpleBlockItem(ModBlocks.MONSTER_CAGE);
	public static final DeferredItem<BlockItem> BRASS_MONSTER_CAGE = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_MONSTER_CAGE);
	public static final DeferredItem<BlockItem> FLOODED_MONSTER_CAGE = ITEMS.registerSimpleBlockItem(ModBlocks.FLOODED_MONSTER_CAGE);
	public static final DeferredItem<BlockItem> BRASS_FLOODED_MONSTER_CAGE = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_FLOODED_MONSTER_CAGE);
	public static final DeferredItem<BlockItem> NETHERITE_MONSTER_CAGE = ITEMS.registerSimpleBlockItem(ModBlocks.NETHERITE_MONSTER_CAGE,
		new Item.Properties().fireResistant());
	/** Catches a monster for the cages (not the Wither); stacks to 16 empty, 1 filled. */
	public static final DeferredItem<com.comedymonkey.createaddons.content.cage.MonsterJarItem> IRON_JAR = ITEMS.register("iron_jar",
		() -> new com.comedymonkey.createaddons.content.cage.MonsterJarItem(new Item.Properties().stacksTo(16), false));
	/** Catches the Wither, for the Netherite cage only. Fireproof. */
	public static final DeferredItem<com.comedymonkey.createaddons.content.cage.MonsterJarItem> NETHERITE_JAR = ITEMS.register("netherite_jar",
		() -> new com.comedymonkey.createaddons.content.cage.MonsterJarItem(new Item.Properties().stacksTo(16).fireResistant(), true));
	public static final DeferredItem<BlockItem> VILLAGER_BREEDER = ITEMS.registerSimpleBlockItem(ModBlocks.VILLAGER_BREEDER);
	public static final DeferredItem<BlockItem> VILLAGER_NURSERY = ITEMS.registerSimpleBlockItem(ModBlocks.VILLAGER_NURSERY);
	/** A newborn villager from a Villager Breeder, of its parents' type; a player lets it out. One a stack. */
	public static final DeferredItem<com.comedymonkey.createaddons.content.breeder.VillagerItem> BABY_VILLAGER = ITEMS.register("baby_villager",
		() -> new com.comedymonkey.createaddons.content.breeder.VillagerItem(new Item.Properties().stacksTo(1), true));
	/** A jobless adult villager, of its type; a player lets it out, or it's a Villager Breeder's parent. One a stack. */
	public static final DeferredItem<com.comedymonkey.createaddons.content.breeder.VillagerItem> VILLAGER = ITEMS.register("villager",
		() -> new com.comedymonkey.createaddons.content.breeder.VillagerItem(new Item.Properties().stacksTo(1), false));
	public static final DeferredItem<BlockItem> FISH_TANK = ITEMS.registerSimpleBlockItem(ModBlocks.FISH_TANK);
	public static final DeferredItem<BlockItem> BRASS_FISH_TANK = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_FISH_TANK);
	/** What the Fish Tanks' creatures eat; it breeds axolotls, and fish follow it. */
	public static final DeferredItem<Item> FISH_FOOD = ITEMS.registerSimpleItem("fish_food");
	/** What the cages' monsters eat. Edible, badly. */
	public static final DeferredItem<com.comedymonkey.createaddons.content.cage.MonsterChowItem> MONSTER_CHOW = ITEMS.register("monster_chow",
		() -> new com.comedymonkey.createaddons.content.cage.MonsterChowItem(new Item.Properties()));
	public static final DeferredItem<BlockItem> CUCKOO_CLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.CUCKOO_CLOCK);
	/** Trade Bot on his station, as one item (D27). */
	public static final DeferredItem<com.comedymonkey.createaddons.content.helperbot.HelperBotItem> HELPER_BOT = ITEMS.register("helper_bot",
		() -> new com.comedymonkey.createaddons.content.helperbot.HelperBotItem(ModBlocks.HELPER_BOT.get(), new Item.Properties()));

	public static final DeferredItem<TradeBotItem> TRADE_BOT = ITEMS.register("trade_bot",
		() -> new TradeBotItem(ModBlocks.TRADE_BOT.get(), new Item.Properties().stacksTo(1)));

	/** The Trade Master on his station, as one item (design/specs/trade-master.md D16). */
	public static final DeferredItem<TradeBotItem> TRADE_MASTER = ITEMS.register("trade_master",
		() -> new TradeBotItem(ModBlocks.TRADE_MASTER.get(), new Item.Properties().stacksTo(1)));

	/** The Clockwork Juggernaut's spring, his only guaranteed drop (D30): the heart of the Spring Engine. */
	public static final DeferredItem<Item> MAINSPRING = ITEMS.registerSimpleItem("mainspring",
		new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant());

	public static final DeferredItem<DeferredSpawnEggItem> CLOCKWORK_JUGGERNAUT_SPAWN_EGG = ITEMS.register("clockwork_juggernaut_spawn_egg",
		() -> new DeferredSpawnEggItem(ModEntities.CLOCKWORK_JUGGERNAUT, 0x232629, 0x4f8fae, new Item.Properties()));
	/** Catches an animal for the Animal Pens; given back when the animal is let out. Stacks while empty. */
	public static final DeferredItem<Item> CAPTURE_BOTTLE = ITEMS.registerSimpleItem("capture_bottle");
	/** An animal caught in a Capture Bottle, for the Animal Pens. One a stack: each holds its own animal. */
	public static final DeferredItem<BottledAnimalItem> BOTTLED_ANIMAL = ITEMS.register("bottled_animal",
		() -> new BottledAnimalItem(new Item.Properties().stacksTo(1)));

	public static final DeferredItem<BlockItem> INCINERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.INCINERATOR);
	public static final DeferredItem<LineItem> COPPER_FLUID_LINE = ITEMS.register("copper_fluid_line",
		() -> new LineItem(ModBlocks.COPPER_FLUID_LINE.get(), new Item.Properties()));
	public static final DeferredItem<LineItem> BRASS_FLUID_LINE = ITEMS.register("brass_fluid_line",
		() -> new LineItem(ModBlocks.BRASS_FLUID_LINE.get(), new Item.Properties()));
	/** Clipped onto a Fluid Line's side facing a tank, it draws the tank's fluid into the line. */
	public static final DeferredItem<IntakeItem> INTAKE = ITEMS.register("intake", () -> new IntakeItem(new Item.Properties()));
	/** Placed, a wire on the face; on a Line Post's insulators, a hanging span. */
	public static final DeferredItem<PowerLineItem> COPPER_POWER_LINE = ITEMS.register("copper_power_line",
		() -> new PowerLineItem(ModBlocks.COPPER_POWER_LINE.get(), LineTier.COPPER, new Item.Properties()));
	public static final DeferredItem<PowerLineItem> BRASS_POWER_LINE = ITEMS.register("brass_power_line",
		() -> new PowerLineItem(ModBlocks.BRASS_POWER_LINE.get(), LineTier.BRASS, new Item.Properties()));
	public static final DeferredItem<BlockItem> LINE_POST = ITEMS.registerSimpleBlockItem(ModBlocks.LINE_POST);
	// the fittings that clip round a straight piece of line
	public static final DeferredItem<FittingItem> VALVE = ITEMS.register("valve", () -> new FittingItem(Fitting.VALVE, new Item.Properties()));
	public static final DeferredItem<FittingItem> FILTER = ITEMS.register("filter", () -> new FittingItem(Fitting.FILTER, new Item.Properties()));
	public static final DeferredItem<FittingItem> METER = ITEMS.register("meter", () -> new FittingItem(Fitting.METER, new Item.Properties()));
	public static final DeferredItem<FittingItem> SPLITTER = ITEMS.register("splitter", () -> new FittingItem(Fitting.SPLITTER, new Item.Properties()));
	public static final DeferredItem<FittingItem> BREAKER = ITEMS.register("breaker", () -> new FittingItem(Fitting.BREAKER, new Item.Properties()));
	/** Electric Lights: a wall-plate switch that clips onto a Power Line (a Breaker by hand, without redstone or tier joins). */
	public static final DeferredItem<FittingItem> LIGHT_SWITCH = ITEMS.register("light_switch", () -> new FittingItem(Fitting.SWITCH, new Item.Properties()));
	public static final DeferredItem<BlockItem> STRING_TANGLER = ITEMS.registerSimpleBlockItem(ModBlocks.STRING_TANGLER);
	public static final DeferredItem<BlockItem> STONE_INFUSER = ITEMS.registerSimpleBlockItem(ModBlocks.STONE_INFUSER);
	public static final DeferredItem<BlockItem> TUFF_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.TUFF_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_TUFF_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_TUFF_GENERATOR);
	public static final DeferredItem<BlockItem> POINTED_DRIPSTONE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.POINTED_DRIPSTONE_GENERATOR);
	public static final DeferredItem<BlockItem> WIRELESS_POINTED_DRIPSTONE_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.WIRELESS_POINTED_DRIPSTONE_GENERATOR);
	public static final DeferredItem<BlockItem> MAGMA_ENGINE = ITEMS.registerSimpleBlockItem(ModBlocks.MAGMA_ENGINE);
	public static final DeferredItem<BlockItem> SUPERCHARGED_MAGMA_ENGINE =
		ITEMS.registerSimpleBlockItem(ModBlocks.SUPERCHARGED_MAGMA_ENGINE);
	public static final DeferredItem<BlockItem> ELECTRIC_MOTOR = ITEMS.registerSimpleBlockItem(ModBlocks.ELECTRIC_MOTOR);
	public static final DeferredItem<BlockItem> CLOCKWORK_DYNAMO = ITEMS.registerSimpleBlockItem(ModBlocks.CLOCKWORK_DYNAMO);
	public static final DeferredItem<BlockItem> CLOCKWORK_TUBE = ITEMS.registerSimpleBlockItem(ModBlocks.CLOCKWORK_TUBE);
	public static final DeferredItem<BlockItem> CLOCKWORK_INLET = ITEMS.registerSimpleBlockItem(ModBlocks.CLOCKWORK_INLET);
	public static final DeferredItem<BlockItem> BRASS_CLOCKWORK_INLET = ITEMS.registerSimpleBlockItem(ModBlocks.BRASS_CLOCKWORK_INLET);
	public static final DeferredItem<BlockItem> CLOCKWORK_RECEIVER = ITEMS.registerSimpleBlockItem(ModBlocks.CLOCKWORK_RECEIVER);
	public static final DeferredItem<BlockItem> LAVA_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.LAVA_GENERATOR);
	public static final DeferredItem<com.comedymonkey.createaddons.content.juggernaut.SpringEngineItem> SPRING_ENGINE = ITEMS.register("spring_engine",
		() -> new com.comedymonkey.createaddons.content.juggernaut.SpringEngineItem(ModBlocks.SPRING_ENGINE.get(), new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
	public static final DeferredItem<BlockItem> WINDING_KEY = ITEMS.registerSimpleBlockItem(ModBlocks.WINDING_KEY, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
	/** The Mainspring on your back (jetpack spec): a Copper Backtank's armour; the Netherite one a Netherite Backtank's, fire-proof (D19, D20). */
	public static final DeferredItem<com.comedymonkey.createaddons.content.jetpack.ClockworkJetpackItem> CLOCKWORK_JETPACK = ITEMS.register("clockwork_jetpack",
		() -> new com.comedymonkey.createaddons.content.jetpack.ClockworkJetpackItem(com.simibubi.create.content.equipment.armor.AllArmorMaterials.COPPER, new Item.Properties().rarity(Rarity.EPIC)));
	public static final DeferredItem<com.comedymonkey.createaddons.content.jetpack.ClockworkJetpackItem> NETHERITE_CLOCKWORK_JETPACK = ITEMS.register("netherite_clockwork_jetpack",
		() -> new com.comedymonkey.createaddons.content.jetpack.ClockworkJetpackItem(net.minecraft.world.item.ArmorMaterials.NETHERITE, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
	public static final DeferredItem<BlockItem> JETPACK_WINDING_STATION = ITEMS.registerSimpleBlockItem(ModBlocks.JETPACK_WINDING_STATION);
	public static final DeferredItem<BlockItem> CATAPULT_BASE = ITEMS.registerSimpleBlockItem(ModBlocks.CATAPULT_BASE);
	public static final DeferredItem<BlockItem> SPRING_CRADLE = ITEMS.registerSimpleBlockItem(ModBlocks.SPRING_CRADLE);
	public static final DeferredItem<BlockItem> LAUNCH_TRACK = ITEMS.registerSimpleBlockItem(ModBlocks.LAUNCH_TRACK);
	public static final DeferredItem<com.comedymonkey.createaddons.content.electric.BatteryItem> BATTERY = ITEMS.register("battery",
		() -> new com.comedymonkey.createaddons.content.electric.BatteryItem(ModBlocks.BATTERY.get(), new Item.Properties()));
	public static final DeferredItem<BlockItem> GEOTHERMAL_CASING = ITEMS.registerSimpleBlockItem(ModBlocks.GEOTHERMAL_CASING);
	public static final DeferredItem<BlockItem> GEOTHERMAL_CORE = ITEMS.registerSimpleBlockItem(ModBlocks.GEOTHERMAL_CORE);
	public static final DeferredItem<BlockItem> GEOTHERMAL_CONTROLLER =
		ITEMS.registerSimpleBlockItem(ModBlocks.GEOTHERMAL_CONTROLLER);

	/** Electric Lights: the Light Assembly every light is cut from in a stonecutter (D23), and the lights themselves. */
	public static final DeferredItem<Item> LIGHT_ASSEMBLY = ITEMS.registerSimpleItem("light_assembly");
	public static final DeferredItem<BlockItem> LIGHT_STRIP = ITEMS.registerSimpleBlockItem(ModBlocks.LIGHT_STRIP);
	public static final DeferredItem<com.comedymonkey.createaddons.content.light.FestoonItem> FESTOON_LIGHTS = ITEMS.register("festoon_lights",
		() -> new com.comedymonkey.createaddons.content.light.FestoonItem(new Item.Properties()));
	public static final DeferredItem<BlockItem> CAST_IRON_LAMP_POST = ITEMS.registerSimpleBlockItem(ModBlocks.CAST_IRON_LAMP_POST);
	public static final DeferredItem<BlockItem> STEEL_LAMP_POST = ITEMS.registerSimpleBlockItem(ModBlocks.STEEL_LAMP_POST);
	public static final DeferredItem<com.comedymonkey.createaddons.content.light.EdgeLightItem> EDGE_LIGHT = ITEMS.register("edge_light",
		() -> new com.comedymonkey.createaddons.content.light.EdgeLightItem(ModBlocks.EDGE_LIGHT.get(), new Item.Properties()));
	public static final java.util.Map<com.comedymonkey.createaddons.content.light.LightKind, DeferredItem<BlockItem>> LIGHTS = registerLights();

	private static java.util.Map<com.comedymonkey.createaddons.content.light.LightKind, DeferredItem<BlockItem>> registerLights() {
		var out = new java.util.EnumMap<com.comedymonkey.createaddons.content.light.LightKind, DeferredItem<BlockItem>>(
			com.comedymonkey.createaddons.content.light.LightKind.class);
		for (var kind : com.comedymonkey.createaddons.content.light.LightKind.values())
			out.put(kind, ITEMS.registerSimpleBlockItem(ModBlocks.LIGHTS.get(kind)));
		return java.util.Collections.unmodifiableMap(out);
	}

	/** Small chance from crushing cobblestone; nine are pressed into an Emerald. */
	public static final DeferredItem<Item> EMERALD_DUST = ITEMS.registerSimpleItem("emerald_dust");
	/** Trade Bot's FE part (D56), for later electric machines too. */
	public static final DeferredItem<Item> FE_COIL = ITEMS.registerSimpleItem("fe_coil");
	/** One more of Create's sheets: a netherite ingot through the Mechanical Press (design/specs/trade-master.md D38). */
	public static final DeferredItem<Item> NETHERITE_SHEET = ITEMS.registerSimpleItem("netherite_sheet", new Item.Properties().fireResistant());
	/** The Trade Master's account book, the heart of his upgrade (D27): made by sequenced assembly. */
	public static final DeferredItem<Item> TRADE_LEDGER = ITEMS.registerSimpleItem("trade_ledger", new Item.Properties().stacksTo(16));
	/** Hung on a chest's face, it's one of the Trade Master's chests (D41); cheap, as you need one per chest (H4). */
	public static final DeferredItem<com.comedymonkey.createaddons.content.tradebot.board.TradeBoardItem> TRADE_BOARD = ITEMS.register("trade_board",
		() -> new com.comedymonkey.createaddons.content.tradebot.board.TradeBoardItem(new Item.Properties()));
	/** Pipez Covers: copycat-style covers for Pipez pipes (they only do anything with Pipez installed). */
	public static final DeferredItem<PipeCoverItem> SNUG_PIPEZ_COVER = ITEMS.registerItem("snug_pipez_cover",
		p -> new PipeCoverItem(p, PipeCover.Kind.SNUG));
	public static final DeferredItem<PipeCoverItem> FULL_PIPEZ_COVER = ITEMS.registerItem("full_pipez_cover",
		p -> new PipeCoverItem(p, PipeCover.Kind.FULL));

	/** Small chance from crushing netherrack; nine are pressed into Netherite Scrap. */
	public static final DeferredItem<Item> NETHERITE_DUST = ITEMS.registerSimpleItem("netherite_dust",
		new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON));

	/** Small chance from crushing netherrack or blackstone; pressed into Nether Quartz. */
	public static final DeferredItem<Item> QUARTZ_DUST = ITEMS.registerSimpleItem("quartz_dust");

	/** Common base for every Wellspring upgrade. */
	public static final DeferredItem<Item> UPGRADE_TEMPLATE = ITEMS.registerSimpleItem("upgrade_template");

	/** Upgrade Template with two dripstones; a spout fills it with water or lava to make the Wellspring upgrades. */
	public static final DeferredItem<Item> DRIP_TEMPLATE = ITEMS.registerSimpleItem("drip_template",
		new Item.Properties().stacksTo(16));

	public static final DeferredItem<WellspringUpgradeItem> WATER_UPGRADE = ITEMS.register("water_upgrade",
		() -> new WellspringUpgradeItem(WellspringUpgrade.WATER, new Item.Properties().stacksTo(16)));

	public static final DeferredItem<WellspringUpgradeItem> DRIPSTONE_UPGRADE = ITEMS.register("dripstone_upgrade",
		() -> new WellspringUpgradeItem(WellspringUpgrade.DRIPSTONE, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

	public static final DeferredItem<WellspringUpgradeItem> HONEY_UPGRADE = ITEMS.register("honey_upgrade",
		() -> new WellspringUpgradeItem(WellspringUpgrade.HONEY, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

	public static final DeferredItem<WellspringUpgradeItem> CHOCOLATE_UPGRADE = ITEMS.register("chocolate_upgrade",
		() -> new WellspringUpgradeItem(WellspringUpgrade.CHOCOLATE, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

	public static final DeferredItem<WellspringUpgradeItem> CAPACITY_UPGRADE = ITEMS.register("capacity_upgrade",
		() -> new WellspringUpgradeItem(WellspringUpgrade.CAPACITY, new Item.Properties().stacksTo(16)));

	// Chest upgrades: Upgrade Template -> Chest Upgrade Template -> Copper -> Iron -> Gold -> Diamond
	public static final DeferredItem<Item> CHEST_UPGRADE_TEMPLATE = ITEMS.registerSimpleItem("chest_upgrade_template");

	public static final DeferredItem<ChestUpgradeItem> COPPER_CHEST_UPGRADE = ITEMS.register("copper_chest_upgrade",
		() -> new ChestUpgradeItem(ChestTier.COPPER, new Item.Properties().stacksTo(16)));

	public static final DeferredItem<ChestUpgradeItem> IRON_CHEST_UPGRADE = ITEMS.register("iron_chest_upgrade",
		() -> new ChestUpgradeItem(ChestTier.IRON, new Item.Properties().stacksTo(16)));

	public static final DeferredItem<ChestUpgradeItem> GOLD_CHEST_UPGRADE = ITEMS.register("gold_chest_upgrade",
		() -> new ChestUpgradeItem(ChestTier.GOLD, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

	public static final DeferredItem<ChestUpgradeItem> DIAMOND_CHEST_UPGRADE = ITEMS.register("diamond_chest_upgrade",
		() -> new ChestUpgradeItem(ChestTier.DIAMOND, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

	/** Smithed from a Diamond Chest Upgrade with a netherite ingot; survives fire and lava like netherite gear. */
	public static final DeferredItem<ChestUpgradeItem> NETHERITE_CHEST_UPGRADE = ITEMS.register("netherite_chest_upgrade",
		() -> new ChestUpgradeItem(ChestTier.NETHERITE, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

	// Transitional items for the sequenced assembly recipes
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_TRADE_LEDGER = ITEMS.register(
		"incomplete_trade_ledger", () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_UPGRADE_TEMPLATE = ITEMS.register(
		"incomplete_upgrade_template", () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_WATER_UPGRADE = ITEMS.register(
		"incomplete_water_upgrade", () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_DRIPSTONE_UPGRADE = ITEMS.register(
		"incomplete_dripstone_upgrade", () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_CAPACITY_UPGRADE = ITEMS.register(
		"incomplete_capacity_upgrade", () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_DRIP_TEMPLATE = incomplete("drip_template");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_HONEY_UPGRADE = incomplete("honey_upgrade");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_CHOCOLATE_UPGRADE = incomplete("chocolate_upgrade");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_CHEST_UPGRADE_TEMPLATE = incomplete("chest_upgrade_template");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_COPPER_CHEST_UPGRADE = incomplete("copper_chest_upgrade");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_IRON_CHEST_UPGRADE = incomplete("iron_chest_upgrade");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_GOLD_CHEST_UPGRADE = incomplete("gold_chest_upgrade");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_DIAMOND_CHEST_UPGRADE = incomplete("diamond_chest_upgrade");
	/** Stack Upgrade II on its way through sequenced assembly (D52). */
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_STACK_UPGRADE_2 = incomplete("stack_upgrade_2");

	// The Backpack (backpack spec): five tiers, the Netherite one fireproof (D49), worn in the chest slot without Curios
	public static final DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackItem> BACKPACK = backpack(ModBlocks.BACKPACK, com.comedymonkey.createaddons.content.backpack.BackpackTier.PLAIN);
	public static final DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackItem> ANDESITE_BACKPACK = backpack(ModBlocks.ANDESITE_BACKPACK, com.comedymonkey.createaddons.content.backpack.BackpackTier.ANDESITE);
	public static final DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackItem> COPPER_BACKPACK = backpack(ModBlocks.COPPER_BACKPACK, com.comedymonkey.createaddons.content.backpack.BackpackTier.COPPER);
	public static final DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackItem> BRASS_BACKPACK = backpack(ModBlocks.BRASS_BACKPACK, com.comedymonkey.createaddons.content.backpack.BackpackTier.BRASS);
	public static final DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackItem> NETHERITE_BACKPACK = backpack(ModBlocks.NETHERITE_BACKPACK, com.comedymonkey.createaddons.content.backpack.BackpackTier.NETHERITE);

	private static DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackItem> backpack(
		net.neoforged.neoforge.registries.DeferredBlock<com.comedymonkey.createaddons.content.backpack.BackpackBlock> block,
		com.comedymonkey.createaddons.content.backpack.BackpackTier tier) {
		return ITEMS.register(block.getId().getPath(), () -> {
			Item.Properties properties = new Item.Properties().stacksTo(1);
			if (tier.fireproof())
				properties.fireResistant();
			return new com.comedymonkey.createaddons.content.backpack.BackpackItem(block.get(), tier, properties);
		});
	}

	/** The Upgrade Base every backpack upgrade is built on (D52). */
	public static final DeferredItem<Item> UPGRADE_BASE = ITEMS.registerSimpleItem("upgrade_base");

	/** The backpack upgrades, by kind (D34). */
	public static final java.util.Map<com.comedymonkey.createaddons.content.backpack.UpgradeKind,
		DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackUpgradeItem>> BACKPACK_UPGRADES = backpackUpgrades();

	private static java.util.Map<com.comedymonkey.createaddons.content.backpack.UpgradeKind,
		DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackUpgradeItem>> backpackUpgrades() {
		java.util.Map<com.comedymonkey.createaddons.content.backpack.UpgradeKind, DeferredItem<com.comedymonkey.createaddons.content.backpack.BackpackUpgradeItem>> map =
			new java.util.EnumMap<>(com.comedymonkey.createaddons.content.backpack.UpgradeKind.class);
		for (com.comedymonkey.createaddons.content.backpack.UpgradeKind kind : com.comedymonkey.createaddons.content.backpack.UpgradeKind.values())
			map.put(kind, ITEMS.register(kind.itemId(), () -> new com.comedymonkey.createaddons.content.backpack.BackpackUpgradeItem(kind, new Item.Properties())));
		return java.util.Collections.unmodifiableMap(map);
	}

	private static DeferredItem<SequencedAssemblyItem> incomplete(String name) {
		return ITEMS.register("incomplete_" + name, () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));
	}

	private ModItems() {}
}
