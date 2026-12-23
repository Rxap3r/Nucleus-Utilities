package com.nucleus.client.divan;

import com.nucleus.SpeedrunStore;

/**
 * Keeps track of which Scavenged tools were farmed while a run's timer was
 * running, so their time isn't counted again. No game calls, so the maths
 * can be tested.
 */
final class ToolPool {
	private static final int SET = SpeedrunStore.TOOLS_PER_SET;

	/** Tools whose farming time is in a run time, not yet used up by a finished run. */
	private int timedTools = 0;

	void pickedDuringRun(int tools) {
		timedTools += tools;
	}

	/** A run finished and used a set: how many of its tools have their time in a run. */
	int finishRun() {
		int timed = Math.min(SET, timedTools);
		timedTools -= timed;
		return timed;
	}
}
