package com.nucleus.client.jackpot;

import java.util.random.RandomGenerator;

import com.nucleus.client.jackpot.JackpotAnimation.DropType;

/**
 * The spin-power and luck numbers shown before the wheel spins. They used
 * to be plain dice rolls, so a Jade Dye could open with "Super unlucky".
 * Now both follow the drop the wheel will land on: the rarer the drop,
 * the higher the range the number is picked from. Ranges overlap a little
 * in the middle so the show keeps some suspense, but a rare drop never
 * rolls below Lucky, and the cheapest never rolls Lucky or better.
 *
 * <p>Luck tiers (see {@link JackpotView#luckLabel()}): under 20 Super
 * unlucky, under 40 Unlucky, under 60 Average, under 80 Lucky, then SUPER
 * LUCKY. Power tiers: under 25 Weak, under 50 Decent, under 80 Powerful,
 * then HYPERSONIC.
 */
public final class JackpotRolls {
	private JackpotRolls() {
	}

	/** Lowest and highest luck (0-100) for this drop. */
	public static int[] luckRange(DropType t) {
		return switch (t) {
			case JADE_DYE -> new int[] { 88, 100 };
			case DIVANS_ALLOY -> new int[] { 82, 100 };
			case QUICK_CLAW -> new int[] { 66, 95 };
			case JADERALD, PRECIOUS_PEARL -> new int[] { 40, 79 };
			case GEMSTONE_MIXTURE, FLAWLESS_GEMSTONE -> new int[] { 20, 64 };
			case DIVAN_FRAGMENT -> new int[] { 0, 44 };
		};
	}

	/** Lowest and highest spin power (0-100) for this drop. */
	public static int[] powerRange(DropType t) {
		return switch (t) {
			case JADE_DYE -> new int[] { 75, 100 };
			case DIVANS_ALLOY -> new int[] { 70, 100 };
			case QUICK_CLAW -> new int[] { 55, 100 };
			case JADERALD, PRECIOUS_PEARL -> new int[] { 20, 85 };
			case GEMSTONE_MIXTURE, FLAWLESS_GEMSTONE, DIVAN_FRAGMENT -> new int[] { 0, 70 };
		};
	}

	public static int luck(DropType t, RandomGenerator rnd) {
		return pick(luckRange(t), rnd);
	}

	public static int power(DropType t, RandomGenerator rnd) {
		return pick(powerRange(t), rnd);
	}

	private static int pick(int[] range, RandomGenerator rnd) {
		return range[0] + rnd.nextInt(range[1] - range[0] + 1);
	}
}
