package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What the timer remembers about crystals you already have, across lobbies. */
class CrystalMemoryTest {
	@BeforeEach
	void empty() {
		CrystalMemory.clear();
	}

	@Test
	void heldCrystalsAndTheirQuestStepsAreDone() {
		CrystalMemory.found("amber");
		CrystalMemory.found("jade");
		List<String> done = CrystalMemory.doneSplits();
		assertTrue(done.containsAll(List.of("amber", "jade", "yolkar")));
		assertFalse(done.contains("sapphire"));
		assertFalse(done.contains("key"));
		CrystalMemory.found("amethyst");
		assertTrue(CrystalMemory.doneSplits().contains("key"));
		CrystalMemory.clear();
		CrystalMemory.found("amber");
		CrystalMemory.found("jade");
		assertEquals(2, CrystalMemory.knownFound());
	}

	@Test
	void placedCrystalsStayDoneAndCountTowardFive() {
		CrystalMemory.found("topaz");
		assertFalse(CrystalMemory.placed("topaz"));
		CrystalMemory.found("topaz");
		assertEquals(List.of("topaz"), List.copyOf(CrystalMemory.placedCrystals()));
		assertEquals(1, CrystalMemory.knownFound());
	}

	@Test
	void theFifthPlacementStartsANewCycle() {
		CrystalMemory.step("yolkar");
		for (String c : new String[] { "amber", "sapphire", "jade", "amethyst" }) {
			assertFalse(CrystalMemory.placed(c));
		}
		assertTrue(CrystalMemory.placed("topaz"));
		assertTrue(CrystalMemory.doneSplits().isEmpty());
		assertEquals(0, CrystalMemory.knownFound());
	}

	@Test
	void tabLinesAreRead() {
		assertArrayEquals(new String[] { "jade", "found" }, CrystalMemory.tabLine(" jade: ✔ found"));
		assertArrayEquals(new String[] { "amber", "missing" }, CrystalMemory.tabLine("amber: ✖ not found"));
		assertArrayEquals(new String[] { "topaz", "placed" }, CrystalMemory.tabLine("topaz: ✔ placed"));
		assertNull(CrystalMemory.tabLine("area: crystal hollows"));
		assertNull(CrystalMemory.tabLine("jade crystal"));
	}

	@Test
	void pickupCounterIsRead() {
		assertEquals(3, RunStart.counter("✦ crystal found (3/5)"));
		assertEquals(-1, RunStart.counter("you found the amber crystal!"));
	}
}
