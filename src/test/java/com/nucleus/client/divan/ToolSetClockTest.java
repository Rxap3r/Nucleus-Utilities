package com.nucleus.client.divan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The time of the last full set of Scavenged tools. */
class ToolSetClockTest {
	@Test
	void theFourthToolClosesTheSet() {
		ToolSetClock c = new ToolSetClock();
		for (int i = 0; i < 3; i++) {
			c.time(8_000L);
			assertEquals(0L, c.picked(1));
		}
		c.time(6_000L);
		assertEquals(6_000L, c.sincePickup());
		assertEquals(30_000L, c.picked(1));
		// The next set starts at zero.
		c.time(20_000L);
		assertEquals(0L, c.picked(2));
		c.time(20_000L);
		assertEquals(40_000L, c.picked(2));
	}

	@Test
	void timeWithoutAToolIsDropped() {
		ToolSetClock c = new ToolSetClock();
		c.time(60_000L); // walked through the Mines
		c.away(1_000L);
		c.away(1_000L + ToolSetClock.AWAY_MS);
		c.time(10_000L);
		c.picked(2);
		c.time(45_000L); // handed tools in
		c.dropIdle();
		c.time(20_000L);
		assertEquals(30_000L, c.picked(2));
	}

	@Test
	void aShortHiccupKeepsTheTime() {
		ToolSetClock c = new ToolSetClock();
		c.time(20_000L);
		c.away(1_000L);
		c.away(2_000L);
		c.time(10_000L);
		assertEquals(30_000L, c.picked(4));
	}

	@Test
	void afkTimeIsTakenBackAndGivenToolsDontCount() {
		ToolSetClock c = new ToolSetClock();
		c.time(40_000L);
		c.time(-10_000L);
		assertEquals(30_000L, c.picked(4));
		c.time(1_000L);
		assertEquals(0L, c.picked(4));
	}
}
