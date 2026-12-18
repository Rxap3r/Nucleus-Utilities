package com.nucleus.client.jackpot;

/**
 * Tracks the Crystal Nucleus loot bundle block in chat:
 *
 * <pre>
 *   CRYSTAL NUCLEUS LOOT BUNDLE
 *     Jaderald            (loot lines, 4-space indent)
 *     2x Divan Fragment
 * ▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬   (closes it)
 * </pre>
 *
 * Wheel spins and their achievements only come from loot lines inside an
 * open block: other loot (keys, corpses, bosses) is indented the same way.
 * A block that never closes stops counting after 30 seconds. No game
 * calls here, so the rules can be tested.
 */
final class BundleBlock {
	/** What one chat line was. */
	enum Kind {
		/** The "CRYSTAL NUCLEUS LOOT BUNDLE" heading: a new block opens. */
		START,
		/** The divider line that closes an open block. */
		END,
		/** An indented loot line inside an open block. */
		LOOT,
		/** An indented line with no open block (other loot): never spins. */
		STRAY_LOOT,
		/** Anything else. */
		OTHER
	}

	/** One line's verdict; {@code timedOut} = an open block was dropped first for being too old. */
	record Result(Kind kind, boolean timedOut) {
	}

	static final long TIMEOUT_MS = 30_000L;

	private boolean open = false;
	private long openedAt = 0L;

	boolean isOpen() {
		return open;
	}

	long openedAt() {
		return openedAt;
	}

	void reset() {
		open = false;
		openedAt = 0L;
	}

	/**
	 * Feeds one chat line: {@code raw} as received (indent kept, as
	 * getString() gives it), {@code trimmedLower} colourless, trimmed, lower case.
	 */
	Result feed(String raw, String trimmedLower, long now) {
		if (trimmedLower.startsWith("crystal nucleus loot bundle")) {
			open = true;
			openedAt = now;
			return new Result(Kind.START, false);
		}
		boolean timedOut = false;
		if (open) {
			if (now - openedAt > TIMEOUT_MS) {
				open = false;
				timedOut = true;
			} else if (JackpotDetector.isDividerLine(trimmedLower)) {
				open = false;
				return new Result(Kind.END, false);
			}
		}
		if (raw.startsWith("    ")) {
			return new Result(open ? Kind.LOOT : Kind.STRAY_LOOT, timedOut);
		}
		return new Result(Kind.OTHER, timedOut);
	}
}
