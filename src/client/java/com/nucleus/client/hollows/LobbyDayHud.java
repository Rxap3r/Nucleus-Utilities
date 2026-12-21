package com.nucleus.client.hollows;


import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

import com.nucleus.NucleusMod;
import com.nucleus.client.ui.HudText;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.settings.MoveHudScreen;
import com.nucleus.client.ui.HudTint;

/**
 * Lobby-day HUD in Bal-timer style (dark box behind shadowed text).
 * World day + progress on line one, time in this lobby on line two.
 */
public final class LobbyDayHud implements HudElement {
	public static final LobbyDayHud INSTANCE = new LobbyDayHud();

	private LobbyDayHud() {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker) {
		if (!NucleusMod.CONFIG.lobbyDayEnabled) {
			return;
		}
		if (!HollowsDetector.isInCrystalHollows()) {
			return;
		}
		if (JackpotAnimation.cinematicActive()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		if (client.gui.screen() instanceof MoveHudScreen) {
			return;
		}
		String line1 = LobbyDay.displayDay();
		String line2 = LobbyDay.displayLobby();
		if (line1.isEmpty()) {
			return;
		}

		int x = NucleusMod.CONFIG.lobbyDayX;
		int y = NucleusMod.CONFIG.lobbyDayY;
		int pad = 3;
		float s = com.nucleus.client.ui.PixelScale.nearest(NucleusMod.CONFIG.lobbyDayScale);
		if (s < 0.5f || s > 3.0f) {
			s = 1.0f;
		}
		String warn = LobbyDay.warning(LobbyDay.currentDay(), BadLobbyAlert.visitedBefore());
		int rows = warn.isEmpty() ? 2 : 3;
		int textW = Math.max(client.font.width(line1), client.font.width(line2));
		if (!warn.isEmpty()) {
			textW = Math.max(textW, client.font.width(warn));
		}
		x = HudText.clamp(x, textW, pad, s, client.getWindow().getGuiScaledWidth());
		y = HudText.clamp(y, rows * 10 - 1, pad, s, client.getWindow().getGuiScaledHeight());
		var pose = gfx.pose();
		pose.pushMatrix();
		pose.translate((float) x, (float) y);
		pose.scale(s, s);
		try {
			gfx.fill(-pad, -pad, textW + pad, rows * 10 - 1 + pad, HudTint.bg());
			gfx.text(client.font, line1, 0, 0, 0xFFFFD700, true);
			if (!line2.isEmpty()) {
				gfx.text(client.font, line2, 0, 10, 0xFFAAAAAA, true);
			}
			if (!warn.isEmpty()) {
				gfx.text(client.font, warn, 0, 20, LobbyDay.warningColor(warn), true);
			}
		} finally {
			pose.popMatrix();
		}
	}
}
