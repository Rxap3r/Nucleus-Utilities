package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Which crystals (and quest steps) you already have in this Nucleus cycle.
 * Hypixel keeps them per profile, so this memory is NOT wiped when you
 * change lobby or warp out: a run started after coming back skips them
 * instead of waiting for splits that can never come. It empties once all
 * five crystals are placed (the bundle), or on a game restart.
 *
 * <p>Kept free of game classes so the rules can be tested.
 */
public final class CrystalMemory {
	private CrystalMemory() {
	}

	/** Crystals picked up and not placed yet. */
	private static final Set<String> held = new LinkedHashSet<>();
	/** Crystals placed at their statue. */
	private static final Set<String> placed = new LinkedHashSet<>();
	/** Quest steps finished ("yolkar", "tool"). */
	private static final Set<String> steps = new LinkedHashSet<>();
	/**
	 * The tab list lags a few seconds behind chat: it's ignored this long
	 * after a chat line changed the memory, so it can't undo a placement.
	 */
	static final long TAB_QUIET_MS = 5_000L;
	private static long tabQuietUntil = 0L;

	public static synchronized void clear() {
		held.clear();
		placed.clear();
		steps.clear();
		tabQuietUntil = System.currentTimeMillis() + TAB_QUIET_MS;
	}

	public static synchronized void found(String crystal) {
		if (crystal != null && !placed.contains(crystal)) {
			held.add(crystal);
		}
	}

	/** A crystal was placed. Returns true when that made all five (memory empties). */
	public static synchronized boolean placed(String crystal) {
		if (crystal == null) {
			return false;
		}
		held.remove(crystal);
		placed.add(crystal);
		tabQuietUntil = System.currentTimeMillis() + TAB_QUIET_MS;
		if (placed.size() >= RunStart.CRYSTALS.length) {
			clear();
			return true;
		}
		return false;
	}

	public static synchronized void step(String id) {
		steps.add(id);
	}

	public static synchronized Set<String> placedCrystals() {
		return new LinkedHashSet<>(placed);
	}

	public static synchronized int knownFound() {
		return held.size() + placed.size();
	}

	/**
	 * Every split id that is already done: held and placed crystals, the
	 * quest steps seen, and the step that comes with a crystal (Amber comes
	 * from giving Yolkar the egg, Jade from returning the scavenged tools).
	 */
	public static synchronized List<String> doneSplits() {
		Set<String> out = new LinkedHashSet<>(steps);
		out.addAll(held);
		out.addAll(placed);
		if (out.contains("amber")) {
			out.add("yolkar");
		}
		if (out.contains("jade")) {
			out.add("tool");
		}
		return new ArrayList<>(out);
	}

	/**
	 * Reads one tab-list line about a crystal, like "Jade: ✔ Found" or
	 * "Amber: ✖ Not Found" (lower case, no colour codes). Returns
	 * {crystal, "found" | "placed" | "missing"}, or null when the line
	 * isn't one. Only used when Hypixel's tab list shows the crystals.
	 */
	public static String[] tabLine(String norm) {
		if (norm == null) {
			return null;
		}
		String s = norm.trim().toLowerCase(Locale.ROOT);
		for (String c : RunStart.CRYSTALS) {
			if (!s.startsWith(c + ":")) {
				continue;
			}
			String rest = s.substring(c.length() + 1);
			if (rest.contains("not found") || rest.contains("missing")) {
				return new String[] { c, "missing" };
			}
			if (rest.contains("placed")) {
				return new String[] { c, "placed" };
			}
			if (rest.contains("found")) {
				return new String[] { c, "found" };
			}
			return null;
		}
		return null;
	}

	/** Applies a tab-list line read by {@link #tabLine}. */
	public static synchronized void applyTab(String crystal, String state) {
		if (System.currentTimeMillis() < tabQuietUntil) {
			return;
		}
		switch (state) {
			case "found" -> {
				placed.remove(crystal);
				held.add(crystal);
			}
			case "placed" -> {
				held.remove(crystal);
				placed.add(crystal);
			}
			default -> {
				held.remove(crystal);
				placed.remove(crystal);
			}
		}
		// All five placed means the bundle is out: a new cycle starts.
		if (placed.size() >= RunStart.CRYSTALS.length) {
			held.clear();
			placed.clear();
			steps.clear();
		}
	}
}
