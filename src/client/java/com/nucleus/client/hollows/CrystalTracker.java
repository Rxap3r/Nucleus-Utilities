package com.nucleus.client.hollows;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.nucleus.NucleusMod;
import com.nucleus.client.ChatLines;
import com.nucleus.client.runs.ObjectiveSounds;

/**
 * Tracks which of the five crystals (amber, sapphire, jade, amethyst,
 * topaz) were picked up this lobby. The obtain SOUND fires only on a
 * "crystal found" x/5 counter going up — whether it arrives as a title
 * packet or as the "✦ CRYSTAL FOUND (x/5)" chat block (Hypixel sends the
 * latter; both feed the same counter). Chat mentions and title names only
 * mark the set, never chime.
 *
 * <p>Note: there is no CRYSTAL PLACED title — placements arrive only as
 * "You placed the X Crystal!" chat lines, handled by
 * {@link SpeedrunManager}.
 */
public final class CrystalTracker {
	private CrystalTracker() {
	}

	private static final Pattern ANY_COUNT = Pattern.compile("(\\d)\\s*/\\s*5");

	/** Crystal-titled texts already logged as unmatched (keeps the log quiet). */
	private static final Set<String> loggedMisses = new HashSet<>();

	/**
	 * Title/subtitle packets: anything reading "crystal found" with an x/5
	 * counter ("CRYSTAL FOUND (1/5)", "Crystal Found! (2/5)", subtitle
	 * variants — punctuation tolerant) chimes on sight; same-tick doubles
	 * collapse in the per-trigger sound debounce. Unmatched crystal titles log once
	 * so a wording change shows up in latest.log.
	 */
	public static void onTitleText(String raw) {
		if (raw == null) {
			return;
		}
		String norm = HollowsDetector.stripFormatting(raw).toLowerCase();
		if (!norm.contains("crystal")) {
			return;
		}
		int found = foundCounter(norm);
		if (found >= 0) {
			onFoundCounter(found);
		} else if (loggedMisses.size() < 20 && loggedMisses.add(norm)) {
			NucleusMod.LOGGER.info("Crystal title without found-counter: '{}'", norm);
		}
	}

	public static void onGameMessage(String raw) {
		if (raw == null) {
			return;
		}
		String norm = HollowsDetector.stripFormatting(raw).toLowerCase();
		if (ChatLines.isPlayerChat(norm)) {
			return;
		}
		// The pickup block ("✦ CRYSTAL FOUND (x/5)") arrives as plain
		// chat: same counter, same chime. lastFoundX keeps a simultaneous
		// title packet from double-chiming.
		int found = foundCounter(norm);
		if (found >= 0) {
			onFoundCounter(found);
		}
	}

	/**
	 * The x of a "crystal found (x/5)" text (lower case, no colour codes),
	 * or -1 when the text isn't one.
	 */
	static int foundCounter(String norm) {
		if (!norm.contains("found") || !norm.contains("crystal")) {
			return -1;
		}
		Matcher cm = ANY_COUNT.matcher(norm);
		return cm.find() ? cm.group(1).charAt(0) - '0' : -1;
	}

	/** Every sighting chimes; back-to-back doubles collapse in the per-trigger 700ms debounce. */
	private static void onFoundCounter(int x) {
		if (x >= 1 && x <= 5) {
			ObjectiveSounds.onObjective(ObjectiveSounds.Trigger.CRYSTAL);
		}
	}
}
