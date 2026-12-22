package com.nucleus.client.runs;

import java.util.List;
import java.util.Locale;

import com.nucleus.client.ChatLines;

/**
 * When a run starts and whether a finished run looks real. Kept apart from
 * {@link SpeedrunManager} so the chat rules can be tested without a game.
 *
 * <p>The timer starts on the first crystal pickup: the "CRYSTAL FOUND (x/5)"
 * line or title, or a "found ... &lt;colour&gt; crystal" line. Players plan
 * the route at the warp spot first, so starting there would count planning.
 */
public final class RunStart {
	/** The five crystals, as they appear in chat ("amber crystal"). */
	static final String[] CRYSTALS = { "amber", "sapphire", "jade", "amethyst", "topaz" };
	/**
	 * After a run ends, crystal pickup lines without a counter are ignored
	 * this long: a line around the loot started the next run at once. The
	 * real "CRYSTAL FOUND (1/5)" always counts, however soon it comes (a
	 * quick Sapphire takes under 30 seconds).
	 */
	public static final long AFTER_FINISH_MS = 30_000L;
	/** Pickup lines this close to a bundle loot line are part of the loot, not a pickup. */
	public static final long AFTER_LOOT_MS = 5_000L;

	/** True when a pickup line now can't be the next run's first crystal. */
	public static boolean tooSoon(long now, long finishedAt, long lastLootAt) {
		return (finishedAt > 0L && now - finishedAt >= 0L && now - finishedAt < AFTER_FINISH_MS)
			|| (lastLootAt > 0L && now - lastLootAt >= 0L && now - lastLootAt < AFTER_LOOT_MS);
	}

	/** Should this pickup line be ignored as part of the last run or its loot? */
	public static boolean ignorePickup(String norm, long now, long finishedAt, long lastLootAt) {
		return counter(norm) < 0 && tooSoon(now, finishedAt, lastLootAt);
	}

	/** No real run is shorter than this (five crystals across the whole Hollows). */
	public static final long MIN_RUN_MS = 60_000L;

	private RunStart() {
	}

	/** What a chat line or title says about a crystal pickup. */
	public record Pickup(String crystal) {
		/** True when the line names which crystal it was. */
		public boolean named() {
			return crystal != null;
		}
	}

	/**
	 * Is this (lower case, no colour codes) line a crystal pickup? Returns
	 * null when it isn't. Placements, NPC lines and player chat never count:
	 * "You placed the Jade Crystal!" and Yolkar's talk name crystals too.
	 */
	public static Pickup pickup(String norm) {
		if (norm == null || ChatLines.isPlayerChat(norm) || norm.contains("[npc]")
			|| norm.contains("placed") || !norm.contains("crystal") || !norm.contains("found")
			|| norm.contains("n't") || norm.contains(" not ")
			// Hoppity's Hunt: "you found a chocolate ... egg in between
			// jade and sapphire crystals!" names crystals but isn't one.
			|| norm.contains("hoppity") || norm.contains("chocolate") || norm.contains(" egg")) {
			return null;
		}
		String name = crystalIn(norm);
		boolean counter = norm.matches("(?s).*\\(\\s*[1-5]\\s*/\\s*5\\s*\\).*");
		if (name == null && !counter) {
			return null;
		}
		return new Pickup(name);
	}

	/** The x of a "(x/5)" counter in the line, or -1 when there is none. */
	public static int counter(String norm) {
		if (norm == null) {
			return -1;
		}
		java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\(\\s*([1-5])\\s*/\\s*5\\s*\\)").matcher(norm);
		return m.find() ? m.group(1).charAt(0) - '0' : -1;
	}

	/** The first crystal named as "&lt;colour&gt; crystal", or null. */
	public static String crystalIn(String norm) {
		for (String c : CRYSTALS) {
			if (norm.contains(c + " crystal")) {
				return c;
			}
		}
		return null;
	}

	/**
	 * Why a finished run can't be trusted, or null when it looks real.
	 * {@code done} holds the splits really completed (not skipped and not
	 * closed by the 5th placement).
	 */
	public static String incompleteReason(List<String> done, long totalMs) {
		if (totalMs < MIN_RUN_MS) {
			return "it took under " + (MIN_RUN_MS / 1000) + " seconds, which isn't possible";
		}
		for (String id : done) {
			if (!"place".equals(id.toLowerCase(Locale.ROOT))) {
				return null;
			}
		}
		return "no split before placing the crystals was seen";
	}
}
