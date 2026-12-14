package com.comedymonkey.createaddons.client.dailies;

import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.client.ClockworkDynamoScreen;
import com.comedymonkey.createaddons.client.ElectricMotorScreen;
import com.comedymonkey.createaddons.client.GeothermalTurbineScreen;
import com.comedymonkey.createaddons.client.SplitterScreen;
import com.comedymonkey.createaddons.client.tradebot.TradeBotStationScreen;
import com.comedymonkey.createaddons.client.tradebot.TradeMasterStationScreen;

import comedymonkey.dailies.api.compat.Claims;
import comedymonkey.dailies.api.compat.DailiesCompat;
import comedymonkey.dailies.api.compat.DailiesCompats;
import comedymonkey.dailies.api.compat.DisplayTest;
import comedymonkey.dailies.api.compat.OverlayPart;
import comedymonkey.dailies.api.compat.ScreenPart;
import comedymonkey.dailies.api.compat.WindowExtras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Our screens and overlays in Dailies' recordings: the compat, written into the mod itself. This class and the others in
 * this package that implement Dailies' interfaces are only touched when Dailies is loaded (see
 * ComedyMonkeysCreateAddonsClient), so the mod runs as before without it; it is compiled against Dailies' API jar in
 * libs/, which is never packed in.
 * <ul>
 * <li>The chests' and machines' windows (upgraded chests with their upgrade pocket, the auto harvester, animal pen,
 * monster cage, fish tank, pointed dripstone generator and wellspring) are windows the server opens, so Dailies records
 * and draws them already, slots, gauges and all. What their screens hold that the server never sent is only the Sort
 * and quick move buttons we add as they open, which Dailies' playback leaves out; they are added back here.</li>
 * <li>The Electric Motor's, Clockwork Dynamo's and Geothermal Turbine's settings are screens only the player's game
 * knows: what is being set, and the server's power settings they read out with (a recording plays back with no
 * server). The Power Line Splitter's screen: what the server said of the splitter, and the priorities being set.
 * Trade Bot's and the Trade Master's station screens: which station (the recording holds the station itself) and the
 * list's scroll. Each drawn read only with the mod's own screen.</li>
 * <li>Overlays: the jetpack's wind gauge and the villager goggles' box as drawn, the encased lines the goggles show
 * through their casing, and the lines above the hotbar our client code puts there. The Trade Board's goggle lines, and
 * the outlines drawn through Catnip's outliner (container picking, a villager's workstation), are drawn through
 * Create's own goggles and outliner, which the Dailies Create compat records.</li>
 * </ul>
 */
public final class CreateAddonsDailies implements DailiesCompat {
	public static final String ID = ComedyMonkeysCreateAddons.MOD_ID + ":screens";
	/** Raise when a state in DailiesStates changes shape; the parts below must still read every version before it. */
	static final int VERSION = 1;
	/** A setting scrolled is written at most ten times a second; the stations' scroll, the gauge and the goggles too. */
	private static final int SETTING_TICKS = 2;
	/** What the window extras record: that our buttons were on the window. */
	private static final byte[] BUTTONS = {1};
	/** The windows we add buttons to (ModMenus): the chests' Sort button, and the quick moves of those with an inventory. */
	static final String[] BUTTON_MENUS = {"upgraded_chest", "large_upgraded_chest", "auto_harvester", "animal_pen", "monster_cage", "fish_tank",
		"pointed_dripstone_generator"};

	private CreateAddonsDailies() {}

	/** Registers the compat, and its drawing into the world in playback. Only call it when Dailies is loaded. */
	public static void register() {
		DailiesCompats.register(new CreateAddonsDailies());
		NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, RecordedHud::drawWorld);
	}

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int version() {
		return VERSION;
	}

	@Override
	public void claim(Claims claims) {
		// The windows the server opens: Dailies draws them; ours only adds the buttons back. By name, as the menus are
		// registered after this is said
		for (String menu : BUTTON_MENUS) {
			claims.windowExtras("buttons/" + menu, ComedyMonkeysCreateAddons.MOD_ID + ":" + menu, new WindowExtras() {
				@Override
				@Nullable
				public byte[] capture(AbstractContainerScreen<?> screen) {
					return RecordedHud.hasButtons(screen) ? BUTTONS : null;
				}

				@Override
				public void apply(AbstractContainerScreen<?> screen, byte[] state, int version) {
					RecordedHud.addButtons(screen);
				}
			});
		}

		// The machines' settings
		claims.screen("electric_motor", ElectricMotorScreen.class, screen(screen -> {
			ElectricMotorScreen motor = (ElectricMotorScreen) screen;
			return DailiesStates.motor(new DailiesStates.Motor(motor.speed(), motor.stress(), motor.reversed(), motor.rates()));
		}, state -> {
			DailiesStates.Motor recorded = DailiesStates.readMotor(state);
			return ElectricMotorScreen.readOnly(recorded.speed(), recorded.stress(), recorded.reversed(), recorded.rates());
		}, screen -> ((ElectricMotorScreen) screen).corner()));
		claims.screen("clockwork_dynamo", ClockworkDynamoScreen.class, screen(screen -> {
			ClockworkDynamoScreen dynamo = (ClockworkDynamoScreen) screen;
			return DailiesStates.dynamo(new DailiesStates.Dynamo(dynamo.opened(), dynamo.stress(), dynamo.rates()));
		}, state -> {
			DailiesStates.Dynamo recorded = DailiesStates.readDynamo(state);
			return ClockworkDynamoScreen.readOnly(recorded.opened(), recorded.stress(), recorded.rates());
		}, screen -> ((ClockworkDynamoScreen) screen).corner()));
		claims.screen("geothermal_turbine", GeothermalTurbineScreen.class, screen(screen -> {
			GeothermalTurbineScreen turbine = (GeothermalTurbineScreen) screen;
			return DailiesStates.turbine(new DailiesStates.Turbine(turbine.opened(), turbine.tenths(), turbine.rates()));
		}, state -> {
			DailiesStates.Turbine recorded = DailiesStates.readTurbine(state);
			return GeothermalTurbineScreen.readOnly(recorded.opened(), recorded.tenths(), recorded.rates());
		}, screen -> ((GeothermalTurbineScreen) screen).corner()));
		claims.screen("splitter", SplitterScreen.class, screen(screen -> {
			SplitterScreen splitter = (SplitterScreen) screen;
			RegistryAccess registries = registries();
			return registries == null ? null : DailiesStates.splitter(new DailiesStates.Splitter(splitter.info(), splitter.priorities()), registries);
		}, state -> {
			RegistryAccess registries = registries();
			if (registries == null)
				return null;
			DailiesStates.Splitter recorded = DailiesStates.readSplitter(state, registries);
			return SplitterScreen.readOnly(recorded.info(), recorded.priorities());
		}, screen -> ((SplitterScreen) screen).corner()));

		// Trade Bot's and the Trade Master's stations: the station itself is in the recorded world
		claims.screen("trade_bot_station", TradeBotStationScreen.class, screen(screen -> {
			TradeBotStationScreen station = (TradeBotStationScreen) screen;
			return DailiesStates.station(new DailiesStates.Station(station.pos().asLong(), station.fullCharge(), 0));
		}, state -> {
			DailiesStates.Station recorded = DailiesStates.readStation(state);
			return TradeBotStationScreen.readOnly(BlockPos.of(recorded.pos()), recorded.fullCharge());
		}, screen -> ((TradeBotStationScreen) screen).corner()));
		claims.screen("trade_master_station", TradeMasterStationScreen.class, screen(screen -> {
			TradeMasterStationScreen station = (TradeMasterStationScreen) screen;
			return DailiesStates.station(new DailiesStates.Station(station.pos().asLong(), station.fullCharge(), station.scroll()));
		}, state -> {
			DailiesStates.Station recorded = DailiesStates.readStation(state);
			return TradeMasterStationScreen.readOnly(BlockPos.of(recorded.pos()), recorded.fullCharge(), recorded.scroll());
		}, screen -> ((TradeMasterStationScreen) screen).corner()));

		// Over play
		claims.overlay(RecordedHud.JETPACK, overlay(RecordedHud::captureGauge, RecordedHud::drawGauge, SETTING_TICKS));
		claims.overlay(RecordedHud.VILLAGER_GOGGLES, overlay(RecordedHud::captureGoggles, RecordedHud::drawGoggles, SETTING_TICKS));
		claims.overlay(RecordedHud.HIDDEN_LINES, overlay(RecordedHud::captureHiddenLines, RecordedHud::noteHiddenLines, SETTING_TICKS));
		claims.overlay(RecordedHud.STATUS_LINE, overlay(RecordedHud::captureStatus, RecordedHud::drawStatus, 1));
	}

	@Override
	public DisplayTest displayTest() {
		return new CreateAddonsDisplayTest();
	}

	/** The registries of the world the game is in: the recorder's while recording, the playback world's in playback. */
	@Nullable
	static RegistryAccess registries() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? null : mc.level.registryAccess();
	}

	// ---- the parts, made from what each gives

	private interface Capture {
		@Nullable
		byte[] capture(Screen screen);
	}

	private static ScreenPart screen(Capture capture, Function<byte[], @Nullable Screen> build, Function<Screen, int[]> corner) {
		return new ScreenPart() {
			@Override
			@Nullable
			public byte[] capture(Screen screen) {
				return capture.capture(screen);
			}

			@Override
			@Nullable
			public Screen build(byte[] state, int version) {
				return build.apply(state);
			}

			@Override
			public int[] corner(Screen screen) {
				return corner.apply(screen);
			}

			@Override
			public int ticksBetweenWrites() {
				return SETTING_TICKS;
			}
		};
	}

	/** An overlay's capture: its whole state while it shows, or null. */
	interface OverlayCapture {
		@Nullable
		byte[] capture();
	}

	/** An overlay's drawing, with the moment between ticks. */
	interface OverlayDraw {
		void draw(GuiGraphics graphics, byte[] state, float partialTick);
	}

	private static OverlayPart overlay(OverlayCapture capture, OverlayDraw draw, int ticks) {
		return new OverlayPart() {
			@Override
			@Nullable
			public byte[] capture() {
				return capture.capture();
			}

			@Override
			public void draw(GuiGraphics graphics, byte[] state, int version, float partialTick) {
				draw.draw(graphics, state, partialTick);
			}

			@Override
			public int ticksBetweenWrites() {
				return ticks;
			}
		};
	}
}
