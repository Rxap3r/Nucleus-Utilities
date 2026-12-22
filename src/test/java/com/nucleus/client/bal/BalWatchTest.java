package com.nucleus.client.bal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.nucleus.client.bal.BalWatch.BalState;

class BalWatchTest {
	private static final long T = 1_000_000L;

	private static BalState away(long now, boolean running, boolean ready, long goneSeen, long kill, long alive) {
		return BalWatch.decide(now, running, ready, false, false, false, 0L, goneSeen, kill, alive);
	}

	@Test
	void readyOnlyLastsThirtySeconds() {
		assertTrue(BalTimer.readyStill(false, true, T, T + 29_000));
		assertFalse(BalTimer.readyStill(false, true, T, T + 30_000));
		assertFalse(BalTimer.readyStill(true, false, 0L, T));
	}

	@Test
	void afterYourKillItCountsThenTrustsThenGivesUp() {
		long kill = T;
		assertEquals(BalState.DED, away(kill + 10_000, true, false, 0L, kill, kill - 5_000));
		// Countdown over, out of sight: he should be up.
		assertEquals(BalState.SPAWNED, away(kill + 70_000, false, true, 0L, kill, kill - 5_000));
		// Later someone else may have killed him.
		assertEquals(BalState.UNKNOWN, away(kill + 95_000, false, false, 0L, kill, kill - 5_000));
	}

	@Test
	void aDeathSeenGoesUnknownOnceHeCouldBeBack() {
		long gone = T;
		assertEquals(BalState.DESPAWNED, away(gone + 60_000, false, false, gone, 0L, gone - 1));
		assertEquals(BalState.UNKNOWN, away(gone + 91_000, false, false, gone, 0L, gone - 1));
	}

	@Test
	void onlyADeathInPlainViewStartsTheTimer() {
		assertTrue(BalWatch.goneInView(true, 20.0, 0L));
		assertTrue(BalWatch.goneInView(true, 20.0, 2_000L));
		// Never in view, or not for a while: he was behind a wall.
		assertFalse(BalWatch.goneInView(true, 20.0, T));
		assertFalse(BalWatch.goneInView(true, 20.0, 3_000L));
		// Outside Khazad-dum, or so far off that he may just have unloaded.
		assertFalse(BalWatch.goneInView(false, 20.0, 0L));
		assertFalse(BalWatch.goneInView(true, 60.0, 0L));
	}

	@Test
	void shrinkingFromABigSizeIsDying() {
		assertTrue(BalWatch.shrinking(27, 29));
		assertTrue(BalWatch.shrinking(18, 23));
		assertFalse(BalWatch.shrinking(29, 29));
		assertFalse(BalWatch.shrinking(7, 11));
	}

	@Test
	void inTheAreaWhatYouSeeWins() {
		assertEquals(BalState.SPAWNED, BalWatch.decide(T, false, false, true, true, true, 0L, 0L, 0L, T));
		assertEquals(BalState.SPAWNING, BalWatch.decide(T, false, false, true, false, true, 0L, 0L, 0L, T));
		// In his arena, no body, timer ended: he's not there, whatever the timer said.
		assertEquals(BalState.DESPAWNED, BalWatch.decide(T, false, true, false, false, true, 0L, 0L, 0L, 0L));
	}
}
