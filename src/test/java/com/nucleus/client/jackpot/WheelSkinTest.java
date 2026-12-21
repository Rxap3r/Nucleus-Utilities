package com.nucleus.client.jackpot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The wheel recolour changes the gold rim and leaves the slices alone. */
class WheelSkinTest {
	private static final int GOLD = 0xFFFCE100;
	private static final int SLICE = 0xFF2040A0;

	@Test
	void goldRimTakesTheThemeColourAndSlicesStay() {
		int n = 2008;
		double c = n / 2.0;
		int[] img = new int[n * n];
		for (int y = 0; y < n; y++) {
			for (int x = 0; x < n; x++) {
				double r = Math.hypot(x - c, y - c);
				img[y * n + x] = r >= 918 && r <= 972 ? GOLD : SLICE;
			}
		}
		int rim = 0xFF2010;
		int[] out = WheelSkin.recolor(img, n, n, rim, new int[] { 0x00FF00 });

		// Halfway between two pegs, so the pixel is rim, not peg or divider.
		double a = Math.toRadians(FlapperPhysics.PEG_ANG[0] + 180.0 / FlapperPhysics.PEG_ANG.length);
		int rx = (int) Math.round(c + 960 * Math.sin(a));
		int ry = (int) Math.round(c - 960 * Math.cos(a));
		assertEquals(0xFF000000 | rim, out[ry * n + rx]);

		// A slice pixel well inside the wheel is untouched.
		int sx = (int) Math.round(c + 500 * Math.sin(a));
		int sy = (int) Math.round(c - 500 * Math.cos(a));
		assertEquals(SLICE, out[sy * n + sx]);

		// The peg spot takes the peg colour.
		double p = Math.toRadians(FlapperPhysics.PEG_ANG[0]);
		int px = (int) Math.round(c + 950 * Math.sin(p));
		int py = (int) Math.round(c - 950 * Math.cos(p));
		assertEquals(0xFF00FF00, out[py * n + px]);
	}

	@Test
	void classicFireKeepsTheOldHeatTintAndEverySetIsComplete() {
		// The old tint: green down by 60 and blue down by 120 at full heat.
		assertEquals(0xFFFFC387, WheelSkin.heatTint(WheelSkin.CLASSIC_FIRE, 1f, 255));
		assertEquals(0xFFFFFFFF, WheelSkin.heatTint(WheelSkin.CLASSIC_FIRE, 0f, 255));
		for (WheelSkin.Fire f : WheelSkin.FIRES.values()) {
			for (int[] set : f.flames()) {
				assertEquals(8, set.length);
			}
		}
	}
}
