package com.nucleus.client.jackpot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.IntUnaryOperator;

/**
 * Whether a spin hovers on a border before it settles, and how.
 *
 * <p>A hover ends one of two ways: it SLIPS OVER (parks just past the
 * slice's far border and falls back into it) or it STAYS (parks on the
 * slice's near border and rolls back into it). Either way the result is
 * the slice that was decided before the spin; the hover is only the show.
 *
 * <p>Slip over or stay is a coin flip for every drop. Borders next to a
 * rare field (the near misses) are picked more often, but any border can
 * be used, so no drop always goes the same way.
 */
public record EdgePick(int slice, boolean flip) {
	/** Chance of a hover when one of the drop's fields touches a rare field. */
	static final double CHANCE_NEAR_MISS = 0.55;
	/** Chance of a hover when none does (plain borders only). */
	static final double CHANCE_PLAIN = 0.30;
	/** When a near-miss border of the chosen kind exists, how often it's the one used. */
	static final double PREFER_NEAR_MISS = 0.70;

	/**
	 * Picks a hover among the drop's slices, or null for a plain landing.
	 * {@code sides} gives each slice's near-miss borders (1 = its start,
	 * where a stay hovers; 2 = its end, where a slip-over hovers).
	 */
	static EdgePick pick(List<Integer> slices, IntUnaryOperator sides, Random rnd) {
		if (slices.isEmpty()) {
			return null;
		}
		boolean anyNear = false;
		for (int si : slices) {
			anyNear |= sides.applyAsInt(si) != 0;
		}
		if (rnd.nextDouble() >= (anyNear ? CHANCE_NEAR_MISS : CHANCE_PLAIN)) {
			return null;
		}
		boolean flip = rnd.nextBoolean();
		int bit = flip ? 2 : 1;
		List<Integer> near = new ArrayList<>();
		for (int si : slices) {
			if ((sides.applyAsInt(si) & bit) != 0) {
				near.add(si);
			}
		}
		List<Integer> pool = !near.isEmpty() && rnd.nextDouble() < PREFER_NEAR_MISS ? near : slices;
		return new EdgePick(pool.get(rnd.nextInt(pool.size())), flip);
	}
}
