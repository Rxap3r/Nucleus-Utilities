package com.nucleus.client.runs;

import com.nucleus.NucleusLog;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import com.nucleus.client.ChatLines;
import com.nucleus.client.ModChat;
import com.nucleus.client.achievements.AchievementText;
import com.nucleus.client.achievements.Achievements;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.hollows.PetAlert;

/**
 * Crystal Hollows crystal-run speedrun timer.
 *
 * <p>Start: the first crystal pickup (see {@link RunStart#pickup}). The
 * warp spot doesn't start it: players plan the route there first, and the
 * old "walk out of the warp area" start was missed whenever the Crystal
 * Hollows check lagged behind the warp. That pickup is the start, not a
 * split; quest steps done before it (Yolkar, a Keeper tool) are left out of
 * the run. {@code /nut start} or the hotkey starts the timer by hand.
 *
 * <p>Route: splits in user order, then the locked "place all crystals"
 * split. The run ENDS on the 5th crystal placement even if other splits are
 * still open. The timer then waits for the next run's first crystal, so
 * runs can go back to back without leaving.
 *
 * <p>AFK: 60s of no input deducts 60s once and pauses the timer until the
 * player moves again.
 *
 * <p>Detection methods (see Hypixel wiki research):
 * <ul>
 * <li>Yolkar egg: his NPC success dialogue ("Well done," / "covering you in
 * my foul stench") — NPC-gated so chat copycats can't fire it.</li>
 * <li>Jungle Key: the Door Guardian's "A Jungle Key! I will open the door
 * for you."</li>
 * <li>First tool: a Keeper's return line ("you have returned the
 * scavenged", per the Keepers of Divan wiki dialogue).</li>
 * <li>Amber/Sapphire/Jade/Amethyst: first non-NPC, non-player chat mention
 * of "&lt;name&gt; crystal" while it is the current split. Crystals have no
 * item form, so there is no pickup event; NPC lines are excluded so
 * Yolkar's "stealing her Amber Crystal" can't false-fire, and player chat
 * is excluded so copycats can't fire splits.</li>
	 * <li>Topaz: first non-NPC, non-player chat mention of "topaz crystal"
	 * like the others — picked up next to Bal after the kill. There is no
	 * Bal-kill split: Bal drops a Topaz gemstone, not the crystal.</li>
 * <li>Place: counts "You placed the X Crystal!" lines plus the CRYSTAL
 * PLACED (x/5) title counter; the 5th one ends the run.</li>
 * </ul>
 *
 * <p>Automatic splits (Run timer settings, on by default): any open split can
 * fire, in whatever order you actually do them; the run's split list
 * follows that order, and the saved order is rewritten to it at the end of
 * the run, so the next run expects the same route. Off: only the current
 * split can fire, in the fixed order.
 *
 * <p>Caveat: if Hypixel grants a crystal with no chat line at all, that
 * split stalls — use "Skip split" in the Run timer settings.
 */
public final class SpeedrunManager {
	public enum State {
		IDLE, RUNNING, FINISHED
	}

	// Where /warp nucleus drops you, corners inclusive: (524,106,555) to (502,115,544).
	// The timer no longer starts here (see the class comment); Hide Bundle uses it.
	private static final int BOX_MIN_X = 502;
	private static final int BOX_MAX_X = 524;
	private static final int BOX_MIN_Y = 106;
	private static final int BOX_MAX_Y = 115;
	private static final int BOX_MIN_Z = 544;
	private static final int BOX_MAX_Z = 555;

	/** The area around the warp spot and the nucleus (what Hide Bundle blacks out). */
	public static net.minecraft.world.phys.AABB startBox() {
		return new net.minecraft.world.phys.AABB(
			BOX_MIN_X, BOX_MIN_Y, BOX_MIN_Z, BOX_MAX_X + 1, BOX_MAX_Y + 1, BOX_MAX_Z + 1);
	}

	private static State state = State.IDLE;
	private static long runStartMs = 0L;
	private static List<String> runOrder = new ArrayList<>();
	private static final List<Long> splitTimes = new ArrayList<>();
	private static final List<Long> segmentTimes = new ArrayList<>();
	private static int splitIdx = 0;
	/** The best run's split times when this run started (what the splits HUD compares against). */
	private static java.util.Map<String, Long> compareSplits = new java.util.HashMap<>();
	/** Splits really completed this run (not skipped / closed by the 5th placement), in order. */
	private static final List<String> doneOrder = new ArrayList<>();
	private static long finishedTotalMs = -1;
	/** Why the last finished run was saved as incomplete (null = it counted). */
	private static String finishedIncomplete = null;
	/** How this run was started: 1 = first crystal, 2 = by hand (see RunRecord.startRule). */
	private static int startRule = 1;
	/**
	 * Set when the start came from a pickup line that didn't say which
	 * crystal: the next line naming one (within a few seconds) is that same
	 * pickup, not a split.
	 */
	private static long unnamedStartUntil = 0L;
	/** A pickup line without a name just came: until then, the next line naming a crystal says which. */
	private static long nameExpectedUntil = 0L;
	/** The crystal whose pickup started this run (saved with it, shown at 0:00). */
	private static String startCrystal = null;
	/** Tool farming time put on this run's timer: one set's time (0 = none). */
	private static long farmedMs = 0L;
	/** Tools farmed on the timer since the last split, and in the Jade split. */
	private static long legFarmMs = 0L;
	private static long jadeFarmMs = 0L;
	/** {@link #firstMs} is from your own runs, not the starting value. */
	private static boolean firstMeasured = false;
	/** It was added at the Jade pickup during the run, not at the start. */
	private static boolean farmedAtJade = false;
	/** The first crystal's usual time, on the timer since the start (0 = none). */
	private static long firstMs = 0L;
	/** This run had its Jade pickup, or had Jade from the start: no farming time comes any more. */
	private static boolean jadeDone = false;
	/**
	 * When you left the Crystal Hollows during a run (0 = you're there).
	 * The run waits {@link #AWAY_MS} for you to come back before it ends.
	 */
	private static long awaySince = 0L;
	/** True when the clock is stopped while away (leave rule 2). */
	private static boolean awayPaused = false;
	public static final long AWAY_MS = 60_000L;
	private static int tickCounter = 0;
	/** Crystal placements seen this run (5 ends it). */
	private static int placeCount = 0;
	/**
	 * Distinct crystals placed this run. Each of the five can only be
	 * placed once, so a repeat line for an already-counted crystal is a
	 * duplicate server echo, never a second placement.
	 */
	private static final java.util.Set<String> placedCrystals = new java.util.HashSet<>();
	/** Finished runs in the current lobby (auto safe mode counts these). */
	private static int lobbyRuns = 0;
	/** Finished run totals in the current lobby, oldest first (lobby summary). */
	private static final List<Long> lobbyTotals = new ArrayList<>();
	/** Bundle loot lines seen during the current run (display strings). */
	private static final List<String> runLoot = new ArrayList<>();
	/** The just-finished record still accepting late gap bundles (<=60s). */
	private static SpeedrunStore.RunRecord lastFinished = null;
	private static long lastFinishedAt = 0L;
	/** When the last bundle loot line arrived (pickup lines near it are ignored). */
	private static long lastLootAt = 0L;
	private static final long GAP_LOOT_MS = 60_000L;
	private static final int MAX_LOOT_LINES = 40;
	/**
	 * New bundle block started: drop whatever the previous block collected
	 * so a run record only ever shows the MOST RECENT bundle (one block's
	 * lines, not several bundles piled up).
	 */
	public static void noteBundleBlockStart() {
		lastLootAt = System.currentTimeMillis();
		try {
			if (state == State.RUNNING) {
				runLoot.clear();
			} else if (state == State.FINISHED && lastFinished != null
				&& System.currentTimeMillis() - lastFinishedAt < GAP_LOOT_MS) {
				lastFinished.loot.clear();
				lastFinished.lootValue = 0L;
				NucleusMod.SPEEDRUN.markRunsDirty();
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}
	/** Bundle block closed: if it belongs to the run that just finished, say what it made. */
	public static void noteBundleClosed() {
		try {
			if (state == State.FINISHED && lastFinished != null && !lastFinished.loot.isEmpty()
				&& System.currentTimeMillis() - lastFinishedAt < GAP_LOOT_MS) {
				Long p = RunProfit.profit(lastFinished);
				if (p != null) {
					long[] st = RunProfit.profitStats(NucleusMod.SPEEDRUN.runHistory);
					ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §7Run profit: "
						+ (p < 0 ? "§c" : "§a") + RunProfit.coins(p, true)
						+ " §8| §7avg/run " + (st[0] < 0 ? "§c" : "§a") + RunProfit.coins(st[0], true)));
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/**
	 * Bundle loot line for the run history. Live lines go to the running
	 * run's buffer; lines arriving in the minute after a finish (the run's
	 * own bundle opens right after the 5th placement) append to that record.
	 */
	public static void noteBundleLoot(String entry) {
		if (entry == null || entry.isEmpty()) {
			return;
		}
		lastLootAt = System.currentTimeMillis();
		try {
			if (state == State.RUNNING) {
				if (runLoot.size() < MAX_LOOT_LINES) {
					runLoot.add(entry);
				}
			} else if (state == State.FINISHED && lastFinished != null
				&& System.currentTimeMillis() - lastFinishedAt < GAP_LOOT_MS
				&& lastFinished.loot.size() < MAX_LOOT_LINES) {
				lastFinished.loot.add(entry);
				lastFinished.lootValue = DropPrices.bundleValue(lastFinished.loot);
				NucleusMod.SPEEDRUN.markRunsDirty();
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}
	/** 60s quiet -> -60s once + pause until input. */
	private static final AfkWatch AFK = new AfkWatch(60_000L, 60_000L);

	private SpeedrunManager() {
	}

	public static State state() {
		return state;
	}

	public static long liveMs() {
		if (state != State.RUNNING) {
			return -1;
		}
		return elapsedMs();
	}

	/** Elapsed run time with AFK deductions + paused slices removed. */
	private static long elapsedMs() {
		long now = awaySince > 0L && awayPaused ? awaySince : System.currentTimeMillis();
		return Math.max(0L, now - runStartMs - AFK.hiddenMs(now));
	}

	/**
	 * Seconds left before a run ends because you're out of the Crystal
	 * Hollows, or -1 when you're not away.
	 */
	public static int awaySecondsLeft() {
		if (state != State.RUNNING || awaySince <= 0L) {
			return -1;
		}
		return (int) Math.max(0L, (AWAY_MS - (System.currentTimeMillis() - awaySince) + 999L) / 1000L);
	}

	/** True while the clock is stopped because you're out of the Hollows. */
	public static boolean awayClockPaused() {
		return awaySecondsLeft() >= 0 && awayPaused;
	}

	/** True while the run clock is frozen by AFK. */
	public static boolean afkPaused() {
		return state == State.RUNNING && AFK.isPaused();
	}

	public static long finishedTotalMs() {
		return finishedTotalMs;
	}

	/** Why the last finished run didn't count, or null when it did. */
	public static String finishedIncomplete() {
		return finishedIncomplete;
	}

	public static List<String> runOrder() {
		return new ArrayList<>(runOrder);
	}

	public static int splitIdx() {
		return splitIdx;
	}

	/** Cumulative times of the splits done so far this run (same order as {@link #runOrder()}). */
	public static List<Long> splitTimes() {
		return new ArrayList<>(splitTimes);
	}

	/** Best-run split times as they were when this run started. */
	public static java.util.Map<String, Long> compareSplits() {
		return new java.util.HashMap<>(compareSplits);
	}

	public static String currentHead() {
		if (state != State.RUNNING || splitIdx >= runOrder.size()) {
			return null;
		}
		return runOrder.get(splitIdx);
	}

	/**
	 * Lobby change, warp out or disconnect. What happens to a running run
	 * depends on the "Leaving the Hollows" setting: it ends right away, or
	 * it waits a minute for you to come back (see {@link #tickAway}).
	 */
	public static void onLeave() {
		printLobbySummaryIfNeeded();
		lobbyRuns = 0;
		lobbyTotals.clear();
		PetAlert.resetLobby();
		int rule = NucleusMod.CONFIG.runLeaveRule;
		if (state == State.RUNNING && rule != 0 && NucleusMod.CONFIG.speedrunEnabled) {
			if (awaySince <= 0L) {
				awaySince = System.currentTimeMillis();
				awayPaused = rule == 2;
				NucleusMod.LOGGER.info("Speedrun: left the Hollows, waiting {}s ({})", AWAY_MS / 1000, awayPaused ? "paused" : "counting");
				ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §eLeft the Crystal Hollows: §7the run ends in "
					+ (AWAY_MS / 1000) + "s unless you come back. §8(" + (awayPaused ? "Timer paused" : "Timer keeps counting") + ")"));
			}
			return;
		}
		clearRun();
	}

	/** Forgets the current run without saving it. */
	private static void clearRun() {
		runLoot.clear();
		lastFinished = null;
		state = State.IDLE;
		runOrder = new ArrayList<>();
		splitTimes.clear();
		segmentTimes.clear();
		doneOrder.clear();
		splitIdx = 0;
		finishedTotalMs = -1;
		finishedIncomplete = null;
		placeCount = 0;
		placedCrystals.clear();
		awaySince = 0L;
		awayPaused = false;
		AFK.reset();
	}

	/** Run timer switched off in the settings: drop the run right away. */
	public static void stopTimer() {
		clearRun();
	}

	/**
	 * While away from the Hollows: back in time and the run goes on (a
	 * paused clock skips the time away), otherwise the run ends unsaved.
	 */
	private static void tickAway(Minecraft client) {
		if (awaySince <= 0L) {
			return;
		}
		if (state != State.RUNNING) {
			awaySince = 0L;
			return;
		}
		long now = System.currentTimeMillis();
		if (client.player != null && HollowsDetector.isInCrystalHollows()) {
			long away = now - awaySince;
			if (awayPaused) {
				runStartMs += away;
			}
			awaySince = 0L;
			awayPaused = false;
			NucleusMod.LOGGER.info("Speedrun: back in the Hollows after {}", SpeedrunStore.fmt(away));
			ModChat.chat(client, Component.literal("§b[NUT] §aBack in the Crystal Hollows: §7the run goes on."));
			return;
		}
		if (now - awaySince >= AWAY_MS) {
			NucleusMod.LOGGER.info("Speedrun: away too long, run dropped");
			clearRun();
			ModChat.chat(client, Component.literal("§b[NUT] §cRun ended: §7you were out of the Crystal Hollows for over "
				+ (AWAY_MS / 1000) + "s. §8It wasn't saved. The timer starts again at your next crystal."));
		}
	}

	/** Lobby summary: average, fastest and runs/hour for 2+ finished runs. */
	private static void printLobbySummaryIfNeeded() {
		if (lobbyTotals.size() < 2 || !NucleusMod.CONFIG.lobbySummary) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		ModChat.chat(client, Component.literal(
			"§b[NUT] §6§lLobby summary §7(§e" + lobbyTotals.size() + " §7runs)"));
		ModChat.chat(client, Component.literal("§7" + lobbyStatsLine()));
	}

	private static String lobbyStatsLine() {
		long sum = 0;
		long min = lobbyTotals.get(0);
		for (long t : lobbyTotals) {
			sum += t;
			min = Math.min(min, t);
		}
		long avg = sum / lobbyTotals.size();
		double perHour = avg > 0 ? 3_600_000.0 / avg : 0.0;
		return "Avg: §e" + SpeedrunStore.fmt(avg)
			+ " §7| Fastest: §e" + SpeedrunStore.fmt(min)
			+ " §7| §e" + String.format("%.1f", perHour) + "§7/h"
			+ " §7| Runs: §e" + lobbyTotals.size();
	}

	/** /nut lobby: current lobby totals without leaving. */
	public static void printLobbyStats() {
		Minecraft client = Minecraft.getInstance();
		if (lobbyTotals.isEmpty()) {
			ModChat.chat(client, Component.literal("§b[NUT] §7No runs this lobby yet."));
			return;
		}
		ModChat.chat(client, Component.literal(
			"§b[NUT] §6§lLobby stats §7(§e" + lobbyTotals.size() + " §7run"
				+ (lobbyTotals.size() == 1 ? "" : "s") + ")"));
		ModChat.chat(client, Component.literal("§7" + lobbyStatsLine()));
	}

	public static void resetRun() {
		Minecraft client = Minecraft.getInstance();
		clearRun();
		ModChat.chat(client, Component.literal("§b[NUT] §7Speedrun reset. §8The timer starts at your next first crystal."));
	}

	/**
	 * Pixel width the labels of /nut stats are padded to, so values line up.
	 * printHistory widens it to fit the longest label (split names can be long).
	 */
	private static int statsLabelPx = 100;
	/** Gap between the longest label and its value. 12 px or more can always be padded exactly. */
	private static final int STATS_GAP_PX = 12;

	/** "  Label      value": the label padded to {@link #statsLabelPx}. */
	static Component statRow(String label, Component value) {
		return padTo(Component.literal("  \u00a77" + label)).append(value);
	}

	/**
	 * The label followed by spaces that end exactly at {@link #statsLabelPx}.
	 * A plain space is 4 px and a bold one 5 px, so mixing them hits any
	 * width from 12 px up; plain spaces alone could land 3 px off.
	 */
	private static net.minecraft.network.chat.MutableComponent padTo(Component label) {
		Minecraft client = Minecraft.getInstance();
		net.minecraft.network.chat.MutableComponent out = Component.empty().append(label);
		if (client == null || client.font == null) {
			return out.append(Component.literal("  "));
		}
		int s = Math.max(1, client.font.width(" "));
		int sb = Math.max(1, client.font.width(Component.literal(" ").withStyle(net.minecraft.ChatFormatting.BOLD)));
		int need = Math.max(s, statsLabelPx - client.font.width(label));
		int plain = need / s;
		int bold = 0;
		// Swap plain spaces for bold ones until the width is exact (or as close as it gets).
		for (int b = 0; b <= s && b * sb <= need; b++) {
			int rest = need - b * sb;
			if (rest % s == 0) {
				plain = rest / s;
				bold = b;
				break;
			}
		}
		if (plain > 0) {
			out.append(Component.literal(" ".repeat(plain)));
		}
		if (bold > 0) {
			out.append(Component.literal(" ".repeat(bold)).withStyle(net.minecraft.ChatFormatting.BOLD));
		}
		return out;
	}

	/** Widest label of the stats (fixed labels and every split name) plus the gap. */
	private static int statsLabelWidth(List<String> splitIds) {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.font == null) {
			return 100;
		}
		int w = 0;
		for (String l : new String[] { "Average", "Fastest", "Per hour", "Per run", "Last 10", "Profit", "Total" }) {
			w = Math.max(w, client.font.width("  " + l));
		}
		for (String id : splitIds) {
			w = Math.max(w, client.font.width("  " + NucleusMod.SPEEDRUN.displayName(id)));
		}
		return w + STATS_GAP_PX;
	}

	static Component statRow(String label, String value) {
		return statRow(label, Component.literal(value));
	}

	static Component statHeader(String text) {
		return Component.literal("\u00a76\u00a7l" + text);
	}

	public static void printHistory() {
		Minecraft client = Minecraft.getInstance();
		List<String> statIds = new ArrayList<>(NucleusMod.SPEEDRUN.order);
		statIds.add("place");
		statsLabelPx = statsLabelWidth(statIds);
		int runs = NucleusMod.SPEEDRUN.runTotals.size();
		ModChat.chat(client, Component.literal("\u00a7b[NUT] \u00a76\u00a7lRun stats \u00a78\u2022 \u00a7e"
			+ String.format(java.util.Locale.ROOT, "%,d", runs) + " \u00a77runs all-time"));

		// --- Times ---
		ModChat.chat(client, Component.literal(" "));
		ModChat.chat(client, statHeader("Times"));
		Component best = Component.literal("\u00a7e" + SpeedrunStore.fmt(NucleusMod.SPEEDRUN.bestTotalMs));
		if (!NucleusMod.SPEEDRUN.bestRunSplits.isEmpty()) {
			StringBuilder tip = new StringBuilder("Splits in best run:");
			for (String id : NucleusMod.SPEEDRUN.order) {
				Long t = NucleusMod.SPEEDRUN.bestRunSplits.get(id);
				if (t != null) {
					tip.append("\n").append(NucleusMod.SPEEDRUN.displayName(id))
						.append(": ").append(SpeedrunStore.fmt(t));
				}
			}
			Long place = NucleusMod.SPEEDRUN.bestRunSplits.get("place");
			if (place != null) {
				tip.append("\n").append(NucleusMod.SPEEDRUN.displayName("place"))
					.append(": ").append(SpeedrunStore.fmt(place));
			}
			best = AchievementText.hoverable(Component.empty().append(best)
				.append(Component.literal(" \u00a78(hover for splits)")), tip.toString());
		}
		ModChat.chat(client, statRow("Best", best));
		ModChat.chat(client, statRow("Average", "\u00a7e" + SpeedrunStore.fmt(NucleusMod.SPEEDRUN.trimmedAverageMs())
			+ " \u00a78(slowest and fastest 1% left out)"));
		ModChat.chat(client, statRow("All runs", "\u00a7e" + SpeedrunStore.hours(NucleusMod.SPEEDRUN.totalRunMs())
			+ " \u00a78(every run added up)"));
		List<Long> totals = NucleusMod.SPEEDRUN.runTotals;
		if (totals.size() >= 2) {
			int k = Math.min(10, totals.size());
			long sum = 0;
			for (int i = totals.size() - k; i < totals.size(); i++) {
				sum += totals.get(i);
			}
			ModChat.chat(client, statRow("Last " + k, "\u00a7e" + SpeedrunStore.fmt(sum / k) + " \u00a78(average)"));
		}

		// --- Today ---
		long dayStart = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
		List<SpeedrunStore.RunRecord> today = new ArrayList<>();
		for (SpeedrunStore.RunRecord r : NucleusMod.SPEEDRUN.runHistory) {
			if (r.finishedAt >= dayStart) {
				today.add(r);
			}
		}
		if (!today.isEmpty()) {
			long sum = 0;
			long fastest = Long.MAX_VALUE;
			for (SpeedrunStore.RunRecord r : today) {
				sum += r.totalMs;
				fastest = Math.min(fastest, r.totalMs);
			}
			long[] tp = RunProfit.profitStats(today);
			ModChat.chat(client, Component.literal(" "));
			ModChat.chat(client, statHeader("Today"));
			ModChat.chat(client, statRow("Runs", "\u00a7e" + today.size()));
			ModChat.chat(client, statRow("Average", "\u00a7e" + SpeedrunStore.fmt(sum / today.size())));
			ModChat.chat(client, statRow("Fastest", "\u00a7e" + SpeedrunStore.fmt(fastest)));
			if (tp[3] > 0) {
				ModChat.chat(client, statRow("Profit", (tp[2] < 0 ? "\u00a7c" : "\u00a7a") + RunProfit.coins(tp[2], true)));
			}
		}

		// --- Profit ---
		long[] profit = RunProfit.profitStats(NucleusMod.SPEEDRUN.runHistory);
		if (profit[3] > 0) {
			ModChat.chat(client, Component.literal(" "));
			ModChat.chat(client, statHeader("Profit"));
			ModChat.chat(client, statRow("Per run", (profit[0] < 0 ? "\u00a7c" : "\u00a7a")
				+ RunProfit.coins(profit[0], true) + " \u00a78(" + profit[3] + " runs)"));
			ModChat.chat(client, statRow("Total", (profit[2] < 0 ? "\u00a7c" : "\u00a7a")
				+ RunProfit.coins(profit[2], true)));
			long tool = RunProfit.toolMsPerRun();
			Long perHour = RunProfit.coinsPerHour(profit[0], NucleusMod.SPEEDRUN.trimmedAverageMs(), tool);
			if (perHour != null) {
				ModChat.chat(client, statRow("Per hour", (perHour < 0 ? "\u00a7c" : "\u00a7a")
					+ RunProfit.coins(perHour, true) + (tool > 0
						? " \u00a78(with " + RunProfit.minSec(tool) + " tool farming a run)"
						: " \u00a78(average run time)")));
			}
		}

		// --- Splits ---
		ModChat.chat(client, Component.literal(" "));
		ModChat.chat(client, statHeader("Splits \u00a78\u00a7l(best / average)"));
		List<String> ids = new ArrayList<>(NucleusMod.SPEEDRUN.order);
		if (NucleusMod.SPEEDRUN.bestSegments.get("place") != null) {
			ids.add("place");
		}
		for (String id : ids) {
			Long segBest = NucleusMod.SPEEDRUN.bestSegments.get(id);
			if (segBest == null && !NucleusMod.SPEEDRUN.isEnabled(id)) {
				continue; // switched off and never timed
			}
			long segAvg = NucleusMod.SPEEDRUN.segmentAverageMs(id);
			Component name = Component.literal("  ").append(Component.literal(NucleusMod.SPEEDRUN.displayName(id))
				.withColor(SpeedrunStore.colorOf(id)));
			ModChat.chat(client, padTo(name).append(Component.literal("\u00a7e"
				+ SpeedrunStore.fmt(segBest == null ? -1 : segBest) + " \u00a78/ \u00a77" + SpeedrunStore.fmt(segAvg))));
		}
	}

	public static void skipSplit() {
		Minecraft client = Minecraft.getInstance();
		if (state != State.RUNNING || splitIdx >= runOrder.size()) {
			return;
		}
		String id = runOrder.get(splitIdx);
		long elapsed = elapsedMs();
		splitTimes.add(elapsed);
		recordSegment(elapsed);
		splitIdx++;
		NucleusMod.LOGGER.info("Speedrun split skipped: {} at {}", id, SpeedrunStore.fmt(elapsed));
		ModChat.chat(client, Component.literal(
			"§b[NUT] §7Split skipped: §f" + NucleusMod.SPEEDRUN.displayName(id)
				+ " §7(" + splitIdx + "/" + runOrder.size() + ")"));
		if (splitIdx >= runOrder.size()) {
			finishRun(client);
		}
	}

	public static void tick(Minecraft client) {
		tickCounter++;
		tickAway(client);
		if (client.player == null || client.level == null) {
			return;
		}
		if (!NucleusMod.CONFIG.speedrunEnabled) {
			return;
		}
		if (tickCounter % 40 == 0 && HollowsDetector.isInCrystalHollows()) {
			readTabCrystals(client);
		}

		switch (state) {
			case IDLE, FINISHED -> {
				// AFK baseline at 4Hz (plenty for a 60s threshold).
				if (tickCounter % 5 == 0) {
					AFK.poll(client, false);
				}
			}
			case RUNNING -> {
				if (awaySince > 0L) {
					return;
				}
				AfkWatch.Event afk = tickCounter % 5 == 0
					? AFK.poll(client, true)
					: new AfkWatch.Event();
				if (afk.deducted) {
					runStartMs += AFK.deductMs();
					ModChat.chat(client, Component.literal(
						"§b[NUT] §eAFK 60s+ during run: §c-60s §eand timer paused until you move."));
					NucleusMod.LOGGER.info("Speedrun AFK: -60s and paused");
				} else if (afk.resumed) {
					ModChat.chat(client, Component.literal("§b[NUT] §aWelcome back — timer resumed."));
				}
			}
		}
	}

	/** Title packets: "CRYSTAL FOUND (1/5)" can start the timer like the chat line. */
	public static void onTitleText(String raw) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || raw == null || state == State.RUNNING || !NucleusMod.CONFIG.speedrunEnabled) {
			return;
		}
		String norm = HollowsDetector.stripFormatting(raw).toLowerCase();
		RunStart.Pickup p = RunStart.pickup(norm);
		if (p != null && !ignoredPickup(norm)) {
			CrystalMemory.found(p.crystal());
			NucleusMod.LOGGER.info("Speedrun start title: {}", norm);
			startRun(client, p.crystal(), false, RunStart.counter(norm));
		}
	}

	/**
	 * A pickup line without a counter right after a run ended or next to
	 * bundle loot: not the next run's first crystal (it started the timer at
	 * once). Logged, so the line can be found in latest.log.
	 */
	private static boolean ignoredPickup(String norm) {
		if (!RunStart.ignorePickup(norm, System.currentTimeMillis(), lastFinishedAt, lastLootAt)) {
			return false;
		}
		NucleusMod.LOGGER.info("Speedrun: ignored a crystal pickup line right after a run or its loot: {}", norm);
		return true;
	}

	/** /nut start and the hotkey: start (or restart) the timer right now. */
	public static void startByHand() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		boolean restart = state == State.RUNNING;
		startRun(client, null, true, -1);
		ModChat.chat(client, Component.literal(restart
			? "§b[NUT] §7Timer restarted by hand. §8The old run wasn't saved."
			: "§b[NUT] §7Timer started by hand."));
	}

	public static void onGameMessage(String raw) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || raw == null) {
			return;
		}
		String norm = HollowsDetector.stripFormatting(raw).toLowerCase();
		// Crystal placements count even outside a run (5 ends a run).
		// These are the real "You placed the X Crystal!" chat lines —
		// no title owns this sound. Counted by distinct crystal name:
		// each crystal is consumed on placement, so a second line for
		// an already-counted one is a duplicate echo, not a placement.
		if (!ChatLines.isPlayerChat(norm) && norm.contains("you placed the") && norm.contains("crystal")) {
			String which = placedCrystalName(norm);
			CrystalMemory.placed(which);
			if (which == null || placedCrystals.add(which)) {
				placeCount++;
				ObjectiveSounds.onObjective(ObjectiveSounds.Trigger.PLACE);
			}
		}
		// Player chat can say anything — only the server's own lines count.
		if (ChatLines.isPlayerChat(norm)) {
			return;
		}
		// Remember crystals and quest steps across lobbies (Hypixel keeps
		// them), so a run started later skips what's already done.
		RunStart.Pickup found = RunStart.pickup(norm);
		if (found != null && state != State.RUNNING && ignoredPickup(norm)) {
			found = null;
		}
		if (found != null) {
			CrystalMemory.found(found.crystal());
			nameExpectedUntil = found.named() ? 0L : System.currentTimeMillis() + 4000L;
		} else if (nameExpectedUntil > 0L && !norm.contains("placed") && !norm.contains("[npc]")) {
			// "CRYSTAL FOUND (2/5)" with the name on its own line below.
			String c = RunStart.crystalIn(norm);
			if (c != null) {
				if (System.currentTimeMillis() < nameExpectedUntil) {
					CrystalMemory.found(c);
				}
				nameExpectedUntil = 0L;
			}
		}
		if (splitHit("yolkar", norm)) {
			CrystalMemory.step("yolkar");
		}
		if (splitHit("key", norm)) {
			CrystalMemory.step("key");
		}
		if (state != State.RUNNING) {
			if (!NucleusMod.CONFIG.speedrunEnabled) {
				return;
			}
			// Quest steps before the first crystal don't start the clock.
			if (found != null) {
				NucleusMod.LOGGER.info("Speedrun start line: {}", norm);
				startRun(client, found.crystal(), false, RunStart.counter(norm));
			}
			return;
		}
		boolean namesStart = unnamedStartUntil > 0L && System.currentTimeMillis() < unnamedStartUntil;
		if (!norm.contains("placed") && splitHit("jade", norm)) {
			onJade(client, namesStart);
		}
		if (splitIdx >= runOrder.size()) {
			return;
		}
		// The crystal of an unnamed start pickup, named a moment later: the
		// same pickup, not a split.
		if (unnamedStartUntil > 0L) {
			String c = norm.contains("placed") || norm.contains("[npc]") ? null : RunStart.crystalIn(norm);
			if (c != null && System.currentTimeMillis() < unnamedStartUntil) {
				unnamedStartUntil = 0L;
				int k = runOrder.indexOf(c);
				if (k >= splitIdx) {
					runOrder.remove(k);
					startCrystal = c;
					addFirstCrystal();
					sayAdded(client, c.equals("jade"));
					return;
				}
				if (c.equals("jade") && farmedMs > 0L) {
					sayFarming(client); // Jade isn't one of the run's splits
				}
			} else if (System.currentTimeMillis() >= unnamedStartUntil) {
				unnamedStartUntil = 0L;
			}
		}
		// 5th crystal placed: the run ends here no matter which splits are
		// still open (as long as the run started and tracks "place").
		if (placeCount >= 5 && runOrder.contains("place")) {
			finishFromPlace(client);
			return;
		}
		if (!NucleusMod.CONFIG.hideCrystalChat
			&& norm.contains("you placed the") && norm.contains("crystal") && runOrder.contains("place")
			&& (splitIdx == runOrder.size() - 1 || NucleusMod.CONFIG.autoSplits)) {
			ModChat.chat(client, Component.literal("§b[NUT] §7Crystals placed: §e"
				+ Math.min(placeCount, 5) + "§7/§e5"));
		}
		if (NucleusMod.CONFIG.autoSplits) {
			// Any open split may fire; it moves up to the current slot so the
			// recorded splits stay in the order they really happened.
			for (int k = splitIdx; k < runOrder.size(); k++) {
				String id = runOrder.get(k);
				if (splitHit(id, norm)) {
					if (k != splitIdx) {
						runOrder.remove(k);
						runOrder.add(splitIdx, id);
					}
					completeHead(client, false);
					return;
				}
			}
			return;
		}
		if (splitHit(runOrder.get(splitIdx), norm)) {
			completeHead(client, false);
		}
	}

	/**
	 * If the tab list shows your crystals ("Jade: Found", "Amber: Not
	 * Found"...), that is the truth: it fixes the memory after a profile
	 * switch or a game restart.
	 */
	private static void readTabCrystals(Minecraft client) {
		try {
			var connection = client.getConnection();
			if (connection == null) {
				return;
			}
			for (var info : connection.getOnlinePlayers()) {
				Component display = info == null ? null : info.getTabListDisplayName();
				if (display == null) {
					continue;
				}
				String[] line = CrystalMemory.tabLine(HollowsDetector.stripFormatting(display.getString()).toLowerCase());
				if (line != null) {
					CrystalMemory.applyTab(line[0], line[1]);
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Does this server line complete split {@code id}? ("place" ends via the placement counter.) */
	static boolean splitHit(String id, String norm) {
		return switch (id) {
			case "yolkar" -> ChatLines.isNpc(norm) && norm.contains("yolkar")
				&& (norm.contains("well done") || norm.contains("covering you in my foul stench"));
			case "key" -> ChatLines.isNpc(norm) && ChatLines.isKeyHandIn(norm);
			case "amber", "sapphire", "jade", "amethyst", "topaz" ->
				!norm.contains("[npc]") && norm.contains(id + " crystal");
			default -> false;
		};
	}

	/** Which of the five crystals a placement line names (null if none). */
	private static String placedCrystalName(String norm) {
		for (String c : new String[] { "amber", "sapphire", "jade", "amethyst", "topaz" }) {
			if (norm.contains(c)) {
				return c;
			}
		}
		return null;
	}

	/**
	 * Starts the clock. {@code crystal} is the crystal whose pickup started
	 * it (null when the line didn't say, or by hand): it is left out of the
	 * run's splits, like quest steps done while waiting.
	 */
	private static void startRun(Minecraft client, String crystal, boolean byHand, int counter) {
		runOrder = NucleusMod.SPEEDRUN.runSnapshot();
		// Crystals and quest steps you already have (this lobby or an
		// earlier one) are done: no split waits for them.
		java.util.List<String> already = CrystalMemory.doneSplits();
		runOrder.removeAll(already);
		if (crystal != null) {
			runOrder.remove(crystal);
		}
		startCrystal = crystal;
		// The pickup said "(3/5)" but fewer earlier crystals are known
		// (picked up before the game started, say): their splits tick off
		// when you place them.
		int known = CrystalMemory.knownFound() - (crystal != null ? 1 : 0);
		boolean unknownEarlier = !byHand && counter > 1 && counter - 1 > known;
		startRule = byHand ? 2 : 1;
		unnamedStartUntil = !byHand && crystal == null ? System.currentTimeMillis() + 4000L : 0L;
		finishedIncomplete = null;
		// Jade first: its tools were farmed before the timer, so their time
		// goes on it at the start (whatever the setting).
		boolean jadeFirst = "jade".equals(crystal);
		jadeDone = jadeFirst || already.contains("jade");
		farmedAtJade = false;
		farmedMs = jadeFirst ? RunProfit.toolSetMs() : 0L;
		firstMs = 0L;
		NucleusMod.SPEEDRUN.useFirstTimes(NucleusMod.CONFIG.firstCrystalTime);
		// Farmed beforehand: runs with that time have their own best. During
		// the run it's part of every run, so there's one best.
		boolean getsFarming = farmedBeforehand() && (farmedMs > 0L || (!jadeDone && RunProfit.toolSetMs() > 0L));
		legFarmMs = 0L;
		jadeFarmMs = 0L;
		compareSplits = new java.util.HashMap<>(NucleusMod.SPEEDRUN.bestRunSplits);
		SpeedrunStore.RunRecord farmBest = getsFarming ? NucleusMod.SPEEDRUN.bestWithFarming() : null;
		if (farmBest != null) {
			compareSplits.clear();
			for (int i = 0; i < farmBest.ids.size() && i < farmBest.splits.size(); i++) {
				compareSplits.put(farmBest.ids.get(i), farmBest.splits.get(i));
			}
		}
		splitTimes.clear();
		segmentTimes.clear();
		doneOrder.clear();
		splitIdx = 0;
		// Crystals placed before the start still count toward the five.
		placedCrystals.clear();
		placedCrystals.addAll(CrystalMemory.placedCrystals());
		placeCount = placedCrystals.size();
		awaySince = 0L;
		awayPaused = false;
		AFK.reset();
		runLoot.clear();
		lastFinished = null;
		runStartMs = System.currentTimeMillis() - farmedMs;
		finishedTotalMs = -1;
		state = State.RUNNING;
		NucleusMod.LOGGER.info("Speedrun started ({}, {} splits)", byHand ? "by hand" : "first crystal", runOrder.size());
		if (!byHand) {
			ModChat.chat(client, Component.literal("§b[NUT] §fSpeedrun started! §7"
				+ (crystal == null ? "First crystal found" : "First crystal: §f" + NucleusMod.SPEEDRUN.displayName(crystal))
				+ " §8(" + runOrder.size() + " splits to go)"));
			addFirstCrystal();
			sayAdded(client, jadeFirst);
			java.util.List<String> skipped = new ArrayList<>(already);
			skipped.retainAll(NucleusMod.SPEEDRUN.runSnapshot());
			skipped.remove(crystal);
			if (!skipped.isEmpty()) {
				StringBuilder names = new StringBuilder();
				for (String id : skipped) {
					names.append(names.length() == 0 ? "" : ", ").append(NucleusMod.SPEEDRUN.displayName(id));
				}
				ModChat.chat(client, Component.literal("§8Already done, skipped: §7" + names));
			}
			if (unknownEarlier) {
				ModChat.chat(client, Component.literal("§8You found crystals the mod didn't see; their splits tick off when you place them."));
			}
		}
	}

	/** The timer starts at the first pickup: adds what that crystal usually takes. */
	private static void addFirstCrystal() {
		if (!NucleusMod.CONFIG.firstCrystalTime || startCrystal == null || firstMs > 0L) {
			return;
		}
		FirstCrystal.Time time = FirstCrystal.of(startCrystal, NucleusMod.SPEEDRUN.runHistory);
		firstMs = time.ms();
		firstMeasured = time.measured();
		runStartMs -= firstMs;
	}

	/** Says what the start put on the timer: one line, also when Jade adds its tool farming. */
	private static void sayAdded(Minecraft client, boolean jade) {
		if (firstMs > 0L) {
			ModChat.chat(client, Component.literal(
				FirstCrystal.addedLine(new FirstCrystal.Time(firstMs, firstMeasured), farmedMs)));
		}
		if (jade && (firstMs <= 0L || farmedMs <= 0L)) {
			sayFarming(client);
		}
	}

	/** Tool farming while the timer runs: kept, so Jade's own time can be told from it. */
	public static void farmedOnTimer(long ms) {
		legFarmMs += Math.max(0L, ms);
	}

	private static boolean farmedBeforehand() {
		return "before".equals(NucleusMod.CONFIG.runToolTime);
	}

	/**
	 * The Jade Crystal was picked up while the timer runs. Tools farmed
	 * beforehand: one set's time goes on the timer now, so the Jade split
	 * holds it like a run that farms on the way. {@code started}: this pickup
	 * is the one that started the run (its name came a moment later), which
	 * adds the time whatever the setting.
	 */
	private static void onJade(Minecraft client, boolean started) {
		if (jadeDone) {
			return;
		}
		jadeDone = true;
		if (!started && !farmedBeforehand()) {
			return;
		}
		farmedMs = RunProfit.toolSetMs();
		farmedAtJade = !started && farmedMs > 0L;
		runStartMs -= farmedMs;
		if (!started) {
			sayFarming(client); // at the start, sayAdded covers it
		}
	}

	private static void sayFarming(Minecraft client) {
		ModChat.chat(client, Component.literal(farmedMs > 0L
			? "§8Tool farming added to the timer: §7+" + SpeedrunStore.fmt(farmedMs) + " §8(your time per tool set)"
			: "§8No tool farming added: the mod doesn't know your time per tool set yet. Type it in with §7/nut setup§8."));
	}

	private static void completeHead(Minecraft client, boolean skipped) {
		String id = runOrder.get(splitIdx);
		if (!skipped) {
			doneOrder.add(id);
		}
		if (id.equals("jade")) {
			jadeFarmMs = legFarmMs;
		}
		long elapsed = elapsedMs();
		splitTimes.add(elapsed);
		recordSegment(elapsed);
		splitIdx++;
		NucleusMod.LOGGER.info("Speedrun split {}: {} at {}", skipped ? "skipped" : "complete", id, SpeedrunStore.fmt(elapsed));
		ModChat.chat(client, Component.literal(
			"§b[NUT] §7Split §f" + NucleusMod.SPEEDRUN.displayName(id)
				+ " §7– " + SpeedrunStore.fmt(elapsed)
				+ " §8(" + splitIdx + "/" + runOrder.size() + ")"));
		// The run ends with the final split (5th crystal placed) — no box
		// return needed.
		if (splitIdx >= runOrder.size()) {
			finishRun(client);
		}
	}

	/** Segment duration = time since the previous split completed (the first: since the first crystal). */
	private static void recordSegment(long elapsed) {
		long prev = splitTimes.size() > 1 ? splitTimes.get(splitTimes.size() - 2) : firstMs + (farmedAtJade ? 0L : farmedMs);
		segmentTimes.add(elapsed - prev);
		legFarmMs = 0L;
	}

	/**
	 * Ends the run on the 5th crystal placement no matter what is still
	 * open: remaining splits close out at the current time so the recorded
	 * lists stay aligned, then the run finishes as usual.
	 */
	private static void finishFromPlace(Minecraft client) {
		if (state != State.RUNNING) {
			return;
		}
		while (splitIdx < runOrder.size()) {
			long elapsed = elapsedMs();
			splitTimes.add(elapsed);
			recordSegment(elapsed);
			splitIdx++;
		}
		NucleusMod.LOGGER.info("Speedrun finished on 5th crystal placement");
		finishRun(client);
	}

	private static void finishRun(Minecraft client) {
		long total = elapsedMs();
		finishedTotalMs = total;
		state = State.FINISHED;
		String why = RunStart.incompleteReason(doneOrder, total - farmedMs - firstMs);
		finishedIncomplete = why;
		SpeedrunStore.RunRecord record = new SpeedrunStore.RunRecord();
		record.startRule = startRule;
		record.incomplete = why != null;
		record.finishedAt = System.currentTimeMillis();
		record.totalMs = total;
		record.startCrystal = startCrystal;
		record.farmedMs = farmedMs;
		record.farmedIsSetTime = farmedMs > 0L;
		record.farmedAtJade = farmedAtJade;
		record.firstMs = firstMs;
		record.toolsInRun = com.nucleus.client.divan.Scavenger.takeRunTools();
		record.jadeFarmMs = jadeFarmMs;
		record.ids = new ArrayList<>(runOrder);
		record.splits = new ArrayList<>(splitTimes);
		record.segments = new ArrayList<>(segmentTimes);
		record.loot = new ArrayList<>(runLoot);
		record.lootValue = DropPrices.bundleValue(record.loot);
		record.apparatus = NucleusMod.CONFIG.nucleusUsesApparatus;
		long runCost = DropPrices.runCost(record.apparatus);
		record.runCost = runCost > 0L ? runCost : -1L; // prices not loaded yet: priced live later
		record.goblinEgg = NucleusMod.CONFIG.costGoblinEgg;
		long egg = record.goblinEgg ? DropPrices.goblinEggPrice() : 0L;
		record.eggCost = egg > 0L ? egg : -1L;
		runLoot.clear();
		NucleusMod.SPEEDRUN.useFirstTimes(NucleusMod.CONFIG.firstCrystalTime);
		// Runs with tools farmed beforehand on the timer are compared with each other.
		boolean ownBest = farmedMs > 0L && farmedBeforehand();
		SpeedrunStore.RunRecord farmBest = ownBest ? NucleusMod.SPEEDRUN.bestWithFarming() : null;
		boolean newBest = NucleusMod.SPEEDRUN.submitRun(total, new ArrayList<>(runOrder), new ArrayList<>(splitTimes), new ArrayList<>(segmentTimes), record);
		lastFinished = record;
		lastFinishedAt = System.currentTimeMillis();
		RunGoal.onRunSaved(client);
		lobbyRuns++;
		placeCount = 0;
		placedCrystals.clear();
		if (why != null) {
			// Saved (loot and profit still count) but no best time, no
			// achievements and no route change.
			NucleusMod.LOGGER.info("Speedrun finished as incomplete: {} ({})", SpeedrunStore.fmt(total), why);
			ModChat.chat(client, Component.literal("§b[NUT] §eRun saved as incomplete: §f" + SpeedrunStore.fmt(total)
				+ " §7(" + why + "). §8It doesn't count for best times or achievements."));
			ModChat.chat(client, Component.literal("§8The timer starts again at your next first crystal."));
			Achievements.onIncompleteRun(total - firstMs);
			return;
		}
		// The route starts with the crystal that started the timer.
		List<String> route = new ArrayList<>(doneOrder);
		if (startCrystal != null && !route.contains(startCrystal)) {
			route.add(0, startCrystal);
		}
		if (NucleusMod.CONFIG.autoSplits && NucleusMod.SPEEDRUN.adoptRouteOrder(route)) {
			ModChat.chat(client, Component.literal(
				"§b[NUT] §7Split order updated to this run's route for next time."));
		}
		Achievements.onRunFinished(total - firstMs);
		NucleusMod.LOGGER.info("Speedrun finished: {} (best {})", SpeedrunStore.fmt(total), SpeedrunStore.fmt(NucleusMod.SPEEDRUN.bestTotalMs));
		String bestNote = newBest ? " §6§lNEW BEST!" : " §7(Best: " + SpeedrunStore.fmt(NucleusMod.SPEEDRUN.bestTotalMs) + ")";
		if (ownBest && !newBest) {
			bestNote = farmBest == null || total < farmBest.totalMs ? " §6§lNEW BEST WITH FARMING!"
				: " §7(Best with farming: " + SpeedrunStore.fmt(farmBest.totalMs) + ")";
		}
		ModChat.chat(client, Component.literal(
			"§b[NUT] §fRun finished: §e" + SpeedrunStore.fmt(total)
				+ bestNote
				+ " §8Next run starts at the first crystal."));
		if (record.toolsInRun > 0 && !record.farmedIsSetTime && NucleusMod.CONFIG.profitCountsToolFarming) {
			ModChat.chat(client, Component.literal("§8Tools farmed during runs: §7" + record.toolsInRun + " of "
				+ SpeedrunStore.TOOLS_PER_SET + " §8(already in the run time, so coins per hour doesn't add them)"));
		}
		lobbyTotals.add(total);
		if (NucleusMod.CONFIG.autoSafeMode && !NucleusMod.CONFIG.safeMode) {
			int need = Math.min(20, Math.max(1, NucleusMod.CONFIG.autoSafeModeRuns));
			if (lobbyRuns >= need) {
				NucleusMod.CONFIG.safeMode = true;
				NucleusMod.CONFIG.save();
				ModChat.chat(client, Component.literal("§b[NUT] §eAuto safe mode: §aON §7("
					+ lobbyRuns + " run" + (lobbyRuns == 1 ? "" : "s") + " this lobby)"));
			}
		}
	}

}
