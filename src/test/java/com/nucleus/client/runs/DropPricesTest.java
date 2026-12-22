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

	@Test
	void buyOrderPriceOnlyWhenAskedAndKnown() {
		// Sell offer / insta-buy (the old behaviour) ignores the buy order.
		assertEquals(1_000L, DropPrices.pick(1_000L, 900L, false));
		// Sell instantly / buy order uses it...
		assertEquals(900L, DropPrices.pick(1_000L, 900L, true));
		// ...else the normal price (auction items have no buy order).
		assertEquals(1_000L, DropPrices.pick(1_000L, null, true));
		assertEquals(1_000L, DropPrices.pick(1_000L, 0L, true));
		assertEquals(0L, DropPrices.pick(null, null, true));
	}

	@Test
	void runCostUsesOwnPricesAndTheEggOnlyWhenCounted() {
		java.util.Map<String, Long> market = java.util.Map.of("JUNGLE_KEY", 500L, "PRECURSOR_APPARATUS", 9_000L,
			"CONTROL_SWITCH", 100L, "ELECTRON_TRANSMITTER", 100L, "FTX_3070", 100L, "ROBOTRON_REFLECTOR", 100L,
			"SUPERLITE_MOTOR", 100L, "SYNTHETIC_HEART", 100L, "GOBLIN_EGG", 50L);
		java.util.function.ToLongFunction<String> price = id -> market.getOrDefault(id, 0L);
		org.junit.jupiter.api.Assertions.assertEquals(1_100L, DropPrices.costOf(false, false, price, null));
		org.junit.jupiter.api.Assertions.assertEquals(9_500L, DropPrices.costOf(true, false, price, null));
		org.junit.jupiter.api.Assertions.assertEquals(1_150L, DropPrices.costOf(false, true, price, null));
		// Your own price for all six parts replaces the six.
		org.junit.jupiter.api.Assertions.assertEquals(800L, DropPrices.costOf(false, false, price, 300L));
		// ...but not the apparatus.
		org.junit.jupiter.api.Assertions.assertEquals(9_500L, DropPrices.costOf(true, false, price, 300L));
	}

	@Test
	void theEggIsAddedOnTopAndNamedInTheLabel() {
		// Off: the base alone. On: the price saved at finish, else today's.
		org.junit.jupiter.api.Assertions.assertEquals(1_000L, RunProfit.withEgg(1_000L, false, 200L, 300L));
		org.junit.jupiter.api.Assertions.assertEquals(1_200L, RunProfit.withEgg(1_000L, true, 200L, 300L));
		org.junit.jupiter.api.Assertions.assertEquals(1_300L, RunProfit.withEgg(1_000L, true, -1L, 300L));
		org.junit.jupiter.api.Assertions.assertEquals("key + parts + egg", RunProfit.costParts(false, true, true));
		org.junit.jupiter.api.Assertions.assertEquals("key + apparatus", RunProfit.costParts(true, false, false));
		// A run from before the switch follows it; a new run keeps its own.
		com.nucleus.SpeedrunStore.RunRecord old = new com.nucleus.SpeedrunStore.RunRecord();
		com.nucleus.SpeedrunStore.RunRecord saved = new com.nucleus.SpeedrunStore.RunRecord();
		saved.goblinEgg = false;
		boolean was = com.nucleus.NucleusMod.CONFIG.costGoblinEgg;
		try {
			com.nucleus.NucleusMod.CONFIG.costGoblinEgg = true;
			org.junit.jupiter.api.Assertions.assertTrue(RunProfit.countsEgg(old));
			org.junit.jupiter.api.Assertions.assertFalse(RunProfit.countsEgg(saved));
		} finally {
			com.nucleus.NucleusMod.CONFIG.costGoblinEgg = was;
		}
	}

	@Test
	void theWheelCountsOnlyItsOwnDrop() {
		java.util.List<String> bundle = java.util.List.of("2x Precious Pearl", "Divan Fragment", "Flawless Ruby Gemstone x3",
			"Precious Pearl", "+500 Gemstone Powder");
		assertEquals(3L, DropPrices.amountOf(bundle, "PRECIOUS_PEARL"));
		assertEquals(3L, DropPrices.amountOf(bundle, "FLAWLESS_RUBY_GEM"));
		assertEquals(1L, DropPrices.amountOf(bundle, "DIVAN_FRAGMENT"));
		assertEquals(0L, DropPrices.amountOf(bundle, "JADERALD"));
	}
}
