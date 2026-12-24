package com.nucleus.client.runs;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

import com.nucleus.NucleusMod;
import com.nucleus.client.ui.HudText;
import com.nucleus.SpeedrunStore;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.settings.MoveHudScreen;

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
	private static Session cached = new Session(0, 0, 0L, 0L, 0L, 0L, 0);

	private ProfitHud() {
	}

	/**
	 * Runs, runs with known loot, total profit, when the first run started
	 * (0 = none), the loot value and costs that make up the profit, and how
	 * many of the runs' tools were farmed on the run timer.
	 */
	public record Session(int runs, int priced, long profit, long firstStart, long loot, long costs, int toolsInRuns) {
		/** Profit per hour of wall time since the first run started, or null under a minute in. */
		Long perHour(long now) {
			return perHour(now, 0L, 0L);
		}

		/**
		 * Same, with one tool set's farming time per run added (minus the
		 * farming already done since the first run, which is on the clock).
		 */
		Long perHour(long now, long toolMsPerRun, long farmedInsideMs) {
			long elapsed = now - firstStart;
			if (priced == 0 || firstStart <= 0L || elapsed < 60_000L) {
				return null;
			}
			long spread = RunProfit.sessionMs(elapsed, runs, toolMsPerRun, farmedInsideMs);
			return Math.round(profit * 3_600_000.0 / spread);
		}
	}

	/** When the current profit session started (game start or the last reset). */
	public static long sessionStart() {
		return sessionStart;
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
		int toolsInRuns = 0;
		long profit = 0L;
		long loot = 0L;
		long costs = 0L;
		long firstStart = 0L;
		for (int i = history.size() - 1; i >= 0; i--) {
			SpeedrunStore.RunRecord r = history.get(i);
			if (r.finishedAt < start) {
				break;
			}
			runs++;
			toolsInRuns += r.toolsInRun;
			if (r.totalMs > 0) {
				// A set time on the timer isn't time that passed here.
				firstStart = r.finishedAt - r.totalMs + (r.farmedIsSetTime ? r.farmedMs : 0L);
			}
			if (r.loot != null && !r.loot.isEmpty()) {
				long value = RunProfit.lootValue(r);
				long cost = RunProfit.cost(r);
				priced++;
				loot += value;
				costs += cost;
				profit += value - cost;
			}
		}
		return new Session(runs, priced, profit, firstStart, loot, costs, toolsInRuns);
	}

	/** The HUD's lines and colours (also used by the move-HUD preview). */
	public static String[] lines(Session s) {
		long setMs = NucleusMod.CONFIG.profitCountsToolFarming ? RunProfit.hourSetMs() : 0L;
		Long perHour = s.perHour(System.currentTimeMillis(), RunProfit.preparedMs(setMs, s.runs(), s.toolsInRuns()),
			s.firstStart() > 0L ? com.nucleus.client.divan.Scavenger.farmMsSince(s.firstStart()) : 0L);
		boolean none = s.priced == 0;
		String[] base = new String[] {
			"Loot value: " + (none ? "--" : RunProfit.coins(s.loot, false)),
			"Costs (" + RunProfit.costParts(NucleusMod.CONFIG.nucleusUsesApparatus, NucleusMod.CONFIG.costGoblinEgg, true) + "): "
				+ (none ? "--" : RunProfit.coins(-s.costs, true)),
			"Session profit: " + (none ? "--" : RunProfit.coins(s.profit, true)),
			"Runs: " + s.runs,
			"Profit/hour: " + (perHour == null ? "--" : RunProfit.coins(perHour, true)),
		};
		if (!NucleusMod.CONFIG.rngMeterHudLine) {
			return base;
		}
		String[] withRng = java.util.Arrays.copyOf(base, base.length + 1);
		withRng[base.length] = RngMeter.hudLine(RngMeter.status());
		return withRng;
	}

	public static int[] colors(Session s) {
		boolean none = s.priced == 0;
		int money = none ? 0xFFAAAAAA : s.profit < 0 ? 0xFFFF5A5A : 0xFF62E06A;
		int[] base = { none ? 0xFFAAAAAA : 0xFFE8E8F0, none ? 0xFFAAAAAA : 0xFFFF8A80, money, 0xFFFFFFFF,
			0xFFFFD34A };
		if (!NucleusMod.CONFIG.rngMeterHudLine) {
			return base;
		}
		int[] withRng = java.util.Arrays.copyOf(base, base.length + 1);
		withRng[base.length] = RngMeter.status().synced() ? 0xFFFF77FF : 0xFFAAAAAA;
		return withRng;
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
		HudText.box(gfx, client, lines, colors, NucleusMod.CONFIG.profitHudX, NucleusMod.CONFIG.profitHudY, NucleusMod.CONFIG.profitHudScale);
	}
}
