package com.nucleus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

/** Config migrations: each step runs once, and old files' flags are honoured. */
class NucleusConfigTest {
	private static NucleusConfig migrated(String json) {
		NucleusConfig c = new Gson().fromJson(json, NucleusConfig.class);
		c.migrate();
		return c;
	}

	@Test
	void unversionedFileWithoutFlagsRunsBothSteps() {
		NucleusConfig c = migrated("{\"templeAutoPlace\": true, \"terrorStacksScale\": 1.0}");
		assertFalse(c.templeAutoPlace);
		assertEquals(2.0f, c.terrorStacksScale);
		assertEquals(NucleusConfig.CONFIG_VERSION, c.configVersion);
		assertNull(c.terrorStacksScaleBumped);
		assertNull(c.ruleSafeDefaultsApplied);
	}

	@Test
	void unversionedFileWithFlagsKeepsTheUsersChoices() {
		NucleusConfig c = migrated("{\"templeAutoPlace\": true, \"terrorStacksScale\": 1.5,"
			+ " \"terrorStacksScaleBumped\": true, \"ruleSafeDefaultsApplied\": true}");
		assertEquals(true, c.templeAutoPlace);
		assertEquals(1.5f, c.terrorStacksScale);
		assertEquals(NucleusConfig.CONFIG_VERSION, c.configVersion);
	}

	@Test
	void priceModesDefaultToTheOldBehaviourAndRejectUnknownValues() {
		// An existing file without the settings keeps today's prices.
		NucleusConfig old = migrated("{\"configVersion\": " + NucleusConfig.CONFIG_VERSION + "}");
		assertEquals("sellOffer", old.lootPriceMode);
		assertEquals("instaBuy", old.costPriceMode);
		NucleusConfig picked = new Gson().fromJson("{\"lootPriceMode\": \"instaSell\", \"costPriceMode\": \"buyOrder\"}",
			NucleusConfig.class);
		picked.sanitize();
		assertEquals("instaSell", picked.lootPriceMode);
		assertEquals("buyOrder", picked.costPriceMode);
		NucleusConfig bad = new Gson().fromJson("{\"lootPriceMode\": \"x\", \"costPriceMode\": null}", NucleusConfig.class);
		bad.sanitize();
		assertEquals("sellOffer", bad.lootPriceMode);
		assertEquals("instaBuy", bad.costPriceMode);
	}

	@Test
	void currentFileIsLeftAlone() {
		NucleusConfig c = migrated("{\"configVersion\": " + NucleusConfig.CONFIG_VERSION
			+ ", \"templeAutoPlace\": true, \"terrorStacksScale\": 1.5}");
		assertEquals(true, c.templeAutoPlace);
		assertEquals(1.5f, c.terrorStacksScale);
	}

	@Test
	void holidayEffectsSwitchedOffStayOff() {
		NucleusConfig off = migrated("{\"configVersion\": 2, \"seasonalEffects\": false}");
		assertEquals("off", off.seasonMode);
		assertNull(off.seasonalEffects);
		NucleusConfig on = migrated("{\"configVersion\": 2, \"seasonalEffects\": true}");
		assertEquals("real", on.seasonMode);
	}

	@Test
	void toolFarmingSwitchBecameAChoice() {
		NucleusConfig on = migrated("{\"configVersion\": 3, \"runTimerAddsFarming\": true}");
		assertEquals("before", on.runToolTime);
		assertNull(on.runTimerAddsFarming);
		assertEquals("during", migrated("{\"configVersion\": 3, \"runTimerAddsFarming\": false}").runToolTime);
		NucleusConfig bad = new Gson().fromJson("{\"runToolTime\": \"x\"}", NucleusConfig.class);
		bad.sanitize();
		assertEquals("during", bad.runToolTime);
	}

	@Test
	void toolFarmingChoicesBecameTwo() {
		assertEquals("before", migrated("{\"configVersion\": 4, \"runToolTime\": \"farmed\"}").runToolTime);
		assertEquals("before", migrated("{\"configVersion\": 4, \"runToolTime\": \"set\"}").runToolTime);
		assertEquals("during", migrated("{\"configVersion\": 4, \"runToolTime\": \"off\"}").runToolTime);
		assertEquals("before", migrated("{\"configVersion\": 5, \"runToolTime\": \"before\"}").runToolTime);
		assertEquals("during", new NucleusConfig().runToolTime);
	}

	@Test
	void oldFileHasNoStepSoundsAndANewOneCopiesTheRunSound() {
		NucleusConfig c = new Gson().fromJson("{\"objectiveSoundId\": \"minecraft:a.b\","
			+ " \"objectiveSoundVolume\": 120}", NucleusConfig.class);
		assertEquals(null, c.triggerSounds.get("tool"));
		NucleusConfig.TriggerSound t = c.triggerSound("tool");
		assertFalse(t.own);
		assertEquals("minecraft:a.b", t.soundId);
		assertEquals(120, t.volume);
	}
}
