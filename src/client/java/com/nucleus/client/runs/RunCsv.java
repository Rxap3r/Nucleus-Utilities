package com.nucleus.client.runs;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;

/**
 * Run History as a CSV table for spreadsheets: one row per run with its
 * time, splits, loot, value, cost and profit. Coins are whole numbers so
 * spreadsheets can add them up.
 */
public final class RunCsv {
	private RunCsv() {
	}

	static final String HEADER = "run,finished,duration_s,duration,splits,loot,loot_value,cost,cost_type,profit";
	private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

	public static String write(List<SpeedrunStore.RunRecord> history, ZoneId zone) {
		StringBuilder sb = new StringBuilder(HEADER).append("\r\n");
		for (int i = 0; i < history.size(); i++) {
			SpeedrunStore.RunRecord r = history.get(i);
			boolean loot = r.loot != null && !r.loot.isEmpty();
			StringBuilder splits = new StringBuilder();
			if (r.startCrystal != null) {
				splits.append(NucleusMod.SPEEDRUN.displayName(r.startCrystal)).append(' ')
					.append(SpeedrunStore.fmt(r.firstMs)).append(r.firstMs > 0L ? " (start, added)" : " (start)");
			}
			for (int k = 0; k < r.ids.size(); k++) {
				if (splits.length() > 0) {
					splits.append("; ");
				}
				long t = k < r.splits.size() ? r.splits.get(k) : -1;
				splits.append(NucleusMod.SPEEDRUN.displayName(r.ids.get(k))).append(' ').append(SpeedrunStore.fmt(t));
			}
			sb.append(i + 1).append(',')
				.append(r.finishedAt > 0 ? WHEN.format(Instant.ofEpochMilli(r.finishedAt).atZone(zone)) : "").append(',')
				.append(r.totalMs >= 0 ? String.format(Locale.ROOT, "%.1f", r.totalMs / 1000.0) : "").append(',')
				.append(r.totalMs >= 0 ? SpeedrunStore.fmt(r.totalMs) : "").append(',')
				.append(cell(splits.toString())).append(',')
				.append(cell(loot ? String.join("; ", r.loot) : "")).append(',')
				.append(loot ? String.valueOf(RunProfit.lootValue(r)) : "").append(',')
				.append(loot ? String.valueOf(RunProfit.cost(r)) : "").append(',')
				.append(loot ? RunProfit.costParts(RunProfit.usedApparatus(r), RunProfit.countsEgg(r), false) : "").append(',')
				.append(loot ? String.valueOf(RunProfit.profit(r)) : "")
				.append("\r\n");
		}
		return sb.toString();
	}

	/** Quotes a cell when it holds a comma, quote or line break (doubling quotes inside). */
	static String cell(String s) {
		if (s == null || s.isEmpty()) {
			return "";
		}
		if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
			return "\"" + s.replace("\"", "\"\"") + "\"";
		}
		return s;
	}
}
