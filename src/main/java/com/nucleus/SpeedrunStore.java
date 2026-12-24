package com.nucleus;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Persists speedrun config + records under config/nucleus/speedrun.json:
 * split order, per-split enabled flags, best total and per-split bests.
 */
public class SpeedrunStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Gson GSON_COMPACT = new GsonBuilder().create();

	/**
	 * Every finished run lives in its own file (config/nucleus/runs.json),
	 * not in speedrun.json: that one is rewritten on every small change
	 * (a logo click, a hint), and the full history grows without limit.
	 * This one is written only when a run finishes or its bundle lands,
	 * a couple of seconds after the last change.
	 */
	private static final Path RUNS_PATH = FabricLoader.getInstance()
		.getConfigDir()
		.resolve("nucleus")
		.resolve("runs.json");

	/** What runs.json holds. */
	private static final class RunLog {
		List<Long> runTotals;
		Map<String, List<Long>> segmentHistory;
		List<RunRecord> runs;
	}

	private static final Path PATH = FabricLoader.getInstance()
		.getConfigDir()
		.resolve("nucleus")
		.resolve("speedrun.json");

	public static final List<String> DEFAULT_ORDER = List.of(
		"yolkar", "amber", "sapphire", "jade", "key", "amethyst", "topaz"
	);

	/** Steps on the way to a crystal: splits you switch on yourself. */
	private static final Set<String> OFF_BY_DEFAULT = Set.of("yolkar", "key");

	/** Split names. "tool" is no split any more, but older runs in Run History still list it. */
	public static final Map<String, String> NAMES = Map.of(
		"yolkar", "Give egg",
		"amber", "Amber Crystal",
		"sapphire", "Sapphire Crystal",
		"tool", "Give tool",
		"jade", "Jade Crystal",
		"key", "Give key",
		"amethyst", "Amethyst Crystal",
		"topaz", "Topaz Crystal",
		"place", "Place all crystals"
	);

	/** Split accent colors (RGB) used in HUD + config. */
	public static final Map<String, Integer> COLORS = Map.of(
		"yolkar", 0xFF8000,
		"amber", 0xFFAA00,
		"sapphire", 0x5555FF,
		"tool", 0x2ECC71,
		"jade", 0x55FF55,
		"key", 0xCC77FF,
		"amethyst", 0x9933FF,
		"topaz", 0xFFFF55,
		"place", 0x55FFFF
	);

	public static int colorOf(String id) {
		Integer c = COLORS.get(id);
		return c == null ? 0xFFFFFF : c;
	}

	/** Player-facing split name (custom, max 25 chars, else default). */
	public String displayName(String id) {
		String custom = splitNames.get(id);
		if (custom == null || custom.isBlank()) {
			return NAMES.getOrDefault(id, id);
		}
		String t = custom.trim();
		return t.length() > 25 ? t.substring(0, 25) : t;
	}

	public void setSplitName(String id, String name) {
		if (name == null || name.isBlank()) {
			splitNames.remove(id);
		} else {
			String t = name.trim();
			splitNames.put(id, t.length() > 25 ? t.substring(0, 25) : t);
		}
		save();
	}

	public List<String> order = new ArrayList<>(DEFAULT_ORDER);
	public Map<String, Boolean> enabled = new HashMap<>();
	public Map<String, String> splitNames = new HashMap<>();
	public long bestTotalMs = -1;
	public Map<String, Long> bestSplits = new HashMap<>();
	/** Best per-split segment durations (split took X on its own). */
	public Map<String, Long> bestSegments = new HashMap<>();
	/** Every finished segment duration per split, oldest first (all of them; kept in runs.json). */
	public transient Map<String, List<Long>> segmentHistory = new HashMap<>();
	/** Cumulative split times of the best-total run, split id -> time. */
	public Map<String, Long> bestRunSplits = new HashMap<>();
	/** Gambler item ids dropped (fragment/jaderald/claw/alloy/jade). */
	public Set<String> gamblerDrops = new HashSet<>();
	/** Epoch millis of own Divan's Alloy drops, oldest first. */
	public List<Long> alloyDrops = new ArrayList<>();
	/** Epoch millis of own Epic Bal pet drops, oldest first. */
	public List<Long> epicBalDrops = new ArrayList<>();
	/** Epoch millis of own Legendary Bal pet drops, oldest first. */
	public List<Long> legendaryBalDrops = new ArrayList<>();
	/** Unlocked untiered fun achievement ids. */
	public Set<String> unlockedFun = new HashSet<>();
	/** Repeatable achievement id -> total times earned (first repeat is x2). */
	public Map<String, Integer> funRepeats = new HashMap<>();
	/** Hollows lobbies visited: server name -> "lobbyDay|epochMs" (bad lobby alert). */
	public Map<String, String> lobbyVisits = new HashMap<>();
	/** Waypoints left behind in a lobby: server name -> "lobbyDay|epochMs|waypoints" (kept a day). */
	public Map<String, String> lobbyWaypoints = new HashMap<>();
	/** Times the config screen's logo was clicked (logo achievement line). */
	public long logoClicks = 0;
	/** Menu logo explosions (Phoenix). */
	public long logoExplosions = 0;
	/** Menu theme changes (Interior Decorator). */
	public long themeSwitches = 0;
	/** Seasons (by date) the menu was opened in, e.g. "CHRISTMAS" (Seasonal Visitor). */
	public Set<String> seasonsSeen = new HashSet<>();
	/** Back-to-back bundle streaks: streak key -> consecutive bundles containing it. */
	public Map<String, Integer> bundleStreaks = new HashMap<>();
	/** Achievement ids with revealed hint descriptions. */
	public Set<String> revealedHints = new HashSet<>();
	/** Epoch day (UTC) the last hint was taken; one hint per day. */
	public long hintDay = -1;
	/** Local RNGdle best of the day (number + EP + day, no server involved). */
	public long rngdleBestDay = -1;
	public int rngdleBestNum = 0;
	public long rngdleBestEp = 0;
	/** All-time top RNGdle rolls as "number|ep", best first, capped at 100. */
	public java.util.List<String> rngdleBests = new java.util.ArrayList<>();
	/** One-time repair flag: purged the old rngdleTest command spam from the board. */
	public boolean rngdleTestPurged = false;
	/**
	 * Tool farming (Scavenged tools in the Mines of Divan, outside runs),
	 * all-time: active time spent and full sets of four collected. Each
	 * run uses one set, so coins per hour can count the farming time.
	 */
	public long toolFarmMs = 0;
	public int toolFarmSets = 0;
	/**
	 * Tools picked up while farming, and the farming time counted since
	 * this was added. A set is four tools: counting "a 4th kind appeared"
	 * (toolFarmSets) made leftover tools from earlier look like a whole set
	 * in a minute, so coins per hour uses these instead.
	 */
	public int toolFarmTools = 0;
	public long toolFarmToolMs = 0;
	/** How long your last full sets of four tools took, newest last (at most {@link #TOOL_SETS_KEPT}). */
	public List<Long> toolSetTimes = new ArrayList<>();
	private static final int TOOL_SETS_KEPT = 5;

	public void addToolSet(long ms) {
		toolSetTimes.add(ms);
		while (toolSetTimes.size() > TOOL_SETS_KEPT) {
			toolSetTimes.remove(0);
		}
	}

	/** The last full set's time (the run timer), 0 = none timed yet. */
	public long lastToolSetMs() {
		return toolSetTimes.isEmpty() ? 0L : toolSetTimes.get(toolSetTimes.size() - 1);
	}

	/** The middle one of the last sets (coins per hour): one odd set doesn't move it. 0 = none timed yet. */
	public long middleToolSetMs() {
		if (toolSetTimes.isEmpty()) {
			return 0L;
		}
		List<Long> sorted = new ArrayList<>(toolSetTimes);
		sorted.sort(null);
		return sorted.get((sorted.size() - 1) / 2);
	}

	/**
	 * Crystal Nucleus RNG meter, read from Hypixel's RNG Meter menu and
	 * counted on from there (+1,000 per finished run). {@code rngXp} -1 =
	 * never synced. {@code rngTarget}: the selected drop's item id, or null.
	 */
	public long rngXp = -1;
	public String rngTarget = null;
	/** XP the menu showed at the last sync (-1 = none yet): measures XP per run. */
	public long rngXpAtSync = -1;
	/**
	 * Nucleus XP one run adds, measured between two menu syncs (shards and
	 * other boosts make it more than 1,000). 0 = not measured yet.
	 */
	public long rngXpPerRun = 0;
	public long rngSyncedAt = 0;
	/** Runs counted since the menu was last read (the sync gets less sure with time). */
	public int rngRunsSinceSync = 0;
	/** Scavenged tools one run needs (one of each of the four kinds). */
	public static final int TOOLS_PER_SET = 4;

	/** One finished speedrun: totals, per-split breakdown, bundle loot. */
	public static class RunRecord {
		public long finishedAt = 0;
		public long totalMs = -1;
		public List<String> ids = new ArrayList<>();
		public List<Long> splits = new ArrayList<>();
		public List<Long> segments = new ArrayList<>();
		public List<String> loot = new ArrayList<>();
		/** Coins the bundle was worth when it landed (-1 = not priced yet: recompute live). */
		public long lootValue = -1;
		/** Coins the run cost (Jungle Key + robot parts / apparatus) at finish (-1 = unknown). */
		public long runCost = -1;
		/**
		 * Whether the Goblin Egg counted for this run (the switch at finish);
		 * null for runs from before, which follow the switch. Never part of
		 * {@link #runCost}.
		 */
		public Boolean goblinEgg = null;
		/** The Goblin Egg's price at finish when it counted (-1 = price it live). */
		public long eggCost = -1;
		/**
		 * True when a Precursor Apparatus was handed in instead of the robot
		 * parts (the Run History switch at finish, or fixed by hand later).
		 * Null for runs saved before this was kept: the switch decides.
		 */
		public Boolean apparatus = null;
		/**
		 * How the timer started: 0 = the old rule (walking out of the warp
		 * area, so the time includes planning and the walk), 1 = the first
		 * crystal pickup, 2 = started by hand. Missing in old saves, so 0.
		 */
		public int startRule = 0;
		/** True when the run didn't look real at the finish (see RunStart): no best time, no achievements. */
		public boolean incomplete = false;
		/**
		 * The crystal whose pickup started the timer (null: by hand, or an
		 * older run). Run History shows it first at 0:00; it isn't one of
		 * {@link #ids}, so it never counts for best split times.
		 */
		public String startCrystal = null;
		/**
		 * One tool set's farming time when this run was saved. Not used any
		 * more ("Times with tools" is gone); kept so old runs stay as saved.
		 */
		public long toolSetMs = -1;
		/**
		 * How many of this run's four tools were farmed on the run timer (this
		 * run, or left over from an earlier one). Their time is already in a
		 * run time, so coins per hour leaves them out.
		 */
		public int toolsInRun = 0;
		/**
		 * How long you farmed tools in this run's Jade split (0 = not at
		 * all); -1 = not known, for runs saved before 3.1.4.
		 */
		public long jadeFarmMs = -1;

		/**
		 * Tool farming time put on the timer, at the start or at the Jade
		 * pickup ({@link #farmedAtJade}). Part of {@link #totalMs}; 0 = none.
		 */
		public long farmedMs = 0;
		/** {@link #farmedMs} was added at the Jade pickup during the run, not at the start. */
		public boolean farmedAtJade = false;
		/** The first crystal's usual time put on the timer at the start. Part of {@link #totalMs}; 0 = none. */
		public long firstMs = 0;
		/** {@link #farmedMs} is one set's usual time, not time measured right before this run (3.1.2 could do that). */
		public boolean farmedIsSetTime = false;
	}

	/** True when a run can set best times: started by the current rules, complete, with details. */
	public static boolean countsForRecords(RunRecord r) {
		return r != null && r.totalMs >= 0 && r.startRule >= 1 && !r.incomplete && !isTimeOnly(r);
	}
	/** The fastest run with tool farming on its timer, or null: those are only compared with each other. */
	public RunRecord bestWithFarming() {
		RunRecord best = null;
		for (RunRecord r : runHistory) {
			if (comparable(r) && r.farmedMs > 0L && (best == null || r.totalMs < best.totalMs)) {
				best = r;
			}
		}
		return best;
	}

	/** A run whose only known detail is its time (from before full history was kept). */
	private static RunRecord timeOnly(long totalMs) {
		RunRecord r = new RunRecord();
		r.totalMs = totalMs;
		return r;
	}

	/** True for a run from before full details were kept: time only, no date, splits or loot. */
	public static boolean isTimeOnly(RunRecord r) {
		return r.finishedAt <= 0 && r.ids.isEmpty() && r.loot.isEmpty();
	}
	/** Every finished run, oldest first (no cap; kept in runs.json). */
	public transient List<RunRecord> runHistory = new ArrayList<>();
	/** Every finished run total, oldest first (no cap; kept in runs.json). */
	public transient List<Long> runTotals = new ArrayList<>();
	/** When run data changed and still needs writing (0 = nothing pending). */
	private transient long runsDirtyAt = 0L;
	/** Finished nucleus-run count (achievement progress). */
	public long completedRuns = 0;
	/** Achievement id -> highest unlocked tier index (0=bronze..4=netherite). */
	public Map<String, Integer> unlockedTiers = new HashMap<>();
	public int speedTimerX = 4;
	public int speedTimerY = 4;
	/** HUD text scale 0.5-3.0. */
	public float speedTimerScale = 1.0f;

	/** The timer start rule saved bests follow (see {@link RunRecord#startRule}). */
	public static final int TIMER_RULE = 1;
	/** The start rule the saved bests were set under (0 = before the first-crystal start). */
	public int timerRule = 0;
	/** The bests are from runs that include their first crystal's time (else from runs without it). */
	public boolean bestsWithFirst = false;

	/**
	 * Can this run hold the best times? Runs with their first crystal's time
	 * on the timer are longer, so they are only compared with each other. A
	 * run started by hand has that crystal in its time anyway.
	 */
	public boolean comparable(RunRecord r) {
		return countsForRecords(r) && (bestsWithFirst ? r.firstMs > 0L || r.startRule == 2 : r.firstMs <= 0L);
	}

	/** Follows the "first crystal" setting: rebuilds the bests when it changed. */
	public boolean useFirstTimes(boolean on) {
		if (bestsWithFirst == on) {
			return false;
		}
		bestsWithFirst = on;
		recomputeBests();
		return true;
	}

	/** The fastest run without any first-crystal time added (what achievements go by), or -1. */
	public long bestAloneMs() {
		long best = -1L;
		for (RunRecord r : runHistory) {
			if (countsForRecords(r) && (best < 0L || r.totalMs - r.firstMs < best)) {
				best = r.totalMs - r.firstMs;
			}
		}
		return best;
	}

	public void load() {
		if (!Files.exists(PATH)) {
			timerRule = TIMER_RULE;
			loadRuns();
			return;
		}
		try {
			String text = Files.readString(PATH, StandardCharsets.UTF_8);
			Type type = new TypeToken<SpeedrunStore>() {
			}.getType();
			SpeedrunStore loaded = GSON.fromJson(text, type);
			if (loaded == null) {
				return;
			}
			legacyRunData = null;
			try {
				// Older versions kept (capped) run data in this file: picked
				// up once below if runs.json doesn't exist yet.
				legacyRunData = GSON.fromJson(text, RunLog.class);
				com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
				if (obj.has("runHistory") && legacyRunData != null) {
					legacyRunData.runs = GSON.fromJson(obj.get("runHistory"),
						new TypeToken<List<RunRecord>>() {
						}.getType());
				}
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
			if (loaded.order != null && !loaded.order.isEmpty()) {
				// Keep known ids in saved order (dropping old splits like
				// "tool"); insert ids that are new since the save at their
				// default position: right after their nearest preceding
				// default neighbor.
				List<String> clean = new ArrayList<>();
				for (String id : loaded.order) {
					if (DEFAULT_ORDER.contains(id) && !clean.contains(id)) {
						clean.add(id);
					}
				}
				for (int i = 0; i < DEFAULT_ORDER.size(); i++) {
					String id = DEFAULT_ORDER.get(i);
					if (clean.contains(id)) {
						continue;
					}
					int pos = clean.size();
					for (int j = i - 1; j >= 0; j--) {
						int k = clean.indexOf(DEFAULT_ORDER.get(j));
						if (k >= 0) {
							pos = k + 1;
							break;
						}
					}
					clean.add(pos, id);
				}
				order = clean;
			}
			if (loaded.enabled != null) {
				enabled = new HashMap<>(loaded.enabled);
				keepEggSplit(loaded.order, enabled);
			}
			if (loaded.splitNames != null) {
				splitNames = new HashMap<>(loaded.splitNames);
			}
			bestTotalMs = loaded.bestTotalMs;
			if (loaded.bestSplits != null) {
				bestSplits = new HashMap<>(loaded.bestSplits);
			}
			if (loaded.bestSegments != null) {
				bestSegments = new HashMap<>(loaded.bestSegments);
			}
			loadRuns();
			// One-time repair: drop bogus sub-half-second bests, backfill
			// from surviving history where possible.
			for (String id : new ArrayList<>(bestSegments.keySet())) {
				Long v = bestSegments.get(id);
				if (v != null && v < 500L) {
					List<Long> hist = segmentHistory.get(id);
					if (hist == null || hist.isEmpty()) {
						bestSegments.remove(id);
					} else {
						long m = hist.get(0);
						for (long t : hist) {
							m = Math.min(m, t);
						}
						bestSegments.put(id, m);
					}
				}
			}
			if (loaded.bestRunSplits != null) {
				bestRunSplits = new HashMap<>(loaded.bestRunSplits);
			}
			if (loaded.gamblerDrops != null) {
				gamblerDrops = new HashSet<>(loaded.gamblerDrops);
			}
			if (loaded.alloyDrops != null) {
				alloyDrops = new ArrayList<>(loaded.alloyDrops);
			}
			if (loaded.epicBalDrops != null) {
				epicBalDrops = new ArrayList<>(loaded.epicBalDrops);
			}
			if (loaded.legendaryBalDrops != null) {
				legendaryBalDrops = new ArrayList<>(loaded.legendaryBalDrops);
			}
			if (loaded.unlockedFun != null) {
				unlockedFun = new HashSet<>(loaded.unlockedFun);
			}
			if (loaded.funRepeats != null) {
				funRepeats = new HashMap<>(loaded.funRepeats);
			}
			logoClicks = loaded.logoClicks;
			logoExplosions = loaded.logoExplosions;
			themeSwitches = loaded.themeSwitches;
			if (loaded.seasonsSeen != null) {
				seasonsSeen = new HashSet<>(loaded.seasonsSeen);
			}
			if (loaded.lobbyVisits != null) {
				lobbyVisits = new HashMap<>(loaded.lobbyVisits);
			}
			if (loaded.lobbyWaypoints != null) {
				lobbyWaypoints = new HashMap<>(loaded.lobbyWaypoints);
			}
			if (loaded.bundleStreaks != null) {
				bundleStreaks = new HashMap<>(loaded.bundleStreaks);
			}
			if (loaded.revealedHints != null) {
				revealedHints = new HashSet<>(loaded.revealedHints);
			}
			hintDay = loaded.hintDay;
		rngdleBestDay = loaded.rngdleBestDay;
		rngdleBestNum = loaded.rngdleBestNum;
		rngdleBestEp = loaded.rngdleBestEp;
		rngdleTestPurged = loaded.rngdleTestPurged;
		if (loaded.rngdleBests != null) {
			rngdleBests = new java.util.ArrayList<>(loaded.rngdleBests);
		}
		// One-time repair: the old rngdleTest command used to record to the board, so
		// drop the 777777 spam it left behind (test rolls never record now).
		boolean touched = false;
		if (!rngdleTestPurged) {
			rngdleTestPurged = true;
			touched = true;
			java.util.Iterator<String> it = rngdleBests.iterator();
			while (it.hasNext()) {
				String e = it.next();
				if (e != null && e.startsWith("777777|")) {
					it.remove();
				}
			}
			if (rngdleBestNum == 777777) {
				rngdleBestNum = 0;
				rngdleBestEp = 0;
			}
		}
		while (rngdleBests.size() > 100) {
			rngdleBests.remove(rngdleBests.size() - 1);
			touched = true;
		}
		if (touched) {
			save();
		}
			completedRuns = Math.max(0, loaded.completedRuns);
			if (loaded.unlockedTiers != null) {
				unlockedTiers = new HashMap<>(loaded.unlockedTiers);
			}
			speedTimerX = loaded.speedTimerX;
			speedTimerY = loaded.speedTimerY;
			if (loaded.speedTimerScale >= 0.5f && loaded.speedTimerScale <= 3.0f) {
				speedTimerScale = loaded.speedTimerScale;
			}
			copyCounters(loaded);
			timerRule = loaded.timerRule;
			bestsWithFirst = loaded.bestsWithFirst;
			if (applyTimerRule()) {
				NucleusMod.LOGGER.info("Run timer now starts at the first crystal: old best times no longer count as records");
				save();
			}
		} catch (Exception e) {
			NucleusMod.LOGGER.warn("Failed to read speedrun store: {}", e.getMessage());
		}
	}

	/**
	 * Tool farming time and the RNG meter from a loaded file. These were
	 * saved but never read back, so every game start forgot them (the RNG
	 * meter needed the menu again after each login).
	 */
	void copyCounters(SpeedrunStore loaded) {
		toolFarmMs = Math.max(0L, loaded.toolFarmMs);
		toolFarmSets = Math.max(0, loaded.toolFarmSets);
		toolFarmTools = Math.max(0, loaded.toolFarmTools);
		toolFarmToolMs = Math.max(0L, loaded.toolFarmToolMs);
		toolSetTimes = new ArrayList<>();
		if (loaded.toolSetTimes != null) {
			for (Long ms : loaded.toolSetTimes) {
				if (ms != null && ms > 0L) {
					addToolSet(ms);
				}
			}
		}
		rngXp = Math.max(-1L, loaded.rngXp);
		rngTarget = loaded.rngTarget;
		rngXpAtSync = Math.max(-1L, loaded.rngXpAtSync);
		rngXpPerRun = Math.max(0L, loaded.rngXpPerRun);
		rngSyncedAt = Math.max(0L, loaded.rngSyncedAt);
		rngRunsSinceSync = Math.max(0, loaded.rngRunsSinceSync);
	}

	/** Run data found in an old speedrun.json (moved to runs.json on first load). */
	private transient RunLog legacyRunData = null;

	/** Reads runs.json, or moves the old in-file run data over the first time. */
	private void loadRuns() {
		RunLog log = null;
		boolean migrate = false;
		if (Files.exists(RUNS_PATH)) {
			try {
				log = GSON.fromJson(Files.readString(RUNS_PATH, StandardCharsets.UTF_8), RunLog.class);
			} catch (Exception e) {
				NucleusMod.LOGGER.warn("Failed to read run history: {}", e.getMessage());
				// Keep the unreadable file for recovery and start fresh beside it.
				try {
					Files.move(RUNS_PATH, RUNS_PATH.resolveSibling("runs.broken-" + System.currentTimeMillis() + ".json"));
				} catch (IOException ex) {
					NucleusLog.ignored(ex);
				}
			}
		} else if (legacyRunData != null) {
			log = legacyRunData;
			migrate = true;
		}
		legacyRunData = null;
		runHistory = new ArrayList<>();
		runTotals = new ArrayList<>();
		segmentHistory = new HashMap<>();
		if (log == null) {
			return;
		}
		if (log.runs != null) {
			for (RunRecord r : log.runs) {
				if (r != null && r.totalMs >= 0) {
					if (r.ids == null) {
						r.ids = new ArrayList<>();
					}
					if (r.splits == null) {
						r.splits = new ArrayList<>();
					}
					if (r.segments == null) {
						r.segments = new ArrayList<>();
					}
					if (r.loot == null) {
						r.loot = new ArrayList<>();
					}
					runHistory.add(r);
				}
			}
		}
		if (log.runTotals != null) {
			for (Long t : log.runTotals) {
				if (t != null && t >= 0) {
					runTotals.add(t);
				}
			}
		}
		if (log.segmentHistory != null) {
			for (Map.Entry<String, List<Long>> e : log.segmentHistory.entrySet()) {
				if (e.getKey() != null && e.getValue() != null) {
					List<Long> clean = new ArrayList<>();
					for (Long t : e.getValue()) {
						if (t != null && t >= 500L) {
							clean.add(t);
						}
					}
					if (!clean.isEmpty()) {
						segmentHistory.put(e.getKey(), clean);
					}
				}
			}
		}
		// Older versions kept full details for only the latest 100 runs but every
		// run's time: bring the older ones back as time-only runs (no date,
		// splits or loot), oldest first, so Run History lists every run.
		int missing = runTotals.size() - runHistory.size();
		if (missing > 0) {
			List<RunRecord> older = new ArrayList<>(missing);
			for (int i = 0; i < missing; i++) {
				older.add(timeOnly(runTotals.get(i)));
			}
			runHistory.addAll(0, older);
			NucleusMod.LOGGER.info("Restored {} older runs (time only) into Run History", missing);
			if (!migrate) {
				runsDirtyAt = 1L;
				flushRuns(true);
			}
		}
		if (migrate) {
			NucleusMod.LOGGER.info("Moved {} runs into runs.json", runHistory.size());
			runsDirtyAt = 1L;
			flushRuns(true);
			save();
		}
	}

	/** Run data changed: written to runs.json shortly (see {@link #flushRuns}). */
	public void markRunsDirty() {
		runsDirtyAt = System.currentTimeMillis();
	}

	/**
	 * Writes runs.json if something changed: {@code force} writes now,
	 * otherwise only once 1.5s passed since the last change (a bundle's
	 * loot lines arrive one by one). Written to a temp file and swapped in,
	 * so a crash mid-write can't eat the history.
	 */
	public void flushRuns(boolean force) {
		if (runsDirtyAt == 0L || (!force && System.currentTimeMillis() - runsDirtyAt < 1500L)) {
			return;
		}
		runsDirtyAt = 0L;
		RunLog log = new RunLog();
		log.runs = runHistory;
		log.runTotals = runTotals;
		log.segmentHistory = segmentHistory;
		try {
			Files.createDirectories(RUNS_PATH.getParent());
			Path tmp = RUNS_PATH.resolveSibling("runs.json.tmp");
			Files.writeString(tmp, GSON_COMPACT.toJson(log), StandardCharsets.UTF_8);
			try {
				Files.move(tmp, RUNS_PATH, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
					java.nio.file.StandardCopyOption.ATOMIC_MOVE);
			} catch (IOException atomicFailed) {
				Files.move(tmp, RUNS_PATH, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			NucleusMod.LOGGER.warn("Failed to save run history: {}", e.getMessage());
			runsDirtyAt = System.currentTimeMillis();
		}
	}

	public void save() {
		try {
			Files.createDirectories(PATH.getParent());
			Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			NucleusMod.LOGGER.warn("Failed to save speedrun store: {}", e.getMessage());
		}
	}

	/**
	 * Resets all achievements (tiers, fun feats, gambler drops, alloy and
	 * Bal pet counts, completed-run counter). Run history, bests and
	 * averages are kept.
	 */
	public void resetAchievements() {
		unlockedFun = new HashSet<>();
		funRepeats = new HashMap<>();
		revealedHints = new HashSet<>();
		unlockedTiers = new HashMap<>();
		gamblerDrops = new HashSet<>();
		alloyDrops = new ArrayList<>();
		epicBalDrops = new ArrayList<>();
		legendaryBalDrops = new ArrayList<>();
		completedRuns = 0;
		save();
	}

	/** Resets settings to defaults; run records and achievements are kept. */
	public void resetSettings() {		order = new ArrayList<>(DEFAULT_ORDER);
		enabled = new HashMap<>();
		splitNames = new HashMap<>();
		speedTimerX = 4;
		speedTimerY = 4;
		speedTimerScale = 1.0f;
		save();
	}

	public boolean isEnabled(String id) {
		Boolean v = enabled.get(id);
		return v == null ? !OFF_BY_DEFAULT.contains(id) : v;
	}

	/**
	 * "Give egg" was on by default until 3.1.3: a save from then (its split
	 * list has no "key" yet) keeps it on unless it was switched off.
	 */
	static void keepEggSplit(List<String> savedOrder, Map<String, Boolean> enabled) {
		if (savedOrder != null && !savedOrder.isEmpty() && !savedOrder.contains("key")) {
			enabled.putIfAbsent("yolkar", true);
		}
	}

	public void setEnabled(String id, boolean value) {
		if ("place".equals(id)) {
			return;
		}
		enabled.put(id, value);
		save();
	}

	/** Enabled split ids in user order (snapshot for a run). */
	public List<String> enabledOrderedIds() {
		List<String> out = new ArrayList<>();
		for (String id : order) {
			if (isEnabled(id)) {
				out.add(id);
			}
		}
		return out;
	}

	/**
	 * Full run snapshot: user-ordered splits plus the locked "place all
	 * crystals" split at the end (always on — without it a run could never
	 * finish; position can never move; the start box is implicit and fixed).
	 */
	public List<String> runSnapshot() {
		List<String> out = enabledOrderedIds();
		if (!out.contains("place")) {
			out.add("place");
		}
		return out;
	}

	/**
	 * Automatic splits: rewrites the split order to the route just run.
	 * The slots of the splits that were done are refilled in the order
	 * they were done; splits that weren't (disabled, skipped, still open
	 * at the 5th placement) keep their places. Returns true if it changed.
	 */
	public boolean adoptRouteOrder(List<String> done) {
		List<String> route = new ArrayList<>();
		for (String id : done) {
			if (order.contains(id) && !route.contains(id)) {
				route.add(id);
			}
		}
		if (route.size() < 2) {
			return false;
		}
		List<String> next = new ArrayList<>(order);
		int r = 0;
		for (int i = 0; i < next.size(); i++) {
			if (route.contains(next.get(i))) {
				next.set(i, route.get(r++));
			}
		}
		if (next.equals(order)) {
			return false;
		}
		order = next;
		save();
		return true;
	}

	public void moveUp(String id) {
		int i = order.indexOf(id);
		if (i > 0) {
			order.set(i, order.get(i - 1));
			order.set(i - 1, id);
			save();
		}
	}

	public void moveDown(String id) {
		int i = order.indexOf(id);
		if (i >= 0 && i < order.size() - 1) {
			order.set(i, order.get(i + 1));
			order.set(i + 1, id);
			save();
		}
	}

	/**
	 * Records a finished run. Returns true if it is a new best total.
	 * Per-split bests (cumulative) and per-segment bests update independently.
	 * Segment history feeds per-split averages; the best run's splits are
	 * snapshotted for the history hover. Nothing is capped.
	 */
	public boolean submitRun(long totalMs, List<String> ids, List<Long> timesMs, List<Long> segmentMs,
		RunRecord record) {
		if (record != null && record.incomplete) {
			// Kept in the history (loot and profit count) but never a record.
			runTotals.add(totalMs);
			runHistory.add(record);
			save();
			markRunsDirty();
			flushRuns(true);
			return false;
		}
		boolean compares = record == null ? !bestsWithFirst : comparable(record);
		boolean newBest = compares && (bestTotalMs < 0 || totalMs < bestTotalMs);
		if (newBest) {
			bestTotalMs = totalMs;
			bestRunSplits.clear();
			for (int i = 0; i < ids.size() && i < timesMs.size(); i++) {
				bestRunSplits.put(ids.get(i), timesMs.get(i));
			}
		}
		for (int i = 0; compares && i < ids.size() && i < timesMs.size(); i++) {
			long t = timesMs.get(i);
			Long prev = bestSplits.get(ids.get(i));
			if (prev == null || t < prev) {
				bestSplits.put(ids.get(i), t);
			}
		}
		for (int i = 0; i < ids.size() && i < segmentMs.size(); i++) {
			long t = segmentMs.get(i);
			// Sub-half-second segments are bogus instant fires
			// (double-complete, mass-close on 5th place) — never records.
			if (t < 500L) {
				continue;
			}
			Long prev = bestSegments.get(ids.get(i));
			if (prev == null || t < prev) {
				bestSegments.put(ids.get(i), t);
			}
			segmentHistory.computeIfAbsent(ids.get(i), k -> new ArrayList<>()).add(t);
		}
		runTotals.add(totalMs);
		// Every total gets a run (time-only when the details are missing), so
		// runHistory and runTotals always line up.
		runHistory.add(record != null && record.totalMs >= 0 ? record : timeOnly(totalMs));
		save();
		markRunsDirty();
		flushRuns(true);
		return newBest;
	}

	/**
	 * One-time step when the timer's start rule changes: best times set
	 * under the old rule included the walk from the warp, so they stop
	 * counting as records (the runs stay in Run History, marked). Returns
	 * true when something changed. Achievements are left alone.
	 */
	public boolean applyTimerRule() {
		if (timerRule >= TIMER_RULE) {
			return false;
		}
		timerRule = TIMER_RULE;
		recomputeBests();
		return true;
	}

	/**
	 * Rebuilds the best total, the best run's splits and the best split and
	 * segment times from Run History, using only runs that count for
	 * records ({@link #countsForRecords}); a split's own time counts from all of them.
	 */
	public void recomputeBests() {
		bestTotalMs = -1;
		bestSplits = new HashMap<>();
		bestSegments = new HashMap<>();
		bestRunSplits = new HashMap<>();
		RunRecord best = null;
		for (RunRecord r : runHistory) {
			if (!countsForRecords(r)) {
				continue;
			}
			boolean compares = comparable(r);
			if (compares && (best == null || r.totalMs < best.totalMs)) {
				best = r;
			}
			for (int i = 0; compares && i < r.ids.size() && i < r.splits.size(); i++) {
				Long t = r.splits.get(i);
				Long prev = bestSplits.get(r.ids.get(i));
				if (t != null && (prev == null || t < prev)) {
					bestSplits.put(r.ids.get(i), t);
				}
			}
			for (int i = 0; i < r.ids.size() && i < r.segments.size(); i++) {
				Long t = r.segments.get(i);
				Long prev = bestSegments.get(r.ids.get(i));
				if (t != null && t >= 500L && (prev == null || t < prev)) {
					bestSegments.put(r.ids.get(i), t);
				}
			}
		}
		if (best != null) {
			bestTotalMs = best.totalMs;
			for (int i = 0; i < best.ids.size() && i < best.splits.size(); i++) {
				bestRunSplits.put(best.ids.get(i), best.splits.get(i));
			}
		}
	}

	/**
	 * Deletes run {@code index} (in {@link #runHistory}) for good: its time,
	 * its split times in the averages, and the bests are rebuilt without it.
	 * Achievements stay as they are. Returns the removed run, or null.
	 */
	public RunRecord removeRun(int index) {
		if (index < 0 || index >= runHistory.size()) {
			return null;
		}
		int totalsIndex = index + (runTotals.size() - runHistory.size());
		RunRecord r = runHistory.remove(index);
		if (totalsIndex >= 0 && totalsIndex < runTotals.size()) {
			runTotals.remove(totalsIndex);
		}
		if (!r.incomplete) {
			for (int i = 0; i < r.ids.size() && i < r.segments.size(); i++) {
				List<Long> hist = segmentHistory.get(r.ids.get(i));
				if (hist != null) {
					hist.remove(r.segments.get(i));
					if (hist.isEmpty()) {
						segmentHistory.remove(r.ids.get(i));
					}
				}
			}
		}
		recomputeBests();
		save();
		markRunsDirty();
		flushRuns(true);
		return r;
	}

	/**
	 * Mean segment duration for a split across finished runs (-1 when empty).
	 */
	public long segmentAverageMs(String id) {
		List<Long> hist = segmentHistory.get(id);
		if (hist == null || hist.isEmpty()) {
			return -1;
		}
		long sum = 0;
		for (long t : hist) {
			sum += t;
		}
		return sum / hist.size();
	}

	/**
	 * Trimmed-mean run average, excluding the fastest 1% and slowest 1%.
	 * With few runs that rounds to zero, so drop a single fastest + slowest
	 * instead (never dropping below one remaining run) — same outlier
	 * protection at any sample size. Returns -1 when empty.
	 */
	public long trimmedAverageMs() {
		List<Long> sorted = new ArrayList<>();
		if (runHistory.size() == runTotals.size()) {
			// Incomplete runs (impossible times) stay out of the average.
			for (int i = 0; i < runTotals.size(); i++) {
				if (!runHistory.get(i).incomplete) {
					sorted.add(runTotals.get(i));
				}
			}
		} else {
			sorted.addAll(runTotals);
		}
		int n = sorted.size();
		if (n == 0) {
			return -1;
		}
		sorted.sort(Long::compare);
		int drop = n >= 3 ? Math.max(1, (int) Math.round(n * 0.01)) : 0;
		drop = Math.min(drop, (n - 1) / 2);
		List<Long> trimmed = sorted.subList(drop, n - drop);
		long sum = 0;
		for (long t : trimmed) {
			sum += t;
		}
		return sum / trimmed.size();
	}

	/** Every saved run's time added up. */
	public long totalRunMs() {
		long sum = 0L;
		for (Long t : runTotals) {
			sum += t == null ? 0L : Math.max(0L, t);
		}
		return sum;
	}

	/** A long time as "50h 12m", or "42m" under an hour. */
	public static String hours(long ms) {
		long min = Math.max(0L, ms) / 60_000L;
		return min < 60 ? min + "m" : String.format(java.util.Locale.ROOT, "%,dh %02dm", min / 60, min % 60);
	}

	public static String fmt(long ms) {
		if (ms < 0) {
			return "--:--.-";
		}
		long totalTenths = ms / 100;
		long m = totalTenths / 600;
		long s = (totalTenths / 10) % 60;
		long t = totalTenths % 10;
		return m + ":" + String.format("%02d", s) + "." + t;
	}
}
