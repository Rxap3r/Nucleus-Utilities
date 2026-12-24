package com.nucleus.client.divan;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import org.junit.jupiter.api.Test;

/** Which chest next to the player the Divan locator takes for the treasure. */
class DivanChestCheckTest {
	/** Three blocks from the feet (the detector measures to the corner, one up). */
	private static final BlockPos CHEST = new BlockPos(103, 64, 200);
	private static final Vec3[] STANDING = { new Vec3(100, 65, 200) };

	@Test
	void theTreasureFitsTheReading() {
		assertTrue(DivanDetectorSolver.couldBeTreasure(CHEST, true, true, STANDING, 3.0));
		// At a spot nobody listed yet, while no known spot fits.
		assertTrue(DivanDetectorSolver.couldBeTreasure(CHEST, false, false, STANDING, 3.0));
	}

	@Test
	void anotherChestDoesNot() {
		assertFalse(DivanDetectorSolver.couldBeTreasure(CHEST, false, true, STANDING, 27.4));
		assertFalse(DivanDetectorSolver.couldBeTreasure(CHEST, false, false, STANDING, 27.4));
		assertFalse(DivanDetectorSolver.couldBeTreasure(CHEST, true, true, STANDING, 27.4));
		// Right distance by chance, but a known spot fits too.
		assertFalse(DivanDetectorSolver.couldBeTreasure(CHEST, false, true, STANDING, 3.0));
	}

	@Test
	void beforeTheFirstReadingOnlyKnownSpotsCount() {
		assertTrue(DivanDetectorSolver.couldBeTreasure(CHEST, true, false, null, Double.NaN));
		assertFalse(DivanDetectorSolver.couldBeTreasure(CHEST, false, false, null, Double.NaN));
	}
}
