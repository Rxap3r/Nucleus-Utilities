package com.nucleus.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

/**
 * Scales and positions that land on whole screen pixels. Minecraft's font
 * is pixel art: drawn at, say, 0.5 text pixels per screen pixel on GUI
 * scale 3 (1.5 screen pixels per font pixel) its letters run into each
 * other. These pick the nearest size where every font pixel covers a whole
 * number of screen pixels.
 */
public final class PixelScale {
	private PixelScale() {
	}

	/** The GUI scale (screen pixels per GUI unit), at least 1. */
	public static double gui() {
		return Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale());
	}

	/** {@code want} moved to the nearest whole-pixel scale (at least one screen pixel per font pixel). */
	public static float nearest(float want) {
		return nearest(want, gui());
	}

	static float nearest(float want, double g) {
		return (float) (Math.max(1, Math.round(want * g)) / g);
	}

	/** A saved HUD size as it's drawn: on whole screen pixels, normal size when it's out of range. */
	public static float hud(float saved) {
		float s = nearest(saved);
		return s < 0.5f || s > 3.0f ? 1.0f : s;
	}

	/**
	 * The biggest whole-pixel scale up to {@code want} at which {@code text}
	 * fits {@code maxW}; one screen pixel per font pixel at the least.
	 */
	public static float fit(Font font, String text, float want, float maxW) {
		return fit(Math.max(1, font.width(text)), want, maxW, gui());
	}

	static float fit(int textW, float want, float maxW, double g) {
		int px = Math.max(1, (int) Math.round(want * g));
		while (px > 1 && textW * px / g > maxW) {
			px--;
		}
		return (float) (px / g);
	}

	/** The biggest whole-pixel scale not above {@code max} (1 when none is bigger than 1). */
	public static float floor(float max) {
		return floor(max, gui());
	}

	static float floor(float max, double g) {
		int px = (int) Math.floor(max * g + 1e-4);
		return px <= g ? 1f : (float) (px / g);
	}

	/**
	 * A HUD size moved {@code dir} sharp steps (-1, 0 or +1) and kept in
	 * {@code min}..{@code max}: always a size on whole screen pixels.
	 */
	public static float step(float s, int dir, float min, float max) {
		return step(s, dir, min, max, gui());
	}

	static float step(float s, int dir, float min, float max, double g) {
		int lo = Math.max(1, (int) Math.ceil(min * g - 1e-4));
		int hi = Math.max(lo, (int) Math.floor(max * g + 1e-4));
		int px = (int) Math.round(s * g) + dir;
		return (float) (Math.min(hi, Math.max(lo, px)) / g);
	}

	/** A position moved onto the nearest whole screen pixel. */
	public static float snap(float v) {
		double g = gui();
		return (float) (Math.round(v * g) / g);
	}
}
