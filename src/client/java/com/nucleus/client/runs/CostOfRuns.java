package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.nucleus.NucleusMod;

/**
 * "I want to do 100 runs: how much do I need?" ({@code /nut cost}). The
 * cost is today's price for one run (key + robot parts or apparatus, + the
 * Goblin Egg when it counts, your own prices first) times the runs. Loot,
 * profit and time come from your past runs' averages.
 */
public final class CostOfRuns {
	private CostOfRuns() {
	}

	/** Most runs one question may ask about. */
	public static final int MAX_RUNS = 10_000;

	/**
	 * {@code lootPerRun} and {@code msPerRun} are -1 when unknown (no runs
	 * with loot yet, no finished run yet). {@code pastRuns}: how many runs
	 * the loot average comes from.
	 */
	public record Plan(int runs, long costPerRun, long lootPerRun, int pastRuns, long msPerRun) {
		public long cost() {
			return runs * costPerRun;
		}

		public boolean knowsLoot() {
			return lootPerRun >= 0;
		}

		public long loot() {
			return knowsLoot() ? runs * lootPerRun : 0L;
		}

		public long profit() {
			return loot() - cost();
		}

		public long timeMs() {
			return msPerRun > 0 ? runs * msPerRun : -1L;
		}
	}

	/**
	 * The maths alone: {@code past} = loot added up over your runs with
	 * known loot, {@code avgRunMs} = your average run time (0 = none),
	 * {@code toolMs} = tool farming time each run adds (0 = not counted).
	 */
	static Plan plan(int runs, long costPerRun, RunProfit.Totals past, long avgRunMs, long toolMs) {
		long loot = past != null && past.runs() > 0 ? past.loot() / past.runs() : -1L;
		long ms = avgRunMs > 0 ? avgRunMs + Math.max(0L, toolMs) : -1L;
		return new Plan(runs, Math.max(0L, costPerRun), loot, past == null ? 0 : past.runs(), ms);
	}

	/** Today's cost of one run, with the Goblin Egg when it counts. */
	public static long costPerRun() {
		long c = DropPrices.runCost();
		if (NucleusMod.CONFIG.costGoblinEgg) {
			c += DropPrices.goblinEggPrice();
		}
		return c;
	}

	/** The plan for {@code runs} from today's prices and your Run History. */
	public static Plan planNow(int runs) {
		return plan(runs, costPerRun(), RunProfit.totals(NucleusMod.SPEEDRUN.runHistory),
			NucleusMod.SPEEDRUN.trimmedAverageMs(), RunProfit.toolMsPerRun());
	}

	/** "100 Jungle Keys, 100 of each robot part": what to bring. */
	static String shoppingList(int runs, boolean apparatus, boolean egg) {
		List<String> items = new ArrayList<>();
		items.add(count(runs, "Jungle Key", "Jungle Keys"));
		items.add(apparatus ? count(runs, "Precursor Apparatus", "Precursor Apparatus")
			: runs + " of each robot part");
		if (egg) {
			items.add(count(runs, "Goblin Egg", "Goblin Eggs"));
		}
		return String.join(", ", items);
	}

	private static String count(int n, String one, String many) {
		return String.format(Locale.ROOT, "%,d", n) + " " + (n == 1 ? one : many);
	}

	/** "about 5h 20m", "about 45m" for a total time. */
	static String hoursMinutes(long ms) {
		long min = Math.round(Math.max(0L, ms) / 60_000.0);
		if (min < 60) {
			return "about " + Math.max(1L, min) + "m";
		}
		return "about " + (min / 60) + "h " + (min % 60) + "m";
	}

	/** The chat lines for {@code /nut cost <runs>}. */
	public static List<String> lines(int runs) {
		Plan p = planNow(runs);
		boolean apparatus = NucleusMod.CONFIG.nucleusUsesApparatus;
		boolean egg = NucleusMod.CONFIG.costGoblinEgg;
		List<String> out = new ArrayList<>();
		out.add("\u00a7b[NUT] \u00a76\u00a7lCost of " + String.format(Locale.ROOT, "%,d", runs)
			+ (runs == 1 ? " run" : " runs"));
		if (p.costPerRun() <= 0) {
			out.add("  \u00a77To buy: \u00a78prices not loaded yet, try again in a moment");
		} else {
			out.add("  \u00a77To buy: \u00a7f" + RunProfit.coins(p.cost(), false) + " \u00a78("
				+ RunProfit.coins(p.costPerRun(), false) + " a run: " + RunProfit.costParts(apparatus, egg, false) + ")");
		}
		out.add("  \u00a77Bring: \u00a7f" + shoppingList(runs, apparatus, egg));
		if (p.knowsLoot()) {
			out.add("  \u00a77Expected loot: \u00a7f" + RunProfit.coins(p.loot(), false) + " \u00a78("
				+ RunProfit.coins(p.lootPerRun(), false) + " a run, average of your " + p.pastRuns()
				+ (p.pastRuns() == 1 ? " run" : " runs") + ")");
			if (p.costPerRun() > 0) {
				out.add("  \u00a77Expected profit: " + (p.profit() < 0 ? "\u00a7c" : "\u00a7a")
					+ RunProfit.coins(p.profit(), true));
			}
		} else {
			out.add("  \u00a77Expected loot: \u00a78unknown until you finish a run with loot");
		}
		if (p.timeMs() > 0) {
			long tool = RunProfit.toolMsPerRun();
			out.add("  \u00a77Time: \u00a7f" + hoursMinutes(p.timeMs()) + " \u00a78("
				+ RunProfit.minSec(p.msPerRun() - tool) + " a run" + (tool > 0 ? " + " + RunProfit.minSec(tool)
					+ " tool farming" : "") + ")");
		}
		out.add("  \u00a78" + DropPrices.statusLine());
		return out;
	}

	/** Short line for the run goal setting: "10 runs: 123M to buy". Null without prices. */
	public static String goalLine(int runs) {
		long c = costPerRun();
		if (c <= 0) {
			return null;
		}
		return runs + (runs == 1 ? " run" : " runs") + ": " + RunProfit.coins(runs * c, false) + " to buy";
	}
}
