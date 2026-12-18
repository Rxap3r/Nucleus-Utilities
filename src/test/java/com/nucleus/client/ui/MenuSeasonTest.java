package com.nucleus.client.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nucleus.client.ui.MenuSeason.Season;
import org.junit.jupiter.api.Test;

/** The SkyBlock calendar and its holidays, and the settings button's steps. */
class MenuSeasonTest {
	private static long at(int year, int month, int day) {
		return MenuSeason.SB_EPOCH_S + (year - 1) * MenuSeason.SB_YEAR_S + month * MenuSeason.SB_MONTH_S
			+ (day - 1) * MenuSeason.SB_DAY_S + 30;
	}

	@Test
	void calendarStartsAtEarlySpringFirst() {
		assertArrayEquals(new int[] { 0, 1 }, MenuSeason.skyBlockDate(MenuSeason.SB_EPOCH_S));
		assertArrayEquals(new int[] { 11, 31 }, MenuSeason.skyBlockDate(MenuSeason.SB_EPOCH_S + MenuSeason.SB_YEAR_S - 1));
		assertArrayEquals(new int[] { 7, 20 }, MenuSeason.skyBlockDate(at(450, 7, 20)));
	}

	@Test
	void holidaysFollowTheSkyBlockEvents() {
		assertEquals(Season.EASTER, MenuSeason.bySkyBlockDate(at(400, 1, 15)));
		assertEquals(Season.NONE, MenuSeason.bySkyBlockDate(at(400, 4, 10)));
		assertEquals(Season.NONE, MenuSeason.bySkyBlockDate(at(400, 7, 19)));
		assertEquals(Season.HALLOWEEN, MenuSeason.bySkyBlockDate(at(400, 7, 29)));
		assertEquals(Season.WINTER, MenuSeason.bySkyBlockDate(at(400, 10, 5)));
		assertEquals(Season.CHRISTMAS, MenuSeason.bySkyBlockDate(at(400, 11, 25)));
		assertEquals(Season.NEW_YEAR, MenuSeason.bySkyBlockDate(at(400, 11, 30)));
	}

	@Test
	void buttonCyclesThroughEveryMode() {
		assertEquals("skyblock", MenuSeason.nextMode("real"));
		assertEquals("WINTER", MenuSeason.nextMode("skyblock"));
		assertEquals("off", MenuSeason.nextMode("HALLOWEEN"));
		assertEquals("real", MenuSeason.nextMode("off"));
		assertEquals("real", MenuSeason.nextMode("junk"));
	}
}
