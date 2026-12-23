package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Reading the Crystal Nucleus RNG Meter menu, and the runs-left maths. */
class RngMeterTest {
	private static RngMeter.MenuItem item(String name, String... lore) {
		return new RngMeter.MenuItem(name, List.of(lore));
	}

	/** Tooltip text as in the wiki's copy of the menu (colours already removed). */
	private static final RngMeter.MenuItem HEADER_NONE = item("RNG Meter", "Crystal Nucleus", "",
		"Your Crystal Nucleus RNG Meter fills", "with 1,000 Nucleus XP every time you", "complete the Crystal Nucleus!", "",
		"You don't have an RNG drop", "selected. Choose one to start", "progressing towards it!", "", "Stored Nucleus XP: 0");

	@Test
	void readsAnEmptyMeterWithNothingSelected() {
		RngMeter.MenuRead r = RngMeter.readMenu(List.of(HEADER_NONE,
			item("Pickonimbus 2000", "Odds: Rare (3.2551%)", "", "Nucleus XP: 0/4,000", "", "Click to select!")));
		assertEquals(0, r.xp());
		assertNull(r.target());
		assertTrue(r.noneSelected());
	}

	@Test
	void readsTheSelectedDropFromItsTooltip() {
		RngMeter.MenuRead r = RngMeter.readMenu(List.of(
			item("RNG Meter", "Crystal Nucleus", "Stored Nucleus XP: 312,000"),
			item("Pickonimbus 2000", "Nucleus XP: 4,000/4,000", "Click to select!"),
			item("Divan's Alloy", "Odds: RNGesus Incarnate (0.0055%)", "Nucleus XP: 312,000/1,000,000", "",
				"SELECTED", "Click to deselect!")));
		assertEquals(312_000, r.xp());
		assertEquals("DIVAN_ALLOY", r.target());
		assertFalse(r.noneSelected());
	}

	@Test
	void readsASelectedDropLine() {
		RngMeter.MenuRead r = RngMeter.readMenu(List.of(
			item("Crystal Nucleus", "Selected Drop: Quick Claw", "Stored Nucleus XP: 45,000")));
		assertEquals("PET_ITEM_QUICK_CLAW", r.target());
		assertEquals(45_000, r.xp());
	}

	@Test
	void ignoresOtherRngMeters() {
		// Dungeon and slayer meters show other XP, never Nucleus XP.
		assertNull(RngMeter.readMenu(List.of(item("Catacombs (F7)", "Stored Dungeon Score: 1,200"),
			item("Revenant Horror", "Slayer XP: 500/1,000"))));
	}

	@Test
	void runsLeftAndBoost() {
		RngMeter.Status st = new RngMeter.Status(312_000, "DIVAN_ALLOY", 1_000_000);
		assertEquals(688, st.runsLeft());
		assertEquals(0.312, st.progress(), 1e-9);
		assertEquals(1.624, st.boost(), 1e-9);
		assertEquals("RNG: Divan's Alloy 31% • 688 runs", RngMeter.hudLine(st));
		RngMeter.Status full = new RngMeter.Status(1_004_000, "DIVAN_ALLOY", 1_000_000);
		assertEquals(0, full.runsLeft());
		assertEquals(3.0, full.boost());
		assertEquals("RNG: Divan's Alloy 100% • guaranteed", RngMeter.hudLine(full));
		// 999 XP short still needs a whole run.
		assertEquals(1, new RngMeter.Status(3_001, "PICKONIMBUS", 4_000).runsLeft());
		assertEquals("RNG meter: open it once to sync", RngMeter.hudLine(new RngMeter.Status(-1, null, -1)));
		assertEquals(688 * 300_000L / 3_600_000.0, RngMeter.hoursLeft(st, 300_000L), 1e-9);
	}

	@Test
	void syncLineSaysWhatTheNumbersAre() {
		assertEquals("RNG goal: Divan's Alloy 17% stored • 751 runs left",
			RngMeter.syncLine(RngMeter.status(174_000, null, "DIVAN_ALLOY", 1_100)));
		assertEquals("RNG: Pickonimbus 2000 75% stored • 1 run left",
			RngMeter.syncLine(new RngMeter.Status(3_001, "PICKONIMBUS", 4_000)));
		assertEquals("RNG: Divan's Alloy 100% • guaranteed",
			RngMeter.syncLine(new RngMeter.Status(1_000_000, "DIVAN_ALLOY", 1_000_000)));
		assertEquals("RNG meter: no drop selected", RngMeter.syncLine(RngMeter.status(5_000, null, "")));
	}

	@Test
	void everyMeterDropHasOddsAndAName() {
		for (String id : RngMeter.REQUIRED.keySet()) {
			assertTrue(BundleOdds.perRoll(id) > 0, id);
			assertFalse(BundleOdds.name(id).equals(id), id);
		}
	}

	@Test
	void goalTracksStoredXpWithoutASelectedDrop() {
		RngMeter.Status st = RngMeter.status(312_000, null, "DIVAN_ALLOY");
		assertEquals("DIVAN_ALLOY", st.target());
		assertEquals(false, st.selected());
		assertEquals(1.0, st.boost());
		assertEquals(688, st.runsLeft());
		assertEquals("RNG goal: Divan's Alloy 31% \u2022 688 runs", RngMeter.hudLine(st));
		RngMeter.Status ready = RngMeter.status(1_000_000, null, "DIVAN_ALLOY");
		assertEquals(true, ready.ready());
		assertEquals("RNG goal: Divan's Alloy ready, select it", RngMeter.hudLine(ready));
	}

	@Test
	void noGoalFollowsTheSelectedDrop() {
		RngMeter.Status st = RngMeter.status(10_000, "JADERALD", "");
		assertEquals("JADERALD", st.target());
		assertEquals(true, st.selected());
		assertEquals(2.0, st.boost(), 1e-9);
		assertEquals(true, RngMeter.status(10_000, "DIVAN_ALLOY", "DIVAN_ALLOY").selected());
		assertEquals("", RngMeter.goalChoices().get(0));
	}

	@Test
	void shardBoostIsMeasuredBetweenSyncs() {
		// 10 runs from 300,000 to 311,000: a 10% faster meter.
		assertEquals(1_100, RngMeter.measurePerRun(300_000, 311_000, 10));
		assertEquals(1_000, RngMeter.measurePerRun(300_000, 310_000, 10));
		assertEquals(-1, RngMeter.measurePerRun(-1, 311_000, 10));
		assertEquals(-1, RngMeter.measurePerRun(300_000, 300_000, 0));
		// The meter emptied (drop got) or runs were missed: no measurement.
		assertEquals(-1, RngMeter.measurePerRun(300_000, 2_000, 2));
		assertEquals(-1, RngMeter.measurePerRun(300_000, 340_000, 10));
		// Runs left use the measured rate.
		assertEquals(626, RngMeter.status(312_000, null, "DIVAN_ALLOY", 1_100).runsLeft());
	}

	@Test
	void syncReminderEveryFiftyRuns() {
		assertFalse(RngMeter.remindNow(0));
		assertFalse(RngMeter.remindNow(49));
		assertTrue(RngMeter.remindNow(50));
		assertFalse(RngMeter.remindNow(51));
		assertTrue(RngMeter.remindNow(100));
	}

	@Test
	void runHistoryTileShowsPercentAndRunsLeft() {
		assertEquals(List.of("--", "open the RNG Meter menu", "open the menu"),
			List.of(RngMeter.tile(RngMeter.status(-1, null, ""))));
		assertEquals(List.of("31%", "Divan's Alloy \u2022 688 runs", "688 runs left"),
			List.of(RngMeter.tile(RngMeter.status(312_000, null, "DIVAN_ALLOY"))));
		assertEquals(List.of("READY", "Divan's Alloy: select it", "select it"),
			List.of(RngMeter.tile(RngMeter.status(1_000_000, null, "DIVAN_ALLOY"))));
		assertEquals(List.of("READY", "Divan's Alloy next bundle", "next bundle"),
			List.of(RngMeter.tile(RngMeter.status(1_000_000, "DIVAN_ALLOY", ""))));
		assertEquals(List.of("12.3k XP", "no drop selected", "no drop"),
			List.of(RngMeter.tile(RngMeter.status(12_345, null, ""))));
	}
}
