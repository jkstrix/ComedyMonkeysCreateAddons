package com.comedymonkey.createaddons.compat.aetheris;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.world.item.DyeColor;

/** The worn LED's colour as Aetheris's carried light: its cool white undyed, a dyed lamp's light dyed. */
class AetherisLightsTest {
	@Test
	void undyedIsAetherisCoolWhite() {
		assertArrayEquals(new float[] { 0.8f, 0.95f, 1.15f }, AetherisLights.colour(null));
	}

	@Test
	void greyDyesArePlainLight() {
		assertArrayEquals(new float[] { 1, 1, 1 }, AetherisLights.colour(DyeColor.WHITE));
		assertArrayEquals(new float[] { 1, 1, 1 }, AetherisLights.colour(DyeColor.GRAY));
	}

	/** As Aetheris colours a lamp dyed blue (McTerrainSource.dyeLight, from the dye's 3C44AA): the hue made strong. */
	@Test
	void aDyeIsLitAsAetherisLightsADyedLamp() {
		float[] blue = AetherisLights.colour(DyeColor.BLUE), red = AetherisLights.colour(DyeColor.RED);
		assertEquals(0.1624f, blue[0], 1e-3);
		assertEquals(0.2165f, blue[1], 1e-3);
		assertEquals(0.9065f, blue[2], 1e-3);
		assertTrue(red[0] > red[1] && red[0] > red[2], "red light is reddest");
	}
}
