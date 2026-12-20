package com.nucleus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Best times under the first-crystal timer: old-timer and incomplete runs never count. */
class SpeedrunStoreTest {
	private static SpeedrunStore.RunRecord run(long total, int startRule, boolean incomplete) {
		SpeedrunStore.RunRecord r = new SpeedrunStore.RunRecord();
		r.finishedAt = 1_700_000_000_000L + total;
		r.totalMs = total;
		r.ids = List.of("jade", "place");
		r.splits = List.of(total / 2, total);
		r.segments = List.of(total / 2, total - total / 2);
		r.startRule = startRule;
		r.incomplete = incomplete;
		return r;
	}

	@Test
	void oldSavesReadAsOldTimer() {
		SpeedrunStore.RunRecord r = new com.google.gson.Gson().fromJson(
			"{\"finishedAt\":5,\"totalMs\":250000,\"ids\":[\"jade\"]}", SpeedrunStore.RunRecord.class);
		assertEquals(0, r.startRule);
		assertFalse(r.incomplete);
		assertFalse(SpeedrunStore.countsForRecords(r));
	}

	@Test
	void timerRuleStepDropsOldBests() {
		SpeedrunStore s = new SpeedrunStore();
		s.runHistory.add(run(30_000L, 0, false));
		s.runHistory.add(run(400_000L, 1, false));
		s.runHistory.add(run(20_000L, 1, true));
		s.bestTotalMs = 30_000L;
		assertTrue(s.applyTimerRule());
		assertEquals(400_000L, s.bestTotalMs);
		assertEquals(200_000L, s.bestRunSplits.get("jade"));
		assertEquals(200_000L, s.bestSegments.get("jade"));
		// Only once.
		assertFalse(s.applyTimerRule());
	}

	@Test
	void noCountingRunsMeansNoBest() {
		SpeedrunStore s = new SpeedrunStore();
		s.runHistory.add(run(300_000L, 0, false));
		s.bestTotalMs = 300_000L;
		s.bestSplits.put("jade", 1L);
		s.recomputeBests();
		assertEquals(-1L, s.bestTotalMs);
		assertTrue(s.bestSplits.isEmpty());
		assertTrue(s.bestRunSplits.isEmpty());
	}

	@Test
	void averageSkipsIncompleteRuns() {
		SpeedrunStore s = new SpeedrunStore();
		s.runHistory.add(run(300_000L, 1, false));
		s.runHistory.add(run(10_000L, 1, true));
		s.runTotals.add(300_000L);
		s.runTotals.add(10_000L);
		assertEquals(300_000L, s.trimmedAverageMs());
	}
}
