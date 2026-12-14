package com.comedymonkey.createaddons.client.dailies;

import java.util.List;

import com.comedymonkey.createaddons.ComedyMonkeysCreateAddons;
import com.comedymonkey.createaddons.client.ClockworkDynamoScreen;
import com.comedymonkey.createaddons.client.ElectricMotorScreen;
import com.comedymonkey.createaddons.client.GeothermalTurbineScreen;
import com.comedymonkey.createaddons.client.tradebot.TradeBotLinkPicking;
import com.comedymonkey.createaddons.client.tradebot.TradeBotStationScreen;
import com.comedymonkey.createaddons.client.tradebot.TradeMasterStationScreen;
import com.comedymonkey.createaddons.content.chest.ChestTier;
import com.comedymonkey.createaddons.content.chest.UpgradedChestBlock;
import com.comedymonkey.createaddons.content.dripstone.PointedDripstoneGeneratorBlockEntity;
import com.comedymonkey.createaddons.content.line.Fitting;
import com.comedymonkey.createaddons.content.line.LineBlockEntity;
import com.comedymonkey.createaddons.registry.ModBlocks;

import comedymonkey.dailies.api.compat.DisplayTest;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The display test of our compat, run by Dailies' scripted run (its createaddons group). The stage puts down an upgraded
 * chest, a diamond double chest, each machine with a window (wellspring, auto harvester, animal pen, monster cage, fish
 * tank, pointed dripstone generator), an Electric Motor, a Clockwork Dynamo, a Geothermal Turbine's controller, a Power
 * Line Splitter, both bots' stations, and an encased Fluid Line. While recording each window is opened as its block
 * opens it, each machine's settings screen as a wrench opens it on the client, the Splitter's by a
 * wrench used on it, so the server sends what it knows; then a jetpack is worn, a villager looked at through goggles, a
 * line held by the encased one, and Trade Bot's container picking started. Dailies then checks each is drawn in
 * first-person playback, and nothing in third person or flying free.
 */
final class CreateAddonsDisplayTest implements DisplayTest {
	private static final BlockPos CHEST = new BlockPos(2, -60, -1);
	/** The diamond double chest's halves, facing west: the left half's partner is to its north (clockwise). */
	private static final BlockPos LARGE_RIGHT = new BlockPos(3, -60, 1), LARGE_LEFT = new BlockPos(3, -60, 2);
	/** A plain Crafting Barrel: its upgrade pocket, empty. */
	private static final BlockPos CRAFTING_BARREL = new BlockPos(-1, -60, -1);
	private static final BlockPos WELLSPRING = new BlockPos(-8, -60, -4);
	private static final BlockPos HARVESTER = new BlockPos(-6, -60, -4);
	private static final BlockPos PEN = new BlockPos(-4, -60, -4);
	private static final BlockPos CAGE = new BlockPos(-2, -60, -4);
	private static final BlockPos TANK = new BlockPos(0, -60, -4);
	private static final BlockPos DRIPSTONE = new BlockPos(2, -60, -4);
	private static final BlockPos MOTOR = new BlockPos(4, -60, -4);
	private static final BlockPos DYNAMO = new BlockPos(6, -60, -4);
	private static final BlockPos TURBINE = new BlockPos(8, -60, -4);
	private static final BlockPos SPLITTER = new BlockPos(-3, -60, 2);
	private static final BlockPos TRADE_BOT = new BlockPos(-6, -60, 2);
	private static final BlockPos TRADE_MASTER = new BlockPos(-8, -60, 2);
	/** A villager, and the encased line, south of where the overlays are shown from. */
	private static final double VILLAGER_Z = 10.5;
	private static final BlockPos ENCASED = new BlockPos(3, -60, 9);

	@Override
	public void stage(Stage stage) throws Exception {
		stage.onServer(player -> {
			ServerLevel level = player.serverLevel();
			BlockState chest = ModBlocks.UPGRADED_CHEST.get().defaultBlockState().setValue(UpgradedChestBlock.FACING, Direction.WEST);
			level.setBlock(CHEST, chest.setValue(UpgradedChestBlock.TIER, ChestTier.IRON), Block.UPDATE_ALL);
			BlockState diamond = chest.setValue(UpgradedChestBlock.TIER, ChestTier.DIAMOND);
			level.setBlock(LARGE_RIGHT, diamond.setValue(UpgradedChestBlock.TYPE, ChestType.RIGHT), Block.UPDATE_ALL);
			level.setBlock(LARGE_LEFT, diamond.setValue(UpgradedChestBlock.TYPE, ChestType.LEFT), Block.UPDATE_ALL);
			level.setBlock(CRAFTING_BARREL, ModBlocks.CRAFTING_BARREL.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(WELLSPRING, ModBlocks.WELLSPRING.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(HARVESTER, ModBlocks.AUTO_HARVESTER.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(PEN, ModBlocks.ANIMAL_PEN.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(CAGE, ModBlocks.MONSTER_CAGE.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(TANK, ModBlocks.FISH_TANK.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(DRIPSTONE, ModBlocks.POINTED_DRIPSTONE_GENERATOR.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(MOTOR, ModBlocks.ELECTRIC_MOTOR.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(DYNAMO, ModBlocks.CLOCKWORK_DYNAMO.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(TURBINE, ModBlocks.GEOTHERMAL_CONTROLLER.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(SPLITTER, ModBlocks.COPPER_POWER_LINE.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(TRADE_BOT, ModBlocks.TRADE_BOT.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(TRADE_MASTER, ModBlocks.TRADE_MASTER.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(ENCASED, ModBlocks.COPPER_FLUID_LINE.get().defaultBlockState(), Block.UPDATE_ALL);
		});
		// The block entities come with the blocks, and are only then given their fitting and casing
		stage.waitTicks(5);
		stage.onServer(player -> {
			if (player.level().getBlockEntity(SPLITTER) instanceof LineBlockEntity wire)
				wire.setFitting(Fitting.SPLITTER, Direction.UP);
			if (player.level().getBlockEntity(ENCASED) instanceof LineBlockEntity line)
				line.setEncasing(Blocks.STONE_BRICKS.defaultBlockState());
		});
		// A villager that stands still where it's looked at from the north
		stage.command("summon minecraft:villager 0.5 -60 " + VILLAGER_Z + " {NoAI:1b,Rotation:[180f,0f]}");
		stage.waitTicks(5);
	}

	/**
	 * Opens a machine's window as its block does on the server (an empty hand), standing by it first: the server shuts a
	 * window at once when its player is too far from the block.
	 */
	private static void openWindow(Stage stage, BlockPos pos) throws Exception {
		standBy(stage, pos);
		stage.onServer(player -> {
			if (player.level().getBlockEntity(pos) instanceof PointedDripstoneGeneratorBlockEntity dripstone)
				player.openMenu(dripstone, buf -> buf.writeBlockPos(dripstone.getBlockPos()));
			else if (player.level().getBlockEntity(pos) instanceof MenuProvider machine)
				player.openMenu(machine);
		});
	}

	/** Uses the block at pos with what's in the main hand, as a right-click on its top does. */
	private static void use(Stage stage, BlockPos pos) throws Exception {
		Minecraft minecraft = Minecraft.getInstance();
		stage.onClient(() -> minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
	}

	/** Stands beside pos, close enough to use it. */
	private static void standBy(Stage stage, BlockPos pos) throws Exception {
		stage.command("tp @s " + (pos.getX() + 0.5) + " -60 " + (pos.getZ() + 2.5) + " 180 30");
		stage.waitTicks(3);
	}

	private static String window(String menu) {
		return ComedyMonkeysCreateAddons.MOD_ID + ":" + menu;
	}

	private static String part(String name) {
		return CreateAddonsDailies.ID + "/" + name;
	}

	@Override
	public List<Display> displays() {
		return List.of(
			// The windows the server opens, which Dailies draws, with our buttons put back on those that have them
			new Display("an upgraded chest", window("upgraded_chest"), stage -> {
				standBy(stage, CHEST);
				use(stage, CHEST);
			}),
			new Display("a diamond double chest", window("large_upgraded_chest"), stage -> {
				standBy(stage, LARGE_LEFT);
				use(stage, LARGE_LEFT);
			}),
			new Display("a plain crafting barrel, its upgrade pocket empty", window("crafting_barrel"), stage -> {
				standBy(stage, CRAFTING_BARREL);
				use(stage, CRAFTING_BARREL);
			}),
			new Display("a wellspring's window", window("wellspring"), stage -> openWindow(stage, WELLSPRING)),
			new Display("an auto harvester's window", window("auto_harvester"), stage -> openWindow(stage, HARVESTER)),
			new Display("an animal pen's window", window("animal_pen"), stage -> openWindow(stage, PEN)),
			new Display("a monster cage's window", window("monster_cage"), stage -> openWindow(stage, CAGE)),
			new Display("a fish tank's window", window("fish_tank"), stage -> openWindow(stage, TANK)),
			new Display("a pointed dripstone generator's window", window("pointed_dripstone_generator"), stage -> openWindow(stage, DRIPSTONE)),

			// The settings screens only the player's game knows, opened as a wrench opens each on the client
			new Display("an Electric Motor's settings", part("electric_motor"), stage -> {
				standBy(stage, MOTOR);
				stage.onClient(() -> ElectricMotorScreen.open(MOTOR));
			}),
			new Display("a Clockwork Dynamo's settings", part("clockwork_dynamo"), stage -> {
				standBy(stage, DYNAMO);
				stage.onClient(() -> ClockworkDynamoScreen.open(DYNAMO));
			}),
			new Display("a Geothermal Turbine's power level", part("geothermal_turbine"), stage -> {
				// As a wrench opens it on a formed turbine's controller; the screen needs only the controller
				standBy(stage, TURBINE);
				stage.onClient(() -> GeothermalTurbineScreen.open(TURBINE));
			}),
			new Display("a Power Line Splitter's priorities", part("splitter"), stage -> {
				// A wrench used on it: the server answers with what's down each branch, and the screen opens on that
				standBy(stage, SPLITTER);
				stage.command("item replace entity @s weapon.mainhand with create:wrench");
				stage.waitTicks(2);
				use(stage, SPLITTER);
				stage.waitTicks(3);
				stage.command("item replace entity @s weapon.mainhand with minecraft:air");
			}),
			new Display("Trade Bot's station", part("trade_bot_station"), stage -> {
				standBy(stage, TRADE_BOT);
				stage.onClient(() -> TradeBotStationScreen.open(TRADE_BOT));
			}),
			new Display("the Trade Master's station", part("trade_master_station"), stage -> {
				standBy(stage, TRADE_MASTER);
				stage.onClient(() -> TradeMasterStationScreen.open(TRADE_MASTER));
			}),

			// Over play
			new Display("the jetpack's wind gauge", part(RecordedHud.JETPACK), stage -> {
				stage.command("item replace entity @s armor.chest with " + ComedyMonkeysCreateAddons.MOD_ID + ":clockwork_jetpack");
				stage.waitTicks(3);
			}),
			new Display("a villager looked at through goggles", part(RecordedHud.VILLAGER_GOGGLES), stage -> {
				stage.command("item replace entity @s armor.chest with minecraft:air");
				stage.command("item replace entity @s armor.head with create:goggles");
				// Due south at the villager, two blocks off (the facing form of tp did not turn the player); the box shows
				// once the server has said who it is, asked within half a second
				stage.command("tp @s 0.5 -60 " + (VILLAGER_Z - 2) + " 0 10");
				stage.waitTicks(15);
			}),
			new Display("an encased line seen through goggles", part(RecordedHud.HIDDEN_LINES), stage -> {
				// Goggles still on, and a line in hand: every encased line nearby shows through its casing
				stage.command("item replace entity @s weapon.mainhand with " + ComedyMonkeysCreateAddons.MOD_ID + ":copper_fluid_line");
				stage.command("tp @s 0.5 -60 6.5 0 10");
				stage.waitTicks(3);
			}),
			new Display("the line above the hotbar while picking containers", part(RecordedHud.STATUS_LINE), stage -> {
				stage.command("item replace entity @s weapon.mainhand with minecraft:air");
				stage.command("item replace entity @s armor.head with minecraft:air");
				standBy(stage, TRADE_BOT);
				// As the station's Select containers starts it; it says what to do above the hotbar for three seconds,
				// and is stopped again at once so it takes no clicks from what follows
				stage.onClient(() -> TradeBotLinkPicking.start(TRADE_BOT));
				stage.waitTicks(2);
				stage.onClient(TradeBotLinkPicking::stop);
			}));
	}
}
