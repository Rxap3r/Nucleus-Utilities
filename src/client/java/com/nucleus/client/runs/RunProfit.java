package com.nucleus.client.runs;

import java.util.List;
import java.util.Locale;
import com.nucleus.SpeedrunStore;

/**
 * Run profit maths (SkyHanni's model): a run's bundle value minus its
 * costs, per-run stats, coins per hour, and the short coin format
 * ("1.23M") used across the mod. No UI, so it can be unit-tested.
 */
public final class RunProfit {
	private RunProfit() {
	}

	/**
	 * Bundle value of a run: stored at the time, else priced now. Runs with
	 * an item you set your own price for are always priced now, so your
	 * price counts for old runs too.
	 */
	static long lootValue(SpeedrunStore.RunRecord r) {
		if (r.lootValue >= 0 && !DropPrices.hasCustomPrice(r.loot)) {
			return r.lootValue;
		}
		return DropPrices.bundleValue(r.loot);
	}

	/** Whether this run's robot hand-in was an apparatus (the run's own record, else the switch). */
	public static boolean usedApparatus(SpeedrunStore.RunRecord r) {
		return r.apparatus != null ? r.apparatus : com.nucleus.NucleusMod.CONFIG.nucleusUsesApparatus;
	}

	/** Whether the Goblin Egg counts for this run (its own record, else the switch). */
	public static boolean countsEgg(SpeedrunStore.RunRecord r) {
		return r.goblinEgg != null ? r.goblinEgg : com.nucleus.NucleusMod.CONFIG.costGoblinEgg;
	}

	/**
	 * Jungle Key + robot parts or apparatus (stored at finish, else priced
	 * now), plus the Goblin Egg when it counts (its price at finish, else now).
	 */
	static long cost(SpeedrunStore.RunRecord r) {
		// 0 counts as unknown too: runs finished before prices loaded were saved with it.
		long base = r.runCost > 0 ? r.runCost : DropPrices.runCost(usedApparatus(r));
		return withEgg(base, countsEgg(r), r.eggCost, countsEgg(r) && r.eggCost < 0 ? DropPrices.goblinEggPrice() : 0L);
	}

	/** {@code base} plus the egg when it counts: the stored price, else the live one. */
	static long withEgg(long base, boolean egg, long storedEgg, long livePrice) {
		if (!egg) {
			return base;
		}
		return base + (storedEgg >= 0 ? storedEgg : Math.max(0L, livePrice));
	}

	/** "key + robot parts", "key + apparatus + egg"...: what a run's cost is made of. */
	public static String costParts(boolean apparatus, boolean egg, boolean shortParts) {
		return "key + " + (apparatus ? "apparatus" : shortParts ? "parts" : "robot parts") + (egg ? " + egg" : "");
	}

	/**
	 * Fixes a past run's hand-in (apparatus or robot parts) and prices its
	 * cost again with today's prices; unknown prices leave it to be priced
	 * live later.
	 */
	public static void setApparatus(SpeedrunStore.RunRecord r, boolean apparatus) {
		r.apparatus = apparatus;
		long c = DropPrices.runCost(apparatus);
		r.runCost = c > 0L ? c : -1L;
	}

	/** Profit = bundle value - Jungle Key - robot parts/apparatus. null when no loot was seen. */
	static Long profit(SpeedrunStore.RunRecord r) {
		if (r.loot == null || r.loot.isEmpty()) {
			return null;
		}
		return lootValue(r) - cost(r);
	}

	/** Loot value, costs and profit added up over the runs with known loot; {@code runs} counts those. */
	public record Totals(long loot, long costs, long profit, int runs) {
	}

	static Totals totals(List<SpeedrunStore.RunRecord> runs) {
		long loot = 0;
		long costs = 0;
		int n = 0;
		for (SpeedrunStore.RunRecord r : runs) {
			if (r.loot == null || r.loot.isEmpty()) {
				continue;
			}
			loot += lootValue(r);
			costs += cost(r);
			n++;
		}
		return new Totals(loot, costs, loot - costs, n);
	}

	/** {average, best, total, count} over runs with known loot. */
	static long[] profitStats(List<SpeedrunStore.RunRecord> runs) {
		long total = 0;
		long best = Long.MIN_VALUE;
		int n = 0;
		for (SpeedrunStore.RunRecord r : runs) {
			Long p = profit(r);
			if (p == null) {
				continue;
			}
			total += p;
			best = Math.max(best, p);
			n++;
		}
		return new long[] { n == 0 ? 0 : total / n, n == 0 ? 0 : best, total, n };
	}

	/**
	 * Coins per hour: runs per hour (1 hour / average run time) times the
	 * average profit per run. null when either side is unknown.
	 */
	static Long coinsPerHour(long avgProfit, long avgRunMs) {
		if (avgRunMs <= 0) {
			return null;
		}
		return Math.round(3_600_000.0 / avgRunMs * avgProfit);
	}

	/**
	 * Coins per hour with {@code extraMsPerRun} of other time each run
	 * needs (farming its tool set) added to the run time.
	 */
	static Long coinsPerHour(long avgProfit, long avgRunMs, long extraMsPerRun) {
		if (avgRunMs <= 0) {
			return null;
		}
		return coinsPerHour(avgProfit, avgRunMs + Math.max(0L, extraMsPerRun));
	}

	/**
	 * Time to farm one set of Scavenged tools, counted once per run in
	 * coins per hour: your own time when set, else the middle one of
	 * your last sets, else nothing (no set measured yet). 0 when the setting is off. Tools
	 * farmed on the run timer are left out: that time is in the run already.
	 */
	public static long toolMsPerRun() {
		return toolMsPerRun(com.nucleus.NucleusMod.SPEEDRUN.runHistory);
	}

	/** Same, for the share of tools these runs had farmed beforehand. */
	public static long toolMsPerRun(List<SpeedrunStore.RunRecord> runs) {
		if (!com.nucleus.NucleusMod.CONFIG.profitCountsToolFarming) {
			return 0L;
		}
		int inRuns = 0;
		for (SpeedrunStore.RunRecord r : runs) {
			inRuns += r.farmedIsSetTime ? TOOLS_PER_SET : r.toolsInRun;
		}
		return preparedMs(hourSetMs(), runs.size(), inRuns);
	}

	/** One set's time, less the share of tools that {@code runs} runs farmed on the timer. */
	static long preparedMs(long setMs, int runs, int toolsInRuns) {
		if (runs <= 0) {
			return setMs;
		}
		long needed = (long) runs * TOOLS_PER_SET;
		return setMs * Math.max(0L, needed - Math.max(0, toolsInRuns)) / needed;
	}

	/**
	 * One tool set's farming time, whatever the coins per hour setting:
	 * your own time, else your last full set's, else 0. For the run timer.
	 */
	public static long toolSetMs() {
		return toolMsPerRun(com.nucleus.NucleusMod.CONFIG.toolSetSeconds, com.nucleus.NucleusMod.SPEEDRUN.lastToolSetMs(),
			com.nucleus.NucleusMod.SPEEDRUN.toolFarmToolMs, com.nucleus.NucleusMod.SPEEDRUN.toolFarmTools);
	}

	/** Same for coins per hour: the middle one of your last sets, so one odd set doesn't move it. */
	static long hourSetMs() {
		return toolMsPerRun(com.nucleus.NucleusMod.CONFIG.toolSetSeconds, com.nucleus.NucleusMod.SPEEDRUN.middleToolSetMs(),
			com.nucleus.NucleusMod.SPEEDRUN.toolFarmToolMs, com.nucleus.NucleusMod.SPEEDRUN.toolFarmTools);
	}

	/** Tools needed for one run (one of each of the four kinds). */
	public static final int TOOLS_PER_SET = SpeedrunStore.TOOLS_PER_SET;

	/**
	 * Your own time, else {@code setMs} from your last sets, else (none timed yet) the
	 * all-time farming time per four tools picked up, else 0.
	 */
	static long toolMsPerRun(int ownSeconds, long setMs, long farmedMs, int farmedTools) {
		if (ownSeconds > 0) {
			return ownSeconds * 1000L;
		}
		if (setMs > 0L) {
			return setMs;
		}
		if (farmedTools < TOOLS_PER_SET || farmedMs <= 0L) {
			return 0L;
		}
		return farmedMs * TOOLS_PER_SET / farmedTools;
	}

	/**
	 * Wall time a session's profit is spread over: the time since its first
	 * run plus one tool set per run, minus farming already done inside that
	 * time (it's already on the clock).
	 */
	static long sessionMs(long sinceFirstRunMs, int runs, long toolMsPerRun, long farmedInsideMs) {
		long extra = Math.max(0L, runs * Math.max(0L, toolMsPerRun) - Math.max(0L, farmedInsideMs));
		return Math.max(0L, sinceFirstRunMs) + extra;
	}

	/** "4m 30s" for a tool-set time. */
	public static String minSec(long ms) {
		long s = Math.max(0L, ms) / 1000L;
		return s >= 60 ? (s / 60) + "m " + (s % 60) + "s" : s + "s";
	}

	/**
	 * Reads a typed tool-set time: "4:30", "4m30s", "4.5" (minutes) or
	 * "270s". Null when it isn't a time; 0 for blank (use the measured one).
	 */
	public static Integer parseSetSeconds(String text) {
		if (text == null) {
			return null;
		}
		String t = text.trim().toLowerCase(Locale.ROOT).replace(" ", "");
		if (t.isEmpty()) {
			return 0;
		}
		try {
			double sec;
			java.util.regex.Matcher m;
			if ((m = java.util.regex.Pattern.compile("(\\d+):(\\d{1,2})").matcher(t)).matches()) {
				sec = Integer.parseInt(m.group(1)) * 60.0 + Integer.parseInt(m.group(2));
			} else if ((m = java.util.regex.Pattern.compile("(?:(\\d+(?:\\.\\d+)?)m)?(?:(\\d+)s)?").matcher(t)).matches()
				&& (m.group(1) != null || m.group(2) != null)) {
				sec = (m.group(1) == null ? 0 : Double.parseDouble(m.group(1)) * 60.0)
					+ (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
			} else {
				sec = Double.parseDouble(t) * 60.0;
			}
			if (Double.isNaN(sec) || sec < 0 || sec > 3 * 3600) {
				return null;
			}
			return (int) Math.round(sec);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/**
	 * Reads a typed coin amount: "2500000", "2,500,000", "2.5m", "750k",
	 * "1.2b". Null when it isn't a number of coins.
	 */
	public static Long parseCoins(String text) {
		if (text == null) {
			return null;
		}
		String t = text.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("_", "").replace(" ", "");
		if (t.isEmpty()) {
			return null;
		}
		double mult = 1;
		char last = t.charAt(t.length() - 1);
		if (last == 'k' || last == 'm' || last == 'b') {
			mult = last == 'k' ? 1e3 : last == 'm' ? 1e6 : 1e9;
			t = t.substring(0, t.length() - 1);
		}
		try {
			double v = Double.parseDouble(t) * mult;
			if (Double.isNaN(v) || v < 0 || v > 1e13) {
				return null;
			}
			return Math.round(v);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** 12,345 -> "12.3k", 1,234,567 -> "1.23M", signed when asked. */
	public static String coins(long v, boolean signed) {
		String sign = v < 0 ? "-" : signed ? "+" : "";
		double a = Math.abs((double) v);
		String body;
		if (a >= 1e9) {
			body = String.format(Locale.ROOT, "%.2fB", a / 1e9);
		} else if (a >= 1e6) {
			body = String.format(Locale.ROOT, "%.2fM", a / 1e6);
		} else if (a >= 1e3) {
			body = String.format(Locale.ROOT, "%.1fk", a / 1e3);
		} else {
			body = String.format(Locale.ROOT, "%d", (long) a);
		}
		return sign + body;
	}
}
