package com.nucleus.client.jackpot;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import com.nucleus.client.jackpot.JackpotAnimation.DropType;

/** The power and luck shown before the spin must match the drop. */
class JackpotRollsTest {
	private static int[] minMax(DropType t, boolean luck) {
		SplittableRandom rnd = new SplittableRandom(7);
		int lo = 101, hi = -1;
		for (int i = 0; i < 20_000; i++) {
			int v = luck ? JackpotRolls.luck(t, rnd) : JackpotRolls.power(t, rnd);
			lo = Math.min(lo, v);
			hi = Math.max(hi, v);
		}
		return new int[] { lo, hi };
	}

	@Test
	void rareDropsAreAlwaysLuckyAndStrong() {
		for (DropType t : new DropType[] { DropType.JADE_DYE, DropType.DIVANS_ALLOY, DropType.QUICK_CLAW }) {
			assertTrue(minMax(t, true)[0] >= 60, t + " luck should never be below Lucky");
			assertTrue(minMax(t, false)[0] >= 50, t + " power should never be Weak or Decent");
		}
		assertTrue(minMax(DropType.JADE_DYE, true)[0] >= 80, "Jade Dye is always SUPER LUCKY");
	}

	@Test
	void cheapDropsNeverLookLucky() {
		assertTrue(minMax(DropType.DIVAN_FRAGMENT, true)[1] < 60);
		assertTrue(minMax(DropType.GEMSTONE_MIXTURE, true)[1] < 80);
		assertTrue(minMax(DropType.FLAWLESS_GEMSTONE, true)[1] < 80);
	}

	@Test
	void everyRollStaysInZeroToHundredAndHitsBothEnds() {
		for (DropType t : DropType.values()) {
			int[] l = minMax(t, true), p = minMax(t, false);
			assertTrue(l[0] >= 0 && l[1] <= 100 && p[0] >= 0 && p[1] <= 100, t.name());
		}
		// The 0 and 100 achievements stay reachable.
		assertTrue(minMax(DropType.DIVAN_FRAGMENT, true)[0] == 0);
		assertTrue(minMax(DropType.JADE_DYE, true)[1] == 100);
		assertTrue(minMax(DropType.DIVAN_FRAGMENT, false)[0] == 0);
		assertTrue(minMax(DropType.JADE_DYE, false)[1] == 100);
	}
}
