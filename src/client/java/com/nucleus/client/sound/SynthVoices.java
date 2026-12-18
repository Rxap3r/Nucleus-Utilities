package com.nucleus.client.sound;

import java.util.ArrayList;
import java.util.List;
import static com.nucleus.client.sound.Synth.*;

/**
 * The synth's instrument voices: drums (kick, snare, clap, hat, crash),
 * hits and sweeps, tonal voices (bell, pluck, bass, brass, pad, choir) and
 * sampled audio. Each renders itself sample by sample from the building
 * blocks in {@link Synth}.
 */
public final class SynthVoices {
	private SynthVoices() {
	}

	public static final class Kick extends Voice {
		private final Sine osc = new Sine(0.25);
		private final Noise n = new Noise(7);
		private final double punch;

		public Kick(double punch) {
			this.punch = punch;
			len = 0.6;
			send = 0.05;
		}

		@Override
		protected double sample(double tv) {
			double f = 46.0 + 120.0 * punch * Math.exp(-tv / 0.032);
			double body = osc.next(f) * Math.exp(-tv / 0.30);
			double click = n.next() * Math.exp(-tv / 0.0035) * 0.35;
			return Math.tanh(1.6 * (body + click)) * 0.9;
		}
	}

	public static final class Snare extends Voice {
		private final Noise n;
		private final Svf f = new Svf();
		private final double decay;

		public Snare(long seed, double decay) {
			n = new Noise(seed);
			this.decay = decay;
			len = decay * 6;
			send = 0.18;
		}

		@Override
		protected double sample(double tv) {
			double tone = Math.sin(TAU * 185 * tv) * Math.exp(-tv / 0.05) * 0.45
				+ Math.sin(TAU * 330 * tv) * Math.exp(-tv / 0.035) * 0.2;
			f.run(n.next(), 1800, 0.7);
			double noise = f.hp * Math.exp(-tv / decay) * 0.8;
			return tone + noise;
		}
	}

	public static final class Clap extends Voice {
		private final Noise n;
		private final Svf f = new Svf();

		public Clap(long seed) {
			n = new Noise(seed);
			len = 0.5;
			send = 0.25;
		}

		@Override
		protected double sample(double tv) {
			double env = 0;
			double[] hits = { 0.0, 0.011, 0.023 };
			for (double h : hits) {
				if (tv >= h) {
					env = Math.max(env, Math.exp(-(tv - h) / 0.006));
				}
			}
			if (tv >= 0.03) {
				env = Math.max(env, 0.7 * Math.exp(-(tv - 0.03) / 0.12));
			}
			f.run(n.next(), 1150, 1.4);
			return f.bp * env * 1.6;
		}
	}

	public static final class Hat extends Voice {
		private final Noise n;
		private final Svf f = new Svf();
		private final double decay;

		public Hat(long seed, double decay) {
			n = new Noise(seed);
			this.decay = decay;
			len = decay * 6;
			send = 0.08;
		}

		@Override
		protected double sample(double tv) {
			f.run(n.next(), 7500, 0.8);
			return f.hp * Math.exp(-tv / decay) * 0.5;
		}
	}

	/** Crash cymbal: bright noise wash plus a metallic ring. */
	public static final class Crash extends Voice {
		private final Noise n;
		private final Svf f = new Svf();
		private final double decay;

		public Crash(long seed, double decay) {
			n = new Noise(seed);
			this.decay = decay;
			len = decay * 4.5;
			send = 0.3;
		}

		@Override
		protected double sample(double tv) {
			double ring = 0;
			double[] fr = { 3150, 4287, 5233, 6719, 7411, 8857 };
			for (int i = 0; i < fr.length; i++) {
				ring += Math.sin(TAU * fr[i] * tv + i) * (1.0 / (i + 2));
			}
			f.run(n.next() * 0.8 + ring * 0.25, 4200, 0.6);
			double env = Math.exp(-tv / decay) * (1.0 - Math.exp(-tv / 0.002));
			return f.hp * env * 0.55;
		}
	}

	/** Cinematic sub drop for big hits. */
	public static final class Boom extends Voice {
		private final Sine osc = new Sine(0.25);
		private final Noise n;
		private final Svf f = new Svf();
		private final double size;

		public Boom(long seed, double size) {
			n = new Noise(seed);
			this.size = size;
			len = 2.2;
			send = 0.2;
		}

		@Override
		protected double sample(double tv) {
			double fq = 32.0 + 48.0 * Math.exp(-tv / 0.11);
			double body = osc.next(fq) * Math.exp(-tv / (0.55 + 0.35 * size));
			f.run(n.next(), 500, 0.7);
			double thump = f.lp * Math.exp(-tv / 0.07) * 1.4;
			return Math.tanh(1.3 * (body + thump)) * (0.6 + 0.4 * size);
		}
	}

	/** Rising noise + pitch sweep into a hit; stops dead at its end. */
	public static final class Riser extends Voice {
		private final Noise n;
		private final Svf f = new Svf();
		private final Saw saw = new Saw(0.0);

		public Riser(long seed, double seconds) {
			n = new Noise(seed);
			len = seconds;
			send = 0.35;
		}

		@Override
		protected double sample(double tv) {
			double u = clamp01(tv / len);
			double fc = 300.0 * Math.pow(25.0, u);
			f.run(n.next(), fc, 2.2);
			double tone = saw.next(110.0 * Math.pow(8.0, u)) * 0.12;
			double env = u * u * Math.min(1.0, (len - tv) / 0.01);
			return (f.bp * 0.9 + tone) * env;
		}
	}

	/** Whoosh: a band of noise sweeping {@code up} or down. */
	public static final class Whoosh extends Voice {
		private final Noise n;
		private final Svf f = new Svf();
		private final boolean up;

		public Whoosh(long seed, double seconds, boolean up) {
			n = new Noise(seed);
			len = seconds;
			this.up = up;
			send = 0.4;
		}

		@Override
		protected double sample(double tv) {
			double u = clamp01(tv / len);
			double fc = up ? 250.0 * Math.pow(24.0, u) : 6000.0 * Math.pow(1.0 / 24.0, u);
			f.run(n.next(), fc, 1.6);
			return f.bp * Math.sin(Math.PI * u) * 0.9;
		}
	}

	/** Two-operator FM bell (sparkles, glissandos, jingles). */
	public static final class Bell extends Voice {
		private final double f;
		private final double decay;

		public Bell(double freq, double decay) {
			f = freq;
			this.decay = decay;
			len = decay * 6;
			send = 0.35;
		}

		@Override
		protected double sample(double tv) {
			double idx = 2.4 * Math.exp(-tv / (decay * 0.5));
			double mod = Math.sin(TAU * f * 3.5 * tv) * idx;
			double car = Math.sin(TAU * f * tv + mod);
			double part = Math.sin(TAU * f * 2.0 * tv) * 0.2 * Math.exp(-tv / (decay * 0.35));
			return (car + part) * Math.exp(-tv / decay) * Math.min(1.0, tv / 0.0015) * 0.5;
		}
	}

	/** Filtered saw pluck (arps). */
	public static final class Pluck extends Voice {
		private final double f;
		private final Saw a = new Saw(0.0);
		private final Saw b = new Saw(0.37);
		private final Svf flt = new Svf();
		private final double bright;

		public Pluck(double freq, double bright) {
			f = freq;
			this.bright = bright;
			len = 0.9;
			send = 0.3;
		}

		@Override
		protected double sample(double tv) {
			double v = a.next(f * 1.003) + b.next(f * 0.997);
			flt.run(v, 300.0 + 5200.0 * bright * Math.exp(-tv / 0.11), 1.1);
			return flt.lp * Math.exp(-tv / 0.22) * Math.min(1.0, tv / 0.002) * 0.38;
		}
	}

	/** Saw bass with a quick filter blip. */
	public static final class Bass extends Voice {
		private final double f;
		private final Saw saw = new Saw(0.0);
		private final Sine sub = new Sine(0.0);
		private final Svf flt = new Svf();

		public Bass(double freq, double seconds) {
			f = freq;
			len = seconds;
			send = 0.03;
		}

		@Override
		protected double sample(double tv) {
			double v = saw.next(f);
			flt.run(v, 160.0 + 1300.0 * Math.exp(-tv / 0.08), 1.3);
			double env = ar(tv, 0.004, len, 0.03) * (0.75 + 0.25 * Math.exp(-tv / 0.1));
			return (flt.lp * 0.55 + sub.next(f) * 0.45) * env * 0.85;
		}
	}

	/** Brass stab / fanfare chord: detuned saws, filter opening on the attack. */
	public static final class Brass extends Voice {
		private final double[] freqs;
		private final Saw[] saws;
		private final Svf flt = new Svf();
		private final double bright;

		public Brass(double[] freqs, double seconds, double bright) {
			this.freqs = freqs;
			this.bright = bright;
			saws = new Saw[freqs.length * 3];
			for (int i = 0; i < saws.length; i++) {
				saws[i] = new Saw((i * 0.618) % 1.0);
			}
			len = seconds;
			send = 0.3;
		}

		@Override
		protected double sample(double tv) {
			double vib = tv > 0.35 ? 1.0 + 0.0025 * Math.sin(TAU * 5.5 * tv) : 1.0;
			double v = 0;
			for (int i = 0; i < freqs.length; i++) {
				double f = freqs[i] * vib;
				v += saws[3 * i].next(f) + saws[3 * i + 1].next(f * 1.004) + saws[3 * i + 2].next(f * 0.9963);
			}
			v /= Math.sqrt(freqs.length * 3.0);
			double rise = 1.0 - Math.exp(-tv / 0.025);
			double fEnv = rise * (0.55 + 0.45 * Math.exp(-tv / 0.35));
			flt.run(v, 400.0 + 4200.0 * bright * fEnv, 0.9);
			return flt.lp * ar(tv, 0.012, len, 0.18) * 0.55;
		}
	}

	/** Soft pad chord: slow attack, gentle filter drift. */
	public static final class Pad extends Voice {
		private final double[] freqs;
		private final Saw[] saws;
		private final Svf flt = new Svf();
		private final double attack;
		private final double release;
		private final double cutoff;

		public Pad(double[] freqs, double seconds, double attack, double release, double cutoff) {
			this.freqs = freqs;
			this.attack = attack;
			this.release = release;
			this.cutoff = cutoff;
			saws = new Saw[freqs.length * 2];
			for (int i = 0; i < saws.length; i++) {
				saws[i] = new Saw((i * 0.37) % 1.0);
			}
			len = seconds;
			send = 0.5;
		}

		@Override
		protected double sample(double tv) {
			double v = 0;
			for (int i = 0; i < freqs.length; i++) {
				v += saws[2 * i].next(freqs[i] * 1.006) + saws[2 * i + 1].next(freqs[i] * 0.994);
			}
			v /= Math.sqrt(freqs.length * 2.0);
			flt.run(v, cutoff * (1.0 + 0.25 * Math.sin(TAU * 0.3 * tv)), 0.8);
			return flt.lp * ar(tv, attack, len, release) * 0.5;
		}
	}

	/** Coin ping: short high metallic tone. */
	public static final class Ping extends Voice {
		private final double f;

		public Ping(double freq) {
			f = freq;
			len = 0.5;
			send = 0.25;
		}

		@Override
		protected double sample(double tv) {
			double env = Math.exp(-tv / 0.08) * Math.min(1.0, tv / 0.0008);
			return (Math.sin(TAU * f * tv) + 0.45 * Math.sin(TAU * f * 2.76 * tv)) * env * 0.3;
		}
	}

	/** Heartbeat thump: a pitched-down sine knock with a little grit. */
	public static final class Thump extends Voice {
		private final Sine osc = new Sine(0.0);
		private final double freq;
		private final double decay;

		public Thump(double freq, double decay) {
			this.freq = freq;
			this.decay = decay;
			len = decay * 7;
			send = 0.08;
		}

		@Override
		protected double sample(double tv) {
			double f = freq * (1.0 + 0.45 * Math.exp(-tv / 0.03));
			double s = osc.next(f);
			double body = s + 0.4 * Math.sin(2 * Math.asin(Math.max(-1, Math.min(1, s)))) * 0.5;
			return body * Math.min(1.0, tv / 0.004) * Math.exp(-tv / decay);
		}
	}

	/** The flapper letting go: a sharp wooden snap with a low knock under it. */
	public static final class Snap extends Voice {
		private final Noise n;
		private final Svf f = new Svf();

		public Snap(long seed) {
			n = new Noise(seed);
			len = 0.5;
			send = 0.3;
		}

		@Override
		protected double sample(double tv) {
			f.run(n.next(), 2600, 1.8);
			double crack = f.bp * Math.exp(-tv / 0.006) * 2.2;
			double knock = Math.sin(TAU * 1650 * tv) * Math.exp(-tv / 0.016) * 0.5;
			double low = Math.sin(TAU * (95 + 60 * Math.exp(-tv / 0.02)) * tv) * Math.exp(-tv / 0.09) * 0.8;
			return crack + knock + low;
		}
	}

	/** The wheel rocking back onto its peg: a dull wooden thunk. */
	public static final class Thunk extends Voice {
		private final Noise n;
		private final Svf f = new Svf();
		private final Sine osc = new Sine(0.0);

		public Thunk(long seed) {
			n = new Noise(seed);
			len = 0.6;
			send = 0.25;
		}

		@Override
		protected double sample(double tv) {
			f.run(n.next(), 700, 1.2);
			double body = osc.next(80 + 90 * Math.exp(-tv / 0.03)) * Math.exp(-tv / 0.13);
			return (body + f.bp * Math.exp(-tv / 0.025) * 0.9) * 0.9;
		}
	}

	/** Comedy "wah wah wah waaah" for the max-lose drops. */
	public static final class SadTrombone extends Voice {
		private final Saw saw = new Saw(0.0);
		private final Saw saw2 = new Saw(0.5);
		private final Svf flt = new Svf();
		private static final double[] NOTES = { 63, 62, 61, 60 };
		private static final double[] DUR = { 0.42, 0.42, 0.42, 1.5 };

		public SadTrombone() {
			len = 3.0;
			send = 0.3;
		}

		@Override
		protected double sample(double tv) {
			double t = tv;
			int k = 0;
			while (k < DUR.length - 1 && t >= DUR[k]) {
				t -= DUR[k];
				k++;
			}
			double d = DUR[k];
			double u = clamp01(t / d);
			double midi = NOTES[k] - 12;
			if (k == DUR.length - 1) {
				midi += 0.35 * Math.sin(TAU * 5.5 * t) * clamp01((t - 0.25) / 0.3) - 0.6 * u * u;
			}
			double f = hz(midi);
			double v = saw.next(f) * 0.6 + saw2.next(f * 1.003) * 0.4;
			double wah = k == DUR.length - 1 ? 0.3 + 0.7 * Math.sin(Math.PI * Math.min(1.0, u * 1.3)) : Math.sin(Math.PI * u);
			flt.run(v, 250 + 1700 * wah, 2.5);
			double env = Math.min(1.0, t / 0.03) * Math.min(1.0, (d - t) / 0.06);
			return flt.lp * env * 0.6;
		}
	}

	/** A decoded sample played at a pitch (playback-rate shift, like vanilla). */
	public static final class SampleVoice extends Voice {
		private final float[] data;
		private final double step;

		public SampleVoice(float[] data, int srcRate, float pitch) {
			this.data = data;
			this.step = srcRate * (double) Math.max(0.1f, pitch) / RATE;
			len = data.length / (srcRate * (double) Math.max(0.1f, pitch)) + 0.01;
			send = 0.0;
		}

		@Override
		protected double sample(double tv) {
			double pos = tv * RATE * step;
			int i0 = (int) pos;
			if (i0 >= data.length - 1) {
				return 0.0;
			}
			double f = pos - i0;
			return data[i0] + (data[i0 + 1] - data[i0]) * f;
		}
	}

	/** "Aah" choir: detuned saws through three vowel formants, slow swell, vibrato. */
	public static final class Choir extends Voice {
		private final double[] freqs;
		private final Saw[] saws;
		private final Svf f1 = new Svf();
		private final Svf f2 = new Svf();
		private final Svf f3 = new Svf();
		private final double attack;

		public Choir(double[] freqs, double seconds, double attack) {
			this.freqs = freqs;
			this.attack = attack;
			saws = new Saw[freqs.length * 3];
			for (int i = 0; i < saws.length; i++) {
				saws[i] = new Saw((i * 0.29) % 1.0);
			}
			len = seconds;
			send = 0.7;
		}

		@Override
		protected double sample(double tv) {
			double vib = 1.0 + 0.004 * Math.sin(TAU * 5.2 * tv) * clamp01((tv - 0.3) / 0.5);
			double v = 0;
			for (int i = 0; i < freqs.length; i++) {
				double f = freqs[i] * vib;
				v += saws[3 * i].next(f) + saws[3 * i + 1].next(f * 1.007) + saws[3 * i + 2].next(f * 0.993);
			}
			v /= Math.sqrt(freqs.length * 3.0);
			f1.run(v, 720, 6.0);
			f2.run(v, 1240, 7.0);
			f3.run(v, 2650, 8.0);
			double out = f1.bp * 1.0 + f2.bp * 0.6 + f3.bp * 0.3;
			return out * ar(tv, attack, len, 0.9) * 0.9;
		}
	}

	/** The "you got robbed" womp womp: two sagging brass notes, the last one sinking. */
	public static final class Womp extends Voice {
		private final Saw a = new Saw(0.0);
		private final Saw b = new Saw(0.33);
		private final Svf flt = new Svf();

		public Womp() {
			len = 1.45;
			send = 0.3;
		}

		@Override
		protected double sample(double tv) {
			boolean second = tv >= 0.38;
			double t = second ? tv - 0.38 : tv;
			double d = second ? 1.05 : 0.34;
			double midi = second ? 50 - 1.4 * Synth.clamp01((t - 0.2) / 0.8) : 53;
			double f = hz(midi) * (1.0 + 0.006 * Math.sin(TAU * 5.0 * t) * clamp01((t - 0.25) / 0.3));
			double v = a.next(f) * 0.6 + b.next(f * 1.005) * 0.4;
			double wah = Math.sin(Math.PI * Math.min(1.0, t / d * 1.15));
			flt.run(v, 220 + 1200 * wah, 2.2);
			double env = Math.min(1.0, t / 0.025) * Math.min(1.0, Math.max(0.0, (d - t) / 0.08));
			return flt.lp * env * 0.75;
		}
	}
}
