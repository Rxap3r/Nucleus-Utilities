package com.nucleus.client.jackpot;

import com.nucleus.NucleusLog;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.nucleus.NucleusMod;
import static com.nucleus.client.jackpot.JackpotSounds.*;
import static com.nucleus.client.jackpot.JackpotWheel.*;
import static com.nucleus.client.jackpot.JackpotItems.*;
import static com.nucleus.client.jackpot.JackpotAnimation.*;
import static com.nucleus.client.jackpot.JackpotGeometry.*;
import static com.nucleus.client.jackpot.JackpotPreview.*;

/**
 * Read-only view of the running jackpot for the HUD: the drop, its power
 * and luck labels and colours, the current stage and its progress, the
 * leading slice, coin snapshots and the MAXWIN clocks. Reads under the
 * {@link JackpotAnimation} lock.
 */
public final class JackpotView {
	private JackpotView() {
	}

	public static DropType type() {
		synchronized (JackpotAnimation.class) {
			return type;
		}
	}

	/** Name shown on the reveal (the actual gem for flawless drops). */
	public static String dropName() {
		synchronized (JackpotAnimation.class) {
			if (type == DropType.FLAWLESS_GEMSTONE && flawlessName != null && !flawlessName.isBlank()) {
				return flawlessName + " Gemstone";
			}
			return type.displayName;
		}
	}

	/** Spin-power tier name for the hidden roll (Weak..HYPERSONIC). */
	public static String powerLabel() {
		synchronized (JackpotAnimation.class) {
			int r = powerRoll;
			if (r < 25) {
				return "Weak";
			}
			if (r < 50) {
				return "Decent";
			}
			if (r < 80) {
				return "Powerful";
			}
			return "HYPERSONIC";
		}
	}

	public static int powerColor() {
		synchronized (JackpotAnimation.class) {
			int r = powerRoll;
			if (r < 25) {
				return 0xFF777777;
			}
			if (r < 50) {
				return 0xFF55FF55;
			}
			if (r < 80) {
				return 0xFFFFAA00;
			}
			return 0xFF55FFFF;
		}
	}

	/** Luck tier name for the hidden roll. */
	public static String luckLabel() {
		synchronized (JackpotAnimation.class) {
			int r = luckRoll;
			if (r < 20) {
				return "Super unlucky";
			}
			if (r < 40) {
				return "Unlucky";
			}
			if (r < 60) {
				return "Average";
			}
			if (r < 80) {
				return "Lucky";
			}
			return "SUPER LUCKY!";
		}
	}

	public static int luckColor() {
		synchronized (JackpotAnimation.class) {
			int r = luckRoll;
			if (r < 20) {
				return 0xFF555555;
			}
			if (r < 40) {
				return 0xFF888888;
			}
			if (r < 60) {
				return 0xFFFFAA00;
			}
			if (r < 80) {
				return 0xFF55FF55;
			}
			return 0xFFFFD700;
		}
	}

	/** Number to show: flickering roll until it locks. */
	public static int powerShown(float progress, long now) {
		synchronized (JackpotAnimation.class) {
			if (progress > MINI_LOCK_AT) {
				return powerRoll;
			}
			return (int) ((now / 75L * 37L) % 101L);
		}
	}

	/** Number to show: flickering roll until it locks. */
	public static int luckShown(float progress, long now) {
		synchronized (JackpotAnimation.class) {
			if (progress > MINI_LOCK_AT) {
				return luckRoll;
			}
			return (int) ((now / 75L * 53L) % 101L);
		}
	}

	/** True once the mini-gamble number has locked in. */
	public static boolean miniLocked(Stage s) {
		synchronized (JackpotAnimation.class) {
			return stageProgress(s) > MINI_LOCK_AT;
		}
	}

	public static Stage stage() {
		synchronized (JackpotAnimation.class) {
			if (!active) {
				return Stage.MAXWIN;
			}
			long now = System.currentTimeMillis();
			if (now < introEnd) {
				return Stage.INTRO;
			}
			if (now < powerEnd) {
				return Stage.POWER;
			}
			if (now < luckEnd) {
				return Stage.LUCK;
			}
			if (now < wheelEnd) {
				return Stage.WHEEL;
			}
			return Stage.MAXWIN;
		}
	}

	/** 0..1 progress of the given stage (clamped). */
	public static float stageProgress(Stage s) {
		synchronized (JackpotAnimation.class) {
			long now = System.currentTimeMillis();
			long from;
			long to;
			switch (s) {
				case INTRO -> {
					from = seqStart;
					to = introEnd;
				}
				case POWER -> {
					from = introEnd;
					to = powerEnd;
				}
				case LUCK -> {
					from = powerEnd;
					to = luckEnd;
				}
				case WHEEL -> {
					from = luckEnd;
					to = wheelEnd;
				}
				default -> {
					from = wheelEnd;
					to = seqEnd;
				}
			}
			if (to <= from) {
				return 1f;
			}
			float p = (now - from) / (float) (to - from);
			if (p < 0f) {
				return 0f;
			}
			return Math.min(1f, p);
		}
	}

	/** MAXWIN-phase progress (0 before it starts). Kept for sounds/fades. */
	public static float progress() {
		return stageProgress(Stage.MAXWIN);
	}

	public static DropType leaderType() {
		return leaderType(wheelAngle());
	}

	/** What the flapper reads at rotation {@code theta} (pass the frame's own theta). */
	public static DropType leaderType(double theta) {
		return SLICES[readSlice(theta)].type();
	}

	/** Wheel segment fill color (bright for visibility on the dim backdrop). */
	public static int segmentColor(DropType t) {
		return switch (t) {
			case DIVANS_ALLOY -> 0xFFFF7F00;
			case JADE_DYE -> 0xFF046A38;
			case QUICK_CLAW -> 0xFFAAAAAA;
			case JADERALD -> 0xFF7DD48A;
			case DIVAN_FRAGMENT -> 0xFFC2A94E;
			case GEMSTONE_MIXTURE -> 0xFF7B3FAE;
			case FLAWLESS_GEMSTONE -> 0xFFFF6EC7;
			case PRECIOUS_PEARL -> 0xFFD9CBEF;
		};
	}

	public static List<Coin> coinSnapshot() {
		synchronized (JackpotAnimation.class) {
			return new ArrayList<>(COINS);
		}
	}
	/** Wall ms since MAXWIN began. */
	public static long maxwinElapsedMs(long now) {
		synchronized (JackpotAnimation.class) {
			return Math.max(0L, now - wheelEnd);
		}
	}

	/** Wall ms until the sequence ends. */
	public static long maxwinRemainingMs(long now) {
		synchronized (JackpotAnimation.class) {
			return Math.max(0L, seqEnd - now);
		}
	}

	/** Roll-up clock for the HUD (see {@link WinRollup}). */
	public static double rollupTimeNow() {
		return rollupTime(System.currentTimeMillis());
	}

	/** Intro clock in pre-speed ms (letters slam on this). */
	public static double introTimeNow() {
		synchronized (JackpotAnimation.class) {
			return Math.max(0L, System.currentTimeMillis() - seqStart) * (double) speedEarly();
		}
	}

	/** Edge stress 0..1 for the vignette (0 off edge runs). */
	public static float edgeStress(long now) {
		synchronized (JackpotAnimation.class) {
			return active && edgeRun ? EdgeStress.intensity(now) : 0f;
		}
	}

	/** Heartbeat envelope shared with the stress audio. */
	public static float edgePulse(long now) {
		synchronized (JackpotAnimation.class) {
			return active && edgeRun ? EdgeStress.pulse(now) : 0f;
		}
	}
}
