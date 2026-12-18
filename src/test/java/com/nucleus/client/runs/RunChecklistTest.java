package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.nucleus.client.runs.RunChecklist.Check;
import com.nucleus.client.runs.RunChecklist.State;

/** The pre-run checklist from inventory item names and the pet. */
class RunChecklistTest {
	private static Check find(List<Check> checks, String label) {
		return checks.stream().filter(c -> c.label().equals(label)).findFirst().orElseThrow();
	}

	@Test
	void everythingPresent() {
		List<Check> c = RunChecklist.evaluate(List.of("goblin egg", "jungle key", "metal detector",
			"control switch", "electron transmitter", "ftx 3070", "robotron reflector", "superlite motor",
			"synthetic heart"), "[Lvl 100] Mole");
		assertTrue(RunChecklist.ready(c));
		assertEquals(State.OK, find(c, "Robot parts").state());
		assertEquals(State.OK, find(c, "Mole pet").state());
	}

	@Test
	void apparatusReplacesTheParts() {
		List<Check> c = RunChecklist.evaluate(List.of("precursor apparatus"), null);
		assertEquals(State.OK, find(c, "Robot parts").state());
	}

	@Test
	void missingPartsAreNamed() {
		List<Check> c = RunChecklist.evaluate(List.of("control switch", "synthetic heart", "ftx 3070"), null);
		Check parts = find(c, "Robot parts");
		assertEquals(State.MISSING, parts.state());
		assertTrue(parts.detail().startsWith("3/6, missing: Electron Transmitter, Robotron Reflector, Superlite Motor"));
	}

	@Test
	void missingItemsBlockButPetAndSafeModeDoNot() {
		List<Check> none = RunChecklist.evaluate(List.of(), null);
		assertFalse(RunChecklist.ready(none));
		assertEquals(State.MISSING, find(none, "Goblin Egg").state());
		assertEquals(State.UNKNOWN, find(none, "Mole pet").state());
		assertEquals(State.OPTIONAL_OFF, find(none, "Metal Detector").state());
		assertEquals(State.MISSING, find(none, "Robot parts").state());
		assertEquals("0/6 (bring a Precursor Apparatus or all six parts)", find(none, "Robot parts").detail());

		List<Check> wrongPet = RunChecklist.evaluate(List.of("goblin egg", "jungle key", "metal detector",
			"precursor apparatus"), "Ghoul");
		assertEquals(State.MISSING, find(wrongPet, "Mole pet").state());
		assertFalse(RunChecklist.ready(wrongPet));

		List<Check> unknownPet = RunChecklist.evaluate(List.of("goblin egg", "jungle key", "metal detector",
			"precursor apparatus"), null);
		assertTrue(RunChecklist.ready(unknownPet));
	}

	@Test
	void gearNeverBlocksAndCountsTerrorPieces() {
		List<Check> gear = RunChecklist.gear(List.of("wither cloak sword", "terminator",
			"burning terror helmet", "burning terror chestplate", "burning terror leggings", "titanium drill dr-x555"));
		for (Check c : gear) {
			assertTrue(c.state() != State.MISSING, c.label());
		}
		assertEquals(State.OK, find(gear, "Wither Cloak").state());
		assertEquals(State.OPTIONAL_OFF, find(gear, "Terror armor").state());
		assertEquals("3/4", find(gear, "Terror armor").detail());
		assertEquals(State.OK, find(gear, "Mining tool").state());
		assertEquals(State.OPTIONAL_OFF, find(gear, "Aspect of the Void").state());
	}

	@Test
	void partNames() {
		assertEquals("FTX 3070", RunChecklist.title("ftx 3070"));
		assertEquals("Control Switch", RunChecklist.title("control switch"));
	}
}
