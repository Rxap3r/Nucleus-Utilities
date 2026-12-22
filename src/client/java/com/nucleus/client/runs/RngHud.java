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
		HudText.box(gfx, client, lines, colors, NucleusMod.CONFIG.rngHudX, NucleusMod.CONFIG.rngHudY, NucleusMod.CONFIG.rngHudScale);
	}
}
