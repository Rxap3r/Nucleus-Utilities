package com.nucleus.client.hollows;

import com.nucleus.NucleusLog;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;

import com.nucleus.NucleusMod;
import com.nucleus.client.ModChat;

/**
 * Detects whether the player is in the Crystal Hollows.
 *
 * Primary source is the tab list {@code Area:} line (e.g. "Area: Dwarven
 * Mines" / "Area: Crystal Hollows"), like SkyHanni reads it — authoritative
 * and immune to stat-line collisions. Sidebar keyword matching is only a
 * fallback for when the tab Info widget is off.
 *
 * Gotcha this guards against: Hypixel renders tab-list columns with
 * scoreboard teams too, so unfiltered team scans pick up tab junk like
 * "Fairy Souls: 15/15". Team scans are therefore restricted to teams that
 * back an actual sidebar score.
 */
public final class HollowsDetector {
	private static final int POLL_INTERVAL_TICKS = 20;
	private static final long WARN_COOLDOWN_MS = 300_000L;
	private static final long LEVEL_GRACE_MS = 20_000L;

	private static final String[] KEYWORDS = {
		"hollows", "crystal", "magma", "deposits", "precursor", "nucleus",
		"khazad", "fairy", "grotto", "jungle", "temple", "holdout",
		"lair", "divan", "sludge", "remnants"
	};

	private static boolean inHollows = false;
	private static boolean inMines = false;
	private static boolean inNucleus = false;
	private static boolean inKhazad = false;
	private static int ticksSinceLastCheck = 0;
	private static long lastWarnAt = 0L;
	private static ClientLevel warnLevel = null;
	private static long levelStartAt = 0L;

	private HollowsDetector() {
	}

	public static void reset() {
		inHollows = false;
		inMines = false;
		inNucleus = false;
		inKhazad = false;
		ticksSinceLastCheck = 0;
		lastWarnAt = 0L;
		warnLevel = null;
		levelStartAt = 0L;
	}

	public static boolean isInCrystalHollows() {
		return inHollows;
	}

	/**
	 * Live check (no poll cache): is the player's current sidebar location
	 * the Jungle Temple? Hypixel builds each sidebar line from a team
	 * (prefix + player + suffix), so "Jungle" and "Temple" can arrive in
	 * different fields — combine each team's parts before matching.
	 */
	public static boolean isInJungleTemple(Minecraft client) {
		if (client == null || client.level == null) {
			return false;
		}
		Scoreboard scoreboard = client.level.getScoreboard();
		if (scoreboard == null) {
			return false;
		}
		Objective sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (sidebar == null) {
			return false;
		}
		try {
			for (String line : combinedTeamLines(scoreboard)) {
				if (line.contains("jungle") && line.contains("temple")) {
					return true;
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		// Fallback: whole-sidebar blob (a location is a single line, so a
		// split match across lines is practically impossible otherwise).
		StringBuilder blob = new StringBuilder();
		for (String line : sidebarLines(client)) {
			blob.append(line).append('\n');
		}
		String all = blob.toString();
		return all.contains("jungle") && all.contains("temple");
	}

	public static void tick(Minecraft client) {
		ticksSinceLastCheck++;
		if (ticksSinceLastCheck < POLL_INTERVAL_TICKS) {
			return;
		}
		ticksSinceLastCheck = 0;

		// One scoreboard read per poll. Recombined team lines are included
		// because a location can straddle a prefix/suffix boundary ("Mines of
		// Divan" is 17 chars with its icon).
		List<String> lines = sidebarLines(client);
		if (client.level != null) {
			lines.addAll(combinedTeamLines(client.level.getScoreboard()));
		}
		Optional<String> area = tabArea(client);
		if (area.isPresent()) {
			inHollows = area.get().toLowerCase().contains("crystal hollows");
		} else {
			inHollows = anyLine(lines, KEYWORDS);
			maybeWarnNoArea(client);
		}
		// Location details share the 1Hz poll so HUDs (per-frame) and
		// trackers never scan the scoreboard themselves.
		inMines = anyLine(lines, "mines of divan");
		inNucleus = anyLine(lines, "crystal nucleus");
		inKhazad = anyLine(lines, "khazad");
	}

	private static boolean anyLine(List<String> lines, String... needles) {
		for (String line : lines) {
			for (String needle : needles) {
				if (line.contains(needle)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Hollows keyword test for one stripped, lowercased line (debug listing). */
	public static boolean matches(String strippedLower) {
		return strippedLower != null && anyLine(List.of(strippedLower), KEYWORDS);
	}

	/**
	 * Vanilla's tab order: Hypixel builds its widgets out of fake tab entries
	 * and relies on this sort ("!A-a", "!A-b", ...) to put each widget's
	 * lines under its header. The connection hands players back in no set
	 * order, so anything reading "the line below X" must sort first.
	 */
	private static final java.util.Comparator<net.minecraft.client.multiplayer.PlayerInfo> TAB_ORDER =
		java.util.Comparator.<net.minecraft.client.multiplayer.PlayerInfo>comparingInt(p -> -p.getTabListOrder())
			.thenComparingInt(p -> p.getGameMode() == net.minecraft.world.level.GameType.SPECTATOR ? 1 : 0)
			.thenComparing(p -> p.getTeam() != null ? p.getTeam().getName() : "")
			.thenComparing(p -> p.getProfile().name(), String::compareToIgnoreCase);

	/** The tab list's text lines (formatting stripped, blanks dropped), top to bottom as shown. */
	public static List<String> tabLines(Minecraft client) {
		List<String> out = new ArrayList<>();
		if (client == null) {
			return out;
		}
		try {
			var connection = client.getConnection();
			if (connection == null) {
				return out;
			}
			List<net.minecraft.client.multiplayer.PlayerInfo> infos = new ArrayList<>(connection.getListedOnlinePlayers());
			infos.removeIf(java.util.Objects::isNull);
			infos.sort(TAB_ORDER);
			for (var info : infos) {
				try {
					Component display = info.getTabListDisplayName();
					String s = display == null ? "" : stripFormatting(display.getString()).trim();
					if (!s.isEmpty()) {
						out.add(s);
					}
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return out;
	}

	/**
	 * Tab-list "Area:" value, e.g. "Dwarven Mines" / "Crystal Hollows".
	 * Empty when the tab Info widget is off or the list hasn't populated yet.
	 */
	public static Optional<String> tabArea(Minecraft client) {
		if (client == null) {
			return Optional.empty();
		}
		try {
			var connection = client.getConnection();
			if (connection == null) {
				return Optional.empty();
			}
			for (var info : connection.getOnlinePlayers()) {
				if (info == null) {
					continue;
				}
				Component display;
				try {
					display = info.getTabListDisplayName();
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
					continue;
				}
				if (display == null) {
					continue;
				}
				String s = stripFormatting(display.getString()).trim();
				int idx = s.toLowerCase().indexOf("area:");
				if (idx >= 0) {
					String value = s.substring(idx + 5).trim();
					if (!value.isEmpty()) {
						return Optional.of(value);
					}
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return Optional.empty();
	}

	private static void maybeWarnNoArea(Minecraft client) {
		if (client == null || client.gui == null) {
			return;
		}
		if (!NucleusMod.CONFIG.tabWarnEnabled) {
			return;
		}
		if (!NucleusMod.CONFIG.reap3rEnabled
			&& !NucleusMod.CONFIG.balTimerEnabled
			&& !NucleusMod.CONFIG.jackpotEnabled) {
			return;
		}
		long now = System.currentTimeMillis();
		if (client.level != warnLevel) {
			warnLevel = client.level;
			levelStartAt = now;
			return;
		}
		if (now - levelStartAt < LEVEL_GRACE_MS || now - lastWarnAt < WARN_COOLDOWN_MS) {
			return;
		}
		lastWarnAt = now;
		Component dismiss = Component.literal(" §c§l[Don't show again]").withStyle(style -> style
			.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/nut debug disableTabwarn"))
			.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(
				Component.literal("§7Hide this warning forever"))));
		ModChat.chat(client, Component.literal(
			"§b[NUT] §7Tab Area widget not found — run §e/tab §7and enable the Info widget.")
			.append(dismiss));
	}


	/** Owners holding a sidebar score; only their teams render sidebar lines. */
	private static Set<String> sidebarOwners(Scoreboard scoreboard) {
		Set<String> owners = new HashSet<>();
		if (scoreboard == null) {
			return owners;
		}
		try {
			Objective sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
			if (sidebar == null) {
				return owners;
			}
			for (var entry : scoreboard.listPlayerScores(sidebar)) {
				if (entry == null) {
					continue;
				}
				try {
					owners.add(entry.owner());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return owners;
	}

	private static boolean teamBacksSidebar(Set<String> owners, net.minecraft.world.scores.PlayerTeam team) {
		try {
			for (String p : team.getPlayers()) {
				if (owners.contains(p)) {
					return true;
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return false;
	}

	/** One recombined (prefix + players + suffix) line per team, cleaned. */
	public static List<String> combinedTeamLines(Scoreboard scoreboard) {
		List<String> out = new ArrayList<>();
		if (scoreboard == null) {
			return out;
		}
		Set<String> owners = sidebarOwners(scoreboard);
		try {
			for (var team : scoreboard.getPlayerTeams()) {
				if (team == null || !teamBacksSidebar(owners, team)) {
					continue;
				}
				// No separators: Hypixel/ViaVersion splits long lines across
				// these fields mid-word ("...Jung" + "le..."), and any inserted
				// space would corrupt reconstruction ("Jung le").
				StringBuilder combined = new StringBuilder();
				try {
					combined.append(team.getPlayerPrefix().getString());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				try {
					for (String p : team.getPlayers()) {
						combined.append(p);
					}
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				try {
					combined.append(team.getPlayerSuffix().getString());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				addClean(out, combined.toString());
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return out;
	}

	/** True when the sidebar location is the Mines of Divan (1Hz cached). */
	public static boolean inMinesOfDivan(Minecraft client) {
		return inMines;
	}

	/** True when the sidebar location is the Crystal Nucleus (1Hz cached). */
	public static boolean inCrystalNucleus(Minecraft client) {
		return inNucleus;
	}

	/** True when the sidebar location is Khazad-dum (1Hz cached). */
	public static boolean inKhazadDum(Minecraft client) {
		return inKhazad;
	}



	/** Stripped sidebar lines (lowercase, formatting removed) for detection + debug. */
	public static List<String> sidebarLines(Minecraft client) {
		List<String> out = new ArrayList<>();
		if (client == null || client.level == null) {
			return out;
		}
		ClientLevel level = client.level;
		Scoreboard scoreboard = level.getScoreboard();
		if (scoreboard == null) {
			return out;
		}
		Objective sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (sidebar == null) {
			return out;
		}
		try {
			for (var entry : scoreboard.listPlayerScores(sidebar)) {
				if (entry == null) {
					continue;
				}
				addClean(out, entry.owner());
				try {
					addClean(out, entry.display().getString());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				try {
					addClean(out, entry.ownerName().getString());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		try {
			Set<String> owners = sidebarOwners(scoreboard);
			for (var team : scoreboard.getPlayerTeams()) {
				if (team == null || !teamBacksSidebar(owners, team)) {
					continue;
				}
				try {
					addClean(out, team.getPlayerPrefix().getString());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				try {
					addClean(out, team.getPlayerSuffix().getString());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
				try {
					addClean(out, team.getDisplayName().getString());
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return out;
	}

	private static void addClean(List<String> out, String s) {
		if (s == null || s.isEmpty()) {
			return;
		}
		String clean = stripFormatting(s).toLowerCase().trim();
		if (!clean.isEmpty()) {
			out.add(clean);
		}
	}

	public static String stripFormatting(String s) {
		StringBuilder out = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '§' && i + 1 < s.length()) {
				i++;
				continue;
			}
			out.append(c);
		}
		return out.toString();
	}
}
