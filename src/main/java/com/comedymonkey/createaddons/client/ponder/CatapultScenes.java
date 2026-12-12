package com.comedymonkey.createaddons.client.ponder;

import com.comedymonkey.createaddons.content.catapult.CatapultBaseBlockEntity;
import com.comedymonkey.createaddons.content.catapult.SpringCradleBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;

/**
 * The Spring Catapult (player-catapult spec D32): build it from its three parts, aim it with a shaft from below, wind it
 * with a Hand Crank, watch it tilt up for a winged player, and fire it with a button.
 */
public final class CatapultScenes {
	private CatapultScenes() {}

	public static void springCatapult(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("spring_catapult", "Throwing Things Stupid Far with a Spring Catapult");
		scene.configureBasePlate(0, 0, 9);
		scene.showBasePlate();
		scene.idle(10);

		BlockPos motor = util.grid().at(4, 0, 4), shaft = util.grid().at(4, 1, 4), base = util.grid().at(4, 2, 4),
			cradle = util.grid().at(4, 3, 4), crank = util.grid().at(3, 2, 4), button = util.grid().at(4, 3, 3);

		// the parts
		scene.world().showSection(util.select().fromTo(shaft, base), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("The Spring Catapult is a launch ramp built from three parts. It starts with a Catapult Base")
			.pointAt(util.vector().blockSurface(base, Direction.WEST))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(90);
		scene.world().showSection(util.select().position(cradle), Direction.DOWN);
		scene.idle(10);
		for (int x = 5; x <= 8; x++) {
			scene.world().showSection(util.select().position(x, 3, 4), Direction.DOWN);
			scene.idle(5);
		}
		scene.overlay().showText(90)
			.text("Put a Spring Cradle on it, and lay 4 Launch Track in a straight line from the cradle, at its height")
			.pointAt(util.vector().topOf(util.grid().at(6, 3, 4)))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(100);

		// it forms
		scene.world().setBlocks(util.select().fromTo(5, 3, 4, 8, 3, 4), Blocks.AIR.defaultBlockState(), false);
		scene.world().modifyBlock(cradle, state -> state.setValue(SpringCradleBlock.FORMED, true), false);
		scene.world().modifyBlockEntity(base, CatapultBaseBlockEntity.class, be -> {
			be.showFormed(Direction.EAST);
			be.showPitch(8);
		});
		scene.overlay().showText(90)
			.text("Complete, it forms: the tracks become a ramp that swings round the cradle like a turret")
			.pointAt(util.vector().topOf(cradle))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(100);

		// aiming
		scene.world().setKineticSpeed(util.select().fromTo(motor, shaft), -256);
		scene.effects().rotationSpeedIndicator(shaft);
		scene.overlay().showText(100)
			.text("A shaft into the bottom aims it, geared well down so a Hand Crank steers it finely. When the shaft stops, the ramp holds its heading. Aiming takes no stress")
			.pointAt(util.vector().blockSurface(shaft, Direction.NORTH))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(19); // 256 RPM, geared 16:1, turns it 4.8 degrees a tick: a quarter turn, from east to south (away from the camera)
		scene.world().setKineticSpeed(util.select().fromTo(motor, shaft), 0);
		scene.world().modifyBlockEntity(base, CatapultBaseBlockEntity.class, be -> be.showHeading(0));
		scene.idle(90);

		// charging
		scene.world().showSection(util.select().position(crank), Direction.EAST);
		scene.idle(10);
		scene.overlay().showControls(util.vector().blockSurface(crank, Direction.WEST), Pointing.DOWN, 60).rightClick();
		scene.world().setKineticSpeed(util.select().fromTo(crank, base), 32);
		scene.overlay().showText(110)
			.text("A shaft into any side winds its spring. A Hand Crank fills it in about 30 seconds; any power does, faster with more RPM")
			.pointAt(util.vector().blockSurface(base, Direction.NORTH))
			.placeNearTarget()
			.attachKeyFrame();
		for (int i = 1; i <= 20; i++) {
			float charge = i / 20f;
			scene.world().modifyBlockEntity(base, CatapultBaseBlockEntity.class, be -> be.showCharge(charge));
			scene.idle(6);
		}
		scene.world().setKineticSpeed(util.select().fromTo(crank, base), 0);
		scene.overlay().showText(90)
			.text("The charge is the only thing that sets how far it throws. Goggles show it; a comparator reads it")
			.pointAt(util.vector().topOf(cradle))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(100);

		// the angle
		scene.overlay().showControls(util.vector().topOf(cradle), Pointing.DOWN, 60).withItem(new ItemStack(Items.ELYTRA));
		scene.world().modifyBlockEntity(base, CatapultBaseBlockEntity.class, be -> be.showTargetPitch(5));
		scene.overlay().showText(110)
			.text("It picks the angle for you. Anyone in the cradle wearing an Elytra or a Clockwork Jetpack is thrown low and fast")
			.pointAt(util.vector().topOf(cradle))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(120);
		scene.overlay().showText(100)
			.text("Players without wings, mobs and boats (wings or not) go a little higher instead: their furthest, about 330 blocks")
			.pointAt(util.vector().topOf(cradle))
			.placeNearTarget();
		scene.idle(110);

		// firing
		scene.world().showSection(util.select().position(button), Direction.SOUTH);
		scene.idle(10);
		scene.overlay().showControls(util.vector().blockSurface(button, Direction.NORTH), Pointing.DOWN, 30).rightClick();
		scene.idle(5);
		scene.world().modifyBlock(button, state -> state.setValue(ButtonBlock.POWERED, true), false);
		scene.world().modifyBlockEntity(base, CatapultBaseBlockEntity.class, be -> {
			be.showFired(1);
			be.showCharge(0);
		});
		scene.overlay().showText(110)
			.text("A redstone pulse fires it. With wings, open them in the air within a second (as you would to glide) and you'll go about 3,000 blocks")
			.pointAt(util.vector().blockSurface(button, Direction.NORTH))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(20);
		scene.world().modifyBlock(button, state -> state.setValue(ButtonBlock.POWERED, false), false);
		scene.idle(20);
		scene.world().modifyBlockEntity(base, CatapultBaseBlockEntity.class, be -> be.showTargetPitch(8));
		scene.idle(80);
		scene.overlay().showText(100)
			.text("Click the cradle empty-handed to sit on it, or with a boat to set one on it. It throws players, mobs and boats, never items or TNT. A sneaking Wrench takes it apart")
			.pointAt(util.vector().topOf(cradle))
			.placeNearTarget()
			.attachKeyFrame();
		scene.idle(110);
		scene.markAsFinished();
	}

}
