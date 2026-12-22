package com.nucleus.client.hollows;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Reading the pet from the tab list's Pet widget. */
class PetWidgetTest {
	@Test
	void levelLineUnderHeader() {
		PetAlert.WidgetRead r = PetAlert.readWidget(List.of(
			"Area: Crystal Nucleus", "Pet:", "[Lvl 100] Mole", "MAX LEVEL"));
		assertTrue(r.found());
		assertEquals("Mole", r.pet());
	}

	@Test
	void inlinePet() {
		assertEquals("Mole", PetAlert.readWidget(List.of("Pet: [Lvl 100] Mole")).pet());
	}

	@Test
	void columnTitleIsNeverAPet() {
		// Seen after a rejoin: the next line under "Pet:" was the Info column title.
		PetAlert.WidgetRead r = PetAlert.readWidget(List.of("Pet:", "Info", "Commissions:", "Goblin Slayer"));
		assertTrue(r.found());
		assertNull(r.pet());
	}

	@Test
	void nextWidgetHeaderEndsThePetWidget() {
		assertNull(PetAlert.readWidget(List.of("Pet:", "Commissions:", "Royal Mines Titanium")).pet());
	}

	@Test
	void levelLineAfterXpLine() {
		assertEquals("Mole", PetAlert.readWidget(List.of("Pet:", "Pet XP: 1,234", "[Lvl 99] Mole")).pet());
	}

	@Test
	void inlineNoneDoesNotGuessFromBelow() {
		PetAlert.WidgetRead r = PetAlert.readWidget(List.of("Pet: None", "Info", "Golden Dragon"));
		assertTrue(r.found());
		assertNull(r.pet());
	}

	@Test
	void missingWidgetOnlyCountsInTheNucleusAndMines() {
		assertEquals(3, PetAlert.countWidgetMiss(2, true));
		assertEquals(0, PetAlert.countWidgetMiss(4, false));
	}

	@Test
	void noWidget() {
		assertFalse(PetAlert.readWidget(List.of("Area: Crystal Nucleus", "Info")).found());
	}
}
