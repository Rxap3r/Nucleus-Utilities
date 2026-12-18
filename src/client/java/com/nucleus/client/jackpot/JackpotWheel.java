package com.nucleus.client.jackpot;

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
import static com.nucleus.client.jackpot.JackpotAnimation.*;
import static com.nucleus.client.jackpot.JackpotGeometry.*;
import static com.nucleus.client.jackpot.JackpotPreview.*;
import static com.nucleus.client.jackpot.JackpotView.*;
import static com.nucleus.client.jackpot.JackpotItems.*;

/**
 * Live wheel readout for the HUD: rotation, spin progress, RPM, blur, heat,
 * sparkle and the edge-run (teetering flap) state, plus which slice the
 * flapper reads. Locks on JackpotAnimation.class like the original methods.
 */
public final class JackpotWheel {
	private JackpotWheel() {
	}

	/** 0..1 progress of the wheel's motion (reaches 1 at the stop, before any edge hold). */
	static double wheelMotionProgress() {
		synchronized (JackpotAnimation.class) {
			long now = System.currentTimeMillis();
			if (wheelMotionEnd <= luckEnd) {
				return 1.0;
			}
			return Mth.clamp((now - luckEnd) / (double) (wheelMotionEnd - luckEnd), 0.0, 1.0);
		}
	}

	/** Current wheel rotation in degrees (clockwise): cubic ease keeps a
	 * visible creep through the finale; edge runs use quartic for a longer
	 * crawl onto the boundary. */
	public static double wheelAngle() {
		synchronized (JackpotAnimation.class) {
			long now = System.currentTimeMillis();
			if (edgeRun && finale != null && now >= wheelMotionEnd) {
				// Teeter: creeping toward the slip point / shoved back, then the call.
				return wheelParkAngle + (finale.m0 - finale.margin(now));
			}
			double u = 1.0 - wheelMotionProgress();
			return wheelStartAngle + wheelTotal * (1.0 - Math.pow(u, wheelEase));
		}
	}

	/** 0..1 progress of the wheel's actual spin (1 once it has stopped/parked). */
	public static double motionProgress() {
		return active ? wheelMotionProgress() : 0.0;
	}

	/** 0..1 how close the teetering flap is to going over (0 off the teeter). */
	public static float edgeCloseness(long now) {
		synchronized (JackpotAnimation.class) {
			return active && edgeRun ? EdgeStress.closeness(now) : 0f;
		}
	}

	/** Ms since the edge call was made (the snap or the roll-back), or -1. */
	public static double edgeDecisionAge(long now) {
		synchronized (JackpotAnimation.class) {
			if (!active || !edgeRun || finale == null || now < finale.decisionAt) {
				return -1.0;
			}
			return now - finale.decisionAt;
		}
	}

	/** True when this edge run's call is a flip (snap over), false for a stay. */
	public static boolean edgeFlip() {
		synchronized (JackpotAnimation.class) {
			return finale != null && finale.flip;
		}
	}

	/** True while the flap is balanced on the tip, before the call. */
	public static boolean edgeTeetering(long now) {
		synchronized (JackpotAnimation.class) {
			return active && edgeRun && finale != null && finale.teetering(now);
		}
	}

	/** True when this spin edges a rare boundary (stress bed + vignette). */
	public static boolean edgeRun() {
		synchronized (JackpotAnimation.class) {
			return active && edgeRun;
		}
	}

	/**
	 * Live wheel speed in revolutions per minute (derivative of the ease in
	 * {@link #wheelAngle()}). Measured at 100% wheel speed, so the speed
	 * slider never decides whether the wheel burns — only spin power does.
	 * Always the cubic-ease speed: an edge run's quartic crawl starts a
	 * third faster, and that must not light up fire/blur the same spin
	 * power wouldn't otherwise earn.
	 */
	public static double wheelRpm() {
		synchronized (JackpotAnimation.class) {
			if (!active || stage() != Stage.WHEEL) {
				return 0.0;
			}
			float s = speedWheel();
			if (s <= 0f) {
				return 0.0;
			}
			double u = 1.0 - wheelMotionProgress();
			double durSec = Math.max(1L, wheelMotionEnd - luckEnd) / 1000.0;
			return 3.0 * wheelTotal * u * u / durSec / s / 6.0;
		}
	}

	/** Motion-blur strength 0..1: snaps in with RPM, fades out slowly (see tickHeat). */
	public static double wheelBlur() {
		synchronized (JackpotAnimation.class) {
			if (!active) {
				return 0.0;
			}
			return Mth.clamp(wheelBlurSmooth, 0.0, 1.0);
		}
	}

	/** Wheel speed as it really moves on screen, in degrees per second (for motion blur). */
	public static double wheelDegPerSec() {
		synchronized (JackpotAnimation.class) {
			if (!active || stage() != Stage.WHEEL) {
				return 0.0;
			}
			double u = 1.0 - wheelMotionProgress();
			if (u <= 0.0) {
				return 0.0;
			}
			double durSec = Math.max(1L, wheelMotionEnd - luckEnd) / 1000.0;
			return wheelEase * wheelTotal * Math.pow(u, wheelEase - 1.0) / durSec;
		}
	}

	/** Rim fire intensity 0..1 (0 = no fire). */
	public static double wheelHeat() {
		synchronized (JackpotAnimation.class) {
			return wheelHeat;
		}
	}

	/** Rare-slice sparkle intensity 0..1 from the luck roll (0 below "Lucky"). */
	public static float luckSparkle() {
		synchronized (JackpotAnimation.class) {
			if (luckRoll < SPARKLE_LUCK_MIN) {
				return 0f;
			}
			return 0.2f + 0.8f * (luckRoll - SPARKLE_LUCK_MIN) / (100f - SPARKLE_LUCK_MIN);
		}
	}

	/**
	 * Heat tracks live speed both ways (smooth fade, no multi-second linger);
	 * blur snaps in just as fast but drifts out slower for a soft landing.
	 */
	static void tickHeat(Stage stage, double dt) {
		synchronized (JackpotAnimation.class) {
			double heatTarget = 0.0;
			double blurTarget = 0.0;
			if (stage == Stage.WHEEL) {
				heatTarget = Mth.clamp((wheelRpm() - FIRE_RPM_MIN) / (FIRE_RPM_MAX - FIRE_RPM_MIN), 0.0, 1.0);
				blurTarget = Mth.clamp((wheelRpm() - BLUR_RPM_MIN) / (BLUR_RPM_MAX - BLUR_RPM_MIN), 0.0, 1.0);
			}
			if (heatTarget > wheelHeat) {
				wheelHeat = Math.min(heatTarget, wheelHeat + 2.5 * dt);
			} else {
				wheelHeat = Math.max(heatTarget, wheelHeat - 1.8 * dt);
			}
			if (blurTarget > wheelBlurSmooth) {
				wheelBlurSmooth = Math.min(blurTarget, wheelBlurSmooth + 3.0 * dt);
			} else {
				wheelBlurSmooth = Math.max(blurTarget, wheelBlurSmooth - 0.9 * dt);
			}
		}
	}

	/** Rest-angle (clockwise from top) currently under the pointer. */
	static double pointerRestAngle(double theta) {
		return ((-theta % 360.0) + 360.0) % 360.0;
	}

	/** Slice the flapper is reading at wheel rotation {@code theta}. */
	static int readSlice(double theta) {
		synchronized (JackpotAnimation.class) {
			double rho = pointerRestAngle(theta);
			double b0 = bounds[0];
			double x = ((rho - b0) % 360.0 + 360.0) % 360.0;
			for (int k = bounds.length - 1; k >= 0; k--) {
				if (x >= ((bounds[k] - b0) % 360.0 + 360.0) % 360.0) {
					return k;
				}
			}
			return 0;
		}
	}
}
