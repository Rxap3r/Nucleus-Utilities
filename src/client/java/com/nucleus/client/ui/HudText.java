package com.nucleus.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Shared scaled-text math so HUDs and the move-screen previews render
 * identically: lines drawn top-down, each advanced by 10px times its own
 * scale. Callers set the pose (position + global scale) and the background
 * box; this draws the lines at the origin.
 */
public final class HudText {
	private HudText() {
	}

	public static float[] ones(int n) {
		float[] out = new float[n];
		for (int i = 0; i < n; i++) {
			out[i] = 1.0f;
		}
		return out;
	}

	public static float width(Font font, String[] lines, float[] scales) {
		float w = 0;
		for (int i = 0; i < lines.length; i++) {
			w = Math.max(w, font.width(lines[i]) * scales[Math.min(i, scales.length - 1)]);
		}
		return w;
	}

	public static float contentHeight(String[] lines, float[] scales) {
		float h = 0;
		for (int i = 0; i < lines.length; i++) {
			h += 10 * scales[Math.min(i, scales.length - 1)];
		}
		return h;
	}

	/**
	 * Keeps a HUD box fully on screen along one axis. {@code pos} is where
	 * the text starts, {@code inner} the text size (unscaled), {@code pad}
	 * the background's margin around it and {@code s} the HUD's scale. The
	 * box may touch every edge, the bottom included.
	 */
	public static int clamp(int pos, float inner, int pad, float s, int screen) {
		int min = Math.round(pad * s);
		int max = screen - Math.round((inner + pad) * s);
		if (max < min) {
			return min;
		}
		return Math.min(Math.max(min, pos), max);
	}

	/**
	 * A plain text HUD: the lines in a tinted box at a saved position and
	 * size, kept on screen. Used by the profit, RNG meter and run goal HUDs.
	 */
	public static void box(GuiGraphicsExtractor gfx, Minecraft client, String[] lines, int[] colors,
		int savedX, int savedY, float savedScale) {
		int wmax = 0;
		for (String l : lines) {
			wmax = Math.max(wmax, client.font.width(l));
		}
		int pad = 3;
		int h = lines.length * 10 - 1;
		float scale = PixelScale.hud(savedScale);
		int x = clamp(savedX, wmax, pad, scale, client.getWindow().getGuiScaledWidth());
		int y = clamp(savedY, h, pad, scale, client.getWindow().getGuiScaledHeight());
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate((float) x, (float) y);
		pose.scale(scale, scale);
		try {
			gfx.fill(-pad, -pad, wmax + pad, h + pad, HudTint.bg());
			for (int i = 0; i < lines.length; i++) {
				gfx.text(client.font, lines[i], 0, i * 10, colors[i], true);
			}
		} finally {
			pose.popMatrix();
		}
	}

	public static void draw(GuiGraphicsExtractor gfx, Font font,
		String[] lines, int[] colors, float[] scales) {
		float y = 0;
		for (int i = 0; i < lines.length; i++) {
			float s = scales[Math.min(i, scales.length - 1)];
			var pose = gfx.pose();
			pose.pushMatrix();
			pose.translate(0f, y);
			pose.scale(s, s);
			try {
				gfx.text(font, lines[i], 0, 0, colors[Math.min(i, colors.length - 1)], true);
			} finally {
				pose.popMatrix();
			}
			y += 10 * s;
		}
	}
}
