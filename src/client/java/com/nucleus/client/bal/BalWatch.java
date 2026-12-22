package com.nucleus.client.bal;

import com.nucleus.NucleusLog;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.phys.Vec3;

import com.nucleus.NucleusMod;
import com.nucleus.client.ChatLines;
import com.nucleus.client.hollows.HollowsDetector;

/**
 * Bal detector, tuned on a logged spawn / despawn / kill session:
 * <ul>
 * <li><b>Which cube is Bal.</b> Bal and the Yogs filling Khazad-dûm are
 * all magma cubes, but Bal's max health attribute reads 1 while every Yog
 * has 35,000 (or a multiple). Max health arrives with the body, so no
 * nameplate is needed and it works as far out as his body loads.</li>
 * <li><b>SPAWNING.</b> He appears at size 1 and grows (1, 3, 7, 11 ... 27,
 * 29) to full size 29, when he turns active ("[BOSS] Bal: You cannot best
 * me!" lands right at 27 -> 29). Body below full size = still spawning.
 * The spawn chat line ("The ground starts to shake...") arrives in the
 * same instant and covers the gap before his body loads.</li>
 * <li><b>SPAWNED.</b> Body at active size (27+): switches the tick it gets there.
 * (Also if he stops growing at a big size, in case Hypixel ever changes
 * the final size.)</li>
 * <li><b>DESPAWNED.</b> Body gone: switches the poll it disappears (no
 * grace period); standing in Khazad-dûm with no body is despawned too.
 * Only a body that vanished because you teleported far away (beyond any
 * load range) doesn't count; that's UNKNOWN until something new is
 * seen.</li>
 * <li><b>DED.</b> The death line ("...retreats into the lava") starts the
 * 60s {@link BalTimer}; while it runs he's dead (he shrinks 29 -> ~18
 * and vanishes during it).</li>
 * <li><b>Out of sight</b> the newest thing known is shown, but only for
 * as long as it can still be true: right after the timer ends he's
 * SPAWNED for {@link BalTimer#READY_HOLD_MILLIS}; a death or despawn seen
 * is DESPAWNED for a respawn plus that hold. After that it's UNKNOWN,
 * since someone else may have killed him meanwhile.</li>
 * </ul>
 * <li><b>Someone else's kill.</b> When you see him die or vanish without
 * getting the death line, that starts the {@link BalTimer} too (see
 * {@link #goneInView}). Only from inside Khazad-dûm with him in view: a
 * timer that starts through walls would tell more than the game does.</li>
 * Polled every client tick in the Hollows, so changes show within 50ms.
 */
public final class BalWatch {
	public enum BalState {
		SPAWNING, SPAWNED, DESPAWNED, DED, UNKNOWN
	}

	private static final String SPAWN_LINE = "the ground starts to shake and the lava bubbles";
	/**
	 * Active from size 27 on (from the log: he grows ... 23, 27, 29 and was
	 * already fighting back at 27; 29 is the final size).
	 */
	private static final int FULL_SIZE = 27;
	/** If he ever stops growing above this for STALL_MS, treat him as fully spawned. */
	private static final int BIG_SIZE = 20;
	private static final long STALL_MS = 1_500L;
	/** A spawn line counts as "spawning" this long while his body hasn't loaded yet. */
	private static final long SPAWN_LINE_MS = 4_000L;
	/** Bal max health reads 1; Yogs 35,000+. Anything this low on a magma cube is him. */
	private static final int BAL_MAX_HEALTH_CAP = 1_000;
	/** A body vanishing further than this was a teleport, not a despawn (blocks). */
	private static final double TELEPORT_RANGE = 96.0;

	/** He counts as seen this long after he was last in view (a pillar or a turn in between). */
	private static final long IN_VIEW_MS = 3_000L;
	/** Further away than this a vanishing body may just have unloaded (blocks). */
	private static final double DESPAWN_RANGE = 40.0;

	private static long spawnLineAt = 0L;
	/** Last time nothing blocked the view between the player and him. */
	private static long inViewAt = 0L;
	/** This body has started shrinking: he's dying, so it can't start the timer again. */
	private static boolean dying = false;
	private static boolean bodyPresent = false;
	private static int bodySize = 0;
	private static int maxSizeThisSpawn = 0;
	private static long grewAt = 0L;
	private static long bodySeenAt = 0L;
	/** Last time his body was seen while he was alive (not shrinking after a death). */
	private static long aliveSeenAt = 0L;
	private static Vec3 bodyPos = null;
	/** When his body vanished while we were in range (a despawn/death seen happening). */
	private static long goneSeenAt = 0L;
	private static boolean inArena = false;
	private static boolean loggedYog = false;

	private BalWatch() {
	}

	public static void resetLobby() {
		spawnLineAt = 0L;
		inViewAt = 0L;
		dying = false;
		bodyPresent = false;
		bodySize = 0;
		maxSizeThisSpawn = 0;
		grewAt = 0L;
		bodySeenAt = 0L;
		aliveSeenAt = 0L;
		bodyPos = null;
		goneSeenAt = 0L;
		inArena = false;
		loggedYog = false;
	}

	/** The Bal state line and the Bal timer both need him watched. */
	private static boolean watching() {
		return NucleusMod.CONFIG.balDetectorEnabled || NucleusMod.CONFIG.balTimerEnabled;
	}

	/**
	 * Did the player just see him go? {@code sinceInView}: ms since he was
	 * last in plain view. (Pure, tested.)
	 */
	static boolean goneInView(boolean inArena, double distance, long sinceInView) {
		return inArena && distance <= DESPAWN_RANGE && sinceInView >= 0L && sinceInView < IN_VIEW_MS;
	}

	/** He only ever shrinks when he dies: well below the size he had reached. (Pure, tested.) */
	static boolean shrinking(int size, int maxSize) {
		return maxSize >= BIG_SIZE && size <= maxSize - 2;
	}

	/** Starts the respawn timer for a death seen without its chat line. */
	private static void startTimerIfSeen(long now, double distance, String what) {
		if (!BalTimer.isRunning() && goneInView(inArena, distance, now - inViewAt)) {
			NucleusMod.LOGGER.info("BalWatch: saw Bal {}, starting the timer", what);
			BalTimer.start();
		}
	}

	/** Server chat: the spawn line (the death line is handled by {@link BalTimer}). */
	public static void onGameMessage(String raw) {
		if (raw == null || !watching()) {
			return;
		}
		String low = HollowsDetector.stripFormatting(raw).toLowerCase(Locale.ROOT);
		if (ChatLines.isPlayerChat(low)) {
			return;
		}
		if (low.contains(SPAWN_LINE)) {
			spawnLineAt = System.currentTimeMillis();
		}
	}

	private static int maxHealth(MagmaCube cube) {
		try {
			return (int) cube.getAttributeBaseValue(Attributes.MAX_HEALTH);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return -1;
		}
	}

	/** Every client tick in the Hollows: is his body loaded, and how big is it? */
	public static void tick(Minecraft client) {
		if (!watching()) {
			return;
		}
		if (client.player == null || client.level == null || !HollowsDetector.isInCrystalHollows()) {
			bodyPresent = false;
			inArena = false;
			return;
		}
		long now = System.currentTimeMillis();
		MagmaCube bal = null;
		try {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (!(entity instanceof MagmaCube cube) || !cube.isAlive()) {
					continue;
				}
				int hp = maxHealth(cube);
				if (hp > 0 && hp <= BAL_MAX_HEALTH_CAP) {
					bal = cube;
					break;
				}
				if (!loggedYog && hp > 0) {
					loggedYog = true;
					NucleusMod.LOGGER.info("BalWatch: Yog reference (size {}, max health {})", cube.getSize(), hp);
				}
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		inArena = HollowsDetector.inKhazadDum(client);
		if (bal != null) {
			int size = bal.getSize();
			if (!bodyPresent) {
				maxSizeThisSpawn = 0;
				dying = false;
				inViewAt = 0L;
				NucleusMod.LOGGER.info("BalWatch: Bal appeared (size {}, {} blocks away)", size,
					(int) Math.sqrt(bal.distanceToSqr(client.player)));
			}
			if (size > maxSizeThisSpawn) {
				maxSizeThisSpawn = size;
				grewAt = now;
			}
			bodyPresent = true;
			bodySize = size;
			bodySeenAt = now;
			if (!BalTimer.isRunning()) {
				aliveSeenAt = now;
			}
			bodyPos = bal.position();
			if (client.player.hasLineOfSight(bal)) {
				inViewAt = now;
			}
			if (!dying && shrinking(size, maxSizeThisSpawn)) {
				dying = true;
				startTimerIfSeen(now, Math.sqrt(bal.distanceToSqr(client.player)), "die");
			}
		} else if (bodyPresent) {
			bodyPresent = false;
			double d = bodyPos == null ? 0 : Math.sqrt(bodyPos.distanceToSqr(client.player.position()));
			boolean seenGo = d <= TELEPORT_RANGE;
			if (seenGo) {
				goneSeenAt = now;
			}
			if (!dying) {
				startTimerIfSeen(now, d, "vanish");
			}
			NucleusMod.LOGGER.info("BalWatch: Bal gone ({} blocks away{})", (int) d, seenGo ? "" : ", teleported away");
		}
	}

	public static BalState state() {
		long now = System.currentTimeMillis();
		boolean full = bodySize >= FULL_SIZE
			|| (maxSizeThisSpawn >= BIG_SIZE && now - grewAt >= STALL_MS);
		return decide(now, BalTimer.isRunning(), BalTimer.isReady(), bodyPresent, full, inArena,
			spawnLineAt, goneSeenAt, BalTimer.lastStartAt(), aliveSeenAt);
	}

	/** The state from what's known (pure, tested). */
	static BalState decide(long now, boolean timerRunning, boolean timerReady, boolean body, boolean full,
			boolean inArena, long spawnLineAt, long goneSeenAt, long killAt, long aliveSeenAt) {
		if (timerRunning) {
			return BalState.DED;
		}
		if (body) {
			return full ? BalState.SPAWNED : BalState.SPAWNING;
		}
		// Spawn line just arrived, body not loaded yet.
		if (spawnLineAt > 0L && now - spawnLineAt < SPAWN_LINE_MS && spawnLineAt > goneSeenAt) {
			return BalState.SPAWNING;
		}
		// Standing in his arena with no body: he's not there.
		if (inArena) {
			return BalState.DESPAWNED;
		}
		// Elsewhere. Your kill's countdown just ended: he should be back.
		if (timerReady) {
			return BalState.SPAWNED;
		}
		// A death or despawn seen, no sign of him since: down, but only
		// until he could have respawned (and been killed by someone else).
		long lastDown = Math.max(goneSeenAt, killAt);
		long lastUp = Math.max(aliveSeenAt, spawnLineAt);
		if (lastDown > 0L && lastDown >= lastUp
				&& now - lastDown < BalTimer.DURATION_MILLIS + BalTimer.READY_HOLD_MILLIS) {
			return BalState.DESPAWNED;
		}
		return BalState.UNKNOWN;
	}

	/** Seconds since Bal was last known up (body or spawn line), -1 = never this lobby. */
	public static long secondsSinceSeen() {
		long last = Math.max(bodySeenAt, spawnLineAt);
		return last <= 0L ? -1L : (System.currentTimeMillis() - last) / 1000L;
	}
}
