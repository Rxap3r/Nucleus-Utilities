package com.nucleus.client.hollows;

import com.nucleus.NucleusLog;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * Lobby day + lobby time, Scatha-Pro style: the Minecraft world's own clock
 * ({@code Day N} from dayTime / 24000, with day progress %) plus how long
 * the player has been in this lobby instance (tracked via level changes).
 * Cached on a 1s poll; empty outside a world.
 */
public final class LobbyDay {
	private LobbyDay() {
	}

	private static int ticksSincePoll = 0;
	private static String dayLine = "";
	private static String lobbyLine = "";
	private static ClientLevel lastLevel = null;
	private static long joinAtMs = 0L;
	/** Lobby day from the world clock (-1 = unknown). */
	private static long currentDay = -1L;

	public static void reset() {
		ticksSincePoll = 0;
		dayLine = "";
		lobbyLine = "";
		lastLevel = null;
		joinAtMs = 0L;
		currentDay = -1L;
	}

	/** Day the lobby locks: no new players, and it shuts down under 4 players. */
	public static final long LOCK_DAY = 19L;
	/** Day the lobby shuts down whatever the player count. */
	public static final long CLOSE_DAY = 35L;

	/**
	 * Warning line for the lobby day HUD ("" when the lobby is fine).
	 * Locked and closing come first, then visited before, then old.
	 */
	public static String warning(long day, boolean visitedBefore) {
		if (day < 0) {
			return "";
		}
		if (day >= CLOSE_DAY) {
			return "Closing: shuts down now";
		}
		if (day >= LOCK_DAY) {
			return "Locked: closes under 4 players";
		}
		if (visitedBefore) {
			return day >= BadLobbyAlert.OLD_DAY ? "Bad lobby: visited and old" : "Bad lobby: visited before";
		}
		if (day >= BadLobbyAlert.OLD_DAY) {
			return "Old lobby: locks on day " + LOCK_DAY;
		}
		return "";
	}

	/** Red for locked, closing or visited; orange for only old. */
	public static int warningColor(String warning) {
		return warning.startsWith("Old") ? 0xFFFFAA00 : 0xFFFF5555;
	}

	/** Day N of this lobby's clock, or -1 when not known yet. */
	public static long currentDay() {
		return currentDay;
	}

	public static void tick(Minecraft client) {
		ticksSincePoll++;
		if (ticksSincePoll < 20) {
			return;
		}
		ticksSincePoll = 0;
		if (client == null || client.level == null) {
			dayLine = "";
			lobbyLine = "";
			currentDay = -1L;
			return;
		}
		long now = System.currentTimeMillis();
		if (client.level != lastLevel) {
			lastLevel = client.level;
			joinAtMs = now;
		}
		long worldTime;
		try {
			// 26.1 moved the day clock behind the registry clock system;
			// OVERWORLD is the lobby's main day/night clock (Scatha-Pro
			// read the same value via getDefaultClockTime).
			net.minecraft.core.Registry<net.minecraft.world.clock.WorldClock> clocks =
				client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK);
			net.minecraft.core.Holder<net.minecraft.world.clock.WorldClock> overworld =
				clocks.getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
			worldTime = client.level.clockManager().getTotalTicks(overworld);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return;
		}
		if (worldTime < 0L) {
			worldTime = 0L;
		}
		long day = worldTime / 24000L;
		currentDay = day;
		int pct = (int) ((worldTime % 24000L) * 100L / 24000L);
		dayLine = "☀ Day " + day + " / " + CLOSE_DAY + " (" + pct + "%)";
		lobbyLine = "Lobby " + fmtHms(Math.max(0L, now - joinAtMs));
	}

	/** "☀ Day 17 / 35 (45%)" ("" when unknown). */
	public static String displayDay() {
		return dayLine;
	}

	/** "Lobby 1:23:45" ("" when unknown). */
	public static String displayLobby() {
		return lobbyLine;
	}

	private static String fmtHms(long ms) {
		long s = ms / 1000L;
		long h = s / 3600L;
		long m = (s % 3600L) / 60L;
		long sec = s % 60L;
		return h + ":" + String.format("%02d", m) + ":" + String.format("%02d", sec);
	}
}
