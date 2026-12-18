package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Loot line pricing. No prices are fetched here, so lines are priced with
 * the built-in estimates (Jaderald 3.2M, Flawless Ruby 1.89M, Alloy 1.45B).
 */
class DropPricesTest {
	@Test
	void stackSizes() {
		assertEquals(6_400_000L, DropPrices.lineValue("    2x Jaderald"));
		assertEquals(5_670_000L, DropPrices.lineValue("    Flawless Ruby Gemstone x3"));
		assertEquals(3_200_000_000L, DropPrices.lineValue("    1,000x Jaderald"));
	}

	@Test
	void glyphsApostrophesAndStackCounters() {
		assertEquals(1_890_000L, DropPrices.lineValue("    \uE001 Flawless Ruby Gemstone"));
		assertEquals(1_450_000_000L, DropPrices.lineValue("    Divan's Alloy"));
		assertEquals(3_200_000L, DropPrices.lineValue("    Jaderald (2)"));
	}

	@Test
	void unpricedLinesAreWorthNothing() {
		assertEquals(0L, DropPrices.lineValue("    +1,200 Gemstone Powder"));
		assertEquals(0L, DropPrices.lineValue("    Treasurite"));
		assertEquals(0L, DropPrices.lineValue(""));
		assertEquals(0L, DropPrices.lineValue(null));
	}

	@Test
	void namesToItemIds() {
		assertEquals("PET_ITEM_QUICK_CLAW", DropPrices.nameToId("quick claw"));
		assertEquals("PICKONIMBUS", DropPrices.nameToId("pickonimbus 2000"));
		assertEquals("ROUGH_JADE_GEM", DropPrices.nameToId("rough jade gemstone"));
		assertEquals("ENCHANTMENT_FORTUNE_4", DropPrices.nameToId("enchanted book (fortune iv)"));
		assertEquals("GEMSTONE_MIXTURE", DropPrices.nameToId("gemstone mixture"));
	}
}
