package com.nucleus.client.hollows;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which chat lines "Hide crystal messages in chat" hides. */
class CrystalChatTest {
	private static final String BORDER = "▬".repeat(64);
	private static long clock = 1_000_000L;

	private static boolean hides(String line) {
		return CrystalChat.hides(line, false, clock);
	}

	@Test
	void foundBlockIsHiddenAsAWhole() {
		clock += 10_000L;
		assertTrue(CrystalChat.hides(BORDER, true, clock));
		assertTrue(hides("                       ✦ CRYSTAL FOUND (1/5)"));
		assertTrue(hides("                                Jade Crystal"));
		assertTrue(hides(""));
		assertFalse(hides("[MVP+] Steve: where is the jade crystal"));
		assertTrue(CrystalChat.hides(BORDER, true, clock));
		assertFalse(hides("Jade Crystal"));
		assertFalse(hides("RARE DROP! Something"));
	}

	@Test
	void aBlockThatNeverClosesEndsByItself() {
		clock += 10_000L;
		assertTrue(CrystalChat.hides(BORDER, true, clock));
		assertTrue(hides("✦ CRYSTAL FOUND (2/5)"));
		clock += 1_500L;
		assertFalse(hides("Some other line"));
	}

	@Test
	void placingAndMisclicks() {
		clock += 10_000L;
		assertTrue(hides("✦ You placed the Sapphire Crystal!"));
		assertTrue(hides("  Keep exploring the Crystal Hollows to find the rest!"));
		assertTrue(hides("You haven't found the Topaz Crystal yet!"));
		assertTrue(hides("You don't have the Topaz Crystal!"));
		assertTrue(hides("You have already placed this crystal!"));
	}

	@Test
	void lootAndOtherLinesStay() {
		clock += 10_000L;
		assertFalse(hides(BORDER));
		assertFalse(hides("  CRYSTAL NUCLEUS LOOT BUNDLE"));
		assertFalse(hides("    Flawless Jade Gemstone"));
		assertFalse(hides("Pick it up near the Nucleus Vault!"));
		assertFalse(hides("[NPC] Keeper of Lapis: You found all of the items! Behold... the Jade Crystal!"));
		assertFalse(hides("Party > Steve: you haven't placed the jade crystal"));
		assertFalse(hides("You need a tool with a Breaking Power of 7 to mine Jade Gemstone Block!"));
		assertFalse(hides("You found a Treasure Chest!"));
	}
}
