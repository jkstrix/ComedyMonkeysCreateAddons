package com.comedymonkey.createaddons.client.line;

import org.jetbrains.annotations.Nullable;

import com.comedymonkey.createaddons.content.light.LightBlock;
import com.comedymonkey.createaddons.content.light.LightBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How a block of a run (Light Strip, Edge Light) shows its diffuser in its baked model: "lit", "dark" (the unlit glass),
 * "body" (none: a starving run's flicker is drawn frame by frame by RunFlickerRenderer), or only the diffuser, "glow" or
 * "glass" (what RunFlickerRenderer draws). In a model's key the mode carries the block's brightness step after an '@'
 * ("lit@2"), so the lit diffuser is the step's (LightRenderer.glowSuffix).
 */
final class RunLook {
	private RunLook() {}

	/** As it shows in the world. */
	static String mode(BlockAndTintGetter level, BlockPos pos, BlockState state) {
		if (state.getValue(LightBlock.LIGHT) == 0)
			return "dark";
		return level.getBlockEntity(pos) instanceof LightBlockEntity be && be.phase() == LightBlockEntity.Phase.FADING ? "body" : "lit";
	}

	/** The mode with the block's brightness step, as a model's key holds it. */
	static String withStep(String mode, BlockState state) {
		return mode + "@" + com.comedymonkey.createaddons.client.LightRenderer.step(state);
	}

	private static String base(String mode) {
		int at = mode.indexOf('@');
		return at < 0 ? mode : mode.substring(0, at);
	}

	private static int step(String mode) {
		int at = mode.indexOf('@');
		return at < 0 ? 0 : Integer.parseInt(mode.substring(at + 1));
	}

	/** The channel or trim the diffuser sits in is drawn. */
	static boolean body(String mode) {
		String m = base(mode);
		return m.equals("lit") || m.equals("dark") || m.equals("body");
	}

	/** Which diffuser is drawn ("_glow" at the brightness step, or "_glass"), or none. */
	static @Nullable String diffuser(String mode) {
		return switch (base(mode)) {
			case "lit", "glow" -> "_glow" + com.comedymonkey.createaddons.client.LightRenderer.glowSuffix(step(mode));
			case "dark", "glass" -> "_glass";
			default -> null;
		};
	}
}
