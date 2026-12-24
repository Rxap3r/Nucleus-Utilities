package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Tool farming time counted in coins per hour. */
class ToolFarmingTest {
	@Test
	void ownTimeWinsOverTheMeasuredOne() {
		assertEquals(270_000L, RunProfit.toolMsPerRun(270, 30_000L, 600_000L, 8));
		// The last full set beats the all-time average.
		assertEquals(30_000L, RunProfit.toolMsPerRun(0, 30_000L, 600_000L, 8));
		// 10 minutes for 8 tools = two sets of four: 5 minutes a set.
		assertEquals(300_000L, RunProfit.toolMsPerRun(0, 0L, 600_000L, 8));
		assertEquals(0L, RunProfit.toolMsPerRun(0, 0L, 600_000L, 3));
		assertEquals(0L, RunProfit.toolMsPerRun(0, 0L, 600_000L, 0));
	}

	@Test
	void farmingTimeLowersCoinsPerHour() {
		// 5 min runs at 10M profit: 12 runs/hour = 120M/h.
		assertEquals(120_000_000L, RunProfit.coinsPerHour(10_000_000L, 300_000L, 0L));
		// Plus 5 min farming per run: 6 runs/hour = 60M/h.
		assertEquals(60_000_000L, RunProfit.coinsPerHour(10_000_000L, 300_000L, 300_000L));
		assertNull(RunProfit.coinsPerHour(10_000_000L, 0L, 300_000L));
	}

	@Test
	void sessionCountsFarmingOnlyOnce() {
		// 1 hour since the first run, 6 runs, 5 min per set: +30 min.
		assertEquals(5_400_000L, RunProfit.sessionMs(3_600_000L, 6, 300_000L, 0L));
		// 10 min of that farming happened inside the hour: only +20 min.
		assertEquals(4_800_000L, RunProfit.sessionMs(3_600_000L, 6, 300_000L, 600_000L));
		// More farmed inside than the runs used: nothing added.
		assertEquals(3_600_000L, RunProfit.sessionMs(3_600_000L, 1, 300_000L, 900_000L));
	}

	@Test
	void toolsFarmedOnTheTimerAreNotAddedAgain() {
		// Nothing farmed during runs: the whole set counts.
		assertEquals(300_000L, RunProfit.preparedMs(300_000L, 5, 0));
		assertEquals(300_000L, RunProfit.preparedMs(300_000L, 0, 0));
		// Every run farmed its own four tools: nothing to add.
		assertEquals(0L, RunProfit.preparedMs(300_000L, 5, 20));
		// Half of the runs did, or every run got two of its four.
		assertEquals(150_000L, RunProfit.preparedMs(300_000L, 2, 4));
	}

	@Test
	void typedSetTimesAreRead() {
		assertEquals(270, RunProfit.parseSetSeconds("4:30"));
		assertEquals(270, RunProfit.parseSetSeconds("4m30s"));
		assertEquals(300, RunProfit.parseSetSeconds("5m"));
		assertEquals(270, RunProfit.parseSetSeconds("4.5"));
		assertEquals(90, RunProfit.parseSetSeconds("90s"));
		assertEquals(0, RunProfit.parseSetSeconds(""));
		assertNull(RunProfit.parseSetSeconds("soon"));
		assertEquals("4m 30s", RunProfit.minSec(270_000L));
	}
}
