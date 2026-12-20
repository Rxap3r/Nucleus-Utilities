package com.nucleus.client.runs;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

import com.nucleus.SpeedrunStore;

/**
 * Runs grouped by day and by week (weeks start on Monday) for the Run
 * History summary: runs, profit and average time of each. No UI, so it
 * can be tested.
 */
public final class RunSummary {
	private RunSummary() {
	}

	/**
	 * One day or week. {@code priced}: runs with known loot (profit comes from
	 * those). {@code avgMs}: average run time, -1 with no runs.
	 */
	public record Period(LocalDate start, int runs, int priced, long profit, long avgMs) {
	}

	/** The last {@code days} days up to {@code today}, oldest first, empty days included. */
	public static List<Period> days(List<SpeedrunStore.RunRecord> history, LocalDate today, int days, ZoneId zone) {
		List<Period> out = new ArrayList<>();
		for (int i = days - 1; i >= 0; i--) {
			LocalDate d = today.minusDays(i);
			out.add(sum(history, d, d.plusDays(1), zone));
		}
		return out;
	}

	/** The last {@code weeks} weeks (Monday to Sunday) up to the week of {@code today}, oldest first. */
	public static List<Period> weeks(List<SpeedrunStore.RunRecord> history, LocalDate today, int weeks, ZoneId zone) {
		LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		List<Period> out = new ArrayList<>();
		for (int i = weeks - 1; i >= 0; i--) {
			LocalDate d = monday.minusWeeks(i);
			out.add(sum(history, d, d.plusWeeks(1), zone));
		}
		return out;
	}

	private static Period sum(List<SpeedrunStore.RunRecord> history, LocalDate from, LocalDate to, ZoneId zone) {
		long a = from.atStartOfDay(zone).toInstant().toEpochMilli();
		long b = to.atStartOfDay(zone).toInstant().toEpochMilli();
		int runs = 0;
		int priced = 0;
		long profit = 0;
		long time = 0;
		int timed = 0;
		for (SpeedrunStore.RunRecord r : history) {
			if (r.finishedAt < a || r.finishedAt >= b) {
				continue;
			}
			runs++;
			if (r.totalMs > 0) {
				time += r.totalMs;
				timed++;
			}
			Long p = RunProfit.profit(r);
			if (p != null) {
				priced++;
				profit += p;
			}
		}
		return new Period(from, runs, priced, profit, timed == 0 ? -1 : time / timed);
	}

	/** The day a run finished on, in {@code zone}. */
	static LocalDate dayOf(long at, ZoneId zone) {
		return Instant.ofEpochMilli(at).atZone(zone).toLocalDate();
	}
}
