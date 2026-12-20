package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.nucleus.SpeedrunStore;

class RunGoalTest {
	@Test
	void barFillsByShare() {
		assertEquals("\u25A1".repeat(10), RunGoal.bar(0, 10));
		assertEquals("\u25A0".repeat(3) + "\u25A1".repeat(7), RunGoal.bar(3, 10));
		assertEquals("\u25A0".repeat(5) + "\u25A1".repeat(5), RunGoal.bar(2, 4));
		assertEquals("\u25A0".repeat(10), RunGoal.bar(12, 10));
	}

	@Test
	void linesSayDoneAtGoal() {
		assertEquals("7 / 10 runs", RunGoal.lines(7, 10)[1]);
		assertEquals("Done! 10 / 10 runs", RunGoal.lines(10, 10)[1]);
	}

	@Test
	void countsOnlyRunsSinceStart() {
		List<SpeedrunStore.RunRecord> h = new ArrayList<>();
		for (long t : new long[] { 100, 999, 1000, 5000 }) {
			SpeedrunStore.RunRecord r = new SpeedrunStore.RunRecord();
			r.finishedAt = t;
			h.add(r);
		}
		assertEquals(2, RunGoal.countSince(h, 1000));
	}
}
