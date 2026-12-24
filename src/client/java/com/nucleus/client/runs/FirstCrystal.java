package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.nucleus.SpeedrunStore;

/**
 * The time a run's first crystal took. The timer only starts when that
 * crystal is picked up, so its time is added: your usual time for it (the
 * middle one of your newest runs where it wasn't first), or a starting
 * value until there are enough of those.
 */
public final class FirstCrystal {
	/** Runs needed before your own time replaces the starting value. */
	static final int MIN_RUNS = 3;
	/** Only the newest ones count, so the time follows you as you get faster. */
	static final int NEWEST = 10;
	/** Outside this a split was closed by the finish, or the run was interrupted. */
	private static final long SHORTEST_MS = 3_000L;
	private static final long LONGEST_MS = 10 * 60_000L;

	/** Starting values. Jade's is without the tool farming, which is added on its own. */
	private static final Map<String, Long> START_MS = Map.of(
		"amethyst", 25_000L, "sapphire", 25_000L, "amber", 30_000L, "topaz", 30_000L, "jade", 20_000L);

	private FirstCrystal() {
	}

	/** {@code measured}: from your own runs, not the starting value. */
	public record Time(long ms, boolean measured) {
	}

	/** The chat line for the time added at the start; {@code farmedMs}: Jade's tool farming in it, or 0. */
	static String addedLine(Time first, long farmedMs) {
		String why;
		if (farmedMs > 0L) {
			why = "tool farming " + SpeedrunStore.fmt(farmedMs) + " + "
				+ (first.measured() ? "your usual time " : "estimated time ") + SpeedrunStore.fmt(first.ms());
		} else {
			why = first.measured() ? "your usual time" : "an estimate; your own time after 3 runs where it isn't first";
		}
		return "§8First crystal added to the timer: §7+" + SpeedrunStore.fmt(first.ms() + farmedMs) + " §8(" + why + ")";
	}

	public static Time of(String crystal, List<SpeedrunStore.RunRecord> history) {
		List<Long> own = new ArrayList<>();
		for (int i = history.size() - 1; i >= 0 && own.size() < NEWEST; i--) {
			long ms = took(crystal, history.get(i));
			if (ms >= SHORTEST_MS && ms <= LONGEST_MS) {
				own.add(ms);
			}
		}
		if (own.size() < MIN_RUNS) {
			return new Time(START_MS.getOrDefault(crystal, 0L), false);
		}
		own.sort(null);
		return new Time(own.get((own.size() - 1) / 2), true);
	}

	/** How long this run spent on the crystal, or -1 when it can't tell. */
	private static long took(String crystal, SpeedrunStore.RunRecord r) {
		if (!SpeedrunStore.countsForRecords(r) || crystal.equals(r.startCrystal)) {
			return -1L;
		}
		long ms = segment(r, crystal);
		if (ms < 0L) {
			return -1L;
		}
		if (crystal.equals("amber")) {
			// Handing King Yolkar the egg is part of getting Amber.
			ms += Math.max(0L, segment(r, "yolkar"));
		}
		if (crystal.equals("amethyst")) {
			// And the Jungle Key is part of getting Amethyst.
			ms += Math.max(0L, segment(r, "key"));
		}
		if (crystal.equals("jade")) {
			if (r.ids.contains("tool") || (r.toolsInRun > 0 && r.jadeFarmMs < 0L)) {
				// Older runs: only the short rest after "Give tool", or
				// farming in it that wasn't timed.
				return -1L;
			}
			ms -= Math.max(0L, r.jadeFarmMs);
			ms -= r.farmedAtJade ? r.farmedMs : 0L;
		}
		return ms;
	}

	private static long segment(SpeedrunStore.RunRecord r, String id) {
		int i = r.ids.indexOf(id);
		return i >= 0 && i < r.segments.size() && r.segments.get(i) != null ? r.segments.get(i) : -1L;
	}
}
