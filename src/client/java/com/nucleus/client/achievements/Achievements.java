package com.nucleus.client.achievements;

import com.nucleus.NucleusLog;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import static com.nucleus.client.achievements.AchievementScanner.*;
import static com.nucleus.client.achievements.AchievementText.*;
import static com.nucleus.client.achievements.AchievementList.*;
import com.nucleus.client.ui.MenuSeason;
import com.nucleus.client.ChatLines;
import com.nucleus.client.ModChat;
import com.nucleus.client.bal.BalPetDrop;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.hollows.NpcTradeWatch;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.runs.ObjectiveSounds;
import com.nucleus.client.sound.SystemAudio;

/**
 * Flat achievement system: every achievement is its own row with a
 * difficulty tier. No groups, no shared progress bars.
 *
 * <p>Tiers: Easy, Medium, Challenging, Hard, Very Hard, Impossible (red,
 * reserved for the absurdly rare).
 */
public final class Achievements {

	/** Old bundle drop ids -> new split entries (kept for JackpotDetector). */
	static final Map<String, String> GAMBLER_IDS = Map.of(
		"fragment", "g_fragment",
		"jaderald", "g_jaderald",
		"claw", "g_claw",
		"alloy", "g_alloy",
		"jade", "g_jade");

	static final long OWN_ALLOY_WINDOW_MS = 60_000L;
	static final long WITNESS_DELAY_MS = 10_000L;
	static final long GOOD_SESSION_WINDOW_MS = 10L * 3600_000L;

	static long lastOwnAlloyAt = 0L;
	static long witnessCandidateAt = 0L;
	static int tickCount = 0;
	static Map<String, Integer> lastEggCounts = new HashMap<>();
	/** Last time Yolkar's success dialogue was seen (blue-egg fix). */
	static long lastYolkarAt = 0L;
	/** Last time ANY Yolkar dialogue was seen (stench-sound failsafe). */
	static long lastYolkarTalkAt = 0L;
	/**
	 * Bal pet obtain line ("[VIP+] Name has obtained [Lvl. 1] LEGENDARY
	 * Bal!"): lobby-wide, so the name must be ours. Rarity rides inline.
	 */
	static final Pattern BAL_OBTAINED = Pattern.compile(
		"^(?:\\[[^\\]]+\\]\\s*)*([a-z0-9_]{3,16})\\s+has obtained\\s+\\[lvl\\.?\\s*\\d+\\]\\s*(epic|legendary)\\s+bal!");
	/** Lifetime total in a DONE achievement progress line ("(3,414)"). */
	static final Pattern ACH_PROGRESS_TOTAL = Pattern.compile("\\(([0-9,]+)\\)");
	/** Where to go so the run count can sync (shown when no menu is open). */
	public static final String SYNC_RUNS_HINT =
		"Go to skyblock menu -> Stats & Equipment -> Skyblock Achievements -> Tiered Achievements to sync your run count!";
	static boolean migrated = false;

	private Achievements() {
	}

	public static boolean isUnlocked(String id) {
		return NucleusMod.SPEEDRUN.unlockedFun.contains(id);
	}

	/** Menu achievements (logo, themes, seasons): always visible, never hidden behind hints. */
	public static boolean isLogoEntry(Entry e) {
		String id = e.id();
		return id.startsWith("logo") || id.equals("kaboom") || id.equals("phoenix") || id.equals("decorator")
			|| id.equals("seasons");
	}

	/** Current count for counter achievements (logo clicks, explosions...), or -1 if it isn't one. */
	public static long counterValue(Entry e) {
		var st = NucleusMod.SPEEDRUN;
		return switch (e.id()) {
			case "logo10", "logo100", "logo1000" -> st.logoClicks;
			case "phoenix" -> st.logoExplosions;
			case "decorator" -> st.themeSwitches;
			case "seasons" -> st.seasonsSeen.size();
			default -> -1L;
		};
	}

	static String counterUnit(Entry e) {
		return switch (e.id()) {
			case "phoenix" -> "explosions";
			case "decorator" -> "switches";
			case "seasons" -> "seasons";
			default -> "clicks";
		};
	}

	static void checkCounter(String id) {
		Entry e = entryById(id);
		if (e != null && !isUnlocked(id) && counterValue(e) >= e.threshold()) {
			unlockFun(id);
		}
	}

	/** A theme was picked in the menu (a different one than before). */
	public static void onThemeSwitched() {
		NucleusMod.SPEEDRUN.themeSwitches++;
		checkCounter("decorator");
		NucleusMod.SPEEDRUN.save();
	}

	/** The menu opened: remember today's season (by date, whatever the toggle says). */
	public static void onMenuOpened() {
		MenuSeason.Season s = MenuSeason.today();
		if (s != MenuSeason.Season.NONE && NucleusMod.SPEEDRUN.seasonsSeen.add(s.name())) {
			checkCounter("seasons");
			NucleusMod.SPEEDRUN.save();
		}
	}

	/** The wheel came to rest on a slice next to Divan's Alloy (real spins only). */
	public static void onWheelNextToAlloy() {
		unlockFun("ouch");
	}

	/** Menu logo clicked (from the config screen); {@code exploded} = this click blew it up. */
	public static void onLogoClick(boolean exploded) {
		long clicks = ++NucleusMod.SPEEDRUN.logoClicks;
		boolean save = clicks % 10 == 0;
		for (Entry e : ENTRIES) {
			if (e.id().startsWith("logo") && e.threshold() > 0 && clicks >= e.threshold() && !isUnlocked(e.id())) {
				unlockFun(e.id());
			}
		}
		if (exploded) {
			unlockFun("kaboom");
			NucleusMod.SPEEDRUN.logoExplosions++;
			checkCounter("phoenix");
			save = true;
		}
		if (save) {
			NucleusMod.SPEEDRUN.save();
		}
	}

	public static String progressText(Entry e) {
		boolean done = isUnlocked(e.id());
		long c = counterValue(e);
		if (c >= 0) {
			String unit = counterUnit(e);
			return done ? c + " " + unit : Math.min(c, e.threshold()) + "/" + e.threshold() + " " + unit;
		}
		return switch (e.kind()) {
			case COUNT -> {
				long have = NucleusMod.SPEEDRUN.completedRuns;
				yield done ? have + " runs" : have + "/" + e.threshold() + " runs";
			}
			case TIME -> {
				long best = NucleusMod.SPEEDRUN.bestTotalMs;
				yield done ? "best " + SpeedrunStore.fmt(best)
					: "best " + SpeedrunStore.fmt(best) + " / " + SpeedrunStore.fmt(e.threshold());
			}
			case EVENT -> done ? "unlocked" : "locked";
		};
	}

	/**
	 * One-time migration from the old grouped model (runner/speed/gambler
	 * tiers) into flat entries. Old fun ids carry over untouched.
	 */
	public static synchronized void migrateOldAchievements() {
		if (migrated) {
			return;
		}
		migrated = true;
		var store = NucleusMod.SPEEDRUN;
		boolean changed = false;
		String[] runIds = { "run1", "run50", "run500", "run1000", "run10000" };
		String[] timeIds = { "time600", "time300", "time120", "time90", "time60" };
		String[] gIds = { "g_fragment", "g_jaderald", "g_claw", "g_alloy", "g_jade" };
		Integer rt = store.unlockedTiers.get("runner");
		if (rt != null) {
			for (int i = 0; i <= rt && i < runIds.length; i++) {
				changed |= store.unlockedFun.add(runIds[i]);
			}
		}
		Integer st = store.unlockedTiers.get("speed");
		if (st != null) {
			for (int i = 0; i <= st && i < timeIds.length; i++) {
				changed |= store.unlockedFun.add(timeIds[i]);
			}
		}
		Integer gt = store.unlockedTiers.get("gambler");
		if (gt != null) {
			for (int i = 0; i <= gt && i < gIds.length; i++) {
				changed |= store.unlockedFun.add(gIds[i]);
			}
		}
		if (changed) {
			store.save();
		}
	}

	/**
	 * Locks one achievement again; a hidden one goes back to hidden (its
	 * revealed hint is forgotten too). Run-count and best-time ones come
	 * straight back when the current stats still earn them: returns false
	 * then.
	 */
	public static boolean relock(String id) {
		migrateOldAchievements();
		var store = NucleusMod.SPEEDRUN;
		store.unlockedFun.remove(id);
		store.revealedHints.remove(id);
		store.funRepeats.remove(id);
		// The pre-3.0 tier levels were already turned into entries this
		// session; dropping them keeps them from bringing this one back.
		store.unlockedTiers.clear();
		store.save();
		recheck(false);
		return !store.unlockedFun.contains(id);
	}

	/** Called after a run is recorded; announces newly unlocked tiers. */
	public static void onRunFinished(long totalMs) {
		NucleusMod.SPEEDRUN.completedRuns++;
		recheck(true);
		checkRunGear();
		if (totalMs >= 3_600_000L) {
			unlockFun("slow");
		}
		try {
			int hour = java.time.LocalTime.now().getHour();
			if (hour >= 2 && hour < 5) {
				unlockFun("nightshift");
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		if (totalMs > 3000L && totalMs < 30_000L) {
			unlockFun("cheater");
		}
		if (NucleusMod.SPEEDRUN.completedRuns >= 1000 && NucleusMod.SPEEDRUN.alloyDrops.isEmpty()) {
			unlockFun("rngmeter");
		}
		NucleusMod.SPEEDRUN.save();
	}

	/**
	 * A run saved as incomplete: nothing counts except the joke one for an
	 * impossibly short run, which only such a run can earn.
	 */
	public static void onIncompleteRun(long totalMs) {
		if (totalMs > 3000L && totalMs < 30_000L) {
			unlockFun("cheater");
		}
	}

	/** Head/hand loadout at run finish (Larper / Showoff / luckier). */
	static void checkRunGear() {
		try {
			Minecraft client = Minecraft.getInstance();
			if (client == null || client.player == null) {
				return;
			}
			String helm = "";
			boolean dyeHead = false;
			try {
				var stack = client.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
				if (stack != null && !stack.isEmpty()) {
					helm = stack.getHoverName().getString().toLowerCase();
					if (helm.contains("dye")) {
						dyeHead = true;
					} else {
						try {
							String path = net.minecraft.core.registries.BuiltInRegistries.ITEM
								.getKey(stack.getItem()).getPath();
							dyeHead = path != null && path.contains("dye");
						} catch (Exception ex) {
							NucleusLog.ignored(ex);
						}
					}
				}
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
			if (helm.contains("royal pigeon")) {
				unlockFun("larper");
			}
			if (dyeHead) {
				unlockFun("showoff");
			}
			String main = handName(client, true);
			String off = handName(client, false);
			if (isAlloy(main) || isAlloy(off)) {
				unlockFun("luckier");
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	static String handName(Minecraft client, boolean main) {
		try {
			var stack = main ? client.player.getMainHandItem() : client.player.getOffhandItem();
			if (stack == null || stack.isEmpty()) {
				return "";
			}
			return stack.getHoverName().getString().toLowerCase();
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return "";
		}
	}

	static boolean isAlloy(String normName) {
		return normName.contains("divan") && normName.contains("alloy");
	}

	/**
	 * Re-evaluates COUNT/TIME entries from current counters. Upgrades
	 * announce (when asked). Nothing is taken away here: an achievement
	 * stays unlocked when its best time or run count later goes back (a run
	 * removed from Run History, the old-timer best times). Relocking is the
	 * player's choice, in the Achievements tab. EVENT entries only unlock
	 * via events.
	 */
	public static void recheck(boolean announceUpgrades) {
		migrateOldAchievements();
		long runs = NucleusMod.SPEEDRUN.completedRuns;
		long best = NucleusMod.SPEEDRUN.bestTotalMs;
		boolean changed = false;
		for (Entry e : ENTRIES) {
			boolean met = switch (e.kind()) {
				case COUNT -> runs >= e.threshold();
				case TIME -> best >= 0 && best <= e.threshold();
				case EVENT -> false;
			};
			if (e.kind() == Kind.EVENT) {
				continue;
			}
			if (met) {
				if (NucleusMod.SPEEDRUN.unlockedFun.add(e.id())) {
					changed = true;
					if (announceUpgrades) {
						announce(e);
					}
				}
			}
		}
		if (changed) {
			NucleusMod.SPEEDRUN.save();
		}
	}

	// ---------- held presentations (no spoilers during the wheel) ----------

	/** Unlock chats/alerts earned while the wheel is spinning, shown after it ends. */
	static final java.util.ArrayDeque<Runnable> HELD = new java.util.ArrayDeque<>();
	static long heldReleaseAt = 0L;
	/** Quiet time after the wheel before the first held unlock, and between them. */
	static final long HELD_AFTER_MS = 1200L;
	static final long HELD_GAP_MS = 1800L;

	static boolean wheelBusy() {
		try {
			return JackpotAnimation.isActive();
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return false;
		}
	}

	/**
	 * Shows an unlock now, or holds it while the jackpot wheel is playing
	 * so a chat line, jingle or title can never give the result away (an
	 * Alloy achievement popping as the wheel starts, say). Held ones play
	 * one by one once the wheel is done.
	 */
	static void present(Runnable show) {
		if (wheelBusy() || !HELD.isEmpty()) {
			HELD.add(show);
			heldReleaseAt = Math.max(heldReleaseAt, System.currentTimeMillis() + HELD_AFTER_MS);
			return;
		}
		show.run();
	}

	/** Releases held unlocks after the wheel (called every client tick). */
	static void releaseHeld() {
		if (HELD.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		if (wheelBusy()) {
			heldReleaseAt = now + HELD_AFTER_MS;
			return;
		}
		if (now >= heldReleaseAt) {
			Runnable next = HELD.poll();
			heldReleaseAt = now + HELD_GAP_MS;
			try {
				next.run();
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}
	}

	static void announce(Entry e) {
		present(() -> celebrate(e));
		NucleusMod.LOGGER.info("Achievement unlocked: {} [{}]", e.name(), TIER_NAMES[e.tier()]);
	}

	/** Full unlock presentation: chat line, toast sound and screen alert. */
	static void celebrate(Entry e) {
		Minecraft client = Minecraft.getInstance();
		ModChat.chat(client, Component.literal("§b[NUT] §fAchievement unlocked: §f")
			.append(hoverable(titleComponent(e), e.desc())));
		// The jingle is saved for the big ones: Hard and above.
		if (e.tier() >= HARD) {
			playUnlockSound(client);
		}
		showAlert(e);
	}

	/** Unlock jingle on its own volume slider (honors the bypass toggle too). */
	static void playUnlockSound(Minecraft client) {
		try {
			if (client == null || client.player == null) {
				return;
			}
			float vol = NucleusMod.CONFIG.achievementVolume / 100f;
			if (vol <= 0.001f) {
				return;
			}
			boolean viaBypass = NucleusMod.CONFIG.bypassMinecraftVolume
				&& SystemAudio.play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, vol, 1.0f);
			if (!viaBypass) {
				client.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, vol, 1.0f);
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/**
	 * Big center-screen title for unlocks. Every tier gradients; Very Hard
	 * and Impossible add scrambling glitch glyphs bookending the text.
	 */
	public static void showAlert(Entry e) {
		try {
			Minecraft client = Minecraft.getInstance();
			if (client == null || client.gui == null || !ModChat.allowed()) {
				return;
			}
			client.gui.hud.setTimes(3, 70, 20);
			client.gui.hud.setTitle(titleComponent(e));
			client.gui.hud.setSubtitle(Component.literal(e.desc()));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	public static void onGamblerDrop(String gamblerId) {
		String entryId = GAMBLER_IDS.get(gamblerId);
		if (entryId != null) {
			unlockFun(entryId);
		}
		if (NucleusMod.SPEEDRUN.gamblerDrops.add(gamblerId)) {
			NucleusMod.SPEEDRUN.save();
		}
	}

	/** Power/luck mini-gamble lock (called once per lock by the animation). */
	public static void onGambleRoll(boolean power, int roll) {
		if (power) {
			if (roll == 100) {
				unlockFun("pow100");
			} else if (roll == 0) {
				unlockFun("pow0");
			}
		} else {
			if (roll == 100) {
				unlockFun("luck100");
			} else if (roll == 0) {
				unlockFun("luck0");
			}
		}
	}

	// ---------- bundle streaks (b2b runs) ----------

	record StreakDef(String key, String match, String pairId, String tripleId) {
	}

	/** Items tracked across consecutive bundles; tripleId null = pair only. */
	static final StreakDef[] STREAKS = {
		new StreakDef("fragment", "divan fragment", "b2b_frag", "b2b2b_frag"),
		new StreakDef("jaderald", "jaderald", "b2b_jad", "b2b2b_jad"),
		new StreakDef("mixture", "gemstone mixture", "b2b_mix", "b2b2b_mix"),
		new StreakDef("flawless", "flawless", "b2b_flawless", null),
		new StreakDef("recall", "recall potion", "b2b_recall", null),
		new StreakDef("pearl", "precious pearl", "b2b_pearl", null),
		new StreakDef("alloy", "divans alloy", "b2b_alloy", null),
		new StreakDef("claw", "quick claw", "b2b_claw", null),
	};

	/** Streak items in the bundle block being read. */
	static final java.util.Set<String> bundleSeen = new java.util.HashSet<>();
	static boolean bundleOpen = false;
	/** Loot lines read in the open block (an empty block is never judged). */
	static int bundleLines = 0;

	/** One framed bundle loot line: remember which streak items showed up. */
	public static void recordBundleItem(String normLower) {
		if (normLower == null || !bundleOpen) {
			return;
		}
		bundleLines++;
		for (StreakDef d : STREAKS) {
			if (normLower.contains(d.match())) {
				bundleSeen.add(d.key());
			}
		}
	}

	/** A bundle block started (header seen): streaks now track this block. */
	public static void openBundle() {
		bundleOpen = true;
		bundleLines = 0;
		bundleSeen.clear();
	}

	/**
	 * A bundle block ended: judge it. Every Nucleus run ends with exactly
	 * one loot bundle, and Hypixel prints it right AFTER the 5th crystal
	 * (after the run timer has already stopped), so the bundle itself is
	 * the unit: an item in this bundle extends its streak, a bundle
	 * without it resets the streak to 0. Unlock at 2 (pair) and 3 (triple).
	 * Streaks are saved, so a relog between runs doesn't break them.
	 */
	public static void closeBundle() {
		if (!bundleOpen) {
			return;
		}
		bundleOpen = false;
		if (bundleLines == 0) {
			bundleSeen.clear();
			return;
		}
		try {
			Map<String, Integer> streaks = NucleusMod.SPEEDRUN.bundleStreaks;
			for (StreakDef d : STREAKS) {
				int s = bundleSeen.contains(d.key()) ? streaks.getOrDefault(d.key(), 0) + 1 : 0;
				streaks.put(d.key(), s);
				if (s == 2) {
					unlockFun(d.pairId());
				} else if (s >= 3 && d.tripleId() != null) {
					unlockFun(d.tripleId());
				}
			}
			NucleusMod.SPEEDRUN.save();
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		bundleSeen.clear();
		bundleLines = 0;
	}

	/** Mid-bundle server leave: drop the partial block, keep streak counts. */
	public static void resetBundle() {
		bundleOpen = false;
		bundleLines = 0;
		bundleSeen.clear();
	}

	public static String funName(String id) {
		for (Entry e : ENTRIES) {
			if (e.id().equals(id)) {
				return e.name();
			}
		}
		return id;
	}

	/** Short "how you got it" line, shown on hover in chat and the tab. */
	public static String funDesc(String id) {
		for (Entry e : ENTRIES) {
			if (e.id().equals(id)) {
				return e.desc();
			}
		}
		return "";
	}

	public static void unlockFun(String id) {
		Entry hiddenCheck = entryById(id);
		if (hiddenCheck != null && !shown(hiddenCheck)) {
			return;
		}
		if (NucleusMod.SPEEDRUN.unlockedFun.add(id)) {
			NucleusMod.SPEEDRUN.save();
			NucleusMod.LOGGER.info("Achievement unlocked: {}", funName(id));
			Entry e = entryById(id);
			if (e != null) {
				present(() -> celebrate(e));
				return;
			}
			present(() -> ModChat.chat(Minecraft.getInstance(),
				Component.literal("§b[NUT] §fAchievement unlocked: §f")
					.append(hoverable(Component.literal(funName(id)), funDesc(id)))));
		} else if (REPEATABLE.contains(id)) {
			// Already unlocked: chat-only repeat with running total, no
			// sound and no screen alert.
			int n = NucleusMod.SPEEDRUN.funRepeats.getOrDefault(id, 1) + 1;
			NucleusMod.SPEEDRUN.funRepeats.put(id, n);
			NucleusMod.SPEEDRUN.save();
			NucleusMod.LOGGER.info("Achievement repeated (x{}): {}", n, funName(id));
			Entry e = entryById(id);
			Minecraft client = Minecraft.getInstance();
			Component name = e != null
				? hoverable(titleComponent(e, false), e.desc())
				: Component.literal(funName(id));
			present(() -> ModChat.chat(client,
				Component.literal("§b[NUT] §fAchievement repeated §7(x" + n + " total)§f: ").append(name)));
		}
	}

	/** Repeatables re-chat (no alert) on every re-earn, with a running total. */
	static final java.util.Set<String> REPEATABLE = java.util.Set.of(
		"b2b_frag", "b2b2b_frag", "b2b_jad", "b2b2b_jad", "b2b_mix", "b2b2b_mix",
		"b2b_flawless", "b2b_recall", "b2b_pearl", "b2b_alloy", "b2b_claw",
		"double", "dopamine", "good", "bal_triple");

	static Entry entryById(String id) {
		for (Entry c : ENTRIES) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		return null;
	}

	// ---------- event hooks ----------

	/** Own Divan's Alloy drop (indented bundle line): timestamps + counters. */
	public static void onOwnAlloy(long nowMs) {
		lastOwnAlloyAt = nowMs;
		witnessCandidateAt = 0;
		NucleusMod.SPEEDRUN.alloyDrops.add(nowMs);
		while (NucleusMod.SPEEDRUN.alloyDrops.size() > 10000) {
			NucleusMod.SPEEDRUN.alloyDrops.remove(0);
		}
		int count = NucleusMod.SPEEDRUN.alloyDrops.size();
		if (count >= 2) {
			unlockFun("sword2");
		}
		if (count >= 8) {
			unlockFun("chestplate9");
		}
		int inWindow = 0;
		List<Long> drops = NucleusMod.SPEEDRUN.alloyDrops;
		for (int i = drops.size() - 1; i >= 0; i--) {
			if (nowMs - drops.get(i) <= GOOD_SESSION_WINDOW_MS) {
				inWindow++;
			} else {
				break;
			}
		}
		if (inWindow >= 2) {
			unlockFun("good");
		}
		NucleusMod.SPEEDRUN.save();
	}

	/** Triple window: 3 own Bal pets this fresh is a triple. */
	static final long BAL_TRIPLE_WINDOW_MS = 60_000L;

	/** Own Bal pet obtain (name matched, rarity inline): timestamps + counters. */
	public static void onBalPetDrop(boolean legendary, long nowMs) {
		// Hypixel's own "has obtained [Lvl 1] EPIC/LEGENDARY Bal!" line is the
		// only place the rarity is printed, so the pop fires from here.
		if (NucleusMod.CONFIG.balPetAnimEnabled) {
			BalPetDrop.start(legendary);
		}
		List<Long> drops = legendary
			? NucleusMod.SPEEDRUN.legendaryBalDrops
			: NucleusMod.SPEEDRUN.epicBalDrops;
		drops.add(nowMs);
		while (drops.size() > 10000) {
			drops.remove(0);
		}
		int count = drops.size();
		if (legendary) {
			if (count >= 1) {
				unlockFun("bal_leg");
			}
			if (count >= 100) {
				unlockFun("bal_leg100");
			}
		} else {
			if (count >= 1) {
				unlockFun("bal_epic");
			}
			if (count >= 100) {
				unlockFun("bal_epic100");
			}
		}
		// Triple: 3 own Bal pets of either rarity inside the window.
		int inWindow = 0;
		for (List<Long> history : List.of(
			NucleusMod.SPEEDRUN.epicBalDrops, NucleusMod.SPEEDRUN.legendaryBalDrops)) {
			for (int i = history.size() - 1; i >= 0; i--) {
				if (nowMs - history.get(i) <= BAL_TRIPLE_WINDOW_MS) {
					if (++inWindow >= 3) {
						break;
					}
				} else {
					break;
				}
			}
			if (inWindow >= 3) {
				break;
			}
		}
		if (inWindow >= 3) {
			unlockFun("bal_triple");
		}
		NucleusMod.SPEEDRUN.save();
	}

	/** Non-indented alloy line: maybe someone else's — resolve after a delay. */
	public static void onAlloyAnnouncement(long nowMs) {
		if (nowMs - lastOwnAlloyAt < OWN_ALLOY_WINDOW_MS) {
			return;
		}
		witnessCandidateAt = nowMs;
	}

	/** Chat lines relevant to achievements (called for every game message). */
	public static void onGameMessage(String raw) {
		if (raw == null) {
			return;
		}
		String norm = HollowsDetector.stripFormatting(raw).toLowerCase()
			.replace("'", "").replace("’", "");
		// Yolkar's success dialogue is NPC-only; a player typing the same
		// words must never count. Timestamp it — the egg check happens on
		// the inventory scan, since handing the egg over precedes the text.
		if (ChatLines.isNpc(norm) && norm.contains("yolkar")) {
			lastYolkarTalkAt = System.currentTimeMillis();
			NpcTradeWatch.touch(ObjectiveSounds.Trigger.YOLKAR);
		}
		if (ChatLines.isNpc(norm) && norm.contains("yolkar")
			&& (norm.contains("well done") || norm.contains("covering you in my foul stench"))) {
			lastYolkarAt = System.currentTimeMillis();
			ObjectiveSounds.onObjective(ObjectiveSounds.Trigger.YOLKAR);
		}
		// Professor Robot thanks you for quest parts — his line only, so
		// other NPC thank-yous (or players) can't fire Boomer.
		if (ChatLines.isNpc(norm) && norm.contains("professor robot")
			&& (norm.contains("thanks for bringing") || norm.contains("thank you for bringing"))) {
			unlockFun("boomer");
		}
		// Pickonimbus 2000 detector find: server loot line only. A player
		// typing the same sentence shows up as "Name: ..." and is rejected,
		// so it can never be spoofed from chat.
		if (!ChatLines.isPlayerChat(norm) && !ChatLines.isNpc(norm)
			&& norm.contains("you found") && norm.contains("pickonimbus")
			&& norm.contains("metal detector")) {
			unlockFun("blimey");
		}
		// Terraria reference fires on actually obtaining the potion
		// (inventory scan below) — chat mentions don't count.

		// Bal pet obtain: lobby-wide line, so only our own name counts.
		// Server line only — player chat shows as "Name: ..." and is
		// rejected, NPC lines carry [NPC].
		if (!ChatLines.isPlayerChat(norm) && !ChatLines.isNpc(norm)) {
			java.util.regex.Matcher bal = BAL_OBTAINED.matcher(norm.trim());
			if (bal.find()) {
				String own = ownUsername();
				if (own != null && bal.group(1).equalsIgnoreCase(own)) {
					onBalPetDrop("legendary".equals(bal.group(2)), System.currentTimeMillis());
				}
			}
		}
		// Fist Bal: any-rarity drop line ("A Bal pet has dropped!"),
		// fired at drop time with empty hands. The drop line is personal
		// (only the pickup is lobby-announced), so no name check is
		// needed — unlike the obtain line above.
		if (!ChatLines.isPlayerChat(norm) && !ChatLines.isNpc(norm)
			&& norm.contains("bal") && norm.contains("pet") && norm.contains("drop")
			&& !norm.contains("picked up") && !norm.contains("pick it up")
			&& !norm.contains("has obtained") && handsEmpty()) {
			unlockFun("fistbal");
		}
	}

	/** True when both hands are empty (fist achievement). */
	static boolean handsEmpty() {
		try {
			Minecraft client = Minecraft.getInstance();
			if (client == null || client.player == null) {
				return false;
			}
			return client.player.getMainHandItem().isEmpty()
				&& client.player.getOffhandItem().isEmpty();
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return false;
		}
	}

	/**
	 * "Share a lobby with X" achievements: id -> X. Each one is left out
	 * entirely on X's own client (never unlocks, never listed, not counted),
	 * since you'd otherwise unlock it just by being in your own lobby.
	 */
	static final java.util.Map<String, String> LOBBY_PLAYER_ACHIEVEMENTS = java.util.Map.of(
		"theguy", "XReap3r",
		"lobby3", AchievementList.plain("WmVhYWxvdA=="));

	/** The logged-in account name, available in menus too (null when unknown). */
	static String accountName() {
		try {
			Minecraft client = Minecraft.getInstance();
			return client != null && client.getUser() != null ? client.getUser().getName() : null;
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return null;
		}
	}

	/** Whether an achievement exists for this player (see {@link #LOBBY_PLAYER_ACHIEVEMENTS}). */
	public static boolean shown(Entry e) {
		String about = LOBBY_PLAYER_ACHIEVEMENTS.get(e.id());
		return about == null || !about.equalsIgnoreCase(accountName());
	}

	/** Number of achievements that exist for this player (see {@link #shown}). */
	public static int shownCount() {
		int n = 0;
		for (Entry e : ENTRIES) {
			if (shown(e)) {
				n++;
			}
		}
		return n;
	}

	/** Our own username (null when unavailable). */
	static String ownUsername() {
		try {
			Minecraft client = Minecraft.getInstance();
			if (client != null && client.player != null) {
				return client.player.getName().getString();
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		return null;
	}

	public static void tick(Minecraft client) {
		releaseHeld();
		tickCount++;
		long now = System.currentTimeMillis();

		// Witness resolution: an alloy announcement with no own alloy near it.
		if (witnessCandidateAt != 0 && now - witnessCandidateAt > WITNESS_DELAY_MS) {
			if (lastOwnAlloyAt < witnessCandidateAt - 5000L) {
				unlockFun("shouldve");
			}
			witnessCandidateAt = 0;
		}

		if (client.player == null) {
			return;
		}

		// Blue-egg tracking (1s cadence): the egg leaves the inventory at
		// handover time, which is BEFORE Yolkar's success dialogue arrives —
		// so watch for the decrease itself and only credit it near dialogue.
		// (Recall Potions are bundle loot now: JackpotDetector unlocks
		// "terraria" off the indented bundle line, no inventory poll.)
		if (tickCount % 20 == 0) {
			Map<String, Integer> current = scanEggs(client);
			int before = lastEggCounts.getOrDefault("blue goblin egg", 0);
			int after = current.getOrDefault("blue goblin egg", 0);
			if (after < before && now - lastYolkarAt < 30_000L) {
				unlockFun("why");
			}
			// Stench-sound failsafe: the egg leaving near ANY Yolkar talk
			// means a handover happened even if the success line's wording
			// changed — chime so a chat miss never silences it.
			if (after < before && now - lastYolkarTalkAt < 30_000L) {
				ObjectiveSounds.onObjective(ObjectiveSounds.Trigger.YOLKAR);
			}
			lastEggCounts = current;
			checkLobbyPlayers(client);
			syncRunCountFromAchievements(client);
		}

	}
}
