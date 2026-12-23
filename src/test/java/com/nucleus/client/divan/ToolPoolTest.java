package com.nucleus.client.divan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Which of a run's tools were farmed on the run timer. */
class ToolPoolTest {
	@Test
	void toolsFarmedDuringTheRunCountOnce() {
		ToolPool p = new ToolPool();
		assertEquals(0, p.finishRun());
		p.pickedDuringRun(3);
		assertEquals(3, p.finishRun());
		assertEquals(0, p.finishRun());
	}

	@Test
	void spareToolsFromARunCoverTheNextOne() {
		ToolPool p = new ToolPool();
		p.pickedDuringRun(6);
		assertEquals(4, p.finishRun());
		assertEquals(2, p.finishRun());
	}
}
