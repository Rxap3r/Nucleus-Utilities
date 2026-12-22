package com.nucleus.client.jackpot;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import com.nucleus.NucleusLog;
import com.nucleus.NucleusMod;
import com.nucleus.client.ui.MenuTheme;

/**
 * The wheel in the wheel theme's colours. The bake's gold parts (rim, its
 * outer glow, the pegs, the slice dividers and the hub) are recoloured,
 * keeping their shading; the slices and drop icons stay as they are, so
 * every drop reads the same in every theme. Space keeps the original gold.
 *
 * <p>The recoloured copy is worked out off the render thread when the theme
 * changes, then uploaded as its own texture; until it's ready the
 * original draws. Only the current theme's copy is kept.
 */
public final class WheelSkin {
	private WheelSkin() {
	}

	/** Rim colour and peg colours (one per peg, repeated) of a theme's wheel. */
	record Colors(int rim, int[] pegs) {
	}

	/** Wheel colours per theme id; a theme not listed keeps the original gold. */
	static final Map<String, Colors> COLORS = Map.of(
		"casino", new Colors(0xFFC94A, new int[] { 0xE0203A }),
		"goblin", new Colors(0xB8813A, new int[] { 0x9FE070 }),
		"precursor", new Colors(0x35C2D2, new int[] { 0xCFEFF5 }),
		"fairy", new Colors(0xFF8AD8, new int[] { 0x6FE3D0 }),
		"khazad", new Colors(0xFF5A1F, new int[] { 0xFFB347 }),
		"jungle", new Colors(0xA8743E, new int[] { 0xF29AC0 }),
		"divan", new Colors(0xFFE89A, new int[] { 0xFFB420 }),
		// All five crystals around the rim, one per peg.
		"nucleus", new Colors(0xE6E6F2, new int[] { 0xFFB31A, 0xB45CFF, 0x4FE07A, 0x4A8BFF, 0xFFE14D }));

	/**
	 * The wheel's fire in a theme's colours: each set is {flame edge,
	 * middle, core, tip, outer glow, inner glow, ember halo, ember core};
	 * licks take the sets in turn. {@code heat} is the
	 * colour a hot wheel face is tinted toward.
	 */
	record Fire(int[][] flames, int heat) {
	}

	private static final int[] ORANGE = { 0xE0340C, 0xFF7A18, 0xFFD060, 0xFFF6D8, 0xFF4A10, 0xFF9A20, 0xFF5A10, 0xFFE9A0 };
	private static final int[] AMETHYST = set(0x7A0CE0, 0xB45CFF, 0xE0B0FF, 0xF6EAFF);
	private static final int[] JADE = set(0x0C9A3A, 0x4FE07A, 0xB0FFC8, 0xECFFF2);
	private static final int[] SAPPHIRE = set(0x0C3AE0, 0x4A8BFF, 0xA8CCFF, 0xEAF2FF);
	private static final int[] TOPAZ = set(0xC0A00C, 0xFFE14D, 0xFFF3A0, 0xFFFCE8);

	/** A colour set from the four flame layers; the glows and embers mix them. */
	static int[] set(int edge, int mid, int core, int tip) {
		return new int[] { edge, mid, core, tip,
			mix(edge, mid, 0.45f), mix(mid, core, 0.3f), mix(edge, mid, 0.6f), mix(core, tip, 0.5f) };
	}

	static int mix(int a, int b, float t) {
		int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bl;
	}

	/** The classic orange fire (every theme not listed in {@link #FIRES}). */
	static final Fire CLASSIC_FIRE = new Fire(new int[][] { ORANGE }, 0xFFC387);

	static final Map<String, Fire> FIRES = Map.of(
		"precursor", new Fire(new int[][] { set(0x0C4FE0, 0x18A8FF, 0x60E8FF, 0xD8FBFF) }, 0xA8E4FF),
		"fairy", new Fire(new int[][] { set(0xE00C8A, 0xFF4FC0, 0xFFA0E6, 0xFFE8F8) }, 0xFFB0E0),
		"goblin", new Fire(new int[][] { set(0x2E9A0C, 0x5FE018, 0xB8FF60, 0xF0FFD8) }, 0xC8FFA0),
		"divan", new Fire(new int[][] { set(0xC08A0C, 0xFFC418, 0xFFE680, 0xFFFBE0) }, 0xFFE0A0),
		// One crystal colour per lick, all five in turn.
		"nucleus", new Fire(new int[][] { ORANGE, AMETHYST, JADE, SAPPHIRE, TOPAZ }, 0xE8DCFF));

	/** The fire for the wheel's current theme. Cheap; call once per frame. */
	public static Fire fire() {
		return FIRES.getOrDefault(MenuTheme.wheelTheme().id(), CLASSIC_FIRE);
	}

	/** The wheel face's tint at {@code heat} (0-1): white toward the fire's heat colour. */
	static int heatTint(Fire f, float heat, int alpha) {
		int h = f.heat();
		int r = 255 - Math.round(heat * (255 - ((h >> 16) & 255)));
		int g = 255 - Math.round(heat * (255 - ((h >> 8) & 255)));
		int b = 255 - Math.round(heat * (255 - (h & 255)));
		return (alpha << 24) | (r << 16) | (g << 8) | b;
	}

	private static String shownTheme = null;
	private static Identifier shownId = null;
	private static String buildingTheme = null;
	private static int builds = 0;

	/** The texture to draw the wheel with right now. Cheap; call every frame. */
	public static Identifier texture() {
		String want = MenuTheme.wheelTheme().id();
		Colors colors = COLORS.get(want);
		if (colors == null) {
			return JackpotHud.WHEEL_ID;
		}
		if (want.equals(shownTheme) && shownId != null) {
			return shownId;
		}
		if (!want.equals(buildingTheme)) {
			build(want, colors);
		}
		return JackpotHud.WHEEL_ID;
	}

	/** Starts the recolour of the wheel for the current theme ahead of time (game start, theme change). */
	public static void prepare() {
		try {
			texture();
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
	}

	private static void build(String theme, Colors colors) {
		buildingTheme = theme;
		Minecraft mc = Minecraft.getInstance();
		CompletableFuture.supplyAsync(() -> recolored(mc, colors))
			.thenAccept(img -> mc.execute(() -> upload(theme, img)));
	}

	/** The recoloured wheel image, or null when it can't be made. Slow (4 million pixels): never on the render thread. */
	private static NativeImage recolored(Minecraft mc, Colors colors) {
		NativeImage img = null;
		try (InputStream in = mc.getResourceManager().open(JackpotHud.WHEEL_ID)) {
			img = NativeImage.read(in);
			int w = img.getWidth();
			int h = img.getHeight();
			int[] px = recolor(img.getPixels(), w, h, colors.rim(), colors.pegs());
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					img.setPixel(x, y, px[y * w + x]);
				}
			}
			return img;
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
			if (img != null) {
				img.close();
			}
			return null;
		}
	}

	/** Render thread: turns the finished image into the wheel's texture ({@code img} null = keep the gold one). */
	private static void upload(String theme, NativeImage img) {
		if (!theme.equals(buildingTheme)) {
			if (img != null) {
				img.close(); // the theme changed again meanwhile
			}
			return;
		}
		buildingTheme = null;
		Identifier old = shownId;
		shownTheme = theme;
		shownId = JackpotHud.WHEEL_ID;
		if (img != null) {
			try {
				Identifier id = NucleusMod.id("jackpot/wheel_skin_" + (builds++));
				Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "NUT wheel " + theme, img));
				shownId = id;
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}
		if (old != null && !old.equals(JackpotHud.WHEEL_ID)) {
			Minecraft.getInstance().getTextureManager().release(old);
		}
	}

	// ------------------------------------------------------------ the recolour

	/** The bake's gold, the shade every gold pixel is measured against. */
	private static final int[] GOLD = { 252, 225, 0 };
	private static final double GOLD_LUM = lum(GOLD[0], GOLD[1], GOLD[2]);
	/** Bake radii (px around the pivot): the rim starts at RIM_IN, its inner edge blends until RIM_EDGE. */
	private static final double RIM_IN = 905;
	private static final double RIM_EDGE = 932;
	private static final double HUB = 48;
	/** Half width of a divider line plus its soft edge, and how far beside it the slice is sampled. */
	private static final double DIV_HALF = 10;
	private static final double DIV_SAMPLE = 13;
	private static final int PEG_HALF = 13;

	private static double lum(double r, double g, double b) {
		return 0.299 * r + 0.587 * g + 0.114 * b;
	}

	/**
	 * A recoloured copy of the wheel bake ({@code argb}, {@code w} x
	 * {@code h}, ARGB): every gold pixel takes {@code rim} (or its peg's
	 * colour) at the gold's own brightness, blended with the slice beside it
	 * as much as the original was.
	 */
	static int[] recolor(int[] argb, int w, int h, int rim, int[] pegs) {
		int[] out = argb.clone();
		double c = w / 2.0;
		double[] pegAng = FlapperPhysics.PEG_ANG;
		double[] pegX = new double[pegAng.length];
		double[] pegY = new double[pegAng.length];
		for (int i = 0; i < pegAng.length; i++) {
			double a = Math.toRadians(pegAng[i]);
			pegX[i] = c + 950 * Math.sin(a);
			pegY[i] = c - 950 * Math.cos(a);
		}
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				double dx = x - c;
				double dy = y - c;
				double r = Math.hypot(dx, dy);
				boolean rimZone = r >= RIM_IN;
				boolean hub = r < HUB;
				// Nearest slice divider (the lines run out from the pivot at the peg angles).
				double best = 1e9;
				double bestAng = 0;
				if (!hub && r < RIM_EDGE) {
					double ang = (Math.toDegrees(Math.atan2(dx, -dy)) + 360) % 360;
					for (double t : pegAng) {
						double d = ((ang - t + 540) % 360) - 180;
						if (Math.abs(d) < 90) {
							double perp = r * Math.sin(Math.toRadians(d));
							if (Math.abs(perp) < Math.abs(best)) {
								best = perp;
								bestAng = t;
							}
						}
					}
				}
				boolean divider = !hub && r < RIM_EDGE && Math.abs(best) < DIV_HALF;
				if (!rimZone && !hub && !divider) {
					continue;
				}
				int p = argb[y * w + x];
				// The slice colour this pixel blends with, sampled next to the gold.
				int s;
				boolean full = false;
				double ux = r > 0 ? dx / r : 0;
				double uy = r > 0 ? dy / r : 0;
				if (divider) {
					double a = Math.toRadians(bestAng);
					double off = (DIV_SAMPLE - Math.abs(best)) * (best < 0 ? -1 : 1);
					s = at(argb, w, h, x + Math.cos(a) * off, y + Math.sin(a) * off);
					full = rimZone;
				} else if (hub) {
					s = at(argb, w, h, c + ux * (HUB + 6), c + uy * (HUB + 6));
				} else if (r < RIM_EDGE) {
					s = at(argb, w, h, c + ux * (RIM_IN - 7), c + uy * (RIM_IN - 7));
				} else {
					s = p;
					full = true;
				}
				int pr = (p >> 16) & 255;
				int pg = (p >> 8) & 255;
				int pb = p & 255;
				int sr = (s >> 16) & 255;
				int sg = (s >> 8) & 255;
				int sb = s & 255;
				double wgt;
				if (full) {
					wgt = 1;
				} else {
					double d2r = GOLD[0] - sr;
					double d2g = GOLD[1] - sg;
					double d2b = GOLD[2] - sb;
					double len = Math.max(1, d2r * d2r + d2g * d2g + d2b * d2b);
					wgt = ((pr - sr) * d2r + (pg - sg) * d2g + (pb - sb) * d2b) / len;
					wgt = Math.max(0, Math.min(1, wgt));
				}
				if (wgt <= 0.02) {
					continue;
				}
				double gr = GOLD[0];
				double gg = GOLD[1];
				double gb = GOLD[2];
				if (wgt > 0.05) {
					gr = clamp((pr - (1 - wgt) * sr) / wgt);
					gg = clamp((pg - (1 - wgt) * sg) / wgt);
					gb = clamp((pb - (1 - wgt) * sb) / wgt);
				}
				double shade = Math.max(0, Math.min(1.3, lum(gr, gg, gb) / GOLD_LUM));
				int tint = rim;
				if (rimZone) {
					for (int i = 0; i < pegX.length; i++) {
						if (Math.abs(x - pegX[i]) <= PEG_HALF && Math.abs(y - pegY[i]) <= PEG_HALF) {
							tint = pegs[i % pegs.length];
							break;
						}
					}
				}
				double nr = clamp(((tint >> 16) & 255) * shade);
				double ng = clamp(((tint >> 8) & 255) * shade);
				double nb = clamp((tint & 255) * shade);
				int or = (int) Math.round((1 - wgt) * sr + wgt * nr);
				int og = (int) Math.round((1 - wgt) * sg + wgt * ng);
				int ob = (int) Math.round((1 - wgt) * sb + wgt * nb);
				if (full) {
					or = (int) Math.round(nr);
					og = (int) Math.round(ng);
					ob = (int) Math.round(nb);
				}
				out[y * w + x] = (p & 0xFF000000) | (or << 16) | (og << 8) | ob;
			}
		}
		return out;
	}

	private static double clamp(double v) {
		return Math.max(0, Math.min(255, v));
	}

	private static int at(int[] argb, int w, int h, double x, double y) {
		int ix = (int) Math.max(0, Math.min(w - 1, Math.round(x)));
		int iy = (int) Math.max(0, Math.min(h - 1, Math.round(y)));
		return argb[iy * w + ix];
	}
}
