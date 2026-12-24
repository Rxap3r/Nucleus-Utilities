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

	@Test
	void rngMeterAndToolFarmingSurviveARestart() {
		SpeedrunStore saved = new SpeedrunStore();
		saved.rngXp = 412_000L;
		saved.rngTarget = "DIVAN_ALLOY";
		saved.rngXpAtSync = 400_000L;
		saved.rngXpPerRun = 1_500L;
		saved.rngSyncedAt = 1_700_000_000_000L;
		saved.rngRunsSinceSync = 8;
		saved.toolFarmTools = 12;
		saved.addToolSet(40_000L);
		saved.addToolSet(31_000L);
		saved.toolFarmToolMs = 360_000L;
		saved.toolFarmMs = 90_000L;
		saved.toolFarmSets = 3;
		com.google.gson.Gson gson = new com.google.gson.Gson();
		SpeedrunStore loaded = gson.fromJson(gson.toJson(saved), SpeedrunStore.class);
		SpeedrunStore s = new SpeedrunStore();
		s.copyCounters(loaded);
		assertEquals(412_000L, s.rngXp);
		assertEquals("DIVAN_ALLOY", s.rngTarget);
		assertEquals(400_000L, s.rngXpAtSync);
		assertEquals(1_500L, s.rngXpPerRun);
		assertEquals(1_700_000_000_000L, s.rngSyncedAt);
		assertEquals(8, s.rngRunsSinceSync);
		assertEquals(12, s.toolFarmTools);
		assertEquals(List.of(40_000L, 31_000L), s.toolSetTimes);
		assertEquals(360_000L, s.toolFarmToolMs);
		assertEquals(90_000L, s.toolFarmMs);
		assertEquals(3, s.toolFarmSets);
	}

	@Test
	void oldSaveWithoutRngMeterStaysUnsynced() {
		SpeedrunStore loaded = new com.google.gson.Gson().fromJson("{\"completedRuns\":5}", SpeedrunStore.class);
		SpeedrunStore s = new SpeedrunStore();
		s.copyCounters(loaded);
		assertEquals(-1L, s.rngXp);
		assertEquals(0, s.toolFarmTools);
	}

	@Test
	void runsWithFarmingHaveTheirOwnBest() {
		SpeedrunStore s = new SpeedrunStore();
		assertEquals(null, s.bestWithFarming());
		SpeedrunStore.RunRecord prepared = run(300_000L, 1, false);
		SpeedrunStore.RunRecord slow = run(500_000L, 1, false);
		slow.farmedMs = 150_000L;
		SpeedrunStore.RunRecord fast = run(450_000L, 1, false);
		fast.farmedMs = 120_000L;
		SpeedrunStore.RunRecord broken = run(400_000L, 1, true);
		broken.farmedMs = 120_000L;
		s.runHistory.addAll(java.util.List.of(prepared, slow, fast, broken));
		assertEquals(fast, s.bestWithFarming());
	}

	@Test
	void runsWithTheirFirstCrystalHaveTheirOwnBest() {
		SpeedrunStore s = new SpeedrunStore();
		SpeedrunStore.RunRecord old = run(200_000L, 1, false);
		SpeedrunStore.RunRecord timed = run(215_000L, 1, false);
		timed.firstMs = 25_000L;
		SpeedrunStore.RunRecord byHand = run(230_000L, 2, false);
		s.runHistory.addAll(java.util.List.of(old, timed, byHand));
		s.recomputeBests();
		assertEquals(200_000L, s.bestTotalMs);
		assertTrue(s.useFirstTimes(true));
		assertFalse(s.useFirstTimes(true));
		assertEquals(215_000L, s.bestTotalMs);
		assertFalse(s.comparable(old));
		assertTrue(s.comparable(byHand));
		// Achievements go by the run alone.
		assertEquals(190_000L, s.bestAloneMs());
		assertTrue(s.useFirstTimes(false));
		assertEquals(200_000L, s.bestTotalMs);
	}

	@Test
	void stepSplitsAreOffForNewPlayersOnly() {
		SpeedrunStore fresh = new SpeedrunStore();
		assertFalse(fresh.isEnabled("yolkar"));
		assertFalse(fresh.isEnabled("key"));
		assertTrue(fresh.isEnabled("amber"));
		// A save from before "Give key" keeps "Give egg" as it was.
		List<String> oldOrder = List.of("amber", "yolkar", "sapphire", "jade", "amethyst", "topaz");
		SpeedrunStore old = new SpeedrunStore();
		SpeedrunStore.keepEggSplit(oldOrder, old.enabled);
		assertTrue(old.isEnabled("yolkar"));
		assertFalse(old.isEnabled("key"));
		SpeedrunStore off = new SpeedrunStore();
		off.enabled.put("yolkar", false);
		SpeedrunStore.keepEggSplit(oldOrder, off.enabled);
		assertFalse(off.isEnabled("yolkar"));
		// A new player's save stays off when it's loaded again.
		SpeedrunStore.keepEggSplit(fresh.order, fresh.enabled);
		assertFalse(fresh.isEnabled("yolkar"));
	}

	@Test
	void timerUsesTheLastSetAndCoinsPerHourTheMiddleOne() {
		SpeedrunStore s = new SpeedrunStore();
		assertEquals(0L, s.lastToolSetMs());
		assertEquals(0L, s.middleToolSetMs());
		s.addToolSet(500_000L); // too old once five newer ones are in
		for (long ms : new long[] { 30_000L, 35_000L, 28_000L, 32_000L, 180_000L }) {
			s.addToolSet(ms);
		}
		assertEquals(5, s.toolSetTimes.size());
		assertEquals(180_000L, s.lastToolSetMs());
		assertEquals(32_000L, s.middleToolSetMs());
	}

	@Test
	void timeInAllRuns() {
		SpeedrunStore s = new SpeedrunStore();
		assertEquals("0m", SpeedrunStore.hours(s.totalRunMs()));
		s.runTotals.addAll(List.of(2_400_000L, 1_500_000L));
		assertEquals("1h 05m", SpeedrunStore.hours(s.totalRunMs()));
		assertEquals("42m", SpeedrunStore.hours(42 * 60_000L));
		assertEquals("1,250h 00m", SpeedrunStore.hours(1_250 * 3_600_000L));
	}
}
