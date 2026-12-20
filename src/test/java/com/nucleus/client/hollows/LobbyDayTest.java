package com.nucleus.client.hollows;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LobbyDayTest {
	@Test
	void freshLobbyHasNoWarning() {
		assertEquals("", LobbyDay.warning(3, false));
		assertEquals("", LobbyDay.warning(14, false));
		assertEquals("", LobbyDay.warning(-1, true));
	}

	@Test
	void oldVisitedLockedAndClosing() {
		assertEquals("Old lobby: locks on day 19", LobbyDay.warning(15, false));
		assertEquals("Bad lobby: visited before", LobbyDay.warning(5, true));
		assertEquals("Bad lobby: visited and old", LobbyDay.warning(17, true));
		assertEquals("Locked: closes under 4 players", LobbyDay.warning(19, true));
		assertEquals("Closing: shuts down now", LobbyDay.warning(35, false));
	}

	@Test
	void onlyOldIsOrange() {
		assertEquals(0xFFFFAA00, LobbyDay.warningColor(LobbyDay.warning(16, false)));
		assertEquals(0xFFFF5555, LobbyDay.warningColor(LobbyDay.warning(20, false)));
	}
}
