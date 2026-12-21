package com.nucleus.client.runs;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import com.nucleus.NucleusMod;
import com.nucleus.client.ui.HudText;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.settings.MoveHudScreen;
import com.nucleus.client.ui.HudTint;

/**
 * Own RNG meter HUD (Crystal Hollows): the selected drop or your goal,
 * its Nucleus XP, percent and runs left. Lines come from
 * {@link RngMeter#hudLines}.
 */
public final class RngHud implements HudElement {
	public static final RngHud INSTANCE = new RngHud();

	private RngHud() {
	}

	/** Title pink, name white, XP light pink, last line yellow (green when ready). */
	public static int[] colors(String[] lines, RngMeter.Status st) {
		int[] c = new int[lines.length];
		for (int i = 0; i < c.length; i++) {
			c[i] = switch (i) {
				case 0 -> 0xFFFF77FF;
				case 1 -> 0xFFFFFFFF;
				case 2 -> 0xFFE8B8F0;
				default -> st.ready() ? 0xFF62E06A : 0xFFFFD34A;
			};
		}
		if (!st.synced()) {
			for (int i = 1; i < c.length; i++) {
				c[i] = 0xFFAAAAAA;
			}
		}
		return c;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker) {
		if (!NucleusMod.CONFIG.rngHudEnabled || !HollowsDetector.isInCrystalHollows()) {
			return;
		}
		if (JackpotAnimation.cinematicActive()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || client.gui.screen() instanceof MoveHudScreen) {
			return;
		}
		RngMeter.Status st = RngMeter.status();
		String[] lines = RngMeter.hudLines(st);
		int[] colors = colors(lines, st);
		int wmax = 0;
		for (String l : lines) {
			wmax = Math.max(wmax, client.font.width(l));
		}
		int pad = 3;
		float scale = com.nucleus.client.ui.PixelScale.nearest(NucleusMod.CONFIG.rngHudScale);
		if (scale < 0.5f || scale > 3.0f) {
			scale = 1.0f;
		}
		int x = HudText.clamp(NucleusMod.CONFIG.rngHudX, wmax, pad, scale, client.getWindow().getGuiScaledWidth());
		int y = HudText.clamp(NucleusMod.CONFIG.rngHudY, lines.length * 10 - 1, pad, scale,
			client.getWindow().getGuiScaledHeight());
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate((float) x, (float) y);
		pose.scale(scale, scale);
		try {
			gfx.fill(-pad, -pad, wmax + pad, lines.length * 10 - 1 + pad, HudTint.bg());
			for (int i = 0; i < lines.length; i++) {
				gfx.text(client.font, lines[i], 0, i * 10, colors[i], true);
			}
		} finally {
			pose.popMatrix();
		}
	}
}
