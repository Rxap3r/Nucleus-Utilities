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
import static com.nucleus.client.jackpot.JackpotView.*;
import static com.nucleus.client.jackpot.JackpotPreview.*;
import static com.nucleus.client.jackpot.JackpotAnimation.*;

/**
 * Wheel geometry: the slice layout, which rare slices get edgy borders
 * and how wide each slice reads, the flapper angle and the peg under it.
 */
public final class JackpotGeometry {
	private JackpotGeometry() {
	}

	static Slice[] buildSlices() {
		double[] peg = FlapperPhysics.PEG_ANG;
		Slice[] out = new Slice[SLICE_TYPES.length];
		for (int k = 0; k < out.length; k++) {
			double start = peg[k];
			double end = k + 1 < peg.length ? peg[k + 1] : peg[0] + 360.0;
			out[k] = new Slice(SLICE_TYPES[k], start, end, segmentColor(SLICE_TYPES[k]));
		}
		return out;
	}

	/** Live slice table for HUD widgets (chase lights ride slice centers). */
	public static Slice[] slices() {
		return SLICES.clone();
	}
	/** Rare drops worth edging: landing (or almost landing) on these is the sweat. */
	static boolean isEdgyRare(DropType d) {
		return d == DropType.DIVANS_ALLOY || d == DropType.QUICK_CLAW || d == DropType.JADE_DYE;
	}

	/**
	 * Edgeable sides of the slice at index {@code i} as a bitmask (1 = near
	 * start, 2 = near end). A rare slice can edge both knobs; a common slice
	 * can only edge toward a rare neighbour (the near-miss side).
	 */
	static int edgySides(int i) {
		if (isEdgyRare(SLICES[i].type())) {
			return 3;
		}
		int mask = 0;
		int n = SLICES.length;
		if (isEdgyRare(SLICES[(i - 1 + n) % n].type())) {
			mask |= 1;
		}
		if (isEdgyRare(SLICES[(i + 1) % n].type())) {
			mask |= 2;
		}
		return mask;
	}

	/** Width of slice {@code i} as the wheel reads it (between its two boundaries). */
	static double readWidth(int i) {
		int n = SLICES.length;
		return ((bounds[(i + 1) % n] - bounds[i]) % 360.0 + 360.0) % 360.0;
	}
	/**
	 * Flap pose for this frame. With the physical layout it's the contact
	 * sim (pegs lever the flap over and slip off the tip; each slip is a
	 * click on the exact frame it happens); otherwise the old free spring.
	 * Called once per render frame (main thread, same as tick).
	 */
	public static double flapperAngle() {
		return flapperAngle(wheelAngle());
	}

	/** Flap pose for this frame at the frame's own wheel rotation {@code theta}. */
	public static double flapperAngle(double theta) {
		long now = System.currentTimeMillis();
		float p;
		synchronized (JackpotAnimation.class) {
			if (!active || stage() != Stage.WHEEL || !FlapperPhysics.reaches()) {
				return Mth.clamp(flapperAngle, -0.6, 0.6);
			}
			p = stageProgress(Stage.WHEEL);
		}
		int slips = FlapperPhysics.step(theta, now);
		if (slips > 0 && !clicksScheduled && now - lastKickSoundAt > 40L) {
			lastKickSoundAt = now;
			Minecraft client = Minecraft.getInstance();
			playJackpot(client, SoundPack.current().click(),
							0.4f * SoundPack.current().clickGain(), (1.0f + 0.5f * p) * SoundPack.current().clickPitch());
		}
		return FlapperPhysics.angle();
	}
	/** Index of the greatest peg angle at or below the pointer's rest-angle. */
	static int pegIndexAt(double relAngle) {
		double a = ((relAngle % 360.0) + 360.0) % 360.0;
		int best = 0;
		for (int i = 0; i < FlapperPhysics.PEGS; i++) {
			if (FlapperPhysics.PEG_ANG[i] <= a) {
				best = i;
			}
		}
		return best;
	}
}
