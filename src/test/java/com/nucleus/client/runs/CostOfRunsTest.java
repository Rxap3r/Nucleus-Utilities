package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** /nut cost: today's cost per run times the runs, loot and time from past averages. */
class CostOfRunsTest {
	@Test
	void costLootProfitAndTimeScaleWithTheRuns() {
		// 4 past runs with 100M loot in total = 25M a run.
		RunProfit.Totals past = new RunProfit.Totals(100_000_000L, 0L, 0L, 4);
		CostOfRuns.Plan p = CostOfRuns.plan(100, 10_000_000L, past, 180_000L, 20_000L);
		assertEquals(1_000_000_000L, p.cost());
		assertEquals(25_000_000L, p.lootPerRun());
		assertEquals(2_500_000_000L, p.loot());
		assertEquals(1_500_000_000L, p.profit());
		// 3 min a run + 20 s tool farming.
		assertEquals(200_000L, p.msPerRun());
		assertEquals(20_000_000L, p.timeMs());
		assertEquals(4, p.pastRuns());
	}

	@Test
	void noPastRunsMeansUnknownLootAndTime() {
		CostOfRuns.Plan p = CostOfRuns.plan(10, 5_000_000L, new RunProfit.Totals(0L, 0L, 0L, 0), 0L, 0L);
		assertFalse(p.knowsLoot());
		assertEquals(50_000_000L, p.cost());
		assertEquals(-1L, p.timeMs());
	}

	@Test
	void shoppingListFollowsTheHandIn() {
		assertEquals("100 Jungle Keys, 100 of each robot part", CostOfRuns.shoppingList(100, false, false));
		assertEquals("1,000 Jungle Keys, 1,000 Precursor Apparatus, 1,000 Goblin Eggs",
			CostOfRuns.shoppingList(1000, true, true));
		assertEquals("1 Jungle Key, 1 of each robot part, 1 Goblin Egg", CostOfRuns.shoppingList(1, false, true));
	}

	@Test
	void timeReadsInHoursAndMinutes() {
		assertEquals("about 45m", CostOfRuns.hoursMinutes(45 * 60_000L));
		assertEquals("about 5h 20m", CostOfRuns.hoursMinutes((5 * 60 + 20) * 60_000L));
		assertEquals("about 1m", CostOfRuns.hoursMinutes(10_000L));
	}
}
