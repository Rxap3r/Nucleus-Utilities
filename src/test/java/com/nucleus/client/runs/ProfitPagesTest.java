package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;

/**
 * The profit pages: drop totals, loot and costs, own prices, the day/week
 * summary and the CSV export. Built-in prices only (nothing is fetched):
 * Jaderald 3.2M, Divan Fragment 770k, Precious Pearl 540k.
 */
class ProfitPagesTest {
	private static final ZoneId UTC = ZoneId.of("UTC");

	private static SpeedrunStore.RunRecord run(long finishedAt, long cost, String... loot) {
		SpeedrunStore.RunRecord r = new SpeedrunStore.RunRecord();
		r.finishedAt = finishedAt;
		r.totalMs = 300_000L;
		r.loot = new ArrayList<>(List.of(loot));
		r.runCost = cost;
		return r;
	}

	@Test
	void dropTotalsAddUpAmountsAndRates() {
		List<SpeedrunStore.RunRecord> h = List.of(
			run(1, 0, "2x Jaderald", "Divan Fragment", "+500 Gemstone Powder"),
			run(2, 0, "Jaderald", "Treasurite x10"),
			run(3, 0));
		DropTotals.Result res = DropTotals.of(h);
		assertEquals(2, res.runs(), "runs without loot don't count");
		DropTotals.Row jad = res.rows().get(0);
		assertEquals("Jaderald", jad.name());
		assertEquals(3, jad.count());
		assertEquals(2, jad.runsWith());
		assertEquals(1.0, jad.rate(res.runs()));
		assertEquals(9_600_000L, jad.total());
		DropTotals.Row tre = res.rows().stream().filter(r -> r.id().equals("TREASURITE")).findFirst().orElseThrow();
		assertEquals(10, tre.count());
		assertEquals(0.5, tre.rate(res.runs()));
		assertTrue(res.rows().stream().noneMatch(r -> r.name().toLowerCase().contains("powder")));
		assertEquals(9_600_000L + 770_000L, res.totalValue());
	}

	@Test
	void sinceKeepsOnlyTheSessionsRuns() {
		List<SpeedrunStore.RunRecord> h = List.of(run(100, 0, "Jaderald"), run(200, 0, "Jaderald"), run(300, 0, "Jaderald"));
		assertEquals(2, DropTotals.since(h, 200).size());
		assertEquals(0, DropTotals.since(h, 301).size());
	}

	@Test
	void lootMinusCostsIsProfit() {
		List<SpeedrunStore.RunRecord> h = List.of(run(1, 1_000_000L, "Jaderald"), run(2, 2_000_000L, "Precious Pearl"),
			run(3, 5_000_000L));
		RunProfit.Totals t = RunProfit.totals(h);
		assertEquals(2, t.runs());
		assertEquals(3_740_000L, t.loot());
		assertEquals(3_000_000L, t.costs());
		assertEquals(t.loot() - t.costs(), t.profit());
	}

	@Test
	void ownPricesWinAndRepriceStoredRuns() {
		SpeedrunStore.RunRecord r = run(1, 0, "2x Jaderald");
		r.lootValue = 6_400_000L;
		NucleusMod.CONFIG.customPrices.put("JADERALD", 5_000_000L);
		try {
			assertEquals(10_000_000L, RunProfit.lootValue(r));
			assertEquals(5_000_000L, DropPrices.unitPrice("JADERALD"));
		} finally {
			NucleusMod.CONFIG.customPrices.remove("JADERALD");
		}
		assertEquals(6_400_000L, RunProfit.lootValue(r), "without an own price the stored value stays");
	}

	@Test
	void handInChoiceIsKeptPerRun() {
		SpeedrunStore.RunRecord r = run(1, 7_000_000L, "Jaderald");
		assertNull(r.apparatus);
		boolean before = NucleusMod.CONFIG.nucleusUsesApparatus;
		assertEquals(before, RunProfit.usedApparatus(r), "old runs follow the switch");
		RunProfit.setApparatus(r, !before);
		assertEquals(!before, RunProfit.usedApparatus(r));
		// No live prices here, so the cost is left to be priced later.
		assertEquals(-1L, r.runCost);
	}

	@Test
	void coinsAreReadTheWayPlayersTypeThem() {
		assertEquals(2_500_000L, RunProfit.parseCoins("2.5m"));
		assertEquals(750_000L, RunProfit.parseCoins("750k"));
		assertEquals(1_000_000L, RunProfit.parseCoins("1,000,000"));
		assertEquals(1_200_000_000L, RunProfit.parseCoins(" 1.2B "));
		assertNull(RunProfit.parseCoins("lots"));
		assertNull(RunProfit.parseCoins("-5"));
		assertNull(RunProfit.parseCoins(""));
	}

	@Test
	void daysAndWeeksSplitAtMidnightAndMonday() {
		LocalDate wed = LocalDate.of(2026, 12, 16);
		long wedNoon = wed.atTime(12, 0).atZone(UTC).toInstant().toEpochMilli();
		long monMorning = LocalDate.of(2026, 12, 14).atTime(1, 0).atZone(UTC).toInstant().toEpochMilli();
		long lastSun = LocalDate.of(2026, 12, 13).atTime(23, 0).atZone(UTC).toInstant().toEpochMilli();
		List<SpeedrunStore.RunRecord> h = List.of(run(lastSun, 1_000_000L, "Jaderald"),
			run(monMorning, 1_000_000L, "Jaderald"), run(wedNoon, 1_000_000L, "Jaderald"), run(wedNoon + 1, 0));
		List<RunSummary.Period> days = RunSummary.days(h, wed, 4, UTC);
		assertEquals(4, days.size());
		assertEquals(LocalDate.of(2026, 12, 13), days.get(0).start());
		assertEquals(1, days.get(0).runs());
		assertEquals(2, days.get(3).runs());
		assertEquals(1, days.get(3).priced());
		assertEquals(2_200_000L, days.get(3).profit());
		List<RunSummary.Period> weeks = RunSummary.weeks(h, wed, 2, UTC);
		assertEquals(LocalDate.of(2026, 12, 14), weeks.get(1).start());
		assertEquals(3, weeks.get(1).runs());
		assertEquals(1, weeks.get(0).runs());
	}

	@Test
	void csvQuotesCellsAndHasOneRowPerRun() {
		SpeedrunStore.RunRecord r = run(LocalDate.of(2026, 12, 18).atTime(9, 30).atZone(UTC).toInstant().toEpochMilli(),
			1_000_000L, "2x Jaderald", "Oil Barrel x4");
		String csv = RunCsv.write(List.of(r, run(0, -1)), UTC);
		String[] lines = csv.split("\r\n");
		assertEquals(3, lines.length);
		assertEquals(RunCsv.HEADER, lines[0]);
		assertTrue(lines[1].startsWith("1,2026-12-18 09:30:00,300.0,5:00.0,"), lines[1]);
		assertTrue(lines[1].endsWith(",2x Jaderald; Oil Barrel x4,6400000,1000000,"
			+ (NucleusMod.CONFIG.nucleusUsesApparatus ? "key + apparatus" : "key + robot parts") + ",5400000"), lines[1]);
		assertEquals("\"a, \"\"b\"\"\"", RunCsv.cell("a, \"b\""));
	}

	@Test
	void csvListsTheStartCrystalFirstAtZero() {
		SpeedrunStore.RunRecord r = run(LocalDate.of(2026, 12, 18).atTime(9, 30).atZone(UTC).toInstant().toEpochMilli(), -1);
		r.startCrystal = "jade";
		r.ids = List.of("sapphire");
		r.splits = List.of(60_000L);
		String row = RunCsv.write(List.of(r), UTC).split("\r\n")[1];
		String jade = NucleusMod.SPEEDRUN.displayName("jade");
		String sapphire = NucleusMod.SPEEDRUN.displayName("sapphire");
		assertTrue(row.contains(jade + " 0:00.0 (start); " + sapphire + " 1:00.0"), row);
	}
}
