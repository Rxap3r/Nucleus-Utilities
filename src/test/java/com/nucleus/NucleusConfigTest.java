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
}
