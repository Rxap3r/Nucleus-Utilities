package com.nucleus.client.hollows;

import com.nucleus.NucleusLog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;

import com.nucleus.NucleusMod;
import com.nucleus.client.ChatLines;
import com.nucleus.client.ModChat;

/**
 * Wrong-pet alert: warns while standing in the Crystal Nucleus or the
 * Mines of Divan with anything but the Mole equipped. No crystal count is
 * needed: the Mines are where you farm tools, usually before you have all 5.
 *
 * <p>Current-pet tracking works like SkyHanni's PetAPI: chat is the source
 * of truth, the tab widget is the fallback.
 * <ul>
 * <li>"You summoned your X!" / "Autopet equipped your [Lvl N] X!" set the
 * pet instantly and stay in force with no expiry;</li>
 * <li>the Pet tab widget lags behind a swap by seconds, so it only
 * overrides a chat verdict once it has shown a value that it <em>started</em>
 * showing well after that chat line. A stale reading that was already
 * there before you swapped can never bring the old pet back;</li>
 * <li>pet state is not thrown away when you walk between the Nucleus and
 * the Mines or teleport inside the lobby (your pet doesn't change); only a
 * lobby/profile change resets it;</li>
 * <li>a short grace after entering the zone gives you time to swap.</li>
 * </ul>
 */
public final class PetAlert {
	private PetAlert() {
	}

	private static boolean warnedWidget = false;
	/** Reads in a row (one a second) without a Pet widget while surely in the Crystal Hollows. */
	private static int widgetMisses = 0;
	/** Misses before saying so: the tab list needs a moment to load after a warp. */
	private static final int WIDGET_MISSES_TO_WARN = 5;
	private static long lastAlertChatAt = 0L;
	private static int tickCounter = 0;
	private static boolean widgetFound = false;
	/** Where the player counts as being: 0 = elsewhere, 1 = nucleus, 2 = mines. */
	private static int lastZone = 0;
	/** When the current zone was entered (for the swap grace). */
	private static long zoneEnteredAt = 0L;
	/** Time to swap after walking in before the alert may fire. */
	private static final long ENTRY_GRACE_MS = 3_000L;

	/** Tab streak: the value the widget shows, how many reads in a row, since when. */
	private static final int STABLE_READS = 2;
	private static String tabPet = null;
	private static int tabCount = 0;
	private static long tabSinceAt = 0L;
	/**
	 * A tab value only beats a chat verdict if it first appeared this long
	 * after the chat line (the widget refresh lag).
	 */
	private static final long TAB_LAG_MS = 3_000L;

	/** Last chat verdict (no expiry). "" = despawned, null = unknown. */
	private static String chatPet = null;
	private static long chatPetAt = 0L;

	private static final java.util.regex.Pattern AUTOPET_EQUIP =
		java.util.regex.Pattern.compile("^autopet equipped your \\[lvl (\\d+)\\] (.+?)!(\\s*view rule)?$",
			java.util.regex.Pattern.CASE_INSENSITIVE);
	private static final java.util.regex.Pattern SUMMONED =
		java.util.regex.Pattern.compile("^you summoned your (.+?)!?$",
			java.util.regex.Pattern.CASE_INSENSITIVE);
	private static final java.util.regex.Pattern DESPAWNED =
		java.util.regex.Pattern.compile("^you despawned your (.+?)!?$",
			java.util.regex.Pattern.CASE_INSENSITIVE);
	private static final java.util.regex.Pattern LVL_A =
		java.util.regex.Pattern.compile("\\[?lvl\\.?\\s*\\d+\\]?\\s*(.+)",
			java.util.regex.Pattern.CASE_INSENSITIVE);
	private static final java.util.regex.Pattern LVL_B =
		java.util.regex.Pattern.compile("(.+?)\\s*\\[lvl[^\\]]*\\]",
			java.util.regex.Pattern.CASE_INSENSITIVE);

	public static void resetLobby() {
		warnedWidget = false;
		widgetMisses = 0;
		lastAlertChatAt = 0L;
		widgetFound = false;
		lastZone = 0;
		zoneEnteredAt = 0L;
		tabPet = null;
		tabCount = 0;
		tabSinceAt = 0L;
		chatPet = null;
		chatPetAt = 0L;
	}

	public static boolean widgetFound() {
		return widgetFound;
	}

	/** The pet we believe is out right now (chat or tab), or null if unknown. */
	public static String currentPet() {
		String p = resolvedPet();
		return p == null || p.isEmpty() ? null : p;
	}

	/** Chat autopet/summon/despawn lines: instant, authoritative pet verdicts. */
	public static void onGameMessage(String raw) {
		if (raw == null) {
			return;
		}
		// Chat-stacking mods append " (2)", " (3)"... to repeated lines.
		String norm = HollowsDetector.stripFormatting(raw).toLowerCase(Locale.ROOT).trim()
			.replaceAll("\\s*\\(\\d+\\)$", "");
		if (ChatLines.isPlayerChat(norm)) {
			return;
		}
		try {
			java.util.regex.Matcher m = AUTOPET_EQUIP.matcher(norm);
			if (m.matches()) {
				setChatPet(cleanName(m.group(2)));
				return;
			}
			m = SUMMONED.matcher(norm);
			if (m.matches()) {
				setChatPet(cleanName(m.group(1)));
				return;
			}
			if (DESPAWNED.matcher(norm).matches()) {
				// No pet out at all: that's wrong in the Nucleus too.
				chatPet = "";
				chatPetAt = System.currentTimeMillis();
				return;
			}
			if (norm.contains("switching to profile")) {
				resetLobby();
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	private static String cleanName(String s) {
		if (s == null) {
			return null;
		}
		// Drop a leading "[Lvl 100]" if a variant line carries it.
		String t = s.replaceAll("(?i)\\[lvl[^\\]]*\\]", "").replaceAll("[\\[\\]]", "").trim();
		return t.isEmpty() ? null : t;
	}

	private static void setChatPet(String name) {
		if (name == null || name.isEmpty()) {
			return;
		}
		chatPet = name;
		chatPetAt = System.currentTimeMillis();
	}

	/**
	 * Chat verdict unless the tab has since settled on a value that only
	 * started showing well after it; otherwise the settled tab value.
	 */
	private static String resolvedPet() {
		boolean tabSettled = tabPet != null && tabCount >= STABLE_READS;
		if (chatPet != null) {
			boolean tabNewer = tabSettled && tabSinceAt > chatPetAt + TAB_LAG_MS;
			if (!tabNewer) {
				return chatPet;
			}
		}
		return tabSettled ? tabPet : null;
	}

	/** 0 = elsewhere, 1 = Crystal Nucleus, 2 = Mines of Divan. */
	private static int currentZone() {
		try {
			Minecraft client = Minecraft.getInstance();
			if (client == null) {
				return 0;
			}
			if (HollowsDetector.inCrystalNucleus(client)) {
				return 1;
			}
			if (HollowsDetector.inMinesOfDivan(client)) {
				return 2;
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return 0;
	}

	/** True when the on-screen wrong-pet warning should show: Mole expected, anything else equipped. */
	public static boolean alertActive() {
		if (!NucleusMod.CONFIG.petAlertEnabled || currentZone() == 0) {
			return false;
		}
		if (System.currentTimeMillis() - zoneEnteredAt < ENTRY_GRACE_MS) {
			return false;
		}
		String pet = resolvedPet();
		if (pet == null) {
			// Unknown: never cry wolf.
			return false;
		}
		return !pet.toLowerCase(Locale.ROOT).contains("mole");
	}

	public static void tick(Minecraft client) {
		tickCounter++;
		if (!NucleusMod.CONFIG.petAlertEnabled || client == null || client.player == null) {
			return;
		}
		// Zone entry is checked every tick so the grace starts on time.
		int zone = currentZone();
		if (zone != lastZone) {
			// Walking out of a zone and straight back in (or nucleus<->mines)
			// doesn't restart the grace: only coming from elsewhere does.
			if (lastZone == 0 && zone != 0) {
				zoneEnteredAt = System.currentTimeMillis();
			}
			lastZone = zone;
		}
		if (tickCounter % 20 != 0) {
			return;
		}
		if (!HollowsDetector.isInCrystalHollows()) {
			widgetMisses = 0;
			return;
		}
		parseWidget(client);
		if (!widgetFound && chatPet == null) {
			// Only when surely in the Hollows: until the tab list has loaded,
			// isInCrystalHollows guesses from sidebar words other islands share.
			widgetMisses = countWidgetMiss(widgetMisses, zone != 0 || HollowsDetector.tabArea(client)
				.map(a -> a.toLowerCase(Locale.ROOT).contains("crystal hollows")).orElse(false));
			if (!warnedWidget && widgetMisses >= WIDGET_MISSES_TO_WARN) {
				warnedWidget = true;
				ModChat.chat(client, net.minecraft.network.chat.Component.literal(
					"§b[NUT] §ePet alert is on but no Pet tab widget found — run §f/tab §eand enable the Pet widget."));
			}
			return;
		}
		widgetMisses = 0;
		if (alertActive()) {
			long now = System.currentTimeMillis();
			if (now - lastAlertChatAt > 60_000L) {
				lastAlertChatAt = now;
				String pet = currentPet();
				ModChat.chat(client, net.minecraft.network.chat.Component.literal(
					"§b[NUT] §cWrong pet equipped (§f" + (pet == null ? "none" : pet)
						+ "§c)! Equip your §aMole §cpet for powder."));
			}
		}
	}

	/** Misses in a row after one more read without the widget; outside the Hollows it starts over. */
	static int countWidgetMiss(int misses, boolean surelyInHollows) {
		return surelyInHollows ? misses + 1 : 0;
	}

	private static void parseWidget(Minecraft client) {
		if (client.getConnection() == null) {
			widgetFound = false;
			return;
		}
		WidgetRead read = readWidget(HollowsDetector.tabLines(client));
		widgetFound = read.found();
		String found = read.pet();
		long now = System.currentTimeMillis();
		if (found != null && found.equals(tabPet)) {
			tabCount++;
		} else if (found != null) {
			tabPet = found;
			tabCount = 1;
			tabSinceAt = now;
		}
		// found == null: a blank read (widget mid-refresh) keeps the streak.
	}

	/** What the Pet widget shows: whether it's there at all, and the pet name (null = can't tell). */
	public record WidgetRead(boolean found, String pet) {
	}

	/**
	 * Finds the Pet widget in the tab lines (in on-screen order, see
	 * {@link HollowsDetector#tabLines}) and reads the pet under its header.
	 */
	public static WidgetRead readWidget(List<String> tab) {
		int header = -1;
		String inline = null;
		for (int i = 0; i < tab.size(); i++) {
			String t = tab.get(i).trim();
			String lower = t.toLowerCase(Locale.ROOT);
			// Widget header is "Pet:" (older layouts: "Pet"); some layouts put
			// the pet on the same line ("Pet: [Lvl 100] Mole").
			if (lower.equals("pet") || lower.equals("pet:")) {
				header = i;
				break;
			}
			if (lower.startsWith("pet:") && !lower.contains("xp") && !lower.contains("sitter")) {
				header = i;
				inline = t.substring(4).trim();
				break;
			}
		}
		if (inline != null && !inline.isEmpty()) {
			String p = parseLvlPet(inline);
			if (p != null) {
				return new WidgetRead(true, p);
			}
			// "Pet: None" (or anything else odd): don't guess from the lines below.
			return new WidgetRead(true, inline.toLowerCase(Locale.ROOT).contains("none") ? null : inline);
		}
		if (header >= 0) {
			List<String> following = new ArrayList<>();
			for (int i = header + 1; i < tab.size() && following.size() < 4; i++) {
				String line = tab.get(i).trim();
				if (line.isEmpty()) {
					continue;
				}
				if (isWidgetTitle(line)) {
					// Next widget or column: the pet widget ended.
					break;
				}
				following.add(line);
			}
			return new WidgetRead(true, pickPetName(following));
		}
		// Fallback: a levelled-pet line anywhere in tab, whatever the
		// header looks like.
		for (String line : tab) {
			String p = parseLvlPet(line);
			if (p != null) {
				return new WidgetRead(true, p);
			}
		}
		return new WidgetRead(false, null);
	}

	/** Tab column titles ("Info", "Players (24)") and widget headers ("Commissions:"). */
	private static boolean isWidgetTitle(String line) {
		String lower = line.toLowerCase(Locale.ROOT).trim();
		if (TAB_TITLES.contains(lower) || lower.startsWith("players (")) {
			return true;
		}
		// "Commissions:", "Skills: Mining 60": a header, but not "Pet XP: ..."
		// or a "+1,234 XP" line.
		return lower.matches("[a-z][a-z ]*:.*") && !lower.contains("xp");
	}

	private static final java.util.Set<String> TAB_TITLES = java.util.Set.of(
		"info", "account info", "players", "server info", "stats", "skills", "profile", "area", "dungeons");

	/** "[Lvl 100] Ghoul" / "Lvl 100 Ghoul" / "Ghoul [Lvl 100]" -> "Ghoul". */
	private static String parseLvlPet(String line) {
		if (line == null) {
			return null;
		}
		java.util.regex.Matcher m = LVL_A.matcher(line.trim());
		if (m.matches()) {
			String rest = m.group(1).replaceAll("[\\[\\]]", "").trim();
			return rest.isEmpty() ? null : rest;
		}
		m = LVL_B.matcher(line.trim());
		if (m.matches()) {
			String rest = m.group(1).trim();
			return rest.isEmpty() ? null : rest;
		}
		return null;
	}

	private static final java.util.Set<String> PET_NONAME = java.util.Set.of(
		"common", "uncommon", "rare", "epic", "legendary", "mythic",
		"special", "very", "pet", "level", "lvl");

	/** Level line first, else the first plain non-stat line. */
	private static String pickPetName(List<String> lines) {
		for (String line : lines) {
			String p = parseLvlPet(line);
			if (p != null) {
				return p;
			}
		}
		// Plain names only from the line right under the header: that's where
		// the widget puts the pet. Anything further down is XP or item info.
		for (String line : lines.subList(0, Math.min(1, lines.size()))) {
			String lower = line.toLowerCase(Locale.ROOT);
			if (isWidgetTitle(line) || lower.contains("xp") || lower.contains("slot") || lower.contains("sitter")
				|| lower.contains("empty") || lower.contains("locked") || lower.contains(":")
				|| lower.matches(".*\\d.*")) {
				continue;
			}
			String t = line.trim();
			if (!t.isEmpty() && !PET_NONAME.contains(lower)) {
				return t;
			}
		}
		return null;
	}
}
