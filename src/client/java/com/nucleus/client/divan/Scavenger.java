package com.nucleus.client.divan;

import com.nucleus.NucleusLog;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import com.nucleus.NucleusMod;
import com.nucleus.client.runs.SpeedrunManager;
import com.nucleus.client.runs.AfkWatch;
import com.nucleus.client.hollows.HollowsDetector;

/**
 * Mines of Divan scavenger-tool tracker.
 *
 * <p>Watches the four scavenged tools (Lapis Sword, Golden Hammer, Diamond
 * Axe, Emerald Hammer) via inventory scans: tool pickups feed a tools/hour
 * rate, and holding all four at once completes a "set" for the average
 * full-set time. AFK (10s quiet) deducts 10s and pauses, mirroring the
 * speedrun AFK rule. Only runs while in the Mines of Divan.
 *
 * <p>All counters are cumulative for the whole game session: leaving the
 * Mines (or toggling) never resets anything — only leaving the server does.
 */
public final class Scavenger {
	private Scavenger() {
	}

	private static final String[] KEYS = { "lapis", "gold", "diamond", "emerald" };

	private static int tickCounter = 0;
	private static final Map<String, Integer> lastTools = new HashMap<>();
	private static boolean hadFullSet = false;

	/** Cumulative active (non-AFK) millis across all Mines visits. */
	private static long activeMs = 0L;
	private static long lastStampMs = 0L;
	private static boolean lastEngaged = false;
	private static int toolEvents = 0;
	private static int setsCompleted = 0;
	private static final AfkWatch AFK = new AfkWatch(10_000L, 10_000L);
	/**
	 * Farming time outside runs this game session, in chunks of
	 * {end time, ms}: the profit HUD asks how much of it fell inside its
	 * session, so that time isn't counted twice.
	 */
	private static final java.util.ArrayDeque<long[]> farmLog = new java.util.ArrayDeque<>();
	private static boolean farmDirty = false;
	private static final ToolPool POOL = new ToolPool();

	public static void onLeave() {
		saveFarm();
		tickCounter = 0;
		lastTools.clear();
		hadFullSet = false;
		activeMs = 0L;
		lastStampMs = 0L;
		lastEngaged = false;
		toolEvents = 0;
		setsCompleted = 0;
		AFK.reset();
	}

	public static void tick(Minecraft client) {
		tickCounter++;
		if (client == null || client.player == null) {
			return;
		}
		// Location + AFK at 4Hz (plenty for 10s thresholds); inventory
		// scans stay at 1Hz. Nothing here needs per-tick updates.
		if (tickCounter % 5 != 0) {
			return;
		}
		boolean inMines = HollowsDetector.inMinesOfDivan(client);
		// Inventory stays fresh whenever either toggle cares about it, so
		// the low-tools reminder works outside the Mines too.
		boolean wantScan = NucleusMod.CONFIG.scavengerEnabled || NucleusMod.CONFIG.lowToolsAlertEnabled;
		// Rates only run in the Mines; everywhere else is baseline only.
		// Counting also runs for coins per hour (Run History, profit HUD),
		// even with the tracker HUD off.
		boolean counting = NucleusMod.CONFIG.scavengerEnabled || NucleusMod.CONFIG.profitCountsToolFarming
			|| NucleusMod.CONFIG.runTimesWithTools || !"off".equals(NucleusMod.CONFIG.runToolTime);
		wantScan = wantScan || counting;
		boolean engaged = wantScan && counting && inMines;
		// A run passes through the Mines to hand the tools in: that time is
		// the run's, not farming.
		boolean farming = SpeedrunManager.state() != SpeedrunManager.State.RUNNING;
		long now = System.currentTimeMillis();
		AfkWatch.Event afkEvent = AFK.poll(client, engaged);
		if (afkEvent.deducted) {
			activeMs = Math.max(0L, activeMs - AFK.deductMs());
			if (farming) {
				addFarm(now, -AFK.deductMs());
			}
		}
		// Cumulative clock: only engaged, non-paused slices count. Leaving
		// the Mines just stops the clock — totals survive until /leave.
		if (engaged && !AFK.isPaused()) {
			if (lastStampMs != 0L) {
				long d = Math.max(0L, Math.min(5_000L, now - lastStampMs));
				activeMs += d;
				if (farming) {
					addFarm(now, d);
				}
			}
		}
		lastStampMs = now;
		if (!wantScan) {
			lastEngaged = false;
			return;
		}
		if (tickCounter % 20 != 0) {
			return;
		}
		if (!engaged) {
			// Low-tools alert only: keep the inventory fresh, no counting.
			lastEngaged = false;
			lastTools.clear();
			lastTools.putAll(scanTools(client));
			hadFullSet = distinctCount(lastTools) >= 4;
			return;
		}
		if (!lastEngaged) {
			// (Re)entry: reseed the baseline so already-held tools never
			// count as fresh pickups.
			lastEngaged = true;
			lastTools.clear();
			lastTools.putAll(scanTools(client));
			hadFullSet = distinctCount(lastTools) >= 4;
			return;
		}
		if (AFK.isPaused()) {
			lastTools.clear();
			lastTools.putAll(scanTools(client));
			return;
		}
		if (client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen) {
			// Backpacks, chests, trades: inventory shuffles through a
			// container GUI are never fresh finds — absorb them silently.
			lastTools.clear();
			lastTools.putAll(scanTools(client));
			hadFullSet = distinctCount(lastTools) >= 4;
			return;
		}
		Map<String, Integer> current = scanTools(client);
		int beforeTotal = totalCount(lastTools);
		int afterTotal = totalCount(current);
		if (afterTotal > beforeTotal) {
			toolEvents += afterTotal - beforeTotal;
			if (farming) {
				NucleusMod.SPEEDRUN.toolFarmTools += afterTotal - beforeTotal;
				farmDirty = true;
			}
			POOL.picked(afterTotal - beforeTotal, !farming);
		}
		boolean fullNow = distinctCount(current) >= 4;
		if (fullNow && !hadFullSet) {
			setsCompleted++;
			if (farming) {
				NucleusMod.SPEEDRUN.toolFarmSets++;
				saveFarm();
			}
		}
		hadFullSet = fullNow;
		lastTools.clear();
		lastTools.putAll(current);
	}

	/** Adds farming time to the all-time total and this session's log. */
	private static void addFarm(long now, long ms) {
		if (ms == 0L) {
			return;
		}
		POOL.farmed(ms);
		NucleusMod.SPEEDRUN.toolFarmMs = Math.max(0L, NucleusMod.SPEEDRUN.toolFarmMs + ms);
		NucleusMod.SPEEDRUN.toolFarmToolMs = Math.max(0L, NucleusMod.SPEEDRUN.toolFarmToolMs + ms);
		farmDirty = true;
		long[] last = farmLog.peekLast();
		if (last != null && now - last[0] < 60_000L) {
			last[0] = now;
			last[1] = Math.max(0L, last[1] + ms);
		} else if (ms > 0L) {
			farmLog.addLast(new long[] { now, ms });
			while (farmLog.size() > 2000) {
				farmLog.pollFirst();
			}
		}
	}

	private static void saveFarm() {
		if (farmDirty) {
			farmDirty = false;
			NucleusMod.SPEEDRUN.save();
		}
	}

	/**
	 * How many of a finished run's tools were farmed on the run timer (at
	 * most one set). Extra ones stay for the next run: their time is already
	 * in a run too.
	 */
	public static int takeRunTools() {
		return POOL.finishRun();
	}

	/** Farming time of the tools for the run starting now, to put on its timer (0 = none farmed). */
	public static long takeFarmingForRun() {
		long ms = POOL.addToRun();
		// It's run time from here on, so the profit HUD must not see it as
		// farming between runs too.
		long left = ms;
		while (left > 0L && !farmLog.isEmpty()) {
			long[] last = farmLog.peekLast();
			long cut = Math.min(left, last[1]);
			last[1] -= cut;
			left -= cut;
			if (last[1] <= 0L) {
				farmLog.pollLast();
			}
		}
		return ms;
	}

	/** Farming time (outside runs) this game session that ended at or after {@code since}. */
	public static long farmMsSince(long since) {
		long sum = 0L;
		for (long[] e : farmLog) {
			if (e[0] >= since) {
				sum += e[1];
			}
		}
		return sum;
	}

	/** Active (non-AFK) millis, cumulative across all Mines visits. */
	public static long activeMs() {
		return Math.max(0L, activeMs);
	}

	public static double toolsPerHour() {
		long active = activeMs();
		if (active < 5_000L) {
			return 0.0;
		}
		return toolEvents * 3_600_000.0 / active;
	}

	public static double setsPerHour() {
		long active = activeMs();
		if (active < 5_000L) {
			return 0.0;
		}
		return setsCompleted * 3_600_000.0 / active;
	}

	/**
	 * Mean active time per set of four tools this session (-1 before the
	 * first four). By tools, not by "all four kinds held", so leftovers
	 * from earlier don't make a set look a minute long.
	 */
	public static long avgSetMs() {
		if (toolEvents < 4) {
			return -1L;
		}
		return activeMs() * 4L / toolEvents;
	}

	public static int toolEvents() {
		return toolEvents;
	}

	public static int setsCompleted() {
		return setsCompleted;
	}

	/** Total scavenged tools currently held. */
	public static int heldTools() {
		return totalCount(lastTools);
	}

	public static boolean afkPaused() {
		return AFK.isPaused();
	}

	private static int distinctCount(Map<String, Integer> m) {
		int n = 0;
		for (String k : KEYS) {
			if (m.getOrDefault(k, 0) > 0) {
				n++;
			}
		}
		return n;
	}

	private static int totalCount(Map<String, Integer> m) {
		int n = 0;
		for (String k : KEYS) {
			n += m.getOrDefault(k, 0);
		}
		return n;
	}

	private static Map<String, Integer> scanTools(Minecraft client) {
		Map<String, Integer> out = new HashMap<>();
		if (client.player == null) {
			return out;
		}
		try {
			for (ItemStack stack : client.player.getInventory().getNonEquipmentItems()) {
				if (stack == null || stack.isEmpty()) {
					continue;
				}
				String name;
				try {
					name = stack.getHoverName().getString().toLowerCase();
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
					continue;
				}
				if (!name.contains("scavenged")) {
					continue;
				}
				String key = null;
				if (name.contains("lapis")) {
					key = "lapis";
				} else if (name.contains("gold")) {
					key = "gold";
				} else if (name.contains("diamond")) {
					key = "diamond";
				} else if (name.contains("emerald")) {
					key = "emerald";
				}
				if (key != null) {
					out.put(key, out.getOrDefault(key, 0) + stack.getCount());
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return out;
	}
}
