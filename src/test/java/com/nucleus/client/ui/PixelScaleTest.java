package com.nucleus.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Text scales land on whole screen pixels at every GUI scale. */
class PixelScaleTest {
	@Test
	void nearestPicksWholePixels() {
		assertEquals(0.5f, PixelScale.nearest(0.6f, 2));
		assertEquals(2f / 3f, PixelScale.nearest(0.6f, 3), 1e-6);
		assertEquals(0.75f, PixelScale.nearest(0.75f, 4));
		// Never below one screen pixel per font pixel.
		assertEquals(0.5f, PixelScale.nearest(0.1f, 2));
	}

	@Test
	void fitShrinksInWholePixelsOnly() {
		// 100 wide at 1.4 on scale 2: 3 px (1.5x) = 150 > 120, so 2 px (1x).
		assertEquals(1f, PixelScale.fit(100, 1.4f, 120, 2));
		assertEquals(1.5f, PixelScale.fit(100, 1.4f, 160, 2));
		assertEquals(0.5f, PixelScale.fit(1000, 1f, 10, 2));
	}

	@Test
	void floorZoomsOnlyWhenCrisp() {
		assertEquals(1.25f, PixelScale.floor(1.35f, 4));
		assertEquals(4f / 3f, PixelScale.floor(1.35f, 3), 1e-6);
		assertEquals(1f, PixelScale.floor(1.35f, 2));
		assertEquals(1f, PixelScale.floor(1.3f, 3));
	}

	@Test
	void hudSizesStepBetweenSharpSizes() {
		// GUI scale 3: 1.0 -> 1.33 -> 1.67; an old 1.2 shows as the nearest, 1.33.
		assertEquals(4f / 3f, PixelScale.step(1f, 1, 0.5f, 3f, 3), 1e-6);
		assertEquals(5f / 3f, PixelScale.step(4f / 3f, 1, 0.5f, 3f, 3), 1e-6);
		assertEquals(4f / 3f, PixelScale.step(1.2f, 0, 0.5f, 3f, 3), 1e-6);
		assertEquals(1f, PixelScale.step(1.1f, 0, 0.5f, 3f, 3), 1e-6);
		// Kept in range: 0.5 is the smallest, 3.0 the biggest.
		assertEquals(0.5f, PixelScale.step(0.5f, -1, 0.5f, 3f, 2));
		assertEquals(3f, PixelScale.step(3f, 1, 0.5f, 3f, 4));
		assertEquals(2f / 3f, PixelScale.step(0.5f, 0, 0.5f, 3f, 3), 1e-6);
	}
}
