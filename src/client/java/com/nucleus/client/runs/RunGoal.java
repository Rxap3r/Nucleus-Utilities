package com.nucleus.client.runs;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import com.nucleus.client.ModChat;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.settings.MoveHudScreen;
import com.nucleus.client.ui.HudText;
import com.nucleus.client.ui.HudTint;

/**
 * Daily run goal ("10 runs today"): a small HUD with the count and a
 * progress bar, and a chat line when the goal is reached. Counts every run
 * saved since midnight (local time), incomplete ones too, like the "Today"
 * group of /nut stats.
 */
public final class RunGoal implements HudElement {
	public static final RunGoal INSTANCE = new RunGoal();
	/** Segments in the progress bar. */
	static final int BAR_SEGMENTS = 10;

	private RunGoal() {
	}

	/** Cached count: recounted when the history grows or the day changes. */
	private static int cachedSize = -1;
	private static long cachedDay = -1;
	private static int cachedCount = 0;

	static long dayStart() {
		return java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
	}

	/** Runs saved today. */
	public static int runsToday() {
		var history = NucleusMod.SPEEDRUN.runHistory;
		long day = dayStart();
		if (history.size() != cachedSize || day != cachedDay) {
			cachedSize = history.size();
			cachedDay = day;
			cachedCount = countSince(history, day);
		}
		return cachedCount;
	}

	static int countSince(java.util.List<SpeedrunStore.RunRecord> history, long since) {
		int n = 0;
		for (SpeedrunStore.RunRecord r : history) {
			if (r != null && r.finishedAt >= since) {
				n++;
			}
		}
		return n;
	}

	/** The bar as text: filled squares for done, empty ones for left. */
	static String bar(int done, int goal) {
		int filled = goal <= 0 ? 0 : (int) Math.min(BAR_SEGMENTS, (long) done * BAR_SEGMENTS / goal);
		return "\u25A0".repeat(filled) + "\u25A1".repeat(BAR_SEGMENTS - filled);
	}

	/** HUD lines for a count and goal. */
	public static String[] lines(int done, int goal) {
		String count = done >= goal
			? "Done! " + done + " / " + goal + " runs"
			: done + " / " + goal + " runs";
		return new String[] { "Run goal today", count, bar(done, goal) };
	}

	/** Title gold, count white (green when done), bar green or yellow. */
	public static int[] colors(int done, int goal) {
		boolean reached = done >= goal;
		return new int[] { 0xFFFFAA00, reached ? 0xFF62E06A : 0xFFFFFFFF, reached ? 0xFF62E06A : 0xFFFFD34A };
	}

	/** After a run is saved: say so once when today's count reaches the goal. */
	public static void onRunSaved(Minecraft client) {
		if (!NucleusMod.CONFIG.runGoalEnabled) {
			return;
		}
		int goal = NucleusMod.CONFIG.runGoal;
		if (goal > 0 && runsToday() == goal) {
			ModChat.chat(client, Component.literal("\u00a7b[NUT] \u00a7a\u00a7lRun goal reached: \u00a7f"
				+ goal + " runs today\u00a7a. Nice!"));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker) {
		if (!NucleusMod.CONFIG.runGoalEnabled || !HollowsDetector.isInCrystalHollows()) {
			return;
		}
		if (JackpotAnimation.cinematicActive()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || client.gui.screen() instanceof MoveHudScreen) {
			return;
		}
		int goal = Math.max(1, NucleusMod.CONFIG.runGoal);
		int done = runsToday();
		String[] lines = lines(done, goal);
		int[] colors = colors(done, goal);
		int wmax = 0;
		for (String l : lines) {
			wmax = Math.max(wmax, client.font.width(l));
		}
		int pad = 3;
		float scale = com.nucleus.client.ui.PixelScale.nearest(NucleusMod.CONFIG.runGoalHudScale);
		if (scale < 0.5f || scale > 3.0f) {
			scale = 1.0f;
		}
		int x = HudText.clamp(NucleusMod.CONFIG.runGoalHudX, wmax, pad, scale, client.getWindow().getGuiScaledWidth());
		int y = HudText.clamp(NucleusMod.CONFIG.runGoalHudY, lines.length * 10 - 1, pad, scale,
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
