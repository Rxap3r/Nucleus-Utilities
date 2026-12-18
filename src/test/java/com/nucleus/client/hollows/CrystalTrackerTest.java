package com.nucleus.client.hollows;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Crystal pickup texts (titles and chat, lower case, no colour codes). */
class CrystalTrackerTest {
	@Test
	void foundCounterFromTitlesAndChat() {
		assertEquals(1, CrystalTracker.foundCounter("crystal found (1/5)"));
		assertEquals(2, CrystalTracker.foundCounter("✦ crystal found (2/5)"));
		assertEquals(5, CrystalTracker.foundCounter("crystal found! ( 5 / 5 )"));
	}

	@Test
	void noCounterMeansNoChime() {
		assertEquals(-1, CrystalTracker.foundCounter("you placed the amber crystal!"));
		assertEquals(-1, CrystalTracker.foundCounter("crystal found"));
		assertEquals(-1, CrystalTracker.foundCounter("found 3/5 items"));
	}

	@Test
	void crystalNames() {
		assertEquals("amethyst", CrystalTracker.crystalIn("you found the amethyst crystal!"));
		assertEquals("topaz", CrystalTracker.crystalIn("topaz crystal"));
		assertNull(CrystalTracker.crystalIn("crystal found (1/5)"));
	}
}
