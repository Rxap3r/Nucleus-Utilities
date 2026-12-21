package com.nucleus.client.jackpot;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.nucleus.client.runs.RunProfit;
import com.nucleus.client.settings.SettingsScreen;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTitle;
import com.nucleus.client.ui.UiKit;

/**
 * Wheel stats: totals, the biggest win, spins per drop and the latest
 * spins, from {@link WheelStats}. Opened from the Jackpot wheel settings or with
 * {@code /nut wheelstats}.
 */
public class WheelStatsScreen extends Screen {
	private static final int ROW_H = 11;
	private static final int GOLD = 0xFFD34A;
	private static final int GREEN = 0x62E06A;
	private static final int GREY = 0x9A9AAA;
	private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d HH:mm", Locale.ROOT)
		.withZone(ZoneId.systemDefault());

	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ROOT);

	private final Screen parent;
	private double scroll = 0;
	private boolean confirmReset = false;

	public WheelStatsScreen(Screen parent) {
		super(Component.literal("Wheel Stats"));
		this.parent = parent;
	}

	public static void open(Screen parent) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new WheelStatsScreen(parent)));
	}

	private int panelX1() {
		return Math.max(6, this.width / 2 - 200);
	}

	private int panelX2() {
		return Math.min(this.width - 6, this.width / 2 + 200);
	}

	private int listTop() {
		return 100;
	}

	private int listBottom() {
		return this.height - 38;
	}

	@Override
	protected void init() {
		addRenderableWidget(UiKit.NButton.create(Component.literal("Back"), btn -> {
			Minecraft client = Minecraft.getInstance();
			client.gui.setScreen(parent instanceof SettingsScreen ? new SettingsScreen() : parent);
		}).pos(panelX2() - 108, this.height - 28).size(100, 20).accent(0xB8B8C8).build());
		addRenderableWidget(UiKit.NButton.create(
			Component.literal(confirmReset ? "§cClick again to reset" : "Reset stats"), btn -> {
				if (confirmReset) {
					WheelStats.reset();
					confirmReset = false;
					scroll = 0;
				} else {
					confirmReset = true;
				}
				rebuildWidgets();
			}).pos(panelX1() + 8, this.height - 28).size(130, 20).accent(0xFF5A5A).build());
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int mid = this.width / 2;
		if (mouseX >= mid && mouseY >= listTop() && mouseY <= listBottom()) {
			scroll = Math.min(maxScroll(), Math.max(0, scroll - scrollY * ROW_H * 3));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private double maxScroll() {
		int rows = WheelStats.data().log.size();
		return Math.max(0, rows * ROW_H - (listBottom() - listTop() - 14));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		MenuBackdrop.backdrop(gfx, this.width, this.height, this.minecraft != null && this.minecraft.level != null);
		UiKit.panel(gfx, panelX1(), 30, panelX2(), this.height - 32, GOLD);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(gfx, mouseX, mouseY, partialTick);
		int cx = this.width / 2;
		MenuTitle.shimmer(gfx, this.font, "WHEEL STATS", cx, 10f, 1.6f);
		WheelStats.Data d = WheelStats.data();
		drawTiles(gfx, d);
		if (d.spins == 0) {
			gfx.centeredText(this.font, "§7No spins yet. Real spins show up here; previews don't count.",
				cx, listTop() + 20, 0xFFFFFFFF);
			return;
		}
		drawPerDrop(gfx, d, panelX1() + 8, cx - 6);
		drawLog(gfx, d, cx + 6, panelX2() - 8);
		String since = d.since > 0 ? "Since " + WHEN.format(Instant.ofEpochMilli(d.since)) : "";
		String best = d.best == null ? "" : "  §8•  §7Biggest win: §f" + d.best.name + " §7("
			+ RunProfit.coins(d.best.coins, false) + ", " + WHEN.format(Instant.ofEpochMilli(d.best.at)) + ")";
		gfx.centeredText(this.font, "§7" + since + best, cx, 82, 0xFFFFFFFF);
	}

	/** Spins, total won, average, biggest win, edge spins. */
	private void drawTiles(GuiGraphicsExtractor gfx, WheelStats.Data d) {
		String[][] tiles = {
			{ "SPINS", String.format(Locale.ROOT, "%,d", d.spins) },
			{ "TOTAL WON", d.spins == 0 ? "--" : RunProfit.coins(d.coins, false) },
			{ "AVG / SPIN", d.spins == 0 ? "--" : RunProfit.coins(d.coins / d.spins, false) },
			{ "BIGGEST", d.best == null ? "--" : RunProfit.coins(d.best.coins, false) },
			{ "EDGE SPINS", d.spins == 0 ? "--" : String.format(Locale.ROOT, "%,d (%d%%)", d.edges,
				Math.round(100.0 * d.edges / d.spins)) },
		};
		int x1 = panelX1() + 8;
		int x2 = panelX2() - 8;
		int gap = 4;
		int tw = (x2 - x1 - gap * (tiles.length - 1)) / tiles.length;
		for (int i = 0; i < tiles.length; i++) {
			int tx = x1 + i * (tw + gap);
			gfx.fillGradient(tx, 38, tx + tw, 74, 0xC0202034, 0xC0101020);
			gfx.fill(tx, 38, tx + tw, 39, 0xFF000000 | GOLD);
			scaledCentered(gfx, "§7" + tiles[i][0], tx + tw / 2f, 43f, com.nucleus.client.ui.PixelScale.fit(this.font, tiles[i][0], 1f, tw - 4),
				0xFFFFFFFF);
			scaledCentered(gfx, tiles[i][1], tx + tw / 2f, 56f, com.nucleus.client.ui.PixelScale.fit(this.font, tiles[i][1], 1.4f, tw - 6),
				0xFF000000 | (i == 0 || i == 4 ? 0xFFFFFF : GREEN));
		}
	}

	/** Spins and coins per drop type, most spins first. */
	private void drawPerDrop(GuiGraphicsExtractor gfx, WheelStats.Data d, int x1, int x2) {
		int y = listTop();
		header(gfx, "PER DROP", x1, x2, y);
		y += 14;
		List<Map.Entry<String, WheelStats.PerDrop>> rows = new ArrayList<>(d.byDrop.entrySet());
		rows.sort((a, b) -> Long.compare(b.getValue().spins, a.getValue().spins));
		for (Map.Entry<String, WheelStats.PerDrop> e : rows) {
			if (y + ROW_H > listBottom()) {
				break;
			}
			WheelStats.PerDrop p = e.getValue();
			gfx.text(this.font, WheelStats.dropName(e.getKey()), x1, y, WheelStats.dropColor(e.getKey()), true);
			String right = "§7x" + p.spins + "  §a" + RunProfit.coins(p.coins, false);
			gfx.text(this.font, right, x2 - this.font.width(right), y, 0xFFFFFFFF, true);
			y += ROW_H;
		}
		if (d.losses > 0 && y + ROW_H * 2 <= listBottom()) {
			y += 4;
			gfx.text(this.font, "§7Payouts under 1M (MAX LOSE): §f" + d.losses, x1, y, 0xFFFFFFFF, true);
		}
	}

	/** The latest spins, newest first, scrollable. */
	private void drawLog(GuiGraphicsExtractor gfx, WheelStats.Data d, int x1, int x2) {
		int top = listTop();
		header(gfx, "LATEST SPINS  §8(~ = edge spin)", x1, x2, top);
		int y0 = top + 14;
		int bottom = listBottom();
		scroll = Math.min(scroll, maxScroll());
		gfx.enableScissor(x1, y0, x2, bottom);
		try {
			List<WheelStats.Spin> log = d.log;
			for (int i = log.size() - 1, row = 0; i >= 0; i--, row++) {
				int y = y0 + row * ROW_H - (int) scroll;
				if (y + ROW_H < y0) {
					continue;
				}
				if (y > bottom) {
					break;
				}
				WheelStats.Spin s = log.get(i);
				gfx.text(this.font, shortWhen(s.at), x1, y, 0xFF000000 | GREY, true);
				int nx = x1 + this.font.width("Mmm 00") + 6;
				String c = RunProfit.coins(s.coins, false);
				int cx = x2 - this.font.width(c);
				gfx.text(this.font, c, cx, y, 0xFF000000 | GREEN, true);
				// Name (and the edge mark) trimmed to the room left before the payout.
				String edge = s.edge ? " ~" : "";
				int room = cx - 6 - nx - this.font.width(edge);
				String name = s.name;
				if (this.font.width(name) > room) {
					name = this.font.plainSubstrByWidth(name, Math.max(0, room - this.font.width("..."))) + "...";
				}
				gfx.text(this.font, name, nx, y, WheelStats.dropColor(s.drop), true);
				if (!edge.isEmpty()) {
					gfx.text(this.font, edge, nx + this.font.width(name), y, 0xFF000000 | GREY, true);
				}
			}
		} finally {
			gfx.disableScissor();
		}
	}

	/** Time of day for today's spins, the date for older ones. */
	private static String shortWhen(long at) {
		java.time.ZonedDateTime t = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault());
		if (t.toLocalDate().equals(java.time.LocalDate.now())) {
			return TIME.format(t);
		}
		return DAY.format(t);
	}

	private void header(GuiGraphicsExtractor gfx, String text, int x1, int x2, int y) {
		gfx.text(this.font, "§7" + text, x1, y, 0xFFFFFFFF, true);
		gfx.fill(x1, y + 10, x2, y + 11, 0x60000000 | GOLD);
	}

	private int width(String s) {
		return Math.max(1, this.font.width(s));
	}

	private void scaledCentered(GuiGraphicsExtractor gfx, String s, float x, float y, float scale, int color) {
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(com.nucleus.client.ui.PixelScale.snap(x), com.nucleus.client.ui.PixelScale.snap(y));
			pose.scale(scale, scale);
			gfx.centeredText(this.font, s, 0, 0, color);
		} finally {
			pose.popMatrix();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
