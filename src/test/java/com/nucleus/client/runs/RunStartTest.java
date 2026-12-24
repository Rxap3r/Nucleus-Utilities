package com.nucleus.client.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** When the run timer starts, which lines split, and when a run is saved as incomplete. */
class RunStartTest {
	@Test
	void firstCrystalPickupStartsTheTimer() {
		RunStart.Pickup named = RunStart.pickup("you found the amethyst crystal!");
		assertNotNull(named);
		assertEquals("amethyst", named.crystal());
		RunStart.Pickup counter = RunStart.pickup("✦ crystal found (1/5)");
		assertNotNull(counter);
		assertFalse(counter.named());
		RunStart.Pickup block = RunStart.pickup("✦ crystal found (2/5)\n  jade crystal");
		assertNotNull(block);
		assertEquals("jade", block.crystal());
	}

	@Test
	void otherCrystalLinesDontStartIt() {
		// Placing (after the 5th placement the timer waits for the next run).
		assertNull(RunStart.pickup("you placed the topaz crystal!"));
		assertNull(RunStart.pickup("crystal placed (5/5)"));
		// NPC talk and player chat name crystals too.
		assertNull(RunStart.pickup("[npc] king yolkar: she found the amber crystal!"));
		assertNull(RunStart.pickup("[mvp+] someone: you found the jade crystal!"));
		assertNull(RunStart.pickup("you haven't found the sapphire crystal yet!"));
		// Bundle loot and unrelated lines.
		assertNull(RunStart.pickup("flawless jade gemstone x2"));
		assertNull(RunStart.pickup("you found a treasure chest!"));
	}

	@Test
	void runChecksBeforeSaving() {
		assertNull(RunStart.incompleteReason(List.of("jade", "amber", "place"), 300_000L));
		// The bug this guards: a long run saved as ~30 seconds.
		assertNotNull(RunStart.incompleteReason(List.of("jade", "amber"), 30_000L));
		// Nothing but the placements was seen.
		assertNotNull(RunStart.incompleteReason(List.of(), 300_000L));
		assertNotNull(RunStart.incompleteReason(List.of("place"), 300_000L));
	}

	@Test
	void splitLines() {
		assertTrue(SpeedrunManager.splitHit("yolkar", "[npc] king yolkar: well done, you have proven yourself."));
		// Only the NPC himself: a copy in chat doesn't count.
		assertFalse(SpeedrunManager.splitHit("yolkar", "king yolkar: well done"));
		assertTrue(SpeedrunManager.splitHit("key", "[npc] kalhuiki door guardian: a jungle key! i will open the door for you."));
		assertFalse(SpeedrunManager.splitHit("key", "kalhuiki door guardian: a jungle key! i will open the door for you."));
		assertFalse(SpeedrunManager.splitHit("amethyst", "[npc] kalhuiki door guardian: a jungle key! i will open the door for you."));
		// Handing in tools is no split: only the crystal counts.
		assertFalse(SpeedrunManager.splitHit("jade", "you have returned the scavenged electron transmitter to the keeper!"));
		assertFalse(com.nucleus.SpeedrunStore.DEFAULT_ORDER.contains("tool"));
		assertTrue(SpeedrunManager.splitHit("sapphire", "you found the sapphire crystal!"));
		assertFalse(SpeedrunManager.splitHit("amber", "[npc] king yolkar: she is stealing her amber crystal!"));
		assertFalse(SpeedrunManager.splitHit("place", "you placed the jade crystal!"));
	}

	@Test
	void pickupsRightAfterARunOrItsLootDontStartTheNext() {
		long end = 1_000_000L;
		assertTrue(RunStart.tooSoon(end + 2_000L, end, 0L));
		assertTrue(RunStart.tooSoon(end + 29_000L, end, 0L));
		assertFalse(RunStart.tooSoon(end + 31_000L, end, 0L));
		// Loot claimed later: lines next to it still don't count.
		assertTrue(RunStart.tooSoon(end + 90_000L, end, end + 88_000L));
		assertFalse(RunStart.tooSoon(end + 90_000L, end, end + 80_000L));
		// Never finished, no loot: a pickup always counts.
		assertFalse(RunStart.tooSoon(end, 0L, 0L));
	}

	@Test
	void aCountedPickupStartsTheNextRunHoweverSoon() {
		long end = 1_000_000L;
		// Sapphire seconds after the last run and its loot: it was ignored,
		// so the timer only started at the second crystal.
		assertFalse(RunStart.ignorePickup("\u2726 crystal found (1/5)", end + 12_000L, end, end + 9_000L));
		assertFalse(RunStart.ignorePickup("crystal found (1/5)\n  sapphire crystal", end + 2_000L, end, end));
		// Without the counter it can still be a line around the loot.
		assertTrue(RunStart.ignorePickup("you found the jade crystal!", end + 12_000L, end, 0L));
		assertFalse(RunStart.ignorePickup("you found the jade crystal!", end + 31_000L, end, 0L));
	}

	@Test
	void hoppityEggLinesAreNoPickup() {
		// The owner's log: this started a run 90 s after the last one ended.
		assertNull(RunStart.pickup("hoppity's hunt you found a chocolate dinner egg in between jade and sapphire crystals!"));
		assertNull(RunStart.pickup("hoppity's hunt you found a chocolate breakfast egg near the amber crystal!"));
		// Real pickups still count.
		assertNotNull(RunStart.pickup("                       \u2726 crystal found (1/5)"));
	}
}
