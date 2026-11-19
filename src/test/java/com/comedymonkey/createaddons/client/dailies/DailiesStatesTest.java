package com.comedymonkey.createaddons.client.dailies;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.comedymonkey.createaddons.client.PowerRates;
import com.comedymonkey.createaddons.network.SplitterInfoPayload;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * What Dailies' recordings keep of our screens and overlays: each state reads back as it was written, whole, so a
 * screen or overlay is drawn in playback as the recorder saw it.
 */
class DailiesStatesTest {
	private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
	private static final PowerRates RATES = new PowerRates(0.0625, 0.8, 1024, 46080, 294912, 90, 250);

	@Test
	void machineScreensReadBack() {
		DailiesStates.Motor motor = new DailiesStates.Motor(128, 16384, true, RATES);
		assertEquals(motor, DailiesStates.readMotor(DailiesStates.motor(motor)));
		DailiesStates.Dynamo dynamo = new DailiesStates.Dynamo(4096, 16384, RATES);
		assertEquals(dynamo, DailiesStates.readDynamo(DailiesStates.dynamo(dynamo)));
		DailiesStates.Turbine turbine = new DailiesStates.Turbine(10, 6, RATES);
		assertEquals(turbine, DailiesStates.readTurbine(DailiesStates.turbine(turbine)));
	}

	@Test
	void stationsReadBack() {
		DailiesStates.Station station = new DailiesStates.Station(new BlockPos(-120, 64, 3000).asLong(), 72000, 3);
		assertEquals(station, DailiesStates.readStation(DailiesStates.station(station)));
	}

	/** What the server said of a splitter (named branches among them) and the priorities being set. */
	@Test
	void splitterReadsBack() {
		SplitterInfoPayload info = new SplitterInfoPayload(new BlockPos(5, -60, 9), List.of(
			new SplitterInfoPayload.Row(Direction.EAST, 2, Component.literal("Electric Motor"), 0, null, 0, false),
			new SplitterInfoPayload.Row(Direction.NORTH, 0, null, 1, Component.translatable("block.comedymonkeysaddons.lava_generator"), 1, true)),
			1024, 2048, 1024, true);
		DailiesStates.Splitter splitter = new DailiesStates.Splitter(info, new byte[] {1, 1, 0, 1, 1, 2});
		assertEquals(splitter, DailiesStates.readSplitter(DailiesStates.splitter(splitter, REGISTRIES), REGISTRIES));
	}

	/** The gauge's mode is one of the three it shows, or none. */
	@Test
	void gaugeReadsBack() {
		DailiesStates.Gauge wings = new DailiesStates.Gauge("comedymonkeysaddons:clockwork_jetpack", 0.42f, "wings", -70, 4, 1.5f);
		assertEquals(wings, DailiesStates.readGauge(DailiesStates.gauge(wings)));
		DailiesStates.Gauge plain = new DailiesStates.Gauge("comedymonkeysaddons:netherite_clockwork_jetpack", 1, null, 4, -24, 1);
		assertEquals(plain, DailiesStates.readGauge(DailiesStates.gauge(plain)));
		assertNull(DailiesStates.readGauge(DailiesStates.gauge(plain)).mode());
	}

	/** The box's lines with their styles, and a trade as the trading screen shows it. Looked at past the fade is the fade. */
	@Test
	void villagerGogglesReadBack() {
		MerchantOffer offer = new MerchantOffer(new ItemCost(Items.EMERALD, 3), Optional.of(new ItemCost(Items.BOOK, 1)), new ItemStack(Items.SHEARS),
			2, 12, 5, 0.05f);
		DailiesStates.Goggles goggles = new DailiesStates.Goggles(List.of(Component.literal("    Librarian"),
			Component.translatable("goggles.comedymonkeysaddons.villager.none").withStyle(ChatFormatting.GRAY)), List.of(offer), 300);
		DailiesStates.Goggles read = DailiesStates.readGoggles(DailiesStates.goggles(goggles, REGISTRIES), REGISTRIES);
		assertEquals(goggles.lines(), read.lines());
		assertEquals(DailiesStates.FADE_TICKS, read.hoverTicks());
		assertEquals(1, read.trades().size());
		MerchantOffer back = read.trades().get(0);
		assertTrue(ItemStack.matches(offer.getCostA(), back.getCostA()));
		assertTrue(ItemStack.matches(offer.getCostB(), back.getCostB()));
		assertTrue(ItemStack.matches(offer.getResult(), back.getResult()));
		assertEquals(offer.getUses(), back.getUses());
		assertEquals(offer.getMaxUses(), back.getMaxUses());
	}

	@Test
	void hiddenLinesAndStatusReadBack() {
		long[] positions = {new BlockPos(3, -60, 9).asLong(), new BlockPos(-30, 70, 12).asLong()};
		assertArrayEquals(positions, DailiesStates.readHiddenLines(DailiesStates.hiddenLines(new DailiesStates.HiddenLines(positions))).positions());
		DailiesStates.Status status = new DailiesStates.Status(Component.translatable("message.comedymonkeysaddons.trade_bot.picking"), 41);
		assertEquals(status, DailiesStates.readStatus(DailiesStates.status(status, REGISTRIES), REGISTRIES));
	}
}
