package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.nucleus.SpeedrunStore.RunRecord;

/** The time added for a run's first crystal. */
class FirstCrystalTest {
	private static RunRecord run(String start, String id, long segment) {
		RunRecord r = new RunRecord();
		r.finishedAt = 1L;
		r.totalMs = 200_000L;
		r.startRule = 1;
		r.startCrystal = start;
		r.ids = new ArrayList<>(List.of(id));
		r.segments = new ArrayList<>(List.of(segment));
		return r;
	}

	@Test
	void startingValuesUntilThreeRuns() {
		List<RunRecord> h = new ArrayList<>();
		assertEquals(new FirstCrystal.Time(25_000L, false), FirstCrystal.of("amethyst", h));
		h.add(run("amber", "amethyst", 15_000L));
		h.add(run("amber", "amethyst", 40_000L));
		assertEquals(25_000L, FirstCrystal.of("amethyst", h).ms());
		h.add(run("amber", "amethyst", 18_000L));
		assertEquals(new FirstCrystal.Time(18_000L, true), FirstCrystal.of("amethyst", h));
		assertEquals(30_000L, FirstCrystal.of("topaz", h).ms());
	}

	@Test
	void runsThatCantTellAreLeftOut() {
		List<RunRecord> h = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			h.add(run("amethyst", "amethyst", 15_000L)); // was first itself
			h.add(run("amber", "amethyst", 100L)); // closed by the finish
			RunRecord broken = run("amber", "amethyst", 15_000L);
			broken.incomplete = true;
			h.add(broken);
		}
		assertEquals(new FirstCrystal.Time(25_000L, false), FirstCrystal.of("amethyst", h));
	}

	@Test
	void onlyTheNewestCount() {
		List<RunRecord> h = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			h.add(run("amber", "topaz", i < 10 ? 60_000L : 20_000L));
		}
		assertEquals(20_000L, FirstCrystal.of("topaz", h).ms());
	}

	@Test
	void jadeLeavesOutToolFarmingAndAmberHasTheEgg() {
		List<RunRecord> h = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			RunRecord jade = run("amber", "jade", 270_000L);
			jade.farmedMs = 240_000L;
			jade.farmedAtJade = true;
			h.add(jade);
			RunRecord farmedInRun = run("amber", "jade", 200_000L);
			farmedInRun.toolsInRun = 4;
			h.add(farmedInRun);
			RunRecord amber = run("jade", "yolkar", 10_000L);
			amber.ids.add("amber");
			amber.segments.add(12_000L);
			h.add(amber);
		}
		assertEquals(30_000L, FirstCrystal.of("jade", h).ms());
		assertEquals(22_000L, FirstCrystal.of("amber", h).ms());
	}

	@Test
	void jadeFirstIsOneLineWithTheToolFarmingInIt() {
		assertEquals("§8First crystal added to the timer: §7+1:02.5 §8(tool farming 0:55.0 + your usual time 0:07.5)",
			FirstCrystal.addedLine(new FirstCrystal.Time(7_500L, true), 55_000L));
		assertEquals("§8First crystal added to the timer: §7+0:25.0 §8(your usual time)",
			FirstCrystal.addedLine(new FirstCrystal.Time(25_000L, true), 0L));
	}

	@Test
	void theKeySplitCountsTowardAmethyst() {
		List<RunRecord> h = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			RunRecord r = run("jade", "key", 10_000L);
			r.ids = List.of("key", "amethyst", "place");
			r.splits = List.of(10_000L, 25_000L, 60_000L);
			r.segments = List.of(10_000L, 15_000L, 35_000L);
			h.add(r);
		}
		assertEquals(new FirstCrystal.Time(25_000L, true), FirstCrystal.of("amethyst", h));
	}

	@Test
	void olderRunsWithAGiveToolSplitDontCountForJade() {
		List<RunRecord> h = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			RunRecord r = run("amber", "tool", 40_000L);
			r.ids.add("jade");
			r.segments.add(7_500L);
			h.add(r);
		}
		assertEquals(new FirstCrystal.Time(20_000L, false), FirstCrystal.of("jade", h));
	}

	@Test
	void farmingDuringTheRunIsTakenOffJade() {
		List<RunRecord> h = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			RunRecord r = run("amber", "jade", 48_000L);
			r.toolsInRun = 4;
			r.jadeFarmMs = 30_000L;
			h.add(r);
		}
		assertEquals(new FirstCrystal.Time(18_000L, true), FirstCrystal.of("jade", h));
	}
}
