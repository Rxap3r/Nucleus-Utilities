package com.nucleus.client.runs;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

import com.nucleus.NucleusLog;
import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.settings.MoveHudScreen;
import com.nucleus.client.ui.HudTint;

/**
 * Session profit HUD (Crystal Hollows): profit of the runs finished since
 * the game started (or since {@code /nut profit reset}), the run count,
 * and profit per hour measured from the start of the session's first run.
 * Profit per run is Run History's: bundle value minus the run's costs.
 */
public final class ProfitHud implements HudElement {
	public static final ProfitHud INSTANCE = new ProfitHud();

	/** Runs finished at or after this count toward the session. */
	private static long sessionStart = System.currentTimeMillis();

	/** Worked out at most once a second (run history can be long). */
	private static long cachedAt = 0L;
	private static Session cached = new Session(0, 0, 0L, 0L);

	private ProfitHud() {
	}

	/** Runs, runs with known loot, total profit, and when the first run started (0 = none). */
	public record Session(int runs, int priced, long profit, long firstStart) {
		/** Profit per hour of wall time since the first run started, or null under a minute in. */
		Long perHour(long now) {
			long elapsed = now - firstStart;
			if (priced == 0 || firstStart <= 0L || elapsed < 60_000L) {
				return null;
			}
			return Math.round(profit * 3_600_000.0 / elapsed);
		}
	}

	/** Starts a new session now (the {@code /nut profit reset} command). */
	public static void resetSession() {
		sessionStart = System.currentTimeMillis();
		cachedAt = 0L;
	}

	public static Session session() {
		long now = System.currentTimeMillis();
		if (now - cachedAt < 1000L) {
			return cached;
		}
		cachedAt = now;
		cached = compute(NucleusMod.SPEEDRUN.runHistory, sessionStart);
		return cached;
	}

	/** Sums the runs of {@code history} (oldest first) that finished at or after {@code start}. */
	static Session compute(List<SpeedrunStore.RunRecord> history, long start) {
		int runs = 0;
		int priced = 0;
		long profit = 0L;
		long firstStart = 0L;
		for (int i = history.size() - 1; i >= 0; i--) {
			SpeedrunStore.RunRecord r = history.get(i);
			if (r.finishedAt < start) {
				break;
			}
			runs++;
			if (r.totalMs > 0) {
				firstStart = r.finishedAt - r.totalMs;
			}
			Long p = RunProfit.profit(r);
			if (p != null) {
				priced++;
				profit += p;
			}
		}
		return new Session(runs, priced, profit, firstStart);
	}

	/** The HUD's lines and colours (also used by the move-HUD preview). */
	public static String[] lines(Session s) {
		Long perHour = s.perHour(System.currentTimeMillis());
		return new String[] {
			"Session profit: " + (s.priced == 0 ? "--" : RunProfit.coins(s.profit, true)),
			"Runs: " + s.runs,
			"Profit/hour: " + (perHour == null ? "--" : RunProfit.coins(perHour, true)),
		};
	}

	public static int[] colors(Session s) {
		int money = s.priced == 0 ? 0xFFAAAAAA : s.profit < 0 ? 0xFFFF5A5A : 0xFF62E06A;
		return new int[] { money, 0xFFFFFFFF, 0xFFFFD34A };
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker) {
		if (!NucleusMod.CONFIG.profitHudEnabled || !HollowsDetector.isInCrystalHollows()) {
			return;
		}
		if (JackpotAnimation.cinematicActive()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || client.gui.screen() instanceof MoveHudScreen) {
			return;
		}
		Session s = session();
		String[] lines = lines(s);
		int[] colors = colors(s);

		int x = NucleusMod.CONFIG.profitHudX;
		int y = NucleusMod.CONFIG.profitHudY;
		try {
			int maxX = Math.max(0, client.getWindow().getGuiScaledWidth() - 150);
			int maxY = Math.max(0, client.getWindow().getGuiScaledHeight() - 40);
			x = Math.min(Math.max(0, x), maxX);
			y = Math.min(Math.max(0, y), maxY);
		} catch (Exception ex) {
			NucleusLog.ignored(ex);
		}
		int wmax = 0;
		for (String l : lines) {
			wmax = Math.max(wmax, client.font.width(l));
		}
		int pad = 3;
		float scale = NucleusMod.CONFIG.profitHudScale;
		if (scale < 0.5f || scale > 3.0f) {
			scale = 1.0f;
		}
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
