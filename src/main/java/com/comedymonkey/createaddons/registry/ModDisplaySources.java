package com.comedymonkey.createaddons.registry;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.content.cage.FarmDisplaySources;
import com.comedymonkey.createaddons.content.engine.MagmaEngineDisplaySources;
import com.comedymonkey.createaddons.content.line.LineDisplaySources;
import com.comedymonkey.createaddons.content.wellspring.WellspringDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;

import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Create Display Link sources: what our blocks can show on Display Boards, Nixie Tubes and signs. */
public final class ModDisplaySources {
	public static final DeferredRegister<DisplaySource> SOURCES =
		DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, ComedyMonkeysCreateAddons.MOD_ID);

	public static final DeferredHolder<DisplaySource, MagmaEngineDisplaySources.Lava> MAGMA_ENGINE_LAVA =
		SOURCES.register("magma_engine_lava", MagmaEngineDisplaySources.Lava::new);
	public static final DeferredHolder<DisplaySource, MagmaEngineDisplaySources.Output> MAGMA_ENGINE_OUTPUT =
		SOURCES.register("magma_engine_output", MagmaEngineDisplaySources.Output::new);
	public static final DeferredHolder<DisplaySource, com.comedymonkey.createaddons.content.electric.ClockworkDynamoDisplaySource> CLOCKWORK_DYNAMO_OUTPUT =
		SOURCES.register("clockwork_dynamo_output", com.comedymonkey.createaddons.content.electric.ClockworkDynamoDisplaySource::new);
	public static final DeferredHolder<DisplaySource, com.comedymonkey.createaddons.content.tube.ClockworkReceiverDisplaySource> CLOCKWORK_RECEIVER_ITEMS =
		SOURCES.register("clockwork_receiver_items", com.comedymonkey.createaddons.content.tube.ClockworkReceiverDisplaySource::new);
	public static final DeferredHolder<DisplaySource, WellspringDisplaySources.Fluid> WELLSPRING_FLUID =
		SOURCES.register("wellspring_fluid", WellspringDisplaySources.Fluid::new);
	public static final DeferredHolder<DisplaySource, WellspringDisplaySources.FillPercent> WELLSPRING_FILL =
		SOURCES.register("wellspring_fill", WellspringDisplaySources.FillPercent::new);
	public static final DeferredHolder<DisplaySource, WellspringDisplaySources.FillBar> WELLSPRING_FILL_BAR =
		SOURCES.register("wellspring_fill_bar", WellspringDisplaySources.FillBar::new);
	public static final DeferredHolder<DisplaySource, WellspringDisplaySources.Generation> WELLSPRING_GENERATION =
		SOURCES.register("wellspring_generation", WellspringDisplaySources.Generation::new);
	public static final DeferredHolder<DisplaySource, LineDisplaySources.Flow> LINE_METER_FLOW =
		SOURCES.register("line_meter_flow", LineDisplaySources.Flow::new);
	public static final DeferredHolder<DisplaySource, LineDisplaySources.Load> LINE_METER_LOAD =
		SOURCES.register("line_meter_load", LineDisplaySources.Load::new);
	public static final DeferredHolder<DisplaySource, LineDisplaySources.LoadBar> LINE_METER_LOAD_BAR =
		SOURCES.register("line_meter_load_bar", LineDisplaySources.LoadBar::new);

	public static final DeferredHolder<DisplaySource, FarmDisplaySources.Count> FARM_COUNT =
		SOURCES.register("farm_count", FarmDisplaySources.Count::new);
	public static final DeferredHolder<DisplaySource, FarmDisplaySources.Status> FARM_STATUS =
		SOURCES.register("farm_status", FarmDisplaySources.Status::new);
	public static final DeferredHolder<DisplaySource, FarmDisplaySources.Water> FARM_WATER =
		SOURCES.register("farm_water", FarmDisplaySources.Water::new);
	public static final DeferredHolder<DisplaySource, FarmDisplaySources.Containment> CAGE_CONTAINMENT =
		SOURCES.register("cage_containment", FarmDisplaySources.Containment::new);

	/** From common setup: which blocks offer which sources. */
	public static void bindBlocks() {
		DisplaySource.BY_BLOCK.add(ModBlocks.MAGMA_ENGINE.get(), MAGMA_ENGINE_LAVA.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.MAGMA_ENGINE.get(), MAGMA_ENGINE_OUTPUT.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.SUPERCHARGED_MAGMA_ENGINE.get(), MAGMA_ENGINE_LAVA.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.SUPERCHARGED_MAGMA_ENGINE.get(), MAGMA_ENGINE_OUTPUT.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.CLOCKWORK_DYNAMO.get(), CLOCKWORK_DYNAMO_OUTPUT.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.CLOCKWORK_RECEIVER.get(), CLOCKWORK_RECEIVER_ITEMS.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.WELLSPRING.get(), WELLSPRING_FLUID.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.WELLSPRING.get(), WELLSPRING_FILL.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.WELLSPRING.get(), WELLSPRING_FILL_BAR.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.WELLSPRING.get(), WELLSPRING_GENERATION.get());
		// every cage and tank: its count and status; water in the Flooded cages and tanks; the Netherite cage's field (D68)
		for (var farm : java.util.List.of(ModBlocks.MONSTER_CAGE, ModBlocks.BRASS_MONSTER_CAGE, ModBlocks.FLOODED_MONSTER_CAGE,
				ModBlocks.BRASS_FLOODED_MONSTER_CAGE, ModBlocks.NETHERITE_MONSTER_CAGE, ModBlocks.FISH_TANK, ModBlocks.BRASS_FISH_TANK)) {
			DisplaySource.BY_BLOCK.add(farm.get(), FARM_COUNT.get());
			DisplaySource.BY_BLOCK.add(farm.get(), FARM_STATUS.get());
		}
		for (var wet : java.util.List.of(ModBlocks.FLOODED_MONSTER_CAGE, ModBlocks.BRASS_FLOODED_MONSTER_CAGE, ModBlocks.FISH_TANK,
				ModBlocks.BRASS_FISH_TANK))
			DisplaySource.BY_BLOCK.add(wet.get(), FARM_WATER.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.NETHERITE_MONSTER_CAGE.get(), CAGE_CONTAINMENT.get());
		// the Villager Breeder: babies waiting, and what it's doing (spec D33)
		DisplaySource.BY_BLOCK.add(ModBlocks.VILLAGER_BREEDER.get(), FARM_COUNT.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.VILLAGER_BREEDER.get(), FARM_STATUS.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.VILLAGER_NURSERY.get(), FARM_COUNT.get());
		DisplaySource.BY_BLOCK.add(ModBlocks.VILLAGER_NURSERY.get(), FARM_STATUS.get());
		// a line with a Meter on it
		for (var line : java.util.List.of(ModBlocks.COPPER_FLUID_LINE, ModBlocks.BRASS_FLUID_LINE, ModBlocks.COPPER_POWER_LINE, ModBlocks.BRASS_POWER_LINE)) {
			DisplaySource.BY_BLOCK.add(line.get(), LINE_METER_FLOW.get());
			DisplaySource.BY_BLOCK.add(line.get(), LINE_METER_LOAD.get());
			DisplaySource.BY_BLOCK.add(line.get(), LINE_METER_LOAD_BAR.get());
		}
	}

	private ModDisplaySources() {}
}
