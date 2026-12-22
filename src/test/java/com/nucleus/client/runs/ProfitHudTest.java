package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.nucleus.SpeedrunStore;

/** Session profit: which runs count, and profit per hour. */
class ProfitHudTest {
	private static SpeedrunStore.RunRecord run(long finishedAt, long totalMs, long value, long cost) {
		SpeedrunStore.RunRecord r = new SpeedrunStore.RunRecord();
		r.finishedAt = finishedAt;
		r.totalMs = totalMs;
		r.loot.add("Jaderald");
		r.lootValue = value;
		r.runCost = cost;
		return r;
	}

	@Test
	void onlyRunsSinceTheSessionStartCount() {
		List<SpeedrunStore.RunRecord> h = new ArrayList<>();
		h.add(run(1_000L, 500L, 9_000_000L, 1_000_000L)); // before the session
		h.add(run(10_000L, 4_000L, 5_000_000L, 2_000_000L));
		h.add(run(20_000L, 5_000L, 1_000_000L, 2_000_000L));
		ProfitHud.Session s = ProfitHud.compute(h, 5_000L);
		assertEquals(2, s.runs());
		assertEquals(2, s.priced());
		assertEquals(2_000_000L, s.profit());
		assertEquals(6_000L, s.firstStart());
	}

	@Test
	void runsWithoutLootCountButAreNotPriced() {
		List<SpeedrunStore.RunRecord> h = new ArrayList<>();
		SpeedrunStore.RunRecord noLoot = run(10_000L, 4_000L, 0L, 0L);
		noLoot.loot.clear();
		h.add(noLoot);
		ProfitHud.Session s = ProfitHud.compute(h, 0L);
		assertEquals(1, s.runs());
		assertEquals(0, s.priced());
		assertNull(s.perHour(10_000_000L));
	}

	@Test
	void perHourFromTheFirstRunsStart() {
		ProfitHud.Session s = new ProfitHud.Session(3, 3, 10_000_000L, 0L + 1L, 12_000_000L, 2_000_000L, 0);
		// 10M over 30 minutes = 20M per hour.
		assertEquals(20_000_000L, s.perHour(1L + 30 * 60_000L));
		// Under a minute in: no rate yet.
		assertNull(s.perHour(1L + 59_000L));
	}
}
