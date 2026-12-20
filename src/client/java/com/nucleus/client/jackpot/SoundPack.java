package com.nucleus.client.jackpot;

import com.nucleus.NucleusLog;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import com.nucleus.NucleusMod;
import com.nucleus.client.sound.Synth;
import com.nucleus.client.sound.SynthMixer;
import com.nucleus.client.sound.SynthVoices;
import com.nucleus.client.sound.SystemAudio;
import com.nucleus.client.ui.MenuTheme;

/**
 * Gambling sound packs: which sounds the wheel animation uses for the peg
 * clicks, the power/luck roll ticks and verdicts, and the win screen's
 * counting, tier breaks, jingles and lock. One per Crystal
 * Hollows area, unlocked at the same achievement shares as the menu
 * themes (see {@link MenuTheme}). The generated music (edge stress bed,
 * win fanfare, sad trombone) is shared by all of them.
 */
public final class SoundPack {
	private SoundPack() {
	}

	/**
	 * One pack. {@code click}: a peg slipping off the flapper (pitch climbs
	 * 1.0 -> 1.5 over the spin, times {@code clickPitch}). {@code tick}: the
	 * roll counters flickering. {@code good} / {@code big} / {@code bad}:
	 * the lock verdict for a good roll, a top roll (60+), a poor one; {@code
	 * big} also roars on the biggest payouts. Win screen: {@code coin} is
	 * the counter counting up, {@code arp} the note-block instrument of the
	 * rising jingles, {@code tierUp} each BIG / SUPER / MEGA WIN break and
	 * {@code lock} the reveal and the final number locking in.
	 */
	public record Pack(String id, String name, int unlockPct, String desc, SoundEvent click, float clickPitch,
		float clickGain, SoundEvent tick, SoundEvent good, SoundEvent big, SoundEvent bad, SoundEvent coin,
		SoundEvent arp, SoundEvent tierUp, SoundEvent lock) {
	}

	public static final Pack[] PACKS = {
		new Pack("classic", "Classic", 0, "The original: experience orb clicks, plings and a dragon's roar.",
			SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f, SoundEvents.EXPERIENCE_ORB_PICKUP,
			SoundEvents.EXPERIENCE_ORB_PICKUP, SoundEvents.ENDER_DRAGON_GROWL, SoundEvents.EXPERIENCE_ORB_PICKUP,
			SoundEvents.EXPERIENCE_ORB_PICKUP, SoundEvents.NOTE_BLOCK_PLING.value(), SoundEvents.PLAYER_LEVELUP,
			SoundEvents.PLAYER_LEVELUP),
		new Pack("casino", "Casino", 0, "Slot machine: snappy hi-hat ticks, harp jingles, coin clinks and fireworks.",
			SoundEvents.NOTE_BLOCK_HAT.value(), 1.0f, 1.1f, SoundEvents.NOTE_BLOCK_HAT.value(),
			SoundEvents.NOTE_BLOCK_PLING.value(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundEvents.NOTE_BLOCK_BASS.value(),
			SoundEvents.CHAIN_HIT, SoundEvents.NOTE_BLOCK_HARP.value(), SoundEvents.FIREWORK_ROCKET_TWINKLE,
			SoundEvents.PLAYER_LEVELUP),
		new Pack("goblin", "Goblin Burrows", 20, "Xylophone and banjo, popping loot and goblin-ish piglin cheers.",
			SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1.0f, 1.0f, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(),
			SoundEvents.PIGLIN_ADMIRING_ITEM, SoundEvents.PIGLIN_CELEBRATE, SoundEvents.PIGLIN_JEALOUS,
			SoundEvents.ITEM_PICKUP, SoundEvents.NOTE_BLOCK_BANJO.value(), SoundEvents.PIGLIN_ADMIRING_ITEM,
			SoundEvents.PIGLIN_CELEBRATE),
		new Pack("precursor", "Precursor Remnants", 40, "Chiptune blips and humming ancient machinery.",
			SoundEvents.NOTE_BLOCK_BIT.value(), 1.0f, 0.9f, SoundEvents.NOTE_BLOCK_BIT.value(),
			SoundEvents.BEACON_POWER_SELECT, SoundEvents.BEACON_ACTIVATE, SoundEvents.BEACON_DEACTIVATE,
			SoundEvents.NOTE_BLOCK_BIT.value(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundEvents.BEACON_POWER_SELECT,
			SoundEvents.BEACON_ACTIVATE),
		new Pack("fairy", "Fairy Grotto", 50, "Flutes, chimes and allay giggles from the hidden grottos.",
			SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.0f, 0.9f, SoundEvents.NOTE_BLOCK_FLUTE.value(),
			SoundEvents.ALLAY_ITEM_GIVEN, SoundEvents.ILLUSIONER_CAST_SPELL, SoundEvents.ALLAY_ITEM_TAKEN,
			SoundEvents.AMETHYST_BLOCK_STEP, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundEvents.ENCHANTMENT_TABLE_USE,
			SoundEvents.ILLUSIONER_CAST_SPELL),
		new Pack("khazad", "Khazad-dûm", 60, "Bubbling lava, forge-iron notes, blaze fire and a beastly roar.",
			SoundEvents.LAVA_POP, 1.0f, 1.3f, SoundEvents.LAVA_POP,
			SoundEvents.BLAZE_SHOOT, SoundEvents.RAVAGER_ROAR, SoundEvents.FIRE_EXTINGUISH,
			SoundEvents.LAVA_POP, SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundEvents.FIRECHARGE_USE,
			SoundEvents.BLAZE_SHOOT),
		new Pack("jungle", "Jungle Temple", 75, "Wooden clicks, jungle drums, marimba, parrots and the temple bell.",
			SoundEvents.WOODEN_BUTTON_CLICK_ON, 1.0f, 1.2f, SoundEvents.NOTE_BLOCK_BASEDRUM.value(),
			SoundEvents.PARROT_AMBIENT, SoundEvents.BELL_BLOCK, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(),
			SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), SoundEvents.PARROT_AMBIENT,
			SoundEvents.BELL_BLOCK),
		new Pack("divan", "Mines of Divan", 90, "Golden bells, a treasure vault opening and a fanfare.",
			SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 0.8f, SoundEvents.NOTE_BLOCK_BELL.value(),
			SoundEvents.VAULT_OPEN_SHUTTER, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundEvents.ANVIL_LAND,
			SoundEvents.NOTE_BLOCK_BELL.value(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundEvents.VAULT_OPEN_SHUTTER,
			SoundEvents.UI_TOAST_CHALLENGE_COMPLETE),
		new Pack("nucleus", "Crystal Nucleus", 100, "Every achievement. Ringing crystals and the conduit's hum.",
			SoundEvents.AMETHYST_CLUSTER_HIT, 1.0f, 1.2f, SoundEvents.NOTE_BLOCK_CHIME.value(),
			SoundEvents.AMETHYST_BLOCK_CHIME, SoundEvents.CONDUIT_ACTIVATE, SoundEvents.AMETHYST_BLOCK_BREAK,
			SoundEvents.AMETHYST_CLUSTER_HIT, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundEvents.AMETHYST_BLOCK_RESONATE,
			SoundEvents.CONDUIT_ACTIVATE),
	};

	// ------------------------------------------------------------ the generated music

	/**
	 * The pack's instrument for the generated score's melodic parts (arps,
	 * bell runs, jingles), or null for Classic's own synth plucks and bells.
	 */
	public static SoundEvent tone(Pack p) {
		return p.id().equals("classic") ? null : p.arp();
	}

	/** Minor-key packs (the score's chord loop goes i - VI - III - VII instead of I - V - vi - IV). */
	public static boolean minor(Pack p) {
		return p.id().equals("precursor") || p.id().equals("khazad");
	}

	/** Semitones the score is shifted for this pack (darker packs sit lower). */
	public static int keyShift(Pack p) {
		return switch (p.id()) {
			case "khazad" -> -3;
			case "precursor" -> -1;
			case "jungle" -> -2;
			case "nucleus" -> 2;
			case "fairy" -> 3;
			default -> 0;
		};
	}

	/** A sampled drum replacing the synth kick and heartbeat, or null. */
	public static SoundEvent drum(Pack p) {
		return switch (p.id()) {
			case "jungle", "goblin", "casino" -> SoundEvents.NOTE_BLOCK_BASEDRUM.value();
			default -> null;
		};
	}

	private static final java.util.Map<SoundEvent, float[][]> PCM = new java.util.HashMap<>();

	private static float[][] pcm(SoundEvent e) {
		if (e == null) {
			return null;
		}
		synchronized (PCM) {
			float[][] d = PCM.get(e);
			if (d == null) {
				d = SystemAudio.floatPcm(e);
				if (d == null || d.length < 2) {
					// Not cached: sounds may simply not be loaded yet (resource reload).
					return null;
				}
				PCM.put(e, d);
			}
			return d;
		}
	}

	/** A sample played at a playback-rate pitch, or null if it can't be decoded. */
	static Synth.Voice hit(SoundEvent e, double pitch) {
		float[][] d = pcm(e);
		if (d == null) {
			return null;
		}
		return new SynthVoices.SampleVoice(d[0], (int) d[1][0], (float) Math.max(0.2, Math.min(4.0, pitch)));
	}

	/**
	 * A note-block instrument playing MIDI note {@code midi} (note blocks
	 * sound F#4 at pitch 1), folded by octaves into a range that still
	 * sounds natural. Null if it can't be decoded.
	 */
	static Synth.Voice note(SoundEvent e, int midi) {
		double pitch = Math.pow(2.0, (midi - 66) / 12.0);
		while (pitch > 2.2) {
			pitch /= 2.0;
		}
		while (pitch < 0.5) {
			pitch *= 2.0;
		}
		return hit(e, pitch);
	}

	public static boolean unlocked(Pack p) {
		return MenuTheme.unlockedAt(p.unlockPct());
	}

	/** The pack in use: the chosen one if unlocked, else Classic. */
	public static Pack current() {
		String id = NucleusMod.CONFIG.gambleSoundPack;
		for (Pack p : PACKS) {
			if (p.id().equals(id)) {
				return unlocked(p) ? p : PACKS[0];
			}
		}
		return PACKS[0];
	}

	public static void select(Pack p) {
		if (p != null && unlocked(p)) {
			NucleusMod.CONFIG.gambleSoundPack = p.id();
			NucleusMod.CONFIG.save();
		}
	}

	/** Same menu colours as the matching theme (packs and themes share their areas). */
	public static int accent(Pack p) {
		for (MenuTheme.Theme t : MenuTheme.THEMES) {
			if (t.id().equals(p.id()) || (p.id().equals("classic") && t.id().equals("space"))) {
				return t.title()[0];
			}
		}
		return 0x6FD8FF;
	}

	// ------------------------------------------------------------ volume per pack

	/** This pack's own volume, 0-200 percent (on top of the jackpot volume). */
	public static int volumePct(Pack p) {
		Integer v = NucleusMod.CONFIG.soundPackVolume == null ? null : NucleusMod.CONFIG.soundPackVolume.get(p.id());
		return v == null ? 100 : Math.max(0, Math.min(200, v));
	}

	public static void setVolumePct(Pack p, int pct) {
		if (NucleusMod.CONFIG.soundPackVolume == null) {
			NucleusMod.CONFIG.soundPackVolume = new java.util.HashMap<>();
		}
		int v = Math.max(0, Math.min(200, pct));
		if (v == 100) {
			NucleusMod.CONFIG.soundPackVolume.remove(p.id());
		} else {
			NucleusMod.CONFIG.soundPackVolume.put(p.id(), v);
		}
	}

	/** The volume multiplier of the pack in use (1.0 = as recorded). */
	public static double volumeScale() {
		return volumePct(current()) / 100.0;
	}

	// ------------------------------------------------------------ preview

	private static Synth.ScoreTrack previewTrack;

	/**
	 * A two-second taste of the pack at the volume the wheel will really
	 * use (jackpot volume times the pack's own volume): the last pegs
	 * clicking past the flapper as the wheel slows, the verdict, the coin
	 * counter, a tier break and the final lock. A new preview cuts off the
	 * one still playing.
	 */
	public static void preview(Pack p) {
		try {
			stopPreview();
			Synth.ScoreTrack st = new Synth.ScoreTrack(0.25);
			double t0 = System.currentTimeMillis() + 60.0;
			double t = t0;
			boolean any = false;
			// Eight pegs, each a little further apart: the wheel slowing down.
			for (int i = 0; i < 8; i++) {
				any |= add(st, hit(p.click(), (1.25 + 0.03 * i) * p.clickPitch()), t, 0.4 * p.clickGain());
				t += 70 + i * 22;
			}
			t += 120;
			any |= add(st, hit(p.good(), 1.0), t, 0.55);
			t += 380;
			for (int i = 0; i < 5; i++) {
				any |= add(st, hit(p.coin(), 1.3 + 0.12 * i), t, 0.35);
				t += 75;
			}
			t += 60;
			any |= add(st, hit(p.tierUp(), 1.0), t, 0.5);
			t += 520;
			any |= add(st, hit(p.lock(), 1.0), t, 0.55);
			if (!any) {
				previewVanilla(p);
				return;
			}
			st.sort();
			st.volume = () -> JackpotSounds.baseVolume() * volumePct(p) / 100.0;
			previewTrack = st;
			SynthMixer.addScheduled(st);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			previewVanilla(p);
		}
	}

	/** Stops a preview that is still playing. */
	public static void stopPreview() {
		Synth.ScoreTrack old = previewTrack;
		previewTrack = null;
		if (old != null) {
			old.stop();
			SynthMixer.remove(old);
		}
	}

	private static boolean add(Synth.ScoreTrack st, Synth.Voice v, double atMs, double gain) {
		if (v == null) {
			return false;
		}
		st.add(v.at(atMs).gain(gain).send(0.1));
		return true;
	}

	/** Fallback when the samples can't be decoded: the click and the top-roll sound through Minecraft. */
	private static void previewVanilla(Pack p) {
		try {
			float vol = (float) (0.5 * volumePct(p) / 100.0 * NucleusMod.CONFIG.jackpotVolume / 100.0);
			var sm = net.minecraft.client.Minecraft.getInstance().getSoundManager();
			sm.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(p.click(), 1.2f * p.clickPitch(),
				vol));
			sm.play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(p.big(), 1.0f, vol));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}
}
