package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.nucleus.SpeedrunStore;

/**
 * Every bundle drop added up over a set of runs, for the drops page: how
 * many of each item dropped, in how many runs, and what they're worth. No
 * UI, so it can be tested.
 */
public final class DropTotals {
	private DropTotals() {
	}

	/**
	 * One item. {@code count}: how many dropped in total. {@code runsWith}:
	 * runs it dropped in at least once. {@code unit}: coins each (your own
	 * price if set). {@code total}: count times unit.
	 */
	public record Row(String name, String id, long count, int runsWith, long unit, long total) {
		/** Share of the runs it dropped in, 0..1. */
		public double rate(int runs) {
			return runs <= 0 ? 0 : runsWith / (double) runs;
		}
	}

	/** {@code runs}: runs whose bundle was seen. Rows sorted by total value, then count. */
	public record Result(int runs, List<Row> rows, long totalValue) {
	}

	public static Result of(List<SpeedrunStore.RunRecord> history) {
		Map<String, long[]> counts = new LinkedHashMap<>();
		Map<String, String> names = new LinkedHashMap<>();
		Map<String, Integer> runsWith = new LinkedHashMap<>();
		int runs = 0;
		for (SpeedrunStore.RunRecord r : history) {
			if (r.loot == null || r.loot.isEmpty()) {
				continue;
			}
			runs++;
			Set<String> seen = new HashSet<>();
			for (String line : r.loot) {
				DropPrices.Line l = DropPrices.parse(line);
				if (l == null) {
					continue;
				}
				counts.computeIfAbsent(l.id(), k -> new long[1])[0] += l.amount();
				names.putIfAbsent(l.id(), l.name());
				if (seen.add(l.id())) {
					runsWith.merge(l.id(), 1, Integer::sum);
				}
			}
		}
		List<Row> rows = new ArrayList<>();
		long totalValue = 0;
		for (Map.Entry<String, long[]> e : counts.entrySet()) {
			long unit = DropPrices.unitPrice(e.getKey());
			long n = e.getValue()[0];
			rows.add(new Row(names.get(e.getKey()), e.getKey(), n, runsWith.getOrDefault(e.getKey(), 0), unit, n * unit));
			totalValue += n * unit;
		}
		rows.sort((a, b) -> a.total() != b.total() ? Long.compare(b.total(), a.total())
			: Long.compare(b.count(), a.count()));
		return new Result(runs, rows, totalValue);
	}

	/** Runs that finished at or after {@code start} (history is oldest first). */
	public static List<SpeedrunStore.RunRecord> since(List<SpeedrunStore.RunRecord> history, long start) {
		List<SpeedrunStore.RunRecord> out = new ArrayList<>();
		for (int i = history.size() - 1; i >= 0; i--) {
			SpeedrunStore.RunRecord r = history.get(i);
			if (r.finishedAt < start) {
				break;
			}
			out.add(0, r);
		}
		return out;
	}
}
