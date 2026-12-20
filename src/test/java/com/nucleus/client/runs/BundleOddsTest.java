package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.nucleus.SpeedrunStore;

/** The bundle odds table and the luck maths (wiki "Crystal Nucleus Drop Chances"). */
class BundleOddsTest {
	private static SpeedrunStore.RunRecord run(String... loot) {
		SpeedrunStore.RunRecord r = new SpeedrunStore.RunRecord();
		r.loot = new ArrayList<>(List.of(loot));
		return r;
	}

	@Test
	void tableAddsUpToTheWikiTotal() {
		int sum = 0;
		for (BundleOdds.Entry e : BundleOdds.TABLE) {
			sum += e.weight();
		}
		assertEquals(BundleOdds.TOTAL_WEIGHT, sum);
	}

	@Test
	void perRollMatchesTheWiki() {
		// Wiki: Divan's Alloy 0.005534% per roll, 1 in 1,063 bundles at 17 rolls.
		assertEquals(0.00005534, BundleOdds.perRoll("DIVAN_ALLOY"), 0.0000001);
		// Flawed Ruby appears at four stack sizes: 2,000 + 5,000 + 10,000 + 20,000.
		assertEquals(37_000.0 / 307_212, BundleOdds.perRoll("FLAWED_RUBY_GEM"), 0.00001);
		assertEquals(0.00001, BundleOdds.perRoll("DYE_JADE"), 1e-12);
	}

	@Test
	void onlySingleStackItemsGetLuckRows() {
		assertTrue(BundleOdds.countable("DIVAN_ALLOY"));
		assertTrue(BundleOdds.countable("BOB_OMB"));
		assertTrue(BundleOdds.countable("DYE_JADE"));
		assertFalse(BundleOdds.countable("TREASURITE"));
		assertFalse(BundleOdds.countable("FLAWED_JASPER_GEM"));
		assertFalse(BundleOdds.countable("FINE_RUBY_GEM"));
		assertTrue(BundleOdds.countable("FINE_JASPER_GEM"));
		// Stacks turn back into rolls: 40 Bob-ombs = 2 rolls, 9 Wishing Compasses = 3.
		assertEquals(2, BundleOdds.rollsOf("BOB_OMB", 40));
		assertEquals(3, BundleOdds.rollsOf("WISHING_COMPASS", 9));
	}

	@Test
	void luckComparesGotWithExpected() {
		List<SpeedrunStore.RunRecord> h = new ArrayList<>();
		h.add(run("Divan's Alloy", "Pickonimbus 2000"));
		for (int i = 0; i < 99; i++) {
			h.add(run("Pickonimbus 2000"));
		}
		DropTotals.Result res = DropTotals.of(h);
		List<BundleOdds.Row> rows = BundleOdds.rows(res, 17.0);
		BundleOdds.Row alloy = rows.stream().filter(r -> r.id().equals("DIVAN_ALLOY")).findFirst().orElseThrow();
		assertEquals(1, alloy.got());
		assertEquals(100 * 17 * 0.00005534, alloy.expected(), 0.0001);
		assertEquals(1 / alloy.expected(), alloy.luck(), 0.01);
		assertEquals(1063, alloy.runsPerDrop(), 2);
		// Never dropped and less than one expected: nothing to say yet.
		BundleOdds.Row claw = rows.stream().filter(r -> r.id().equals("PET_ITEM_QUICK_CLAW")).findFirst().orElseThrow();
		assertEquals(-1, claw.luck());
		// Rarest first.
		assertEquals("DYE_JADE", rows.get(0).id());
	}

	@Test
	void rollsAreMeasuredFromYourBundles() {
		List<SpeedrunStore.RunRecord> few = List.of(run("Pickonimbus 2000"));
		assertEquals(-1, BundleOdds.measuredRolls(few));
		assertEquals(BundleOdds.DEFAULT_ROLLS, BundleOdds.rollsToUse(0, -1));
		assertEquals(17.0, BundleOdds.rollsToUse(1700, 19.3));
		assertEquals(19.3, BundleOdds.rollsToUse(0, 19.3));
		// 20 bundles with 2 Pickonimbus each: Pickonimbus is 10,000 of the
		// 59,912 countable weight, so 2 of them stand for ~12 countable-share rolls.
		List<SpeedrunStore.RunRecord> h = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			h.add(run("Pickonimbus 2000 x2"));
		}
		double share = 59_912.0 / 307_212 * (1 - 0.00001);
		assertEquals(2 / share, BundleOdds.measuredRolls(h), 0.01);
	}

	@Test
	void averageBundleValueCountsEveryEntry() {
		// Price everything at 1 coin: value = coins per roll * rolls + 6 guaranteed gems.
		double perRollAmount = 0;
		for (BundleOdds.Entry e : BundleOdds.TABLE) {
			perRollAmount += (double) e.weight() / BundleOdds.TOTAL_WEIGHT * e.amount();
		}
		double v = BundleOdds.expectedBundleValue(17.0, id -> 1L);
		assertEquals(17.0 * (perRollAmount * (1 - 0.00001) + 0.00001) + 6, v, 0.001);
	}
}
