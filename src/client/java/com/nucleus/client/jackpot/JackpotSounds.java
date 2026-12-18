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
import static com.nucleus.client.jackpot.JackpotAnimation.*;
import static com.nucleus.client.jackpot.JackpotGeometry.*;
import static com.nucleus.client.jackpot.JackpotPreview.*;
import static com.nucleus.client.jackpot.JackpotView.*;
import static com.nucleus.client.jackpot.JackpotItems.*;
import static com.nucleus.client.jackpot.JackpotWheel.*;
import com.nucleus.client.sound.Synth;
import com.nucleus.client.sound.SynthMixer;
import com.nucleus.client.sound.SynthVoices;
import com.nucleus.client.sound.SystemAudio;
import com.nucleus.client.achievements.Achievements;

/**
 * Sound side of the gambling show: generated-audio volume, flapper click
 * track, win music planning, mini-gamble lock sounds and the wheel's
 * tick/whoosh sounds. Methods that were synchronized still lock on
 * JackpotAnimation.class, so timing with the animation state is unchanged.
 */
public final class JackpotSounds {
	private JackpotSounds() {
	}

	/** Generated-audio loudness: the jackpot slider and the pack's own volume, plus Minecraft's master unless bypassed. */
	static double synthVolume() {
		return baseVolume() * SoundPack.volumeScale();
	}

	/** Like {@link #synthVolume()} without the pack's own volume (pack previews add their own). */
	static double baseVolume() {
		double v = NucleusMod.CONFIG.jackpotVolume / 100.0;
		if (!NucleusMod.CONFIG.bypassMinecraftVolume) {
			try {
				v *= Minecraft.getInstance().options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}
		return v;
	}
	/**
	 * The wheel's motion is a known curve, so every moment a peg slides
	 * off the flapper tip (its slip angle, per peg) is known in advance.
	 * Queue each click on the mixer clock at that exact moment: it lands
	 * on the frame the flap snaps, with the output latency already paid,
	 * instead of being fired a frame late and then delayed again by the
	 * sound engine. Falls back to the frame-detected click if the line
	 * isn't up or the sound can't be decoded.
	 */
	static void scheduleClicks() {
		synchronized (JackpotAnimation.class) {
			clicksScheduled = false;
			if (clickTrack != null) {
				clickTrack.stop();
				SynthMixer.remove(clickTrack);
				clickTrack = null;
			}
			if (!FlapperPhysics.reaches() || !SynthMixer.ready()) {
				return;
			}
			SoundPack.Pack pack = SoundPack.current();
			float[][] pcm = SystemAudio.floatPcm(pack.click());
			if (pcm == null || pcm.length < 2) {
				return;
			}
			float[] data = pcm[0];
			int rate = (int) pcm[1][0];
			double d = Math.max(1L, wheelMotionEnd - luckEnd);
			java.util.List<Double> times = new java.util.ArrayList<>();
			for (int i = 0; i < FlapperPhysics.PEGS; i++) {
				double base = FlapperPhysics.slipDeg(i) - FlapperPhysics.PEG_ANG[i];
				double kMin = Math.ceil((wheelStartAngle - base) / 360.0);
				double kMax = Math.floor((wheelStartAngle + wheelTotal - base) / 360.0);
				for (double k = kMin; k <= kMax; k++) {
					double target = base + 360.0 * k;
					double frac = (target - wheelStartAngle) / wheelTotal;
					if (frac <= 0.0 || frac >= 1.0) {
						continue;
					}
					double u = 1.0 - Math.pow(1.0 - frac, 1.0 / wheelEase);
					times.add(luckEnd + u * d);
				}
			}
			if (edgeRun && finale != null && finale.flip) {
				times.add(finale.decisionAt);
			}
			java.util.Collections.sort(times);
			Synth.ScoreTrack st = new Synth.ScoreTrack(0.2);
			double last = -1e9;
			double span = Math.max(1.0, wheelEnd - luckEnd);
			long nowMs = System.currentTimeMillis();
			for (double t : times) {
				if (t - last < 38.0 || t < nowMs) {
					continue;
				}
				last = t;
				float pitch = (float) (1.0 + 0.5 * Math.min(1.0, (t - luckEnd) / span)) * pack.clickPitch();
				st.add(new SynthVoices.SampleVoice(data, rate, pitch).at(t).gain(0.4 * pack.clickGain()).send(0.0));
			}
			st.sort();
			st.volume = Synth.jackpotVolume;
			clickTrack = st;
			SynthMixer.addScheduled(st);
			clicksScheduled = true;
		}
	}
	/** Queues the MAXWIN score on the roll-up plan (reveal = wheelEnd). */
	static void scheduleMusic() {
		synchronized (JackpotAnimation.class) {
			try {
				WinMusic.schedule(wheelEnd, speedCeleb(), WinRollup.segStarts(), WinRollup.segEnds(),
					WinRollup.crawlFracs(), WinRollup.totalMs(), plannedCoins < LOSE_BELOW_COINS, !edgeRun,
					type == DropType.JADE_DYE);
			} catch (Exception e) {
				NucleusMod.LOGGER.warn("Win music failed to plan: {}", e.toString());
			}
		}
	}
	/**
	 * Mini-gamble rollover: rapid ticks while the number flickers, then a
	 * verdict chord the moment it locks — dragon roar for the top rolls,
	 * bright ding for good ones, sad low tones for the bad ones.
	 */
	static void tickMiniSounds(Minecraft client, long now, float s, Stage stage) {
		tickFlapperDecay(0.05f);
		if (client.player == null) {
			return;
		}
		float p = stageProgress(stage);
		boolean locked = p > MINI_LOCK_AT;
		boolean wasDinged = stage == Stage.POWER ? powerDinged : luckDinged;
		if (locked && !wasDinged) {
			if (stage == Stage.POWER) {
				powerDinged = true;
			} else {
				luckDinged = true;
			}
			// Config-screen previews are just for show: never unlock achievements.
			if (!previewRun) {
				Achievements.onGambleRoll(stage == Stage.POWER, stage == Stage.POWER ? powerRoll() : luckRoll());
			}
			miniLockSound(client, stage);
			return;
		}
		if (!locked && now >= nextMiniAt) {
			nextMiniAt = now + (long) (90 / s);
			try {
				playJackpot(client, SoundPack.current().tick(), 0.4f, 0.8f + p * 0.6f);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}
	}
	/** Lock verdict: dragon roar above 60, ding for good, thud for bad. */
	static void miniLockSound(Minecraft client, Stage stage) {
		SoundPack.Pack pack = SoundPack.current();
		try {
			if (stage == Stage.POWER) {
				if (powerRoll() > 60) {
					playJackpot(client, pack.big(), 0.9f, 1.0f);
					playJackpot(client, pack.good(), 0.7f, verdictPitch(pack, 1.6f));
					return;
				}
				String label = powerLabel();
				if (label.equals("Powerful")) {
					playJackpot(client, pack.good(), 0.7f, verdictPitch(pack, 1.5f));
				} else if (label.equals("Decent")) {
					playJackpot(client, pack.good(), 0.6f, verdictPitch(pack, 1.2f));
				} else {
					playJackpot(client, pack.bad(), 0.5f, verdictPitch(pack, 0.45f));
				}
				return;
			}
			if (luckRoll() > 60) {
				playJackpot(client, pack.big(), 0.9f, 1.1f);
				playJackpot(client, pack.good(), 0.7f, verdictPitch(pack, 1.7f));
				return;
			}
			String label = luckLabel();
			if (label.equals("Lucky")) {
				playJackpot(client, pack.good(), 0.7f, verdictPitch(pack, 1.5f));
			} else if (label.equals("Average")) {
				playJackpot(client, pack.good(), 0.6f, verdictPitch(pack, 1.0f));
			} else if (label.equals("Unlucky")) {
				playJackpot(client, pack.bad(), 0.5f, verdictPitch(pack, 0.6f));
			} else {
				playJackpot(client, pack.bad(), 0.5f, verdictPitch(pack, 0.4f));
				playJackpot(client, pack.bad(), 0.4f, verdictPitch(pack, 0.3f));
			}
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Classic pitches its one sound up and down to tell verdicts apart; other packs have their own sounds, so stay nearer their real pitch. */
	static float verdictPitch(SoundPack.Pack pack, float pitch) {
		if (pack.id().equals("classic")) {
			return pitch;
		}
		return Math.max(0.5f, Math.min(2.0f, 1.0f + (pitch - 1.0f) * 0.4f));
	}

	/**
	 * Jackpot chime via the OS mixer (ignores Minecraft's volume sliders),
	 * scaled by the mod's own "Jackpot volume" slider. Falls back to the
	 * normal mixer path if decoding ever fails.
	 */
	public static void playJackpot(Minecraft client, SoundEvent event, float baseVolume, float pitch) {
		try {
			if (client == null || client.player == null) {
				return;
			}
			float vol = (float) (baseVolume * NucleusMod.CONFIG.jackpotVolume / 100.0 * SoundPack.volumeScale());
			if (NucleusMod.CONFIG.bypassMinecraftVolume && SystemAudio.play(event, vol, pitch)) {
				return;
			}
			client.player.playSound(event, vol, pitch);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}
	static void tickWheelSounds(Minecraft client, long now, float s, float dt) {
		float p = stageProgress(Stage.WHEEL);
		// Fallback only (layouts where the flap can't reach the pegs, e.g.
		// 4:3): pegs flick a free spring as they pass the pointer. Normally
		// FlapperPhysics does the real contact, per frame (flapperAngle).
		double rel = pointerRestAngle(wheelAngle());
		int idx = pegIndexAt(rel);
		boolean physical = FlapperPhysics.reaches();
		if (lastPegIdx >= 0 && !physical) {
			int crossed = (lastPegIdx - idx + FlapperPhysics.PEGS) % FlapperPhysics.PEGS;
			if (crossed > 0 && crossed < 8) {
				// Pegs strike the tip in their direction of travel: the tip
				// hangs below the pivot, so a clockwise push is NEGATIVE in
				// pose space (positive rotation swings a downward tip left).
				flapperVel -= crossed * 7.0;
				if (client.player != null
					&& now - lastKickSoundAt > (long) (45 / s)) {
					lastKickSoundAt = now;
					try {
						playJackpot(client, SoundPack.current().click(),
							0.4f * SoundPack.current().clickGain(), (1.0f + 0.5f * p) * SoundPack.current().clickPitch());
					} catch (Exception ex) {
						NucleusLog.ignored(ex);
					}
				}
			}
		}
		lastPegIdx = idx;

		if (!physical) {
			tickFlapperDecay(dt);
		}
		EdgeStress.tick(now);
		if (client.player == null) {
			return;
		}
		// Heartbeat blasts near the landing (edge runs have the stress bed's own heart).
		if (!edgeRun && p > 0.75f && now >= nextHeartAt) {
			nextHeartAt = now + (long) (600 / s);
			try {
				SoundPack.Pack pk = SoundPack.current();
				net.minecraft.sounds.SoundEvent beat = SoundPack.drum(pk);
				if (beat != null) {
					playJackpot(client, beat, 0.35f, 0.7f);
				} else if (pk.id().equals("classic")) {
					playJackpot(client, SoundPack.current().id().equals("classic") ? SoundEvents.FIREWORK_ROCKET_BLAST : SoundPack.current().coin(), 0.22f, 0.5f);
				} else {
					playJackpot(client, pk.tick(), 0.25f, 0.5f);
				}
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}
	}
}
