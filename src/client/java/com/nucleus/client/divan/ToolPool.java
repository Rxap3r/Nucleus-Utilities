package com.nucleus.client.divan;

import com.nucleus.SpeedrunStore;

/**
 * Keeps track of which farmed Scavenged tools already cost time in a run.
 * Tools and farming time from outside runs wait here until a run uses them.
 * No game calls, so the maths can be tested.
 */
final class ToolPool {
	private static final int SET = SpeedrunStore.TOOLS_PER_SET;

	/** Tools whose farming time is in a run time, not yet used up by a finished run. */
	private int timedTools = 0;
	/** Tools farmed outside runs, and the farming time that took. */
	private int waitingTools = 0;
	private long waitingMs = 0L;

	/** Farming time outside a run (negative takes AFK time back). */
	void farmed(long ms) {
		waitingMs = Math.max(0L, waitingMs + ms);
	}

	void picked(int tools, boolean duringRun) {
		if (duringRun) {
			timedTools += tools;
		} else {
			waitingTools += tools;
		}
	}

	/**
	 * The farming time to put on a starting run's timer: that of the tools
	 * farmed for it, at most one set. With more waiting, each tool counts
	 * for its share of the time.
	 */
	long addToRun() {
		int take = Math.min(waitingTools, SET - Math.min(SET, timedTools));
		if (take <= 0) {
			return 0L;
		}
		long ms = useWaiting(take);
		timedTools += take;
		return ms;
	}

	/** A run finished and used a set: how many of its tools have their time in a run. */
	int finishRun() {
		int timed = Math.min(SET, timedTools);
		timedTools -= timed;
		useWaiting(Math.min(waitingTools, SET - timed));
		if (waitingTools == 0) {
			// Time in the Mines without a tool to show for it isn't the next set's.
			waitingMs = 0L;
		}
		return timed;
	}

	private long useWaiting(int tools) {
		if (tools <= 0) {
			return 0L;
		}
		long ms = waitingMs * tools / waitingTools;
		waitingTools -= tools;
		waitingMs -= ms;
		return ms;
	}
}
