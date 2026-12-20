package com.nucleus.client.hollows;

import com.nucleus.NucleusLog;

import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.nucleus.NucleusMod;
import com.nucleus.client.ChatLines;
import com.nucleus.client.ModChat;
import com.nucleus.client.waypoints.Waypoints;
import com.nucleus.client.waypoints.WorldChangeWatcher;

/**
 * "Bad lobby" alert for the Crystal Hollows: warns a few seconds after you
 * arrive in a lobby you were already in, or one that's very old.
 *
 * <ul>
 * <li><b>Which lobby.</b> Hypixel prints "Sending to server mini5AN..." on
 * every warp. Server names get reused, so a name alone isn't enough: a
 * lobby counts as the same one only if its day clock also lines up (a lobby
 * day is 20 real minutes, so day-at-last-visit plus the time since then
 * must match the day now, give or take two days).</li>
 * <li><b>Too old.</b> Over 14 days on the lobby's day clock (day
 * {@link #OLD_DAY}+).</li>
 * </ul>
 * Visits are remembered for 30 days in the speedrun save.
 *
 * <p>The same lobby check brings waypoints back: when you leave a lobby
 * (warp out or disconnect) its waypoints are saved under that lobby, and
 * if you come back to it (same server, matching day clock) within a day
 * they are put back (Custom waypoints: "Keep waypoints when rejoining").
 */
public final class BadLobbyAlert {
	private BadLobbyAlert() {
	}

	/** "Over 14 days old" on the lobby's own day clock (the Day shown on the scoreboard). */
	public static final long OLD_DAY = 15L;
	private static final long DAY_MS = 20L * 60L * 1000L;
	private static final long FORGET_MS = 30L * 24L * 3600L * 1000L;
	/** Wait this long after the warp so the new world (and its clock) is loaded. */
	private static final long SETTLE_MS = 3_000L;
	/** How long the on-screen alert stays up. */
	private static final long SHOW_MS = 7_000L;
	private static final Pattern SENDING = Pattern.compile("^sending to server ([a-z0-9]+)\\.*");

	private static String server = null;
	private static long sentAt = 0L;
	private static boolean checked = true;
	private static long alertAt = 0L;
	private static String reason = "";
	/** The Hollows lobby we're confirmed to be in (server name), null elsewhere. */
	private static String lobbyServer = null;
	private static long lobbyDayAtCheck = -1L;
	/** You were already in the lobby you're in now (for the lobby day HUD). */
	private static boolean lobbyRevisit = false;
	private static final long WAYPOINTS_KEEP_MS = 24L * 3600L * 1000L;

	public static void onGameMessage(String raw) {
		if (raw == null) {
			return;
		}
		String low = HollowsDetector.stripFormatting(raw).toLowerCase(Locale.ROOT).trim();
		if (ChatLines.isPlayerChat(low)) {
			return;
		}
		Matcher m = SENDING.matcher(low);
		if (m.find()) {
			// Leaving: the old lobby's waypoints are still set right now.
			saveLobbyWaypoints();
			server = m.group(1);
			sentAt = System.currentTimeMillis();
			checked = false;
			alertAt = 0L;
		}
	}

	public static void tick(Minecraft client) {
		if (checked || server == null || client.level == null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - sentAt < SETTLE_MS) {
			return;
		}
		long day = LobbyDay.currentDay();
		if (day < 0) {
			return;
		}
		checked = true;
		if (!HollowsDetector.isInCrystalHollows()) {
			// Only Hollows lobbies matter (and get remembered).
			lobbyServer = null;
			lobbyRevisit = false;
			return;
		}
		Map<String, String> visits = NucleusMod.SPEEDRUN.lobbyVisits;
		boolean revisit = false;
		String prev = visits.get(server);
		if (prev != null) {
			try {
				String[] parts = prev.split("\\|");
				long prevDay = Long.parseLong(parts[0]);
				long prevAt = Long.parseLong(parts[1]);
				long expected = prevDay + (now - prevAt) / DAY_MS;
				revisit = Math.abs(expected - day) <= 2;
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}
		visits.put(server, day + "|" + now);
		for (Iterator<Map.Entry<String, String>> it = visits.entrySet().iterator(); it.hasNext();) {
			try {
				if (now - Long.parseLong(it.next().getValue().split("\\|")[1]) > FORGET_MS) {
					it.remove();
				}
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
				it.remove();
			}
		}
		NucleusMod.SPEEDRUN.save();
		lobbyServer = server;
		lobbyDayAtCheck = day;
		lobbyRevisit = revisit;
		restoreLobbyWaypoints(client, server, day, now);
		boolean old = day >= OLD_DAY;
		if (!NucleusMod.CONFIG.badLobbyAlertEnabled || (!revisit && !old)) {
			return;
		}
		reason = revisit && old ? "Already visited, and day " + day
			: revisit ? "You've already been in this lobby" : "Lobby is day " + day + " (over 2 weeks old)";
		alertAt = now;
		ModChat.chat(client, Component.literal("§b[NUT] §cBad lobby: §f" + reason
			+ " §8(" + server + ")"));
		try {
			if (client.player != null) {
				client.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), 1.0f, 0.6f);
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Disconnecting: keep this lobby's waypoints before they're cleared. */
	public static void onLeaveLobby() {
		saveLobbyWaypoints();
	}

	/** Saves (or forgets, when there are none) the waypoints of the lobby we're leaving. */
	private static void saveLobbyWaypoints() {
		String leaving = lobbyServer;
		lobbyServer = null;
		lobbyRevisit = false;
		if (leaving == null || !NucleusMod.CONFIG.keepWaypointsOnRejoin) {
			return;
		}
		try {
			Map<String, String> saved = NucleusMod.SPEEDRUN.lobbyWaypoints;
			long now = System.currentTimeMillis();
			saved.entrySet().removeIf(e -> {
				try {
					return now - Long.parseLong(e.getValue().split("\\|", 3)[1]) > WAYPOINTS_KEEP_MS;
				} catch (Exception ex) {
					return true;
				}
			});
			String text = Waypoints.saveText();
			if (text.isEmpty()) {
				saved.remove(leaving);
			} else {
				long day = LobbyDay.currentDay() >= 0 ? LobbyDay.currentDay() : lobbyDayAtCheck;
				saved.put(leaving, day + "|" + now + "|" + text);
			}
			NucleusMod.SPEEDRUN.save();
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Back in a lobby we saved waypoints for (same server, day clock lines up): put them back. */
	private static void restoreLobbyWaypoints(Minecraft client, String srv, long day, long now) {
		if (!NucleusMod.CONFIG.keepWaypointsOnRejoin) {
			return;
		}
		String entry = NucleusMod.SPEEDRUN.lobbyWaypoints.get(srv);
		if (entry == null) {
			return;
		}
		try {
			String[] parts = entry.split("\\|", 3);
			long savedDay = Long.parseLong(parts[0]);
			long savedAt = Long.parseLong(parts[1]);
			long expected = savedDay + (now - savedAt) / DAY_MS;
			if (now - savedAt > WAYPOINTS_KEEP_MS || Math.abs(expected - day) > 2) {
				// Same server name, different lobby: these waypoints point at nothing.
				NucleusMod.SPEEDRUN.lobbyWaypoints.remove(srv);
				NucleusMod.SPEEDRUN.save();
				return;
			}
			int n = Waypoints.restoreText(parts[2]);
			if (n > 0) {
				WorldChangeWatcher.onCapture();
				ModChat.chat(client, Component.literal("§b[NUT] §7Waypoints restored: §f" + n
					+ " §7from your last visit to this lobby."));
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** True while the on-screen BAD LOBBY alert should show. */
	public static boolean active() {
		return alertAt > 0L && System.currentTimeMillis() - alertAt < SHOW_MS;
	}

	/** True when the Hollows lobby you're in is one you were already in. */
	public static boolean visitedBefore() {
		return lobbyServer != null && lobbyRevisit;
	}

	public static String reason() {
		return reason;
	}
}
