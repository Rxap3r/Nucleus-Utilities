package com.nucleus.client.hollows;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** SAFE MODE lets only the Nucleus warp through. */
class SafeModeTest {
	@Test
	void nucleusWarpPasses() {
		assertFalse(SafeMode.isBlockedWarp("warp nucleus"));
		assertFalse(SafeMode.isBlockedWarp("/warp cn"));
		assertFalse(SafeMode.isBlockedWarp("  /WARP Nucleus  "));
	}

	@Test
	void otherWarpsAreBlocked() {
		assertTrue(SafeMode.isBlockedWarp("warp hub"));
		assertTrue(SafeMode.isBlockedWarp("/warp"));
		assertTrue(SafeMode.isBlockedWarp("//warp island"));
		assertTrue(SafeMode.isBlockedWarp("warp nucleus2"));
	}

	@Test
	void otherCommandsAreLeftAlone() {
		assertFalse(SafeMode.isBlockedWarp("hub"));
		assertFalse(SafeMode.isBlockedWarp("warpzone"));
		assertFalse(SafeMode.isBlockedWarp("pc hello"));
		assertFalse(SafeMode.isBlockedWarp(null));
	}
}
