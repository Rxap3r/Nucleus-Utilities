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

	/** Bundle value of a run (stored at the time, else priced now). */
	static long lootValue(SpeedrunStore.RunRecord r) {
		if (r.lootValue >= 0) {
			return r.lootValue;
		}
		return DropPrices.bundleValue(r.loot);
	}

	/** Profit = bundle value - Jungle Key - robot parts/apparatus. null when no loot was seen. */
	static Long profit(SpeedrunStore.RunRecord r) {
		if (r.loot == null || r.loot.isEmpty()) {
			return null;
		}
		long cost = r.runCost >= 0 ? r.runCost : DropPrices.runCost();
		return lootValue(r) - cost;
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
