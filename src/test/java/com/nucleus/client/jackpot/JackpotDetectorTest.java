package com.nucleus.client.jackpot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.nucleus.client.jackpot.JackpotAnimation.DropType;

/** Bundle loot lines and rare-drop announcements, as they arrive (lower case, no apostrophes). */
class JackpotDetectorTest {
	@Test
	void bundleLinesNameTheWheelDrops() {
		assertEquals(DropType.DIVANS_ALLOY, JackpotDetector.matchItem("    divans alloy"));
		assertEquals(DropType.QUICK_CLAW, JackpotDetector.matchItem("    quick claw"));
		assertEquals(DropType.JADE_DYE, JackpotDetector.matchItem("    jade dye"));
		assertEquals(DropType.PRECIOUS_PEARL, JackpotDetector.matchItem("    2x precious pearl"));
		assertNull(JackpotDetector.matchItem("    jaderald"));
		assertNull(JackpotDetector.matchItem("    treasurite"));
	}

	@Test
	void bestDropInABundleGetsTheWheel() {
		assertTrue(DropType.QUICK_CLAW.beats(DropType.DIVAN_FRAGMENT));
		assertFalse(DropType.DIVAN_FRAGMENT.beats(DropType.QUICK_CLAW));
		assertFalse(DropType.QUICK_CLAW.beats(DropType.QUICK_CLAW));
		assertTrue(DropType.JADE_DYE.beats(DropType.DIVANS_ALLOY));
		// Every drop has a place in the order: a fragment never beats any of them.
		for (DropType t : DropType.values()) {
			assertEquals(t != DropType.DIVAN_FRAGMENT, t.beats(DropType.DIVAN_FRAGMENT));
		}
	}

	@Test
	void announcementsNeedADropPrefix() {
		assertEquals(DropType.QUICK_CLAW, JackpotDetector.matchAnnouncement("rare drop! quick claw"));
		assertEquals(DropType.DIVANS_ALLOY, JackpotDetector.matchAnnouncement("crazy rare drop! divans alloy (+300% magic find)"));
		assertEquals(DropType.JADE_DYE, JackpotDetector.matchAnnouncement("pet drop! jade dye"));
		assertNull(JackpotDetector.matchAnnouncement("steve: i got a quick claw"));
	}

	@Test
	void gamblerItems() {
		assertEquals("fragment", JackpotDetector.matchGamblerItem("    divan fragment"));
		assertEquals("jaderald", JackpotDetector.matchGamblerItem("    2x jaderald"));
		assertEquals("alloy", JackpotDetector.matchGamblerItem("    divans alloy"));
		assertNull(JackpotDetector.matchGamblerItem("    gemstone mixture"));
	}

	@Test
	void stackSizeOnEitherSide() {
		assertEquals(2, JackpotDetector.lootAmount("2x jaderald"));
		assertEquals(3, JackpotDetector.lootAmount("jaderald x3"));
		assertEquals(1, JackpotDetector.lootAmount("jaderald"));
		assertEquals(1, JackpotDetector.lootAmount("0x jaderald"));
	}

	@Test
	void flawlessGemName() {
		assertArrayEquals(new String[] { "Flawless Ruby", "ruby" },
			JackpotDetector.flawlessParts("flawless ruby gemstone x2"));
		assertArrayEquals(new String[] { "Flawless Gemstone", "ruby" },
			JackpotDetector.flawlessParts("flawless gemstone"));
	}

	@Test
	void dividerLine() {
		assertTrue(JackpotDetector.isDividerLine("▬".repeat(64)));
		assertFalse(JackpotDetector.isDividerLine("▬".repeat(10)));
		assertFalse(JackpotDetector.isDividerLine("▬".repeat(40) + "x"));
	}
}
