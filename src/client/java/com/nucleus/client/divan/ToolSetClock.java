package com.nucleus.client.divan;

/**
 * Times one full set of four Scavenged tools: the time spent in the Mines
 * of Divan up to the fourth pickup. Time that led to no tool (walking
 * through, handing tools in, looking for the crystal) is dropped, so it
 * works during a run too.
 *
 * <p>Kept free of game classes so the rules can be tested.
 */
final class ToolSetClock {
	static final int TOOLS = 4;
	/** Out of the Mines this long: you left, it wasn't a hiccup of the area check. */
	static final long AWAY_MS = 10_000L;
	/** Four tools faster than this were given or picked back up, not farmed. */
	static final long SHORTEST_MS = 5_000L;

	private long ms = 0L;
	private long msAtPickup = 0L;
	private int tools = 0;
	private long awaySince = 0L;

	/** Active time in the Mines (negative: AFK time taken back). */
	void time(long d) {
		awaySince = 0L;
		ms = Math.max(msAtPickup, ms + d);
	}

	/** Farming time since the last pickup; ask before {@link #picked}. */
	long sincePickup() {
		return ms - msAtPickup;
	}

	/** Tools picked up. Returns the set's time when this completes one, else 0. */
	long picked(int count) {
		tools += count;
		msAtPickup = ms;
		if (tools < TOOLS) {
			return 0L;
		}
		long set = ms * TOOLS / tools;
		tools = 0;
		ms = 0L;
		msAtPickup = 0L;
		return set >= SHORTEST_MS ? set : 0L;
	}

	/** Not in the Mines at {@code now}. */
	void away(long now) {
		if (awaySince == 0L) {
			awaySince = now;
		} else if (now - awaySince >= AWAY_MS) {
			dropIdle();
		}
	}

	/** Forgets the time since the last pickup; tools already found keep theirs. */
	void dropIdle() {
		ms = msAtPickup;
	}
}
