package com.nucleus.client.rngdle;

import com.nucleus.NucleusLog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.nucleus.NucleusMod;
import static com.nucleus.client.rngdle.RngdleAnalyzer.*;
import static com.nucleus.client.rngdle.RngdlePatterns.*;
import static com.nucleus.client.rngdle.RngdleBadges.*;
import com.nucleus.client.ModChat;
import com.nucleus.client.achievements.Achievements;
import com.nucleus.client.divan.Scavenger;
import com.nucleus.client.sound.SystemAudio;

/**
 * RNGdle copy: roll 0-1,000,000, scan for patterns, score badges + EP.
 *
 * <p>Faithful to rngdle.com: EP = 100 / earn-probability per badge, only the
 * best badge per family scores, and the roll tier comes from total EP
 * (Trash/Common/Uncommon/Rare/Epic/Anomaly/Mythic). Plays on screen whenever
 * a full scavenged tool set completes, for fun - no economy, no persistence.
 *
 * <p>No emoji anywhere on purpose: the vanilla font has no emoji glyphs, so
 * they would render as tofu boxes. Colors carry the rarity instead.
 */
public final class RngdleGame {
	private RngdleGame() {
	}

	/** Trigger hook: full-set completions change this (Scavenger counts them). */
	static int lastSets = -1;
	/** Sets count at the last RNGdle roll (card shows every 3rd set). */
	static int setsAtLastRoll = 0;
	/** Completed sets per RNGdle roll. */
	static final int SETS_PER_ROLL = 3;
	/** True while a Mythic card still owes its auto-screenshot. */
	static boolean pendingMythicShot = false;

	enum Phase {
		IDLE, DIGITS, BADGES, PAUSE, HOLD
	}

	/** "Top 1%" / "Bottom 34%" rank line, like the real card. Empty pre-ready. */
	public static String rankLine(long ep) {
		double f = fracBelow(ep);
		if (f < 0) {
			return "";
		}
		if (f >= 0.5) {
			return "Top " + Math.max(1L, Math.round((1.0 - f) * 100.0)) + "%";
		}
		return "Bottom " + Math.max(1L, Math.round(f * 100.0)) + "%";
	}

	/** Local best roll of the day (no server, no accounts - just yours). */
	public static String bestTodayLine() {
		try {
			long today = System.currentTimeMillis() / 86400000L;
			if (NucleusMod.SPEEDRUN.rngdleBestDay != today) {
				return null;
			}
			return "Best today: " + String.format(java.util.Locale.ROOT, "%,d",
				NucleusMod.SPEEDRUN.rngdleBestNum)
				+ " (" + TIERS[tierOf(NucleusMod.SPEEDRUN.rngdleBestEp)] + ")";
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return null;
		}
	}

	/**
	 * EP distribution over sampled rolls, sorted once per session.
	 * Sampled async so the roll animation never blocks.
	 */
	static volatile int[] epDist = null;
	static volatile boolean distStarted = false;

	static void ensureDistribution() {
		if (epDist != null || distStarted) {
			return;
		}
		distStarted = true;
		Thread t = new Thread(() -> {
			try {
				int n = 30000;
				int[] a = new int[n];
				var rnd = java.util.concurrent.ThreadLocalRandom.current();
				for (int i = 0; i < n; i++) {
					long ep = 0;
					for (Hit h : analyze(rnd.nextInt(1000001))) {
						ep += h.badge().ep();
					}
					a[i] = (int) Math.min(Integer.MAX_VALUE, ep);
				}
				java.util.Arrays.sort(a);
				epDist = a;
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}, "rngdle-dist");
		t.setDaemon(true);
		t.start();
	}

	/** Fraction of sampled rolls scoring strictly below ep (-1 pre-ready). */
	static double fracBelow(long ep) {
		int[] a = epDist;
		if (a == null) {
			return -1.0;
		}
		int lo = 0;
		int hi = a.length;
		while (lo < hi) {
			int mid = (lo + hi) >>> 1;
			if (a[mid] < ep) {
				lo = mid + 1;
			} else {
				hi = mid;
			}
		}
		return lo / (double) a.length;
	}

	public static String fmtEp(long ep) {
		return String.format(java.util.Locale.ROOT, "%,d", ep);
	}

	static final long DIGIT_MS = 1000L;

	/** Per-badge reveal offsets from BADGES start: 0.3s widening to 1s. */
	static final List<Long> revealSchedule = new ArrayList<>();
	static final long PAUSE_MS = 1000L;
	/** Last-digit suspense when it could complete something rare. */
	static final long EDGE_MS = 3000L;

	static Phase phase = Phase.IDLE;
	static int number = 0;
	static List<Hit> hits = new ArrayList<>();
	static long totalEp = 0L;
	static long startMs = 0L;
	static boolean edgeRoll = false;
	static long holdEndMs = 0L;
	static int lastRevealCount = 0;

	public static boolean playing() {
		return phase != Phase.IDLE;
	}

	/** True once tier/rank may show (the rarity beat). */
	public static boolean rarityShown() {
		return phase == Phase.HOLD;
	}

	/** Glitch bookends belong on rare, revealed numbers only. */
	public static boolean showGlitch() {
		return phase == Phase.HOLD && tierOf(totalEp) >= 4;
	}

	/** 0 (white) -> 1 (rarity color) over the first 800ms of the rarity beat. */
	public static float numberMix() {
		if (phase != Phase.HOLD) {
			return 0f;
		}
		long total = holdFor();
		long left = holdEndMs - System.currentTimeMillis();
		float t = (total - left) / 800f;
		return Math.min(1f, Math.max(0f, t));
	}

	public static int mixedNumberRgb() {
		int tier = tierOf(totalEp);
		int to = TIER_COLORS[tier] & 0xFFFFFF;
		float t = numberMix();
		int r = Math.round(0xFF * (1f - t) + ((to >> 16) & 0xFF) * t);
		int g = Math.round(0xFF * (1f - t) + ((to >> 8) & 0xFF) * t);
		int b = Math.round(0xFF * (1f - t) + (to & 0xFF) * t);
		return (r << 16) | (g << 8) | b;
	}

	/** Badges revealed so far (one per second, like the real scan). */
	public static List<Hit> visibleHits() {
		if (phase == Phase.DIGITS) {
			return new ArrayList<>();
		}
		if (phase == Phase.HOLD || phase == Phase.IDLE || phase == Phase.PAUSE) {
			return new ArrayList<>(hits);
		}
		long t = System.currentTimeMillis() - startMs - digitsEnd();
		int n = 0;
		for (long at : revealSchedule) {
			if (t >= at) {
				n++;
			} else {
				break;
			}
		}
		List<Hit> out = new ArrayList<>();
		for (int i = 0; i < n && i < hits.size(); i++) {
			out.add(hits.get(i));
		}
		return out;
	}

	public static long visibleEp() {
		long sum = 0;
		for (Hit h : visibleHits()) {
			sum += h.badge().ep();
		}
		return sum;
	}

	/** A revealed badge plus its on-screen age in ms (for entrance anims). */
	public record Shown(Hit hit, long ageMs, int order) {
	}

	/**
	 * Revealed badges best-first for display (the newest, biggest badge lands
	 * on top and pushes the rest down), each carrying its reveal age. Reveal
	 * order is still worst-first: the best badge is always revealed last.
	 */
	public static List<Shown> visibleShown() {
		List<Hit> vis = visibleHits();
		List<Shown> out = new ArrayList<>();
		if (vis.isEmpty()) {
			return out;
		}
		boolean settled = phase == Phase.HOLD || phase == Phase.PAUSE || phase == Phase.IDLE;
		long t = settled ? Long.MAX_VALUE / 2 : System.currentTimeMillis() - startMs - digitsEnd();
		for (int i = 0; i < vis.size(); i++) {
			long at = i < revealSchedule.size() ? revealSchedule.get(i) : 0L;
			long age = settled ? Long.MAX_VALUE / 2 : t - at;
			out.add(new Shown(vis.get(i), age, i));
		}
		// Best-first for display; ties break newest-first so every newly
		// revealed badge lands on top and pushes the rest down, always.
		out.sort((a, b) -> {
			int c = Long.compare(b.hit().badge().ep(), a.hit().badge().ep());
			return c != 0 ? c : Integer.compare(b.order(), a.order());
		});
		return out;
	}

	/** Show script, all times from the roll start. Always six digit slots
	 * (more for 1,000,000); short numbers land blanks in the leading slots. */
	static int rollSlots() {
		return Math.max(6, digitCount());
	}

	static int digitCount() {
		return String.valueOf(number).length();
	}

	static long lastDigitDur() {
		return edgeRoll ? EDGE_MS : DIGIT_MS;
	}

	/** Slots lock one per second; the last takes 3s on an edging roll. */
	static long digitsEnd() {
		int slots = rollSlots();
		return DIGIT_MS * (slots - 1L) + lastDigitDur();
	}

	static long badgesEnd() {
		if (revealSchedule.isEmpty()) {
			return digitsEnd() + 1000L;
		}
		return digitsEnd() + revealSchedule.get(revealSchedule.size() - 1) + 200L;
	}

	static long rarityStart() {
		return badgesEnd() + PAUSE_MS;
	}

	/** Screen time for the finished card, longer for rarer rolls. */
	static long holdFor() {
		return 3000L + tierOf(totalEp) * 1000L;
	}

	/** Scrambling digit slots while the roll animates, locking left to right.
	 * Short numbers land blanks in the leading slots. */
	public static String displayNumber() {
		if (phase != Phase.DIGITS) {
			return String.format(java.util.Locale.ROOT, "%,d", number);
		}
		String raw = String.valueOf(number);
		int len = raw.length();
		int slots = Math.max(6, len);
		int offset = slots - len;
		long elapsed = phaseElapsed();
		var rnd = java.util.concurrent.ThreadLocalRandom.current();
		StringBuilder sb = new StringBuilder();
		for (int j = 0; j < slots; j++) {
			boolean last = j == slots - 1;
			long lockAt = last ? digitsEnd() : DIGIT_MS * (j + 1L);
			if (elapsed >= lockAt) {
				sb.append(j < offset ? ' ' : raw.charAt(j - offset));
			} else if (last && edgeRoll && elapsed >= DIGIT_MS * (slots - 1L)) {
				// Edging: once every other reel has locked, the final reel
				// crawls instead of flickering. Same total time, much more sweat.
				sb.append((char) ('0' + (int) ((elapsed / 180L + j) % 10)));
			} else {
				sb.append((char) ('0' + rnd.nextInt(10)));
			}
		}
		return sb.toString();
	}

	/** True if some last-digit completion could land Epic or better. */
	static boolean hasEdge(int n) {
		String raw = String.valueOf(n);
		if (raw.length() < 2) {
			return false;
		}
		String prefix = raw.substring(0, raw.length() - 1);
		for (int d = 0; d <= 9; d++) {
			int cand;
			try {
				cand = Integer.parseInt(prefix + d);
			} catch (NumberFormatException ignored) {
				continue;
			}
			if (cand > 1000000) {
				continue;
			}
			long ep = 0;
			for (Hit h : analyze(cand)) {
				ep += h.badge().ep();
			}
			if (ep >= 35469L) {
				return true;
			}
		}
		return false;
	}

	public static long phaseElapsed() {
		return System.currentTimeMillis() - startMs;
	}

	public static void start() {
		startRoll(java.util.concurrent.ThreadLocalRandom.current().nextInt(1000001));
	}

	static void startRoll(int n) {
		try {
			ensureDistribution();
			number = n;
			hits = analyze(number);
			totalEp = 0;
			for (Hit h : hits) {
				totalEp += h.badge().ep();
			}
			edgeRoll = hasEdge(n);
			startMs = System.currentTimeMillis();
			lastRevealCount = 0;
			pendingMythicShot = false;
			revealSchedule.clear();
			int m = hits.size();
			long acc = 0L;
			for (int i = 0; i < m; i++) {
				// Fast open, slow finish: ~130ms gaps widening to ~880ms
				// on the last badge for max edging.
				acc += m <= 1 ? 300L
					: Math.round(130.0 + 750.0 * Math.pow(i / (double) (m - 1), 3.0));
				revealSchedule.add(acc);
			}
			phase = Phase.DIGITS;
		} catch (Exception e) {
			NucleusMod.LOGGER.warn("RNGdle roll failed: {}", e.toString());
		}
	}

	public static void tick() {
		if (phase == Phase.IDLE) {
			return;
		}
		try {
			long elapsed = System.currentTimeMillis() - startMs;
			if (phase == Phase.DIGITS && elapsed >= digitsEnd()) {
				phase = Phase.BADGES;
			} else if (phase == Phase.BADGES && elapsed >= badgesEnd()) {
				phase = Phase.PAUSE;
			} else if (phase == Phase.PAUSE && elapsed >= rarityStart()) {
				phase = Phase.HOLD;
				holdEndMs = System.currentTimeMillis() + holdFor();
				pendingMythicShot = tierOf(totalEp) >= 6 && NucleusMod.CONFIG.rngdleAutoScreenshot;
				fanfare();
			} else if (phase == Phase.HOLD && pendingMythicShot && rarityFade() >= 1f) {
				pendingMythicShot = false;
				takeMythicScreenshot();
			} else if (phase == Phase.HOLD && System.currentTimeMillis() >= holdEndMs) {
				finish();
				return;
			}
			// Dopamine ticks as each badge locks in, climbing with the count.
			int shown = visibleHits().size();
			if (shown > lastRevealCount) {
				lastRevealCount = shown;
				playRngdle(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
					0.5f, 0.8f + 0.08f * shown);
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Reveal fanfare scaled to the final tier (dragon for the spicy ones). */
	static void fanfare() {
		try {
			int tier = tierOf(totalEp);
			if (tier >= 6) {
				playRngdle(net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, 1.0f, 1.0f);
				playRngdle(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 0.8f, 1.2f);
			} else if (tier >= 4) {
				playRngdle(net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, 0.7f, 1.3f);
				playRngdle(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.6f);
			} else if (tier >= 2) {
				playRngdle(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 0.7f, 1.0f);
			} else {
				playRngdle(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 0.6f);
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Saves a screenshot of a Mythic (top 1%) card at its peak. */
	static void takeMythicScreenshot() {
		try {
			Minecraft c = Minecraft.getInstance();
			if (c == null || c.gameRenderer.mainRenderTarget() == null) {
				return;
			}
			net.minecraft.client.Screenshot.grab(c.gameDirectory, c.gameRenderer.mainRenderTarget(),
				msg -> c.execute(() -> ModChat.chat(c, msg)));
		} catch (Exception e) {
			NucleusMod.LOGGER.warn("RNGdle screenshot failed: {}", e.toString());
		}
	}

	/** RNGdle sounds on their own volume slider (honors the bypass toggle too). */
	static void playRngdle(net.minecraft.sounds.SoundEvent event, float baseVol, float pitch) {
		try {
			Minecraft client = Minecraft.getInstance();
			if (client == null || client.player == null) {
				return;
			}
			float vol = baseVol * NucleusMod.CONFIG.rngdleVolume / 100f;
			if (vol <= 0.001f) {
				return;
			}
			if (NucleusMod.CONFIG.bypassMinecraftVolume && SystemAudio.play(event, vol, pitch)) {
				return;
			}
			client.player.playSound(event, vol, pitch);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Watches full-set completions and rolls the game every 3rd set. */
	public static void pollSets() {
		try {
			int cur = Scavenger.setsCompleted();
			if (lastSets < 0) {
				lastSets = cur;
				setsAtLastRoll = cur;
				return;
			}
			if (cur > lastSets) {
				lastSets = cur;
				if (NucleusMod.CONFIG.rngdleEnabled && cur - setsAtLastRoll >= SETS_PER_ROLL) {
					setsAtLastRoll = cur;
					start();
				}
			} else if (cur < lastSets) {
				lastSets = cur;
				setsAtLastRoll = cur;
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	public static void onLeave() {
		phase = Phase.IDLE;
		hits = new ArrayList<>();
		lastSets = -1;
		setsAtLastRoll = 0;
		pendingMythicShot = false;
	}

	/**
	 * Card dismissed: achievements + share fire here, after the overlay is
	 * gone, so the big unlock title never collides with the badge list.
	 */
	static void finish() {
		try {
			long today = System.currentTimeMillis() / 86400000L;
			if (NucleusMod.SPEEDRUN.rngdleBestDay != today || totalEp > NucleusMod.SPEEDRUN.rngdleBestEp) {
				NucleusMod.SPEEDRUN.rngdleBestDay = today;
				NucleusMod.SPEEDRUN.rngdleBestNum = number;
				NucleusMod.SPEEDRUN.rngdleBestEp = totalEp;
			}
			java.util.List<String> top = NucleusMod.SPEEDRUN.rngdleBests;
			top.add(number + "|" + totalEp);
			top.sort((a, b) -> Long.compare(topEp(b), topEp(a)));
			while (top.size() > 100) {
				top.remove(top.size() - 1);
			}
			NucleusMod.SPEEDRUN.save();
			int tier = tierOf(totalEp);
			if (tier >= 6) {
				Achievements.unlockFun("rng_top1");
			}
			// Dead median: within half a percent either side of the middle.
			double frac = fracBelow(totalEp);
			if (frac >= 0.495 && frac <= 0.505) {
				Achievements.unlockFun("rng_avg");
			}
			if (tier <= 0) {
				Achievements.unlockFun("rng_trash");
			}
			if (tier >= 5) {
				Minecraft client = Minecraft.getInstance();
				Component rarity = Component.literal(TIERS[tier])
					.withColor(TIER_COLORS[tier] & 0xFFFFFF);
				ModChat.chat(client, Component.literal("§b[NUT] §fRNGdle number rolled : §e"
					+ String.format(java.util.Locale.ROOT, "%,d", number) + " [")
					.append(rarity).append(Component.literal("]")));
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		phase = Phase.IDLE;
		hits = new ArrayList<>();
	}

	static long topEp(String entry) {
		try {
			return Long.parseLong(entry.substring(entry.indexOf('|') + 1));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return -1L;
		}
	}

	static int topNum(String entry) {
		try {
			return Integer.parseInt(entry.substring(0, entry.indexOf('|')));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return 0;
		}
	}

	/** Board entry number ("number|ep"), 0 when malformed. */
	public static int entryNum(String entry) {
		return topNum(entry);
	}

	/** Board entry EP ("number|ep"), -1 when malformed. */
	public static long entryEp(String entry) {
		return topEp(entry);
	}

	/** Overlay fade 0..1: smooth ease in on appear, out over the last 0.6s. */
	public static float fade() {
		if (phase == Phase.IDLE) {
			return 0f;
		}
		long elapsed = System.currentTimeMillis() - startMs;
		float in = smooth01(elapsed / 450f);
		if (phase != Phase.HOLD) {
			return in;
		}
		float out = smooth01((holdEndMs - System.currentTimeMillis()) / 600f);
		return Math.min(in, out);
	}

	/** Card pop 0.94 -> 1 with a slight overshoot over the first 350ms. */
	public static float cardPop() {
		if (phase == Phase.IDLE) {
			return 1f;
		}
		float t = clamp01(phaseElapsed() / 350f);
		float c = 1.70158f;
		float u = t - 1f;
		float e = 1f + (c + 1f) * u * u * u + c * u * u;
		return 0.94f + 0.06f * e;
	}

	/** Tier/rank banner fade 0..1 over the first 450ms of the rarity beat. */
	public static float rarityFade() {
		if (phase != Phase.HOLD) {
			return 0f;
		}
		long total = holdFor();
		long left = holdEndMs - System.currentTimeMillis();
		return smooth01((total - left) / 450f);
	}

	static float clamp01(float v) {
		return Math.min(1f, Math.max(0f, v));
	}

	static float smooth01(float v) {
		float t = clamp01(v);
		return t * t * (3f - 2f * t);
	}

	/** Ease-out-cubic 0..1 for per-badge entrances. */
	public static float easeOut(float v) {
		float t = clamp01(v);
		float u = 1f - t;
		return 1f - u * u * u;
	}

	/** Darken an RGB color by a factor for description lines. */
	public static int darken(int rgb, float f) {
		int r = Math.round(((rgb >> 16) & 0xFF) * f);
		int g = Math.round(((rgb >> 8) & 0xFF) * f);
		int b = Math.round((rgb & 0xFF) * f);
		return (r << 16) | (g << 8) | b;
	}

}
