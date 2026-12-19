package com.nucleus.client.divan;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The detector mute keeps going briefly after the detector leaves your hand. */
class DetectorMuteTest {
	@Test
	void muteHoldsForTwoSeconds() {
		assertTrue(DetectorMute.isRecent(10_000L, 10_500L));
		assertTrue(DetectorMute.isRecent(10_000L, 12_000L));
		assertFalse(DetectorMute.isRecent(10_000L, 12_001L));
		assertFalse(DetectorMute.isRecent(0L, 500L));
	}
}
