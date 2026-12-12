package com.comedymonkey.createaddons.client.catapult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The Spring Catapult's posing maths against the approved rig's clips. */
class SpringCatapultRendererTest {
	/** The strut pair follows the boom: the rig's tilt_up clip has 39.2 degrees of strut at 45 of boom, none at rest. */
	@Test
	void strutFollowsTheBoom() {
		assertEquals(0, SpringCatapultRenderer.strutAngle(0), 1e-4);
		assertEquals(39.2, SpringCatapultRenderer.strutAngle(45), 0.1);
		assertTrue(SpringCatapultRenderer.strutAngle(8) > 0, "a raised boom lifts the strut too");
	}

	/** The fire clip: the shuttle flies up the boom by 0.2 s, holds, and is home again at 1.3 s; then nothing plays. */
	@Test
	void theReleasePlaysOutAndEnds() {
		SpringCatapultRenderer.Shot start = SpringCatapultRenderer.Shot.at(0, 1, 0);
		assertTrue(start.active());
		assertEquals(5.7f, start.shuttle(), 1e-4, "it starts drawn back as far as the charge had it");
		assertEquals(0.4f, start.spring(), 1e-4, "with the spring squeezed by the full charge");
		assertEquals(-50, SpringCatapultRenderer.Shot.at(0.3f, 1, 0).shuttle(), 1e-4, "up at the buffers");
		assertTrue(SpringCatapultRenderer.Shot.at(0.27f, 1, 0).buffer() < 0.7f, "the buffers squash as it hits");
		assertTrue(SpringCatapultRenderer.Shot.at(0.31f, 1, 0).dip() > 1, "the boom dips");
		assertEquals(0, SpringCatapultRenderer.Shot.at(1.29f, 1, 0).shuttle(), 0.05, "it's rolled back down");
		assertFalse(SpringCatapultRenderer.Shot.at(1.3f, 1, 0).active(), "and then it's over");
		assertFalse(SpringCatapultRenderer.Shot.at(-1, 1, 0).active(), "nothing before it fires");
		// winding again straight after: it settles back to the charge it has now, not to empty
		assertEquals(5.7f * 0.4f, SpringCatapultRenderer.Shot.at(1.29f, 1, 0.4f).shuttle(), 0.05);
		assertEquals(1 - 0.6f * 0.4f, SpringCatapultRenderer.Shot.at(1.29f, 1, 0.4f).spring(), 0.01);
	}
}
