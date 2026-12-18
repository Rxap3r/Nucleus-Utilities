package com.nucleus;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Logs errors the mod recovers from, once per code location, so a failure
 * (say, after a Hypixel chat or Minecraft change) shows up in latest.log
 * instead of a feature silently stopping. The first error at each location
 * is a warning with its message; the stack trace follows at debug level.
 */
public final class NucleusLog {
	private NucleusLog() {
	}

	/** Upper bound on remembered locations, in case something goes very wrong. */
	private static final int MAX_SITES = 500;
	private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();
	private static final StackWalker WALKER = StackWalker.getInstance();

	/** Call from a catch block whose error is handled by carrying on. */
	public static void ignored(Throwable t) {
		String site = WALKER.walk(frames -> frames.skip(1).findFirst()
			.map(f -> f.getClassName() + "." + f.getMethodName() + ":" + f.getLineNumber())
			.orElse("unknown"));
		if (SEEN.size() < MAX_SITES && SEEN.add(site)) {
			NucleusMod.LOGGER.warn("Recovered from an error at {} (shown once): {}", site, t.toString());
			NucleusMod.LOGGER.debug("Stack trace for the error at {}", site, t);
		}
	}
}
