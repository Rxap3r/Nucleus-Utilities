package com.nucleus.client.jackpot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Hovers on a border end both ways for every drop, not one way per field. */
class EdgePickTest {
	private static int[] count(List<Integer> slices, java.util.function.IntUnaryOperator sides) {
		Random rnd = new Random(7);
		int[] c = new int[3]; // none, stay, flip
		for (int i = 0; i < 20_000; i++) {
			EdgePick p = EdgePick.pick(slices, sides, rnd);
			c[p == null ? 0 : p.flip() ? 2 : 1]++;
		}
		return c;
	}

	@Test
	void fieldBeforeARareHoversBothWays() {
		// Like a Flawless field whose end touches a rare: it used to always slip over.
		int[] c = count(List.of(4), si -> 2);
		assertTrue(c[1] > 4000 && c[2] > 4000, "stay " + c[1] + " flip " + c[2]);
		assertEquals(0.45, c[0] / 20_000.0, 0.02);
	}

	@Test
	void fieldAfterARareHoversBothWays() {
		// Like a Jaderald field whose start touches a rare: it used to always stay.
		int[] c = count(List.of(6), si -> 1);
		assertTrue(c[1] > 4000 && c[2] > 4000, "stay " + c[1] + " flip " + c[2]);
	}

	@Test
	void plainFieldsHoverSometimes() {
		// No rare neighbour (like a Precious Pearl): it used to never hover.
		int[] c = count(List.of(3, 10), si -> 0);
		assertEquals(0.30, (c[1] + c[2]) / 20_000.0, 0.02);
		assertEquals(c[1], c[2], 600);
	}

	@Test
	void nearMissBordersArePreferred() {
		Random rnd = new Random(3);
		int near = 0;
		int all = 0;
		for (int i = 0; i < 20_000; i++) {
			EdgePick p = EdgePick.pick(List.of(1, 2), si -> si == 1 ? 2 : 0, rnd);
			if (p != null && p.flip()) {
				all++;
				near += p.slice() == 1 ? 1 : 0;
			}
		}
		// 70% picked from the near-miss list, plus half of the other 30%.
		assertEquals(0.85, near / (double) all, 0.03);
	}
}
