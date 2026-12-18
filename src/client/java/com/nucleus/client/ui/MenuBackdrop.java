package com.nucleus.client.ui;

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
import static com.nucleus.client.ui.MenuTitle.*;
import static com.nucleus.client.ui.UiKit.*;

/**
 * Menu and wheel backdrops: theme gradient bands, drifting particles,
 * crystal orbit, gems and prism rays drawn behind screens.
 */
public final class MenuBackdrop {
	private MenuBackdrop() {
	}

	/** Seconds since an arbitrary epoch, for animations. */
	static double t() {
		return (System.currentTimeMillis() % 1_000_000L) / 1000.0;
	}

	// ------------------------------------------------------------ backdrop

	static final int STARS = 90;
	static final float[][] STAR = new float[STARS][4];

	static {
		java.util.Random r = new java.util.Random(42);
		for (float[] s : STAR) {
			s[0] = r.nextFloat();
			s[1] = r.nextFloat();
			s[2] = 0.01f + r.nextFloat() * 0.04f;
			s[3] = r.nextFloat();
		}
	}

	/**
	 * Animated backdrop in the current {@link MenuTheme}: gradient,
	 * drifting light bands, the theme's particles, vignette.
	 */
	public static void backdrop(GuiGraphicsExtractor gfx, int w, int h, boolean overWorld) {
		double t = t();
		MenuTheme.Theme th = MenuTheme.current();
		int alpha = overWorld ? 0xD8 : 0xFF;
		gfx.fill(0, 0, w, h, (alpha << 24) | th.bgBottom());
		gfx.fillGradient(0, 0, w, h / 2, (alpha << 24) | th.bgTop(), (alpha << 24) | th.bgMid());
		gfx.fillGradient(0, h / 2, w, h, (alpha << 24) | th.bgMid(), (alpha << 24) | th.bgBottom());
		if (th.particles() == MenuTheme.Particles.PRISM) {
			prismRays(gfx, w, h, t);
		}
		for (int i = 0; i < 3; i++) {
			double phase = t * (0.15 + i * 0.07) + i * 2.1;
			int cy = (int) (h * (0.25 + 0.18 * i) + Math.sin(phase) * h * 0.08);
			int band = 26 + i * 10;
			int col = bandColor(th, i, t);
			gfx.fillGradient(0, cy - band, w, cy, col, 0x22000000 | col);
			gfx.fillGradient(0, cy, w, cy + band, 0x22000000 | col, col);
		}
		particles(gfx, th, w, h, t, true);
		gfx.fillGradient(0, 0, w, 24, 0x80000000, 0x00000000);
		gfx.fillGradient(0, h - 30, w, h, 0x00000000, 0x90000000);
		MenuSeason.backdrop(gfx, w, h, t);
	}

	/**
	 * The theme dressing the gambling animation (Customization toggle): the
	 * drifting light bands, coloured side glows and the theme's particles
	 * over the see-through backdrop, faded by {@code strength} 0..1.
	 */
	public static void wheelThemeLayer(GuiGraphicsExtractor gfx, int w, int h, float strength) {
		if (strength <= 0.02f || !com.nucleus.NucleusMod.CONFIG.themedWheelFx) {
			return;
		}
		double t = t();
		MenuTheme.Theme th = MenuTheme.current();
		for (int i = 0; i < 3; i++) {
			double phase = t * (0.15 + i * 0.07) + i * 2.1;
			int cy = (int) (h * (0.25 + 0.18 * i) + Math.sin(phase) * h * 0.08);
			int band = 30 + i * 12;
			int col = bandColor(th, i, t);
			int a = (int) (0x26 * strength);
			gfx.fillGradient(0, cy - band, w, cy, col, (a << 24) | col);
			gfx.fillGradient(0, cy, w, cy + band, (a << 24) | col, col);
		}
		// Side glows in the first two band colours, breathing slowly.
		int[] b = th.bands();
		int side = Math.max(24, w / 7);
		float br = (float) (0.75 + 0.25 * Math.sin(t * 1.3));
		int sa = (int) (0x40 * strength * br);
		int left = bandColor(th, 0, t);
		int right = bandColor(th, b.length > 1 ? 1 : 0, t);
		fillHGradient(gfx, 0, 0, side, h, (sa << 24) | left, left);
		fillHGradient(gfx, w - side, 0, w, h, right, (sa << 24) | right);
		gfx.fillGradient(0, h - h / 3, w, h, MenuTheme.wheelGlow(0), MenuTheme.wheelGlow((int) (0x38 * strength)));
		if (strength > 0.3f) {
			particles(gfx, th, w, h, t, false);
		}
	}

	/** Horizontal gradient as thin vertical strips (the GUI only has vertical gradients). */
	static void fillHGradient(GuiGraphicsExtractor gfx, int x1, int y1, int x2, int y2, int from, int to) {
		int n = Math.max(1, (x2 - x1 + 1) / 2);
		for (int i = 0; i < n; i++) {
			int xa = x1 + (x2 - x1) * i / n;
			int xb = x1 + (x2 - x1) * (i + 1) / n;
			gfx.fill(xa, y1, xb, y2, mix(from, to, i / (float) Math.max(1, n - 1)));
		}
	}

	/** Band i's colour (RGB, no alpha): Space drifts its hues; the Nucleus cycles crystals. */
	static int bandColor(MenuTheme.Theme th, int i, double t) {
		return switch (th.particles()) {
			case STARS -> hsv((float) ((0.72 + i * 0.12 + Math.sin(t * 0.05) * 0.05) % 1.0), 0.7f);
			case PRISM -> {
				int[] c = th.bands();
				double f = ((t * 0.08 + i * 0.37) % 1.0) * c.length;
				int k = (int) f;
				yield mix(0xFF000000 | c[k % c.length], 0xFF000000 | c[(k + 1) % c.length], (float) (f - k)) & 0xFFFFFF;
			}
			default -> th.bands()[i % th.bands().length];
		};
	}

	static int pick(int[] colors, float r) {
		return colors.length == 0 ? 0xFFFFFF : colors[Math.min(colors.length - 1, (int) (r * colors.length))];
	}

	/** The theme's particle layer; every style reuses the same seeded specks (x, y, speed, phase). */
	static void particles(GuiGraphicsExtractor gfx, MenuTheme.Theme th, int w, int h, double t,
		boolean orbit) {
		int[] pc = th.particleColors();
		switch (th.particles()) {
			case STARS -> {
				for (float[] s : STAR) {
					double y = wrap(s[1] - t * s[2]);
					int px = (int) (s[0] * w), py = (int) (y * h);
					double tw = 0.5 + 0.5 * Math.sin(t * 3 + s[3] * 20);
					int a = (int) (40 + 140 * tw);
					int size = s[2] > 0.035f ? 2 : 1;
					gfx.fill(px, py, px + size, py + size, (a << 24) | hsv(0.6f + s[3] * 0.35f, 0.35f));
				}
			}
			case SPORES -> {
				for (float[] s : STAR) {
					double y = wrap(s[1] - t * s[2] * 0.45);
					double x = s[0] + Math.sin(t * 0.6 + s[3] * 12) * 0.012;
					int px = (int) (wrap(x) * w), py = (int) (y * h);
					double tw = 0.5 + 0.5 * Math.sin(t * 1.3 + s[3] * 20);
					int a = (int) (30 + 110 * tw);
					int size = s[2] > 0.03f ? 2 : 1;
					gfx.fill(px, py, px + size, py + size, (a << 24) | pick(pc, s[3]));
				}
			}
			case GLYPHS -> {
				for (float[] s : STAR) {
					double y = wrap(s[1] - t * s[2] * 0.7);
					int px = (int) (s[0] * w) & ~1, py = (int) (y * h) & ~1;
					// Bits blink on and off like data.
					if (((long) (t * 4 + s[3] * 37)) % 3 == 0) {
						continue;
					}
					int a = (int) (60 + 120 * s[3]);
					int col = (a << 24) | pick(pc, s[3]);
					if (s[2] > 0.03f) {
						gfx.fill(px, py, px + 1, py + 3, col);
					} else {
						gfx.fill(px, py, px + 2, py + 2, col);
					}
				}
				// A faint scanline sweeping down every 7s.
				double sweep = (t % 7.0) / 7.0;
				int sy = (int) (sweep * h);
				gfx.fillGradient(0, sy - 6, w, sy, 0x00000000, 0x183FC6E0);
				gfx.fill(0, sy, w, sy + 1, 0x403FC6E0);
			}
			case EMBERS -> {
				for (float[] s : STAR) {
					double y = wrap(s[1] - t * s[2] * 2.2);
					double x = s[0] + Math.sin(t * 2.0 + s[3] * 15) * 0.006;
					int px = (int) (wrap(x) * w), py = (int) (y * h);
					// Hot near the bottom, cooling and fading as they rise.
					float heat = (float) y;
					int col = mix(0xFF000000 | 0xFF4A1A, 0xFF000000 | pick(pc, s[3] * 0.6f), heat) & 0xFFFFFF;
					double flick = 0.6 + 0.4 * Math.sin(t * 9 + s[3] * 40);
					int a = (int) (Math.min(1.0, y * 1.4) * 200 * flick);
					int size = s[2] > 0.036f ? 2 : 1;
					gfx.fill(px, py, px + size, py + size, (Math.max(0, a) << 24) | col);
				}
			}
			case LEAVES -> {
				for (float[] s : STAR) {
					double y = wrap(s[1] + t * s[2] * 0.55);
					double x = s[0] + t * 0.004 + Math.sin(t * 0.9 + s[3] * 14) * 0.02;
					int px = (int) (wrap(x) * w), py = (int) (y * h);
					int col = (int) (90 + 110 * s[3]) << 24 | pick(pc, s[3]);
					// Tumbling: the leaf flips between flat and edge-on.
					if (Math.sin(t * 2.5 + s[3] * 30) > 0) {
						gfx.fill(px, py, px + 3, py + 1, col);
						gfx.fill(px + 1, py + 1, px + 2, py + 2, col);
					} else {
						gfx.fill(px, py, px + 1, py + 3, col);
					}
				}
			}
			case GOLD -> {
				for (float[] s : STAR) {
					int px = (int) (s[0] * w), py = (int) (wrap(s[1] - t * s[2] * 0.08) * h);
					double tw = Math.sin(t * (1.2 + s[2] * 30) + s[3] * 25);
					if (tw < 0.2) {
						gfx.fill(px, py, px + 1, py + 1, 0x30000000 | pick(pc, s[3]));
						continue;
					}
					float a = (float) ((tw - 0.2) / 0.8);
					int col = pick(pc, s[3]);
					gfx.fill(px, py, px + 1, py + 1, ((int) (a * 255) << 24) | col);
					if (a > 0.6f) {
						int arm = ((int) (a * 110) << 24) | col;
						gfx.fill(px - 1, py, px, py + 1, arm);
						gfx.fill(px + 1, py, px + 2, py + 1, arm);
						gfx.fill(px, py - 1, px + 1, py, arm);
						gfx.fill(px, py + 1, px + 1, py + 2, arm);
					}
				}
			}
			case PRISM -> {
				for (float[] s : STAR) {
					double y = wrap(s[1] - t * s[2] * 0.6);
					int px = (int) (s[0] * w), py = (int) (y * h);
					double tw = 0.5 + 0.5 * Math.sin(t * 2 + s[3] * 20);
					int a = (int) (60 + 170 * tw);
					int col = (a << 24) | pick(pc, s[3]);
					if (s[2] > 0.03f) {
						// Little crystal: a 3-pixel diamond with a bright core.
						gfx.fill(px, py - 1, px + 1, py + 2, col);
						gfx.fill(px - 1, py, px + 2, py + 1, col);
						gfx.fill(px, py, px + 1, py + 1, (a << 24) | 0xFFFFFF);
					} else {
						gfx.fill(px, py, px + 1, py + 1, col);
					}
				}
				if (orbit) {
					crystalOrbit(gfx, w, h, t);
				}
			}
			case COINS -> {
				for (float[] s : STAR) {
					// Every other speck is a coin; the rest stay empty so it isn't a rain.
					if (s[3] < 0.5f) {
						continue;
					}
					double y = wrap(s[1] + t * s[2] * 0.7);
					double x = s[0] + Math.sin(t * 0.7 + s[3] * 11) * 0.006;
					int px = (int) (wrap(x) * w), py = (int) (y * h);
					// Spinning: the coin's width goes 3 -> 0 -> 3 as it turns edge-on.
					double spin = Math.abs(Math.cos(t * (2.0 + s[2] * 40) + s[3] * 20));
					boolean big = s[2] > 0.03f;
					int ch = big ? 4 : 3;
					int cw = (int) Math.round(spin * (big ? 4 : 3));
					int a = (int) (90 + 110 * s[3]);
					int face = pick(pc, s[3]);
					if (cw <= 0) {
						gfx.fill(px, py, px + 1, py + ch, (a << 24) | 0xB07A1A);
					} else {
						gfx.fill(px, py, px + cw, py + ch, (a << 24) | face);
						if (cw >= 3) {
							// A glint on the face.
							gfx.fill(px + 1, py + 1, px + 2, py + 2, (a << 24) | 0xFFFFF0);
						}
					}
				}
			}
			case FIREFLIES -> {
				for (float[] s : STAR) {
					double x = s[0] + Math.sin(t * (0.25 + s[2] * 6) + s[3] * 9) * 0.035;
					double y = s[1] + Math.cos(t * (0.2 + s[2] * 5) + s[3] * 7) * 0.03 - t * 0.002;
					int px = (int) (wrap(x) * w), py = (int) (wrap(y) * h);
					double glow = Math.max(0, Math.sin(t * (0.9 + s[2] * 20) + s[3] * 30));
					if (glow < 0.05) {
						continue;
					}
					int col = pick(pc, s[3]);
					int a = (int) (40 + 200 * glow);
					if (s[2] > 0.028f) {
						int halo = (int) (a * 0.22);
						gfx.fill(px - 1, py - 1, px + 2, py + 2, (halo << 24) | col);
						gfx.fill(px - 2, py, px + 3, py + 1, ((halo / 2) << 24) | col);
						gfx.fill(px, py - 2, px + 1, py + 3, ((halo / 2) << 24) | col);
					}
					gfx.fill(px, py, px + 1, py + 1, (a << 24) | mix(0xFF000000 | col, 0xFFFFFFFF, 0.35f) & 0xFFFFFF);
				}
			}
		}
	}

	/**
	 * Crystal Nucleus: the five crystals slowly orbiting the middle of the
	 * screen on a tilted ring, each with a glow and a sparkling trail; the
	 * ones on the far side of the ring are smaller and dimmer.
	 */
	static void crystalOrbit(GuiGraphicsExtractor gfx, int w, int h, double t) {
		int[] c = MenuTheme.CRYSTALS;
		double cx = w / 2.0;
		double cy = h * 0.55;
		double rx = w * 0.38;
		double ry = h * 0.22;
		for (int i = 0; i < c.length; i++) {
			double ang = t * 0.18 + i * Math.PI * 2 / c.length;
			double depth = 0.5 + 0.5 * Math.sin(ang);
			// Sparkle trail along the ring behind it.
			for (int k = 1; k <= 10; k++) {
				double a2 = ang - k * 0.035;
				int sx = (int) Math.round(cx + Math.cos(a2) * rx);
				int sy = (int) Math.round(cy + Math.sin(a2) * ry);
				double tw = 0.5 + 0.5 * Math.sin(t * 9 + k * 1.7 + i);
				int a = (int) ((1 - k / 11.0) * (40 + 120 * tw) * (0.4 + 0.6 * depth));
				gfx.fill(sx, sy, sx + 1, sy + 1, (a << 24) | c[i]);
			}
			int gx = (int) Math.round(cx + Math.cos(ang) * rx);
			int gy = (int) Math.round(cy + Math.sin(ang) * ry - 6 * Math.sin(t * 1.3 + i));
			int k = depth > 0.55 ? 3 : 2;
			float alpha = (float) (0.45 + 0.55 * depth);
			int glowR = 5 * k;
			for (int r = glowR; r > 0; r -= Math.max(1, k)) {
				int ga = (int) (0x10 * alpha);
				for (int dy = -r; dy <= r; dy++) {
					int half = (int) Math.floor(Math.sqrt(r * r - dy * dy));
					gfx.fill(gx - half, gy + dy, gx + half + 1, gy + dy + 1, (ga << 24) | c[i]);
				}
			}
			gem(gfx, gx, gy, k, c[i], alpha, t + i);
		}
	}

	/** A faceted pixel crystal centred on (cx, cy): light upper-left facets, dark lower-right, white glint. */
	static void gem(GuiGraphicsExtractor gfx, int cx, int cy, int k, int rgb, float alpha, double t) {
		int light = mix(0xFF000000 | rgb, 0xFFFFFFFF, 0.45f) & 0xFFFFFF;
		int dark = mix(0xFF000000 | rgb, 0xFF000000, 0.35f) & 0xFFFFFF;
		int a = (int) (255 * alpha);
		for (int dy = -4; dy <= 4; dy++) {
			for (int dx = -3; dx <= 3; dx++) {
				if (Math.abs(dx) / 3.0 + Math.abs(dy) / 4.0 > 1.05) {
					continue;
				}
				int col;
				if (dx == 0 || dy == 0) {
					col = rgb;
				} else if (dx < 0 && dy < 0) {
					col = light;
				} else if (dx > 0 && dy > 0) {
					col = dark;
				} else {
					col = rgb;
				}
				int px = cx + dx * k;
				int py = cy + dy * k;
				gfx.fill(px, py, px + k, py + k, (a << 24) | col);
			}
		}
		double glint = Math.max(0, Math.sin(t * 2.1));
		if (glint > 0.7) {
			int ga = (int) (a * (glint - 0.7) / 0.3);
			gfx.fill(cx - k, cy - 2 * k, cx, cy - k, (ga << 24) | 0xFFFFFF);
			gfx.fill(cx - 2 * k, cy - k, cx - k, cy, ((ga / 2) << 24) | 0xFFFFFF);
		}
	}

	static double wrap(double v) {
		double r = v % 1.0;
		return r < 0 ? r + 1 : r;
	}

	static final net.minecraft.resources.Identifier RAYS_ID =
		com.nucleus.NucleusMod.id("textures/jackpot/light_rays.png");

	/** Crystal Nucleus: slow light rays from the screen centre, cycling through the crystal colours. */
	static void prismRays(GuiGraphicsExtractor gfx, int w, int h, double t) {
		int[] c = MenuTheme.CRYSTALS;
		double f = ((t * 0.05) % 1.0) * c.length;
		int k = (int) f;
		int rgb = mix(0xFF000000 | c[k % c.length], 0xFF000000 | c[(k + 1) % c.length], (float) (f - k)) & 0xFFFFFF;
		float size = Math.max(w, h) * 1.6f;
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(w / 2f, h * 0.55f);
			pose.rotate((float) (t * 0.08));
			pose.scale(size / 512f, size / 512f);
			pose.translate(-256f, -256f);
			gfx.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, RAYS_ID, 0, 0, 0.0f, 0.0f,
				512, 512, 512, 512, 512, 512, 0x30000000 | rgb);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		} finally {
			pose.popMatrix();
		}
	}
}
