package com.nucleus.client.divan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Which tools' farming time goes on the run timer. */
class ToolPoolTest {
	@Test
	void jadeFirstPutsTheWholeSetOnTheTimer() {
		ToolPool p = new ToolPool();
		p.farmed(150_000L);
		p.picked(4, false);
		assertEquals(150_000L, p.addToRun());
		// Only once, and the finished run knows all four are in its time.
		assertEquals(0L, p.addToRun());
		assertEquals(4, p.finishRun());
		assertEquals(0, p.finishRun());
	}

	@Test
	void farmingAheadCountsOneSetPerRun() {
		ToolPool p = new ToolPool();
		p.farmed(400_000L);
		p.picked(8, false);
		assertEquals(200_000L, p.addToRun());
		assertEquals(4, p.finishRun());
		assertEquals(200_000L, p.addToRun());
	}

	@Test
	void toolsAlreadyHeldAddNothing() {
		ToolPool p = new ToolPool();
		p.farmed(60_000L);
		p.picked(1, false);
		assertEquals(60_000L, p.addToRun());
		assertEquals(1, p.finishRun());
	}

	@Test
	void spareToolsFromARunCoverTheNextOne() {
		ToolPool p = new ToolPool();
		p.picked(6, true);
		assertEquals(4, p.finishRun());
		p.farmed(90_000L);
		p.picked(2, false);
		assertEquals(90_000L, p.addToRun());
		assertEquals(4, p.finishRun());
	}

	@Test
	void unusedTimeGoesWithTheRunThatUsedTheTools() {
		// Switch off: nothing added, the set still counts as used.
		ToolPool p = new ToolPool();
		p.farmed(120_000L);
		p.picked(4, false);
		assertEquals(0, p.finishRun());
		assertEquals(0L, p.addToRun());
		// A walk through the Mines without a tool doesn't pile up either.
		p.farmed(30_000L);
		p.finishRun();
		p.farmed(100_000L);
		p.picked(4, false);
		assertEquals(100_000L, p.addToRun());
	}
}
