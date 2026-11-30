package com.comedymonkey.createaddons.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** A Wellspring's fluid is full-bright only if the fluid gives off light of its own. */
class WellspringFluidLightTest {
	private static final int WORLD = LightTexture.pack(3, 7);

	@Test
	void lavaIsDrawnFullBright() {
		assertEquals(LightTexture.FULL_BRIGHT, WellspringRenderer.fluidLight(new FluidStack(Fluids.LAVA, 1000), WORLD));
	}

	@Test
	void waterTakesTheLightAtTheBlock() {
		assertEquals(WORLD, WellspringRenderer.fluidLight(new FluidStack(Fluids.WATER, 1000), WORLD));
	}

	@Test
	void noFluidTakesTheLightAtTheBlock() {
		assertEquals(WORLD, WellspringRenderer.fluidLight(FluidStack.EMPTY, WORLD));
	}
}
