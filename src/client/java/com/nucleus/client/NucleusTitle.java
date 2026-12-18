package com.nucleus.client;

import com.nucleus.NucleusLog;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import static com.nucleus.client.NucleusUi.*;
import static com.nucleus.client.NucleusBackdrop.*;

/**
 * The animated menu title: theme colour wave, hover/click physics, the logo
 * explosion and rebuild easter egg, sparks and their sounds.
 */
public final class NucleusTitle {
	private NucleusTitle() {
	}

	/** Title scale near 1.5 that lands on whole screen pixels at the current GUI scale (keeps it crisp). */
	static float crispScale() {
		int gs = guiScale();
		return Math.max(1, Math.round(gs * 1.5f)) / (float) gs;
	}

	static int guiScale() {
		try {
			return Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			return 2;
		}
	}

	/** Big space title centered on cx (same look as {@link #title}). */
	public static void shimmer(GuiGraphicsExtractor gfx, Font font, String text, float cx, float y, float scale) {
		float s = crispScale();
		title(gfx, font, text, cx - font.width(text) * s / 2f, y, s, false);
	}

	// ------------------------------------------------------------ title


	/** Title colour at a spot along the word: the current theme's colour wave. */
	static int titleHue(double pos, double t) {
		return NucleusTheme.titleHue(pos, t);
	}

	// ------------------------------------------------------------ title clicks
	//
	// Every click sends its own wave of hopping letters (waves stack, so a
	// double click sends two). Clicks also add "heat", which cools off all
	// the time: slow clicking never builds any, only sustained fast
	// clicking climbs. Heat sets the note (up a two-octave major scale)
	// and how high the letters jump; near the top the letters tremble and
	// redden, and at full heat the title blows apart. It stays gone until
	// the screen is reopened, when it flies back together.

	static final double HOP_STAGGER = 0.028;
	static final double HOP_LEN = 0.32;
	/** One wave lasts until its last letter lands plus the sparks' life. */
	static final double WAVE_S = 1.4;
	/**
	 * Heat: +1 per click, cooling HEAT_DECAY per second. Clicking at c per
	 * second warms by (c - 3.5)/s, so it takes ~5s of 8 clicks/s (or ~3s of
	 * 10/s) to reach HEAT_MAX; anything slower than 3.5/s never gets there.
	 * Stop clicking for HEAT_GRACE and it drains fast (HEAT_IDLE_DECAY).
	 */
	static final double HEAT_DECAY = 3.5;
	static final double HEAT_MAX = 22.0;
	/** Once you stop clicking for HEAT_GRACE seconds, heat drains at HEAT_IDLE_DECAY per second. */
	static final double HEAT_GRACE = 0.35;
	static final double HEAT_IDLE_DECAY = 14.0;
	/** Idle animation clock: only runs while the logo isn't being clicked. */
	static double idleClock = -1;
	static long idleClockAt = 0L;
	static long lastBusyAt = 0L;
	/** Major scale over two octaves (semitones from the lowest note). */
	static final int[] SCALE = { 0, 2, 4, 5, 7, 9, 11, 12, 14, 16, 17, 19, 21, 23, 24 };
	static final double EXPLODE_S = 1.8;
	/** Rebuild: letters launch over REBUILD_SPREAD, fly REBUILD_FLY each, then settle. */
	static final double REBUILD_SPREAD = 0.55;
	static final double REBUILD_FLY = 0.75;
	static final double REBUILD_SETTLE = 0.35;
	static final double REBUILD_S = REBUILD_SPREAD + REBUILD_FLY + REBUILD_SETTLE;
	/** After the rebuild the comet eases back in over this long. */
	static final double COMET_FADE_IN_S = 1.5;

	/** Active waves: {start ms, spark seed, hop height in thousandths}. */
	static final java.util.List<long[]> WAVES = new java.util.ArrayList<>();
	static double heat = 0;
	static long heatAt = 0L;
	static long explodedAt = 0L;
	static long explodeSeed = 0L;
	static long rebuildAt = 0L;

	/** Screen rect {x1, y1, x2, y2} the title covers (for click tests). */
	public static int[] titleBounds(Font font, String text, float x, float y) {
		float s = crispScale();
		return new int[] { Math.round(x) - 2, Math.round(y) - 2, Math.round(x + font.width(text) * s) + 2,
			Math.round(y + 9 * s + 4) };
	}

	/** True while the title is blown up or rebuilding (clicks are ignored). */
	public static boolean titleBusy() {
		long now = System.currentTimeMillis();
		return explodedAt > 0L || (rebuildAt > 0L && now - rebuildAt < REBUILD_S * 1000);
	}

	/**
	 * Title clicked: adds a wave, warms the heat and plays its note.
	 *
	 * @return 1 when this click blew the title up, -1 when ignored, else 0.
	 */
	public static int titleClicked() {
		long now = System.currentTimeMillis();
		if (titleBusy() || now < rebuildAt) {
			return -1;
		}
		heat = heatNow(now) + 1.0;
		heatAt = now;
		if (heat >= HEAT_MAX) {
			heat = 0;
			WAVES.clear();
			explodedAt = now;
			explodeSeed = now;
			playUi(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 1.1f, 0.6f);
			playUi(net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0f, 0.8f);
			return 1;
		}
		double frac = Math.min(1.0, (heat - 1.0) / (HEAT_MAX - 1.0));
		WAVES.removeIf(w -> now - w[0] > WAVE_S * 1000);
		if (WAVES.size() < 12) {
			// Slow clicks barely bob; frantic clicking makes them jump.
			long amp = Math.round((0.3 + 0.7 * frac) * 1000);
			WAVES.add(new long[] { now, now * 31 + WAVES.size(), amp });
		}
		int semi = SCALE[Math.min(SCALE.length - 1, (int) Math.floor(frac * SCALE.length))];
		float pitch = (float) (0.5 * Math.pow(2.0, semi / 12.0));
		playUi(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), pitch, 0.55f);
		playUi(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f + semi / 48f, 0.35f);
		if (frac >= 0.8) {
			// Last few notes: a warning tick on top.
			playUi(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), 1.6f, 0.5f);
		}
		return 0;
	}

	/** The config screen opened: a blown-up title flies back together. */
	public static void onTitleScreenOpened() {
		if (explodedAt > 0L) {
			explodedAt = 0L;
			rebuildAt = System.currentTimeMillis() + 250L;
			rebuildChimed = false;
			WAVES.clear();
			heat = 0;
			playUi(BEACON_SOUND, 1.4f, 0.5f);
		}
	}

	static void playUi(net.minecraft.sounds.SoundEvent sound, float pitch, float volume) {
		try {
			Minecraft.getInstance().getSoundManager().play(
				net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound, pitch, volume));
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	/** Idle two-tone colour for band b (0 top, 1 middle, 2 bottom) of a letter with this hue. */
	static int bandColor(int hue, int b) {
		return switch (b) {
			case 0 -> NucleusSeason.titleTop(mix(hue, 0xFFFFFFFF, 0.72f));
			case 1 -> mix(hue, 0xFFFFFFFF, 0.25f);
			default -> mix(hue, 0xFF2A1E5A, 0.22f);
		};
	}

	static final int[][] BANDS = { { 0, 3 }, { 3, 5 }, { 5, 9 } };

	static int withAlpha(int argb, float a) {
		int base = (argb >>> 24) == 0 ? 255 : argb >>> 24;
		return ((int) (Math.max(0f, Math.min(1f, a)) * base) << 24) | (argb & 0xFFFFFF);
	}

	/** The idle underline gradient (no comet), faded by {@code alpha}. */
	static void drawUnderline(GuiGraphicsExtractor gfx, float x, float y, float s, int textW, double t,
		double press, float alpha) {
		int lx1 = Math.round(x);
		int lx2 = Math.round(x + textW * s);
		int ly = Math.round(y + 9 * s + 2);
		int len = Math.max(1, lx2 - lx1);
		for (int px = lx1; px < lx2; px += 2) {
			double f = (px - lx1) / (double) len;
			int a = (int) (0x70 * (1.0 - f * 0.85) * alpha);
			if (a <= 1) {
				continue;
			}
			int c = titleHue(f, t) & 0xFFFFFF;
			if (press > 0) {
				c = mix(0xFF000000 | c, 0xFFFF5A3C, (float) press) & 0xFFFFFF;
			}
			gfx.fill(px, ly, Math.min(lx2, px + 2), ly + 1, (a << 24) | c);
		}
	}

	/** 0..1 hop of letter i, e seconds into a wave. */
	static double hop(int i, double e) {
		double k = (e - i * HOP_STAGGER) / HOP_LEN;
		return k <= 0 || k >= 1 ? 0 : Math.sin(k * Math.PI);
	}

	static double heatNow(long now) {
		double gap = (now - heatAt) / 1000.0;
		double cooled = Math.min(gap, HEAT_GRACE) * HEAT_DECAY + Math.max(0.0, gap - HEAT_GRACE) * HEAT_IDLE_DECAY;
		return Math.max(0.0, heat - cooled);
	}

	/**
	 * Clock for the idle look (colour drift, comet). It stands still while
	 * the logo is being clicked (waves in flight or heat left), so the
	 * colours hold steady under the hops, and picks up where it left off.
	 */
	static double idleClock(long nowMs) {
		boolean busy = !WAVES.isEmpty() || heatNow(nowMs) > 0;
		if (idleClock < 0) {
			idleClock = nowMs / 1000.0;
		} else if (!busy) {
			idleClock += Math.min(0.25, (nowMs - idleClockAt) / 1000.0);
		}
		if (busy) {
			lastBusyAt = nowMs;
		}
		idleClockAt = nowMs;
		return idleClock;
	}

	/** "Pressure" 0..1: kicks in over the top 40% of the heat, cools with it. */
	static double pressure(long now) {
		double f = heatNow(now) / HEAT_MAX;
		return Math.max(0, Math.min(1, (f - 0.6) / 0.4));
	}

	/**
	 * Space title with its left edge at x. Two-tone letters: an icy top
	 * fading into the nebula colour at the bottom (three bands clipped
	 * per glyph row), a deep indigo drop shadow, and colours that drift
	 * slowly along the word. Underneath, a thin light line with a small
	 * comet gliding across it every few seconds. Clicks add hop waves
	 * (see above).
	 */
	public static void title(GuiGraphicsExtractor gfx, Font font, String text, float x, float y, float scale) {
		title(gfx, font, text, x, y, scale, true);
	}

	/** {@code live}: the clickable menu logo (waves, heat, explosion); false = just the look. */
	public static void title(GuiGraphicsExtractor gfx, Font font, String text, float x, float y, float scale,
		boolean live) {
		long nowMs = System.currentTimeMillis();
		if (live) {
			WAVES.removeIf(w -> nowMs - w[0] > WAVE_S * 1000);
		}
		double t = live ? idleClock(nowMs) : nowMs / 1000.0;
		float s = crispScale();
		int n = Math.max(1, text.length());
		int textW = font.width(text);
		if (live && explodedAt > 0L) {
			drawExplosion(gfx, font, text, x, y, s, (nowMs - explodedAt) / 1000.0, t);
			return;
		}
		if (live && nowMs < rebuildAt) {
			return;
		}
		if (live && rebuildAt > 0L && nowMs - rebuildAt < REBUILD_S * 1000) {
			drawRebuild(gfx, font, text, x, y, s, (nowMs - rebuildAt) / 1000.0, t);
			return;
		}
		WAVES.removeIf(w -> nowMs - w[0] > WAVE_S * 1000);
		java.util.List<long[]> waves = live ? WAVES : java.util.List.of();
		double press = live ? pressure(nowMs) : 0;
		java.util.Random shake = new java.util.Random(nowMs / 40);
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(Math.round(x), Math.round(y));
			pose.scale(s, s);
			// Offsets per letter first (whole text pixels, so every hop lands on
			// the pixel grid), then all shadows, then the letters on top. Each
			// letter carries its own shadow so nothing is left behind when it hops.
			int len0 = text.length();
			int[] xs = new int[len0];
			int[] dxs = new int[len0];
			int[] dys = new int[len0];
			double[] hs = new double[len0];
			int px0 = 0;
			for (int i = 0; i < len0; i++) {
				double h = 0;
				for (long[] w : waves) {
					h += hop(i, (nowMs - w[0]) / 1000.0) * (w.length > 2 ? w[2] / 1000.0 : 1.0);
				}
				h = Math.min(1.6, h);
				int dy = (int) -Math.round(h * 3);
				int dx = 0;
				if (press > 0) {
					dx = (int) Math.round((shake.nextDouble() - 0.5) * 2 * press);
					dy += (int) Math.round((shake.nextDouble() - 0.5) * 2 * press);
				}
				xs[i] = px0;
				dxs[i] = dx;
				dys[i] = dy;
				hs[i] = h;
				px0 += font.width(String.valueOf(text.charAt(i)));
			}
			// Crystal Nucleus: a white glint sweeps across the title every few seconds.
			double glintAt = -99;
			if (NucleusTheme.current().cyclicTitle() && waves.isEmpty() && press <= 0) {
				double gp = t % 4.5;
				if (gp < 1.1) {
					glintAt = gp / 1.1 * (len0 + 4) - 2;
				}
			}
			int shadow = NucleusTheme.titleShadow();
			for (int i = 0; i < len0; i++) {
				gfx.text(font, String.valueOf(text.charAt(i)), xs[i] + dxs[i] + 1, dys[i] + 1, shadow, false);
			}
			for (int i = 0; i < len0; i++) {
				String ch = String.valueOf(text.charAt(i));
				int hue = titleHue(i / (double) n, t);
				int lx = xs[i] + dxs[i];
				int dy = dys[i];
				double h = hs[i];
				int cw = font.width(ch);
				int[] cols = new int[3];
				for (int b = 0; b < 3; b++) {
					int col = bandColor(hue, b);
					if (press > 0) {
						col = mix(col, 0xFFFF5A3C, (float) (0.6 * press));
					}
					if (h > 0) {
						col = mix(col, 0xFFFFFFFF, (float) (0.85 * Math.min(1, h)));
					}
					if (glintAt > -90) {
						double gd = Math.abs(i - glintAt + b * 0.35);
						if (gd < 1.6) {
							col = mix(col, 0xFFFFFFFF, (float) (0.75 * (1 - gd / 1.6)));
						}
					}
					cols[b] = col;
				}
				// Whole glyph in the middle colour, then the top and bottom bands
				// clipped over it. The clip can't always land exactly on a text
				// pixel row at fractional GUI scales; this way a boundary row
				// just shows the middle colour instead of a see-through line.
				gfx.text(font, ch, lx, dy, cols[1], false);
				for (int b = 0; b < 3; b += 2) {
					gfx.enableScissor(lx - 1, BANDS[b][0] + dy, lx + cw + 1, BANDS[b][1] + dy);
					try {
						gfx.text(font, ch, lx, dy, cols[b], false);
					} finally {
						gfx.disableScissor();
					}
				}
			}
		} finally {
			pose.popMatrix();
		}
		// Underline with a gliding comet.
		int lx1 = Math.round(x);
		int lx2 = Math.round(x + textW * s);
		int ly = Math.round(y + 9 * s + 2);
		int len = Math.max(1, lx2 - lx1);
		drawUnderline(gfx, x, y, s, textW, t, press, 1f);
		if (live) {
			NucleusSeason.underTitle(gfx, lx1, lx2, ly, t);
		}
		if (!waves.isEmpty()) {
			for (long[] w : waves) {
				double e = (nowMs - w[0]) / 1000.0;
				double front = Math.min(1.0, e / (n * HOP_STAGGER + HOP_LEN));
				double fade = 1.0 - Math.max(0.0, (e - 0.6) / 0.8);
				if (fade > 0) {
					int fx = lx1 + (int) Math.round(front * len);
					gfx.fill(lx1, ly, fx, ly + 1, ((int) (0x90 * fade) << 24) | 0xFFFFFF);
				}
				drawSparks(gfx, font, text, x, y, s, e, n, w[1]);
			}
			return;
		}
		double cycle = 4.2;
		double p = (t % cycle) / cycle;
		double sinceRebuild = live && rebuildAt > 0L ? (nowMs - rebuildAt) / 1000.0 - REBUILD_S : 99;
		double sinceBusy = live && lastBusyAt > 0L ? (nowMs - lastBusyAt) / 1000.0 : 99;
		double cometIn = Math.max(0, Math.min(1, Math.min(sinceRebuild / COMET_FADE_IN_S, sinceBusy / 0.6)));
		if (p < 0.8 && cometIn > 0) {
			double k = p / 0.8;
			double eased = k * k * (3 - 2 * k);
			double vis = Math.sin(Math.PI * Math.min(1.0, k * 1.15)) * cometIn;
			int head = lx1 + (int) Math.round(eased * len);
			for (int tail = 0; tail < 18; tail++) {
				int px = head - tail;
				if (px < lx1) {
					break;
				}
				int a = (int) (0xE0 * (1.0 - tail / 18.0) * vis);
				if (a > 4) {
					gfx.fill(px, ly, px + 1, ly + 1, (a << 24) | 0xEAF6FF);
				}
			}
			int ha = (int) (0xFF * vis);
			if (ha > 8) {
				gfx.fill(head, ly - 1, head + 1, ly + 2, (Math.min(255, ha) << 24) | 0xFFFFFF);
			}
		}
	}

	/** Star sparks thrown from each letter as its hop starts (deterministic per wave). */
	static void drawSparks(GuiGraphicsExtractor gfx, Font font, String text, float x, float y, float s,
		double e, int n, long seed) {
		java.util.Random r = new java.util.Random(seed);
		float lx = x;
		for (int i = 0; i < text.length(); i++) {
			String ch = String.valueOf(text.charAt(i));
			float cw = font.width(ch) * s;
			int sparks = ch.isBlank() ? 0 : 2;
			for (int k = 0; k < sparks; k++) {
				double born = i * HOP_STAGGER + r.nextDouble() * 0.08;
				double vx = (r.nextDouble() - 0.5) * 80;
				double vy = -18 - r.nextDouble() * 40;
				double life = 0.55 + r.nextDouble() * 0.45;
				boolean white = r.nextBoolean();
				double age = e - born;
				if (age <= 0 || age >= life) {
					continue;
				}
				double px = lx + cw / 2f + vx * age;
				double py = y + 2 * s + vy * age + 0.5 * 130 * age * age;
				float a = (float) (1.0 - age / life);
				int col = white ? 0xFFFFFF : (titleHue(i / (double) n, 0) & 0xFFFFFF);
				spark(gfx, (int) Math.round(px), (int) Math.round(py), a, col);
			}
			lx += cw;
		}
	}

	static void spark(GuiGraphicsExtractor gfx, int ix, int iy, float a, int col) {
		gfx.fill(ix, iy, ix + 1, iy + 1, ((int) (a * 255) << 24) | col);
		if (a > 0.55f) {
			int arm = ((int) (a * 120) << 24) | col;
			gfx.fill(ix - 1, iy, ix, iy + 1, arm);
			gfx.fill(ix + 1, iy, ix + 2, iy + 1, arm);
			gfx.fill(ix, iy - 1, ix + 1, iy, arm);
			gfx.fill(ix, iy + 1, ix + 1, iy + 2, arm);
		}
	}

	/** Per-letter flight for the explosion: {vx, vy, spin} in GUI units/s and rad/s. */
	static double[] flight(java.util.Random r, int i, int n) {
		double side = (i - (n - 1) / 2.0) / Math.max(1.0, n / 2.0);
		double vx = side * 90 + (r.nextDouble() - 0.5) * 70;
		double vy = -60 - r.nextDouble() * 90;
		double spin = (r.nextDouble() - 0.5) * 14;
		return new double[] { vx, vy, spin };
	}

	/** Letters fly apart and tumble off, with a flash and a cloud of embers. */
	static void drawExplosion(GuiGraphicsExtractor gfx, Font font, String text, float x, float y, float s,
		double e, double t) {
		if (e > EXPLODE_S) {
			return;
		}
		int n = Math.max(1, text.length());
		float cy = y + 4 * s;
		// Flash.
		if (e < 0.18) {
			int a = (int) (0x70 * (1 - e / 0.18));
			gfx.fill(0, 0, gfx.guiWidth(), gfx.guiHeight(), (a << 24) | 0xFFE2B0);
		}
		java.util.Random r = new java.util.Random(explodeSeed);
		float lx = x;
		float fade = (float) Math.max(0, 1 - Math.max(0, e - 0.9) / (EXPLODE_S - 0.9));
		var pose = gfx.pose();
		for (int i = 0; i < text.length(); i++) {
			String ch = String.valueOf(text.charAt(i));
			float cw = font.width(ch) * s;
			double[] f = flight(r, i, n);
			if (!ch.isBlank() && fade > 0.02f) {
				double px = lx + cw / 2 + f[0] * e;
				double py = cy + f[1] * e + 0.5 * 260 * e * e;
				int col = mix(0xFF000000 | (titleHue(i / (double) n, t) & 0xFFFFFF), 0xFFFF7A3C,
					(float) Math.min(1, e * 2));
				col = (((int) (fade * 255)) << 24) | (col & 0xFFFFFF);
				pose.pushMatrix();
				try {
					pose.translate((float) px, (float) py);
					pose.rotate((float) (f[2] * e));
					pose.scale(s, s);
					gfx.text(font, ch, -font.width(ch) / 2, -4, col, false);
				} finally {
					pose.popMatrix();
				}
			}
			lx += cw;
		}
		// Embers.
		float w = font.width(text) * s;
		for (int k = 0; k < 70; k++) {
			double ex = x + r.nextDouble() * w;
			double vx = (r.nextDouble() - 0.5) * 220;
			double vy = -30 - r.nextDouble() * 150;
			double life = 0.5 + r.nextDouble() * 0.9;
			int col = r.nextInt(3) == 0 ? 0xFFFFFF : r.nextBoolean() ? 0xFFB040 : 0xFF5A3C;
			if (e >= life) {
				continue;
			}
			double px = ex + vx * e;
			double py = cy + vy * e + 0.5 * 220 * e * e;
			spark(gfx, (int) Math.round(px), (int) Math.round(py), (float) (1 - e / life), col);
		}
	}

	/**
	 * The title flies back in letter by letter. Each letter tumbles in as a
	 * plain glyph and, over the last stretch of its flight, cross-fades into
	 * the exact idle look (shadow + two-tone bands, same pixel grid), so the
	 * moment it lands it already is the idle title. The underline fades in
	 * under the landing letters and the comet eases back in afterwards.
	 */
	static void drawRebuild(GuiGraphicsExtractor gfx, Font font, String text, float x, float y, float s,
		double e, double t) {
		int n = Math.max(1, text.length());
		int textW = font.width(text);
		java.util.Random r = new java.util.Random(4242);
		var pose = gfx.pose();
		boolean landedAll = true;
		// Underline grows in while the last letters come down.
		double u = Math.max(0, Math.min(1, (e - (REBUILD_SPREAD + REBUILD_FLY * 0.5)) / (REBUILD_FLY * 0.6)));
		drawUnderline(gfx, x, y, s, textW, t, 0, (float) (u * u * (3 - 2 * u)));
		pose.pushMatrix();
		try {
			// Same grid as the idle title: text units from the rounded origin.
			pose.translate(Math.round(x), Math.round(y));
			pose.scale(s, s);
			int lx = 0;
			for (int i = 0; i < text.length(); i++) {
				String ch = String.valueOf(text.charAt(i));
				int w = font.width(ch);
				double[] f = flight(r, i, n);
				double start = n <= 1 ? 0 : i / (double) (n - 1) * REBUILD_SPREAD;
				double k = Math.max(0, Math.min(1, (e - start) / REBUILD_FLY));
				if (k < 1) {
					landedAll = false;
				}
				if (ch.isBlank() || k <= 0) {
					lx += w;
					continue;
				}
				// Ease out with a little overshoot, landing exactly on k = 1.
				double c1 = 1.7;
				double ease = 1 + (c1 + 1) * Math.pow(k - 1, 3) + c1 * Math.pow(k - 1, 2);
				double away = 1 - ease;
				double ox = f[0] * 0.45 * away / s;
				double oy = (f[1] * 0.45 + 40) * away / s;
				float appear = (float) Math.min(1, k * 3);
				double bk = Math.max(0, Math.min(1, (k - 0.55) / 0.45));
				float blend = (float) (bk * bk * (3 - 2 * bk));
				int hue = titleHue(i / (double) n, t);
				// Flying glyph (tumbling, brighter), fading out as it nears home.
				if (blend < 1f) {
					int col = mix(bandColor(hue, 1), 0xFFFFFFFF, (float) (0.6 * Math.max(0, away)));
					pose.pushMatrix();
					try {
						pose.translate((float) (lx + w / 2.0 + ox), (float) (4 + oy));
						pose.rotate((float) (f[2] * 0.3 * away));
						pose.translate(-w / 2f, -4f);
						gfx.text(font, ch, 0, 0, withAlpha(col, appear * (1 - blend)), false);
					} finally {
						pose.popMatrix();
					}
				}
				// Idle look (shadow + bands), fading in on the idle grid.
				if (blend > 0f) {
					int dx = (int) Math.round(ox);
					int dy = (int) Math.round(oy);
					gfx.text(font, ch, lx + dx + 1, dy + 1, withAlpha(NucleusTheme.titleShadow(), appear * blend), false);
					for (int b = 0; b < BANDS.length; b++) {
						gfx.enableScissor(lx + dx - 1, BANDS[b][0] + dy, lx + dx + w + 1, BANDS[b][1] + dy);
						try {
							gfx.text(font, ch, lx + dx, dy, withAlpha(bandColor(hue, b), appear * blend), false);
						} finally {
							gfx.disableScissor();
						}
					}
				}
				lx += w;
			}
		} finally {
			pose.popMatrix();
		}
		// A small spark where each letter touches down.
		float sx = x;
		for (int i = 0; i < text.length(); i++) {
			String ch = String.valueOf(text.charAt(i));
			float cw = font.width(ch) * s;
			double start = n <= 1 ? 0 : i / (double) (n - 1) * REBUILD_SPREAD;
			double since = e - start - REBUILD_FLY;
			if (!ch.isBlank() && since >= 0 && since < 0.25) {
				spark(gfx, Math.round(sx + cw / 2), Math.round(y - 2), (float) (1 - since / 0.25), 0xFFFFFF);
			}
			sx += cw;
		}
		if (landedAll && !rebuildChimed) {
			rebuildChimed = true;
			playUi(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 0.6f);
			playUi(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0f, 0.4f);
		}
	}

	static boolean rebuildChimed = false;
	static final net.minecraft.sounds.SoundEvent BEACON_SOUND = net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT;
}
