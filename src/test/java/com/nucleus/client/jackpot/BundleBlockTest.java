package com.nucleus.client.jackpot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The loot bundle block in chat: only loot inside an open block can spin the wheel. */
class BundleBlockTest {
	private static final String DIVIDER = "▬".repeat(40);

	private static BundleBlock.Kind feed(BundleBlock b, String raw, long now) {
		return b.feed(raw, raw.trim().toLowerCase(), now).kind();
	}

	@Test
	void fullBlock() {
		BundleBlock b = new BundleBlock();
		assertEquals(BundleBlock.Kind.STRAY_LOOT, feed(b, "    Jaderald", 0));
		assertEquals(BundleBlock.Kind.START, feed(b, "  CRYSTAL NUCLEUS LOOT BUNDLE", 1000));
		assertTrue(b.isOpen());
		assertEquals(BundleBlock.Kind.LOOT, feed(b, "    2x Jaderald", 1100));
		assertEquals(BundleBlock.Kind.LOOT, feed(b, "    Divan Fragment x3", 1200));
		assertEquals(BundleBlock.Kind.OTHER, feed(b, "  REWARDS", 1250));
		assertEquals(BundleBlock.Kind.END, feed(b, DIVIDER, 1300));
		assertFalse(b.isOpen());
		// Loot after the block is other loot: never spins.
		assertEquals(BundleBlock.Kind.STRAY_LOOT, feed(b, "    Quick Claw", 1400));
	}

	@Test
	void dividerOnlyClosesAnOpenBlock() {
		BundleBlock b = new BundleBlock();
		assertEquals(BundleBlock.Kind.OTHER, feed(b, DIVIDER, 0));
		// Too short to be the divider.
		feed(b, "  CRYSTAL NUCLEUS LOOT BUNDLE", 0);
		assertEquals(BundleBlock.Kind.OTHER, feed(b, "▬▬▬▬", 10));
		assertTrue(b.isOpen());
	}

	@Test
	void blockThatNeverClosesTimesOut() {
		BundleBlock b = new BundleBlock();
		feed(b, "  CRYSTAL NUCLEUS LOOT BUNDLE", 0);
		assertEquals(BundleBlock.Kind.LOOT, feed(b, "    Jaderald", BundleBlock.TIMEOUT_MS));
		BundleBlock.Result late = b.feed("    Jaderald", "jaderald", BundleBlock.TIMEOUT_MS + 1);
		assertEquals(BundleBlock.Kind.STRAY_LOOT, late.kind());
		assertTrue(late.timedOut());
		assertFalse(b.isOpen());
	}

	@Test
	void newHeadingRestartsTheBlock() {
		BundleBlock b = new BundleBlock();
		feed(b, "  CRYSTAL NUCLEUS LOOT BUNDLE", 0);
		assertEquals(BundleBlock.Kind.START, feed(b, "  CRYSTAL NUCLEUS LOOT BUNDLE", 29_000));
		assertEquals(BundleBlock.Kind.LOOT, feed(b, "    Jaderald", 50_000));
	}
}
