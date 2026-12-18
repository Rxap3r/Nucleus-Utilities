package com.nucleus.client.sound;

import java.util.ArrayList;
import java.util.List;
import static com.nucleus.client.sound.SynthVoices.*;

/**
 * Tiny synthesizer for the jackpot's generated audio: band-limited
 * oscillators, a state-variable filter, a plate-ish reverb, a drum kit and
 * a handful of instruments, plus {@link ScoreTrack}, which plays a list of
 * timed voices on the {@link SynthMixer} wall clock.
 *
 * <p>All voices are mono with a pan and a reverb send; they render one
 * sample at a time from "seconds since my start", so a score is just a
 * list of (start time, voice) pairs worked out up front.
 */
public final class Synth {
	private Synth() {
	}

	public static final double RATE = SynthMixer.RATE;
	public static final double TAU = Math.PI * 2.0;

	/** Equal-tempered frequency for a MIDI note. */
	/** Loudness for the jackpot's generated tracks (slider x master), read per chunk. */
	public static volatile java.util.function.DoubleSupplier jackpotVolume = () -> 1.0;

	public static double hz(double midi) {
		return 440.0 * Math.pow(2.0, (midi - 69.0) / 12.0);
	}

	// ------------------------------------------------------------ primitives

	/** Xorshift white noise in [-1, 1). */
	public static final class Noise {
		private long s;

		public Noise(long seed) {
			s = seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
			if (s == 0) {
				s = 1;
			}
		}

		public double next() {
			s ^= s << 13;
			s ^= s >>> 7;
			s ^= s << 17;
			return ((s >>> 11) * (1.0 / (1L << 53))) * 2.0 - 1.0;
		}
	}

	static double polyBlep(double t, double dt) {
		if (t < dt) {
			t /= dt;
			return t + t - t * t - 1.0;
		}
		if (t > 1.0 - dt) {
			t = (t - 1.0) / dt;
			return t * t + t + t + 1.0;
		}
		return 0.0;
	}

	/** Band-limited saw oscillator. */
	public static final class Saw {
		private double ph;

		public Saw(double phase) {
			ph = phase;
		}

		public double next(double freq) {
			double dt = Math.min(0.45, Math.abs(freq) / RATE);
			double v = 2.0 * ph - 1.0 - polyBlep(ph, dt);
			ph += dt;
			if (ph >= 1.0) {
				ph -= 1.0;
			}
			return v;
		}
	}

	/** Sine oscillator with a running phase (pitch can glide). */
	static final class Sine {
		private double ph;

		Sine(double phase) {
			ph = phase;
		}

		public double next(double freq) {
			double v = Math.sin(TAU * ph);
			ph += freq / RATE;
			if (ph >= 1.0) {
				ph -= Math.floor(ph);
			}
			return v;
		}
	}

	/** Topology-preserving state-variable filter (stable under modulation). */
	public static final class Svf {
		private double ic1;
		private double ic2;
		public double lp;
		public double bp;
		public double hp;

		public void run(double x, double fc, double q) {
			double g = Math.tan(Math.PI * Math.max(10.0, Math.min(fc, RATE * 0.45)) / RATE);
			double k = 1.0 / Math.max(0.05, q);
			double a1 = 1.0 / (1.0 + g * (g + k));
			double a2 = g * a1;
			double a3 = g * a2;
			double v3 = x - ic2;
			double v1 = a1 * ic1 + a2 * v3;
			double v2 = ic2 + a2 * ic1 + a3 * v3;
			ic1 = 2.0 * v1 - ic1;
			ic2 = 2.0 * v2 - ic2;
			lp = v2;
			bp = v1;
			hp = x - k * v1 - v2;
		}
	}

	public static double clamp01(double x) {
		return x < 0 ? 0 : x > 1 ? 1 : x;
	}

	/** Attack/release gate: 0 before, ramps in over {@code a}, out over {@code r} ending at {@code len}. */
	static double ar(double tv, double a, double len, double r) {
		if (tv < 0 || tv > len) {
			return 0.0;
		}
		double up = a <= 0 ? 1.0 : Math.min(1.0, tv / a);
		double down = r <= 0 ? 1.0 : Math.min(1.0, (len - tv) / r);
		return up * down;
	}

	// ------------------------------------------------------------ voices (instruments: SynthVoices)

	/** One sound in a score. Rendered sample by sample from its own start. */
	public abstract static class Voice {
		double startMs;
		public double len;
		public double gain = 1.0;
		public double pan = 0.0;
		public double send = 0.15;

		/** Mono sample {@code tv} seconds after start (called in order). */
		protected abstract double sample(double tv);

		public Voice at(double ms) {
			startMs = ms;
			return this;
		}

		public Voice gain(double g) {
			gain = g;
			return this;
		}

		public Voice pan(double p) {
			pan = p;
			return this;
		}

		public Voice send(double s) {
			send = s;
			return this;
		}
	}

	// ------------------------------------------------------------ reverb

	/** Small Freeverb-style stereo reverb (mono in). */
	static final class Reverb {
		private final float[][] combL;
		private final float[][] combR;
		private final int[] posL;
		private final int[] posR;
		private final double[] lpL;
		private final double[] lpR;
		private final float[][] apL;
		private final float[][] apR;
		private final int[] apPosL;
		private final int[] apPosR;
		private final double feedback;
		private final double damp;

		Reverb(double size, double damp) {
			int[] combs = { 1116, 1188, 1277, 1356, 1422, 1491 };
			int[] aps = { 556, 441, 341 };
			combL = new float[combs.length][];
			combR = new float[combs.length][];
			posL = new int[combs.length];
			posR = new int[combs.length];
			lpL = new double[combs.length];
			lpR = new double[combs.length];
			for (int i = 0; i < combs.length; i++) {
				combL[i] = new float[combs[i]];
				combR[i] = new float[combs[i] + 23];
			}
			apL = new float[aps.length][];
			apR = new float[aps.length][];
			apPosL = new int[aps.length];
			apPosR = new int[aps.length];
			for (int i = 0; i < aps.length; i++) {
				apL[i] = new float[aps[i]];
				apR[i] = new float[aps[i] + 23];
			}
			feedback = 0.7 + 0.28 * size;
			this.damp = damp;
		}

		/** Processes one input sample into {@code out[0]} (L) and {@code out[1]} (R). */
		public void run(double in, double[] out) {
			double x = in * 0.12;
			double l = 0;
			double r = 0;
			for (int i = 0; i < combL.length; i++) {
				float[] bl = combL[i];
				double yl = bl[posL[i]];
				lpL[i] = yl * (1 - damp) + lpL[i] * damp;
				bl[posL[i]] = (float) (x + lpL[i] * feedback);
				posL[i] = (posL[i] + 1) % bl.length;
				l += yl;
				float[] br = combR[i];
				double yr = br[posR[i]];
				lpR[i] = yr * (1 - damp) + lpR[i] * damp;
				br[posR[i]] = (float) (x + lpR[i] * feedback);
				posR[i] = (posR[i] + 1) % br.length;
				r += yr;
			}
			for (int i = 0; i < apL.length; i++) {
				float[] bl = apL[i];
				double bufl = bl[apPosL[i]];
				bl[apPosL[i]] = (float) (l + bufl * 0.5);
				apPosL[i] = (apPosL[i] + 1) % bl.length;
				l = bufl - l;
				float[] br = apR[i];
				double bufr = br[apPosR[i]];
				br[apPosR[i]] = (float) (r + bufr * 0.5);
				apPosR[i] = (apPosR[i] + 1) % br.length;
				r = bufr - r;
			}
			out[0] = l;
			out[1] = r;
		}
	}

	// ------------------------------------------------------------ score

	/**
	 * Plays a fixed list of voices at their wall-clock start times, through
	 * a shared reverb. Optional global fade lets the next scene take over.
	 */
	public static final class ScoreTrack implements SynthMixer.Track {
		private final List<Voice> pending = new ArrayList<>();
		private final List<Voice> active = new ArrayList<>();
		private final Reverb reverb;
		private final double[] rv = new double[2];
		private float[] sendBuf = new float[0];
		private volatile double gain = 1.0;
		public volatile java.util.function.DoubleSupplier volume = () -> 1.0;
		private volatile double fadeFrom = Double.NaN;
		private volatile double fadeMs = 0.0;
		private volatile boolean stopped = false;
		private double tailUntil = 0.0;

		public ScoreTrack(double roomSize) {
			reverb = new Reverb(roomSize, 0.3);
		}

		/** Adds a voice (call before handing the track to the mixer). */
		public synchronized ScoreTrack add(Voice v) {
			if (v != null && v.len > 0) {
				pending.add(v);
				tailUntil = Math.max(tailUntil, v.startMs + v.len * 1000.0 + 3500.0);
			}
			return this;
		}

		public synchronized void sort() {
			pending.sort((a, b) -> Double.compare(a.startMs, b.startMs));
		}

		public void setGain(double g) {
			gain = g;
		}

		/** Fades everything out starting at wall time {@code at}. */
		public void fadeOut(double at, double ms) {
			fadeMs = Math.max(1.0, ms);
			fadeFrom = at;
		}

		public void stop() {
			stopped = true;
		}

		@Override
		public synchronized boolean render(float[] l, float[] r, int n, double t0Ms, double dtMs) {
			if (stopped) {
				return false;
			}
			double tEnd = t0Ms + n * dtMs;
			double vol;
			try {
				vol = Math.max(0.0, volume.getAsDouble());
			} catch (Exception e) {
				vol = 1.0;
			}
			double g0 = gain * vol;
			while (!pending.isEmpty() && pending.get(0).startMs < tEnd) {
				Voice v = pending.remove(0);
				if (v.startMs + v.len * 1000.0 < t0Ms) {
					continue; // already over (late line start)
				}
				active.add(v);
			}
			if (sendBuf.length < n) {
				sendBuf = new float[n];
			}
			java.util.Arrays.fill(sendBuf, 0, n, 0f);
			for (int i = active.size() - 1; i >= 0; i--) {
				Voice v = active.get(i);
				double pl = Math.cos((v.pan + 1.0) * Math.PI / 4.0) * 1.414;
				double pr = Math.sin((v.pan + 1.0) * Math.PI / 4.0) * 1.414;
				boolean done = false;
				for (int k = 0; k < n; k++) {
					double tv = (t0Ms + k * dtMs - v.startMs) / 1000.0;
					if (tv < 0) {
						continue;
					}
					if (tv > v.len) {
						done = true;
						break;
					}
					double s = v.sample(tv) * v.gain;
					if (Double.isNaN(s) || Double.isInfinite(s)) {
						done = true;
						break;
					}
					l[k] += (float) (s * pl * g0 * fadeAt(t0Ms + k * dtMs));
					r[k] += (float) (s * pr * g0 * fadeAt(t0Ms + k * dtMs));
					sendBuf[k] += (float) (s * v.send);
				}
				if (done) {
					active.remove(i);
				}
			}
			for (int k = 0; k < n; k++) {
				reverb.run(sendBuf[k], rv);
				double f = g0 * fadeAt(t0Ms + k * dtMs);
				l[k] += (float) (rv[0] * f);
				r[k] += (float) (rv[1] * f);
			}
			if (!Double.isNaN(fadeFrom) && t0Ms > fadeFrom + fadeMs) {
				return false;
			}
			return !(pending.isEmpty() && active.isEmpty() && t0Ms > tailUntil);
		}

		private double fadeAt(double t) {
			double ff = fadeFrom;
			if (Double.isNaN(ff) || t <= ff) {
				return 1.0;
			}
			double u = (t - ff) / fadeMs;
			return u >= 1.0 ? 0.0 : (1.0 - u) * (1.0 - u);
		}
	}
}
