package com.nucleus;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Field initializers are the defaults: Gson builds through the no-arg
 * constructor, so keys missing from the file keep them, and reset() just
 * copies a fresh instance.
 */
public class NucleusConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static final Path CONFIG_PATH = FabricLoader.getInstance()
		.getConfigDir()
		.resolve("nucleus")
		.resolve("nucleus.json");

	// --- Waypoints ---
	// Old configs stored this as "madoBrickEnabled"; still read so the setting carries over.
	@SerializedName(value = "reap3rEnabled", alternate = {"madoBrickEnabled"})
	public boolean reap3rEnabled = true;
	/** Automatic temple waypoints (from both Door Guardians) vs manual hotkey. */
	/** Off by default (rule-safe): auto mode places waypoints from NPC detection. */
	public boolean templeAutoPlace = false;
	public boolean waypointsThroughWalls = true;
	public boolean waypointText = false;
	/** Link lines WP1 -> WP2 -> WP3 (jungle temple waypoints only). */
	public boolean templeLinkLines = false;
	public boolean showWaypoint1 = true;
	public boolean showWaypoint2 = true;
	public boolean showWaypoint3 = true;
	/** Outline thickness for the waypoint block highlight. */
	public float waypointOutlineWidth = 3.0f;
	/** ARGB colors for the three waypoints. */
	public int waypoint1Color = 0xFF55FFFF;
	public int waypoint2Color = 0xFF55FF55;
	public int waypoint3Color = 0xFFFFAA00;

	// --- Custom waypoint (under player feet, shares line settings above) ---
	public boolean showCustomWaypoint = true;
	public int customWaypointColor = 0xFFFFFFFF;
	/** Dims waypoints past etherwarp range (61 blocks) so range reads at a glance. */
	public boolean waypointDimBeyondEtherwarp = true;

	// --- Bal timer (Crystal Hollows) ---
	public boolean balTimerEnabled = false;
	/** "Bal: spawned/despawned/ded" line, drawn with the Bal timer HUD. */
	public boolean balDetectorEnabled = false;
	/** Quick celebration (rarity + 3D pop) when a Bal pet drops. */
	public boolean balPetAnimEnabled = true;
	/** Run profit: you hand Professor Robot a Precursor Apparatus instead of the 6 parts. */
	public boolean nucleusUsesApparatus = false;
	public int balTimerX = 10;
	public int balTimerY = 80;
	/** HUD text scale 0.5-3.0. */
	public float balTimerScale = 1.0f;

	// --- Lobby day display (sidebar date, anywhere) ---
	public boolean lobbyDayEnabled = false;
	public int lobbyDayX = 10;
	public int lobbyDayY = 100;
	public float lobbyDayScale = 1.0f;

	// --- Scavenger tool tracker (Mines of Divan) ---
	public boolean scavengerEnabled = false;
	public int scavengerX = 10;
	public int scavengerY = 120;
	public float scavengerScale = 1.0f;
	/** Tracker rate line: false = tools/hour, true = sets/hour. */
	public boolean scavengerSetsPerHour = false;

	/**
	 * Coins per hour counts the time spent farming one set of Scavenged
	 * tools per run (every run uses a set for the Jade Crystal).
	 */
	public boolean profitCountsToolFarming = true;
	/** Your own time per tool set in seconds; 0 = use the measured average. */
	public int toolSetSeconds = 0;
	/**
	 * Random rolls per loot bundle for the drops page's luck view, in
	 * hundredths (1700 = 17). 0 = Auto: measured from your own bundles.
	 */
	public int bundleRolls = 0;

	// --- Terror (Hydra Strike) armor stacks (Crimson Isles) ---
	public boolean terrorStacksEnabled = false;
	public int terrorStacksX = 10;
	public int terrorStacksY = 140;
	public float terrorStacksScale = 2.0f;
	/** Pre-versioning flag for migration 1; read from old files, never written. */
	public Boolean terrorStacksScaleBumped;

	// --- Divan chest locator (Mines of Divan, packet-driven) ---
	public boolean divanChestEnabled = false;
	public boolean divanChestText = true;
	/** Divan chest locator: a line from the crosshair to the treasure. */
	public boolean divanTracer = true;
	/** Divan chest locator: box, line and label show through blocks. */
	public boolean divanThroughWalls = true;
	/** Divan chest locator: a sound as soon as it marks the chest (once per treasure). */
	public boolean divanFoundSound = true;
	/** Hide the "You found X with your Metal Detector!" chat lines (the mod still reads them). */
	public boolean hideDetectorFinds = false;
	/** Hide [NPC] chat lines in the Crystal Hollows (the mod still reads them). */
	public boolean hideNpcDialogue = false;
	/** Hide the crystal found, placed and "not found yet" chat lines (the mod still reads them). */
	public boolean hideCrystalChat = false;
	/** Hide "A magical force surrounding this area prevents you from breaking blocks!". */
	public boolean hideNoBreakChat = false;
	/** Take King Yolkar's Goblin Egg off each run's profit (off: you get it yourself). */
	public boolean costGoblinEgg = false;
	/**
	 * When you farm the Scavenged tools. "before": the time per tool set
	 * (your own, else the measured average) goes on the run timer at the
	 * Jade pickup. "during": it's on the timer already, so nothing is added.
	 * Either way a run that starts with Jade starts with that time.
	 */
	public String runToolTime = "during";
	/** The on/off switch runToolTime replaced (test builds only); read from old files, never written. */
	public Boolean runTimerAddsFarming;
	/** Add the first crystal's usual time to the run timer, which only starts at its pickup. */
	public boolean firstCrystalTime = true;
	/** Run History and the finish line show run times with the tool farming before the run added. */
	public boolean runTimesWithTools = false;
	/** Which Minecraft sound that is (its id). */
	public String divanFoundSoundId = "minecraft:block.note_block.pling";
	/** Volume of the chest found sound, 0-200 % (0 silences it). */
	public int divanFoundSoundVolume = 80;
	/** Chest found sound: play this .wav file instead of the Minecraft sound. */
	public boolean divanFoundCustomEnabled = false;
	public String divanFoundCustomPath = "";
	/** Mutes the metal-detector harp ding while the detector is held. */
	public boolean divanMuteDetector = false;
	/**
	 * Lucky roll mini-game (RNGdle) on completed scavenged tool sets. Off
	 * by default for new installs: it's just for fun. Saved configs keep
	 * their value.
	 */
	public boolean rngdleEnabled = false;
	/** RNGdle dopamine sound volume 0-200 percent. */
	public int rngdleVolume = 100;
	/** RNGdle card top-left (-1 = centered); scale 0.5-3.0. */
	public int rngdleHudX = -1;
	public int rngdleHudY = -1;
	public float rngdleHudScale = 1.0f;
	/** Shows a short "how earned" hint under each RNGdle badge. */
	public boolean rngdleShowDescriptions = false;
	/** Auto-screenshots top 1% (Mythic) RNGdle rolls. */
	public boolean rngdleAutoScreenshot = false;
	public int divanChestColor = 0xFF55FF55;

	// --- Hollows alerts ---
	/** Wrong-pet warning in the Mines without the Mole (needs Pet tab widget). */
	public boolean petAlertEnabled = false;
	public boolean lowToolsAlertEnabled = false;
	/** Alert position as an offset from screen center (keeps centered on resize). */
	public int alertOffX = 0;
	public int alertOffY = -70;
	public float alertScale = 1.0f;

	// --- Objective sounds ---
	/** Master toggle: false = nothing ever plays, true = every enabled trigger plays. */
	public boolean objectiveSoundOn = true;
	/** Objective sound volume 0-200 percent. */
	public int objectiveSoundVolume = 80;
	/** Achievement unlock jingle volume 0-200 percent. */
	public int achievementVolume = 80;
	/**
	 * When true, vanilla mod sounds play straight to the OS mixer (ignoring
	 * Minecraft's volume sliders). When false, everything goes through the
	 * vanilla mixer (Master + category sliders apply). Off by default.
	 */
	public boolean bypassMinecraftVolume = false;
	/** Minecraft sound id, e.g. "minecraft:block.bone_block.place". */
	public String objectiveSoundId = "minecraft:block.bone_block.place";
	public boolean customSoundEnabled = false;
	public String customSoundPath = "";
	/**
	 * A folder with the player's own .wav files ("" = none). When set, every
	 * custom sound file row offers its sounds in a drop-down.
	 */
	public String soundsFolder = "";

	// --- Mob highlights (colors follow the speedrun splits) ---
	public boolean mobHighlightEnabled = false;
	/** Quest NPC boxes show through blocks (the NPC boxes themselves stay off by default). */
	public boolean npcThroughWalls = true;

	// --- Jackpot rare-drop animation ---
	public boolean jackpotEnabled = true;
	/** Jackpot sound volume 0-200 percent (OS mixer: ignores Minecraft's sliders). */
	public int jackpotVolume = 100;
	/** First-part speed percent 50-200: feature text, spin-power and luck (100 = normal). */
	public int jackpotSpeedEarlyPct = 100;
	/** Second-part speed percent 50-200: the wheel spin (100 = normal). */
	public int jackpotSpeedWheelPct = 100;
	/** Third-part speed percent 50-200: the celebration screen (100 = normal). */
	public int jackpotSpeedCelebPct = 100;

	/** 1-in-N odds for the consolation lottery on bundle loot lines. */
	public int jackpotOddsJaderald = 3;
	public int jackpotOddsFragment = 8;
	public int jackpotOddsMixture = 3;
	public int jackpotOddsFlawless = 1;
	/** Precious Pearl wheel spin odds, 1-in-N (1 = every pearl spins). */
	public int jackpotOddsPearl = 1;
	/** Ends the reveal about a second after the counter locks instead of the full celebration. */
	public boolean jackpotShortReveal = false;

	// --- Profit HUD (Crystal Hollows) ---
	public boolean profitHudEnabled = true;
	/** Profit HUD: one more line with the Crystal Nucleus RNG meter. */
	public boolean rngMeterHudLine = true;
	/** The mod's info HUDs hide while a menu (inventory, chest...) is open. */
	public boolean hideHudsInMenus = false;
	/** The mod's info HUDs hide while the player list (Tab) is held. */
	public boolean hideHudsOnTab = false;
	/**
	 * RNG meter goal: the drop the mod tracks progress to (item id), even
	 * when nothing is selected in Hypixel's menu. Empty: the selected drop.
	 */
	public String rngGoal = "";
	/** Own RNG meter HUD (Crystal Hollows), movable like the others. */
	public boolean rngHudEnabled = false;
	/** A chat note after every 50 runs without opening Hypixel's RNG Meter menu. */
	public boolean rngSyncReminder = true;
	public int rngHudX = 10;
	public int rngHudY = 250;
	public float rngHudScale = 1.0f;
	/** Daily run goal HUD ("10 runs today"). */
	public boolean runGoalEnabled = false;
	public int runGoal = 10;
	public int runGoalHudX = 10;
	public int runGoalHudY = 305;
	public float runGoalHudScale = 1.0f;
	public int profitHudX = 10;
	public int profitHudY = 180;
	public float profitHudScale = 1.0f;

	/** Zoom level percent 0-100 for the wheel finale (0 = off). */
	public int jackpotZoomPct = 50;

	/** Black box over chat loot during the pre-reveal stages. */
	public boolean hideBundle = false;

	/** Test-animation drop: random, alloy, claw, jade, jaderald, fragment, mixture. */
	public String jackpotPreview = "random";

	/** Timer background tint 0-100 (Bal + speedrun HUD text boxes). */
	public int timerBg = 50;

	/** When true the mod sends no chat messages at all. */
	public boolean quietChat = false;

	/** A random tip under the settings menu when it opens. */
	public boolean showTips = true;

	/** Master switch for the crystal-run speedrun timer. */
	public boolean speedrunEnabled = true;

	/**
	 * What happens to a running run when you leave the Crystal Hollows
	 * (warp out, lobby change, disconnect): 0 = it ends right away,
	 * 1 = the clock keeps counting and the run ends if you're not back
	 * within a minute, 2 = the clock pauses and the run ends if you're not
	 * back within a minute.
	 */
	public int runLeaveRule = 1;

	/** Prints a lobby run summary in chat when leaving a lobby with 2+ runs. */
	public boolean lobbySummary = true;

	/** Splits fire in any order; the split order follows the route of the last run. */
	public boolean autoSplits = true;

	/** Splits list (times + diff vs best run) under the speedrun timer. */
	public boolean showSplitsHud = true;

	/** SAFE MODE: blocks every /warp except /warp nucleus|cn. */
	public boolean safeMode = false;
	/** Config menu theme id (see MenuTheme); locked themes fall back to "space". */
	public String menuTheme = "space";
	/** The jackpot wheel's theme (rim, pegs, glow): "" = the same as {@link #menuTheme}, else a theme id. */
	public String wheelTheme = "";
	/** Gambling wheel sound pack id (see SoundPack). */
	public String gambleSoundPack = "classic";
	/**
	 * Extra volume per sound pack, 0-200 percent, on top of the jackpot
	 * volume (pack id -&gt; percent; packs not listed play at 100).
	 */
	public java.util.Map<String, Integer> soundPackVolume = new java.util.HashMap<>();
	/**
	 * The player's own item prices (SkyBlock item id -&gt; coins each), used
	 * instead of market prices, e.g. for items they keep instead of sell.
	 */
	public java.util.Map<String, Long> customPrices = new java.util.HashMap<>();
	/**
	 * How bazaar loot is valued: "sellOffer" (the cheapest sell offer, what
	 * listing it earns; the old behaviour) or "instaSell" (the best buy
	 * order, what selling it right away earns).
	 */
	public String lootPriceMode = "sellOffer";
	/**
	 * How bazaar run costs are priced: "instaBuy" (the cheapest sell offer,
	 * buying right away; the old behaviour) or "buyOrder" (the best buy
	 * order, buying with an order and waiting).
	 */
	public String costPriceMode = "instaBuy";
	/** Theme colours, light bands and particles behind the gambling animation. */
	public boolean themedWheelFx = true;
	/**
	 * Holiday touches in the menu (snow at Christmas, bats at Halloween...):
	 * "real" follows your computer's date, "skyblock" the SkyBlock calendar,
	 * "off" shows none, and a season name (see MenuSeason) always shows that one.
	 */
	public String seasonMode = "real";
	/** The on/off switch seasonMode replaced; read from old files, never written. */
	public Boolean seasonalEffects;
	/** Warn on entering a Hollows lobby you were already in, or one over 2 weeks old. */
	public boolean badLobbyAlertEnabled = true;
	/** Waypoints come back when you rejoin a Hollows lobby you set them in. */
	public boolean keepWaypointsOnRejoin = true;

	/** Auto safe mode: switches safe mode on after N runs in one lobby. */
	public boolean autoSafeMode = false;

	/** Finished runs in one lobby before auto safe mode triggers (1-20). */
	public int autoSafeModeRuns = 3;

	/** Warns when the tab Info widget can't be found (dismissable in chat). */
	public boolean tabWarnEnabled = true;

	// --- Objective sound triggers (Sounds settings; all on by default) ---
	public boolean soundYolkar = true;
	public boolean soundCrystal = true;
	public boolean soundApparatus = true;
	public boolean soundTool = true;
	public boolean soundKey = true;
	public boolean soundBal = true;
	public boolean soundPlace = true;
	public boolean soundChest = true;

	/**
	 * Each run step's own sound, by trigger id (crystal, place, tool, chest,
	 * yolkar, apparatus, bal, key). A step without an entry, or with
	 * {@code own} off, plays the shared run sound as before.
	 */
	public java.util.Map<String, TriggerSound> triggerSounds = new java.util.HashMap<>();

	/** One run step's own sound settings. */
	public static final class TriggerSound {
		/** Off: this step plays the shared run sound. */
		public boolean own = false;
		public String soundId = "minecraft:block.bone_block.place";
		public boolean customFile = false;
		public String filePath = "";
		/** 0-200 %. */
		public int volume = 80;
	}

	/** The step's own sound entry, made from the shared run sound when missing. */
	public TriggerSound triggerSound(String id) {
		if (triggerSounds == null) {
			triggerSounds = new java.util.HashMap<>();
		}
		return triggerSounds.computeIfAbsent(id, k -> {
			TriggerSound t = new TriggerSound();
			t.soundId = objectiveSoundId;
			t.customFile = customSoundEnabled;
			t.filePath = customSoundPath == null ? "" : customSoundPath;
			t.volume = objectiveSoundVolume;
			return t;
		});
	}

	/** Pre-versioning flag for migration 2; read from old files, never written. */
	public Boolean ruleSafeDefaultsApplied;

	/** The schema version this build writes; see {@link #migrate()}. */
	public static final int CONFIG_VERSION = 5;
	/** Version of the loaded file. Files from before versioning read as 0. */
	public int configVersion = 0;

	/** Restores every setting to defaults (records like run history live elsewhere). */
	public void reset() {
		copyFrom(new NucleusConfig());
		configVersion = CONFIG_VERSION;
		save();
	}

	public void load() {
		if (!Files.exists(CONFIG_PATH)) {
			configVersion = CONFIG_VERSION;
			return;
		}
		try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
			NucleusConfig loaded = GSON.fromJson(reader, NucleusConfig.class);
			if (loaded != null) {
				loaded.migrate();
				loaded.sanitize();
				copyFrom(loaded);
			}
		} catch (IOException | JsonParseException e) {
			NucleusMod.LOGGER.warn("Failed to read Nucleus config: {}", e.getMessage());
		}
	}

	public void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			Files.writeString(CONFIG_PATH, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			NucleusMod.LOGGER.warn("Failed to save Nucleus config: {}", e.getMessage());
		}
	}

	/**
	 * Brings a file written by an older version up to {@link #CONFIG_VERSION},
	 * one numbered step at a time. Each step runs once: the version is saved
	 * with the config. To add a step, raise CONFIG_VERSION and add the next
	 * {@code if (configVersion < N)} block. Files from before versioning
	 * (version 0) still carry the old per-migration flags, which decide
	 * whether steps 1 and 2 already ran.
	 */
	void migrate() {
		if (configVersion < 1 && !Boolean.TRUE.equals(terrorStacksScaleBumped)) {
			// 1.4.0: the Terror stacks overlay's 1x default became 2x.
			terrorStacksScale = new NucleusConfig().terrorStacksScale;
		}
		if (configVersion < 2 && !Boolean.TRUE.equals(ruleSafeDefaultsApplied)) {
			// 3.0.0: rule-risky automation is switched off once.
			templeAutoPlace = false;
		}
		if (configVersion < 3 && Boolean.FALSE.equals(seasonalEffects)) {
			// 3.0.0: the holiday effects switch became a mode; off stays off.
			seasonMode = "off";
		}
		if (configVersion < 4 && Boolean.TRUE.equals(runTimerAddsFarming)) {
			// 3.1.2: the "I farm tools during the run" switch became a choice.
			runToolTime = "farmed";
		}
		if (configVersion < 5) {
			// 3.1.3: three choices became two; both that added time are "before".
			runToolTime = "farmed".equals(runToolTime) || "set".equals(runToolTime) ? "before" : "during";
		}
		runTimerAddsFarming = null;
		terrorStacksScaleBumped = null;
		ruleSafeDefaultsApplied = null;
		seasonalEffects = null;
		configVersion = CONFIG_VERSION;
	}

	/** Out-of-range or hand-broken values fall back to their defaults. */
	void sanitize() {
		NucleusConfig d = new NucleusConfig();
		if (!(waypointOutlineWidth > 0.1f && waypointOutlineWidth <= 10.0f)) {
			waypointOutlineWidth = d.waypointOutlineWidth;
		}
		if (customWaypointColor == 0) {
			customWaypointColor = d.customWaypointColor;
		}
		// 0 is unset; the old orange default migrates to green.
		if (divanChestColor == 0 || divanChestColor == 0xFFFFAA00) {
			divanChestColor = d.divanChestColor;
		}
		if (toolSetSeconds < 0 || toolSetSeconds > 3 * 3600) {
			toolSetSeconds = d.toolSetSeconds;
		}
		if (bundleRolls != 0 && (bundleRolls < 1400 || bundleRolls > 2400)) {
			bundleRolls = d.bundleRolls;
		}
		if (runLeaveRule < 0 || runLeaveRule > 2) {
			runLeaveRule = d.runLeaveRule;
		}
		if (!"before".equals(runToolTime)) {
			runToolTime = d.runToolTime;
		}
		if (seasonMode == null || seasonMode.isBlank()) {
			seasonMode = d.seasonMode;
		}
		balTimerScale = scale(balTimerScale);
		lobbyDayScale = scale(lobbyDayScale);
		scavengerScale = scale(scavengerScale);
		terrorStacksScale = scale(terrorStacksScale);
		profitHudScale = scale(profitHudScale);
		rngHudScale = scale(rngHudScale);
		runGoalHudScale = scale(runGoalHudScale);
		if (runGoal < 1 || runGoal > 50) {
			runGoal = 10;
		}
		if (rngGoal == null) {
			rngGoal = "";
		}
		rngdleHudScale = scale(rngdleHudScale);
		alertScale = scale(alertScale);
		rngdleVolume = range(rngdleVolume, 0, 200, d.rngdleVolume);
		objectiveSoundVolume = range(objectiveSoundVolume, 0, 200, d.objectiveSoundVolume);
		divanFoundSoundVolume = range(divanFoundSoundVolume, 0, 200, d.divanFoundSoundVolume);
		achievementVolume = range(achievementVolume, 0, 200, d.achievementVolume);
		jackpotVolume = range(jackpotVolume, 0, 200, d.jackpotVolume);
		if (soundPackVolume == null) {
			soundPackVolume = new java.util.HashMap<>();
		}
		soundPackVolume.replaceAll((k, v) -> v == null ? 100 : range(v, 0, 200, 100));
		if (customPrices == null) {
			customPrices = new java.util.HashMap<>();
		}
		customPrices.values().removeIf(v -> v == null || v < 0L);
		if (wheelTheme == null) {
			wheelTheme = "";
		}
		if (!"instaSell".equals(lootPriceMode)) {
			lootPriceMode = d.lootPriceMode;
		}
		if (!"buyOrder".equals(costPriceMode)) {
			costPriceMode = d.costPriceMode;
		}
		jackpotSpeedEarlyPct = range(jackpotSpeedEarlyPct, 50, 200, d.jackpotSpeedEarlyPct);
		jackpotSpeedWheelPct = range(jackpotSpeedWheelPct, 50, 200, d.jackpotSpeedWheelPct);
		jackpotSpeedCelebPct = range(jackpotSpeedCelebPct, 50, 200, d.jackpotSpeedCelebPct);
		jackpotOddsJaderald = range(jackpotOddsJaderald, 1, 1_000_000, d.jackpotOddsJaderald);
		jackpotOddsFragment = range(jackpotOddsFragment, 1, 1_000_000, d.jackpotOddsFragment);
		jackpotOddsMixture = range(jackpotOddsMixture, 1, 1_000_000, d.jackpotOddsMixture);
		jackpotOddsFlawless = range(jackpotOddsFlawless, 1, 1_000_000, d.jackpotOddsFlawless);
		jackpotOddsPearl = range(jackpotOddsPearl, 1, 1_000_000, d.jackpotOddsPearl);
		jackpotZoomPct = range(jackpotZoomPct, 0, 100, d.jackpotZoomPct);
		timerBg = range(timerBg, 0, 100, d.timerBg);
		autoSafeModeRuns = range(autoSafeModeRuns, 1, 20, d.autoSafeModeRuns);
		if (divanFoundSoundId == null || divanFoundSoundId.isBlank()) {
			divanFoundSoundId = d.divanFoundSoundId;
		}
		if (objectiveSoundId == null || objectiveSoundId.isBlank()) {
			objectiveSoundId = d.objectiveSoundId;
		}
		if (triggerSounds == null) {
			triggerSounds = new java.util.HashMap<>();
		}
		triggerSounds.values().removeIf(java.util.Objects::isNull);
		for (TriggerSound t : triggerSounds.values()) {
			if (t.soundId == null || t.soundId.isBlank()) {
				t.soundId = d.objectiveSoundId;
			}
			if (t.filePath == null) {
				t.filePath = "";
			}
			t.volume = range(t.volume, 0, 200, 80);
		}
		if (divanFoundCustomPath == null) {
			divanFoundCustomPath = d.divanFoundCustomPath;
		}
		if (customSoundPath == null) {
			customSoundPath = d.customSoundPath;
		}
		if (soundsFolder == null || soundsFolder.length() > 260) {
			soundsFolder = "";
		}
		jackpotPreview = jackpotPreview == null || jackpotPreview.isBlank()
			? d.jackpotPreview : jackpotPreview.trim().toLowerCase();
	}

	private static float scale(float v) {
		return v >= 0.5f && v <= 3.0f ? v : 1.0f;
	}

	private static int range(int v, int min, int max, int fallback) {
		return v >= min && v <= max ? v : fallback;
	}

	private void copyFrom(NucleusConfig src) {
		for (Field f : NucleusConfig.class.getDeclaredFields()) {
			if (Modifier.isStatic(f.getModifiers())) {
				continue;
			}
			try {
				f.set(this, f.get(src));
			} catch (IllegalAccessException e) {
				NucleusMod.LOGGER.warn("Config field {} not copied", f.getName());
			}
		}
	}
}
