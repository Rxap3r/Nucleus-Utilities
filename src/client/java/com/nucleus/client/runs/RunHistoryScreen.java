package com.nucleus.client.runs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import static com.nucleus.client.runs.RunProfit.*;
import com.nucleus.client.settings.SettingNames;
import com.nucleus.client.settings.SettingsScreen;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTitle;
import com.nucleus.client.ui.UiKit;

/**
 * Run History: every finished run (no cap), as recent / fastest / most
 * profitable, each with
 * its profit (bundle value minus the run's costs, SkyHanni's model), plus
 * the average profit per run up top. Click a run for its splits and every
 * loot line with its price. Cancelled runs never record.
 */
public class RunHistoryScreen extends Screen {
	enum Mode {
		RECENT("Recent", Items.CLOCK, 0x5AA9FF),
		FASTEST("Fastest", Items.SUGAR, 0x62E06A),
		PROFIT("Most profit", Items.GOLD_INGOT, 0xFFD34A),
		SUMMARY("Summary", Items.PAPER, 0xC890FF);

		final String label;
		final net.minecraft.world.item.Item icon;
		final int accent;

		Mode(String label, net.minecraft.world.item.Item icon, int accent) {
			this.label = label;
			this.icon = icon;
			this.accent = accent;
		}
	}

	static final int ROW_H = 24;
	/** Scroll bar width (right edge of the list). */
	static final int BAR_W = 5;
	static final int GREEN = 0x62E06A;
	static final int RED = 0xFF5A5A;

	private final Screen parent;
	static Mode mode = Mode.RECENT;
	private List<SpeedrunStore.RunRecord> view = new ArrayList<>();
	/** Run number (1 = first ever) of each row in {@link #view}. */
	private List<Integer> viewNumbers = new ArrayList<>();
	private int selected = -1;
	/** Average run time, worked out when the page opens (it sorts every run). */
	private long avgMs = -1L;
	private double scroll = 0;
	/** {average, best, total, count} for the stat tiles, worked out once per open (not every frame). */
	private long[] stats = new long[4];
	private int runCount = 0;
	/** Loot, costs and profit over every run with known loot (the line under the tiles). */
	private RunProfit.Totals totals = new RunProfit.Totals(0, 0, 0, 0);
	/** Summary page: the last 14 days and the last 4 weeks. */
	private List<RunSummary.Period> days = List.of();
	private List<RunSummary.Period> weeks = List.of();
	private boolean draggingBar = false;

	public RunHistoryScreen(Screen parent) {
		super(Component.literal("Run History"));
		this.parent = parent;
	}

	public static void open(Screen parent) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new RunHistoryScreen(parent)));
	}

	// ------------------------------------------------------------ profit

	// ------------------------------------------------------------ layout

	private int panelX1() {
		return Math.max(6, this.width / 2 - 200);
	}

	private int panelX2() {
		return Math.min(this.width - 6, this.width / 2 + 200);
	}

	private int viewTop() {
		return selected >= 0 ? 104 : 116;
	}

	private int viewBottom() {
		return this.height - 36;
	}

	@Override
	protected void init() {
		// Runs saved before tool set times were stored get today's once.
		if (NucleusMod.SPEEDRUN.fillToolSetTimes(RunProfit.toolSetMs())) {
			NucleusMod.SPEEDRUN.flushRuns(true);
		}
		List<SpeedrunStore.RunRecord> all = NucleusMod.SPEEDRUN.runHistory;
		runCount = all.size();
		stats = profitStats(all);
		avgMs = NucleusMod.SPEEDRUN.trimmedAverageMs();
		totals = RunProfit.totals(all);
		java.time.ZoneId zone = java.time.ZoneId.systemDefault();
		java.time.LocalDate today = java.time.LocalDate.now(zone);
		days = RunSummary.days(all, today, 14, zone);
		weeks = RunSummary.weeks(all, today, 4, zone);
		// Every run, numbered by when it happened (#1 = first ever).
		java.util.IdentityHashMap<SpeedrunStore.RunRecord, Integer> number = new java.util.IdentityHashMap<>();
		for (int i = 0; i < all.size(); i++) {
			number.put(all.get(i), i + 1);
		}
		view = new ArrayList<>();
		if (mode == Mode.SUMMARY) {
			// The summary page has no run list.
		} else if (mode == Mode.RECENT) {
			for (int i = all.size() - 1; i >= 0; i--) {
				view.add(all.get(i));
			}
		} else {
			List<SpeedrunStore.RunRecord> sorted = new ArrayList<>(all);
			if (mode == Mode.FASTEST) {
				// Runs that can hold the best time first; old-timer, incomplete,
				// time-only and differently timed runs after them.
				sorted.sort((a, b) -> {
					boolean ca = NucleusMod.SPEEDRUN.comparable(a);
					boolean cb = NucleusMod.SPEEDRUN.comparable(b);
					return ca != cb ? (ca ? -1 : 1) : Long.compare(a.totalMs, b.totalMs);
				});
			} else {
				java.util.IdentityHashMap<SpeedrunStore.RunRecord, Long> profits = new java.util.IdentityHashMap<>();
				for (SpeedrunStore.RunRecord r : sorted) {
					Long p = profit(r);
					if (p != null) {
						profits.put(r, p);
					}
				}
				sorted.removeIf(r -> !profits.containsKey(r));
				sorted.sort((a, b) -> Long.compare(profits.get(b), profits.get(a)));
			}
			view.addAll(sorted);
		}
		viewNumbers = new ArrayList<>();
		for (SpeedrunStore.RunRecord r : view) {
			viewNumbers.add(number.getOrDefault(r, 0));
		}
		double maxScroll = Math.max(0, view.size() * ROW_H - (viewBottom() - viewTop()));
		if (selected < 0) {
			scroll = Math.min(scroll, maxScroll);
		}
		if (selected >= view.size()) {
			selected = -1;
		}
		int cx = this.width / 2;
		if (selected < 0) {
			Mode[] modes = Mode.values();
			int bw = Math.min(120, (panelX2() - panelX1() - 16) / modes.length);
			int bx = cx - (bw * modes.length + 4 * (modes.length - 1)) / 2;
			for (Mode m : modes) {
				UiKit.NButton b = UiKit.NButton.create(Component.literal(m.label), btn -> {
					mode = m;
					selected = -1;
					scroll = 0;
					rebuildWidgets();
				}).pos(bx, 90).size(bw, 20).accent(m.accent).icon(new ItemStack(m.icon)).build();
				b.selected(m == mode);
				addRenderableWidget(b);
				bx += bw + 4;
			}
			if (mode == Mode.SUMMARY) {
				UiKit.NButton drops = UiKit.NButton.create(Component.literal("Every drop..."),
					btn -> DropsScreen.open(this)).pos(panelX1() + 8, this.height - 28).size(100, 20)
					.accent(0xFFD34A).icon(new ItemStack(Items.CHEST)).build();
				drops.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Every item your bundles dropped, added up:\nhow many, how often and what they're worth.\nSet your own price for an item there.\nAlso: /nut session")));
				addRenderableWidget(drops);
				UiKit.NButton csv = UiKit.NButton.create(Component.literal("Export CSV"), btn -> exportCsv())
					.pos(panelX1() + 112, this.height - 28).size(90, 20).accent(0x62E06A).build();
				csv.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
					"Saves every run (time, splits, loot, value,\ncost, profit) as a table for spreadsheets,\nin the nut-exports folder of your game folder.")));
				addRenderableWidget(csv);
			} else {
			UiKit.NButton apparatus = UiKit.NButton.create(
				Component.literal(SettingNames.robot(NucleusMod.CONFIG.nucleusUsesApparatus)), btn -> {
					NucleusMod.CONFIG.nucleusUsesApparatus = !NucleusMod.CONFIG.nucleusUsesApparatus;
					NucleusMod.CONFIG.save();
					btn.setMessage(Component.literal(SettingNames.robot(NucleusMod.CONFIG.nucleusUsesApparatus)));
				}).pos(panelX1() + 8, this.height - 28).size(172, 20).accent(0xFF8A80).build();
			apparatus.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
				"Run cost = Jungle Key + the 6 robot parts\n(+ the Goblin Egg when counted, Run settings).\nClick to switch to a Precursor Apparatus\ninstead of the parts, or back. New runs remember how they were done;\nfix an older run by clicking it.")));
			addRenderableWidget(apparatus);
			}
		} else if (selected < view.size()) {
			SpeedrunStore.RunRecord run = view.get(selected);
			int rx = panelX1() + 8;
			if (!run.loot.isEmpty()) {
			UiKit.NButton handIn = UiKit.NButton.create(handInLabel(run), btn -> {
				RunProfit.setApparatus(run, !RunProfit.usedApparatus(run));
				NucleusMod.SPEEDRUN.markRunsDirty();
				NucleusMod.SPEEDRUN.flushRuns(true);
				rebuildWidgets();
			}).pos(panelX1() + 8, this.height - 28).size(112, 20).accent(0xFF8A80).build();
			handIn.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
				"How this run's robot was done. Click to switch\nbetween the 6 robot parts and a Precursor\nApparatus; the cost and profit are counted\nagain with today's prices.")));
			addRenderableWidget(handIn);
				rx += 116;
			}
			removeArmedUntil = 0L;
			UiKit.NButton remove = UiKit.NButton.create(Component.literal("Remove run"), btn -> {
				if (System.currentTimeMillis() < removeArmedUntil) {
					removeRun(run);
				} else {
					removeArmedUntil = System.currentTimeMillis() + 4000L;
					btn.setMessage(Component.literal("Sure? Click again"));
				}
			}).pos(rx, this.height - 28).size(100, 20).accent(RED).build();
			remove.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
				"Deletes this run for good, e.g. one the timer got\nwrong. Best times and averages are worked out\nagain without it. Achievements stay as they are.\nClick twice to remove.")));
			removeButton = remove;
			addRenderableWidget(remove);
		}
		if (mode != Mode.SUMMARY || selected >= 0) {
			// List: left of Back. A run: after Remove run (and the hand-in button);
			// Back is narrower there so all four fit in the 400-wide panel.
			int toolsX = selected < 0 ? panelX2() - 216
				: panelX1() + 8 + (!view.get(selected).loot.isEmpty() ? 116 : 0) + 104;
			UiKit.NButton tools = UiKit.NButton.create(toolTimesLabel(), btn -> {
				NucleusMod.CONFIG.runTimesWithTools = !NucleusMod.CONFIG.runTimesWithTools;
				NucleusMod.CONFIG.save();
				rebuildWidgets();
			}).pos(toolsX, this.height - 28).size(104, 20).accent(0xC2A94E).build();
			tools.selected(NucleusMod.CONFIG.runTimesWithTools);
			tools.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
				"Show run times with one tool set's farming\ntime added (Time per tool set, Mines of\nDivan settings). Each run keeps the set time\nit was saved with; tools farmed during a run\naren't added again. Best times stay the run alone.")));
			addRenderableWidget(tools);
		}
		int backW = selected >= 0 ? 56 : 100;
		addRenderableWidget(UiKit.NButton.create(
			Component.literal("Back"),
			btn -> {
				if (selected >= 0) {
					selected = -1;
					scroll = 0;
					rebuildWidgets();
				} else {
					Minecraft client = Minecraft.getInstance();
					client.gui.setScreen(parent instanceof SettingsScreen
						? new SettingsScreen() : parent);
				}
			}).pos(panelX2() - 8 - backW, this.height - 28).size(backW, 20).accent(0xB8B8C8).build());
	}

	/** Until when "Remove run" waits for its confirming click. */
	private long removeArmedUntil = 0L;
	private UiKit.NButton removeButton = null;

	@Override
	public void tick() {
		super.tick();
		if (removeButton != null && removeArmedUntil > 0L && System.currentTimeMillis() >= removeArmedUntil) {
			removeArmedUntil = 0L;
			removeButton.setMessage(Component.literal("Remove run"));
		}
	}

	private void removeRun(SpeedrunStore.RunRecord run) {
		int index = NucleusMod.SPEEDRUN.runHistory.indexOf(run);
		if (NucleusMod.SPEEDRUN.removeRun(index) == null) {
			return;
		}
		long best = NucleusMod.SPEEDRUN.bestTotalMs;
		com.nucleus.client.ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §7Run "
			+ SpeedrunStore.fmt(run.totalMs) + " removed. §7Best time: §e" + (best < 0 ? "none yet" : SpeedrunStore.fmt(best))));
		selected = -1;
		scroll = 0;
		removeButton = null;
		rebuildWidgets();
	}

	/** A short grey note on runs that don't count for records, or "" (see SpeedrunStore.RunRecord). */
	static String runNote(SpeedrunStore.RunRecord r) {
		if (r.incomplete) {
			return "incomplete";
		}
		if (SpeedrunStore.isTimeOnly(r) || r.startRule == 0) {
			return "old timer";
		}
		if (NucleusMod.CONFIG.firstCrystalTime && r.firstMs <= 0L && r.startRule == 1) {
			return "first not timed";
		}
		if (r.farmedMs > 0L) {
			return "with farming";
		}
		return r.startRule == 2 ? "by hand" : "";
	}

	/** What a run note means (detail view). */
	static String runNoteExplained(SpeedrunStore.RunRecord r) {
		return switch (runNote(r)) {
			case "incomplete" -> "Incomplete: no splits were seen or the time is impossible. Not a record.";
			case "old timer" -> "Old timer: it started at the warp spot, so it isn't a record now.";
			case "first not timed" -> "Without its first crystal's time, so not compared with newer runs.";
			case "with farming" -> "The time includes " + SpeedrunStore.fmt(r.farmedMs) + (r.farmedIsSetTime ? " for one tool set"
				+ (r.farmedAtJade ? ", added at the Jade Crystal." : " (your set time).")
				: " of tool farming before the first crystal.");
			case "by hand" -> "The timer was started by hand.";
			default -> "";
		};
	}

	private static Component handInLabel(SpeedrunStore.RunRecord r) {
		return Component.literal("Hand-in: " + (RunProfit.usedApparatus(r) ? "apparatus" : "robot parts"));
	}

	/** Writes the whole Run History as a CSV file and says where (click to open). */
	private void exportCsv() {
		Minecraft client = Minecraft.getInstance();
		try {
			java.nio.file.Path dir = client.gameDirectory.toPath().resolve("nut-exports");
			java.nio.file.Files.createDirectories(dir);
			String stamp = java.time.LocalDateTime.now().format(
				java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm", Locale.ROOT));
			java.nio.file.Path file = dir.resolve("run-history-" + stamp + ".csv");
			java.nio.file.Files.writeString(file,
				RunCsv.write(NucleusMod.SPEEDRUN.runHistory, java.time.ZoneId.systemDefault()),
				java.nio.charset.StandardCharsets.UTF_8);
			String path = file.toAbsolutePath().toString();
			com.nucleus.client.ModChat.chat(client, Component.literal("§b[NUT] §7Saved "
				+ String.format(Locale.ROOT, "%,d", runCount) + " runs to ").append(Component.literal("§e" + file.getFileName())
					.withStyle(st -> st.withUnderlined(true)
						.withClickEvent(new net.minecraft.network.chat.ClickEvent.OpenFile(path))
						.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal(path)))))
				.append(Component.literal(" §8(click to open)")));
		} catch (Exception ex) {
			com.nucleus.NucleusLog.ignored(ex);
			com.nucleus.client.ModChat.chat(client, Component.literal("§b[NUT] §cCould not save the CSV file: "
				+ ex.getMessage()));
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		double max = maxScroll();
		if (max > 0 && mouseY >= viewTop() && mouseY <= viewBottom()) {
			// Three rows a notch on the list (it can hold thousands of runs).
			double step = selected >= 0 ? 16 : ROW_H * 3;
			scroll = Math.min(max, Math.max(0, scroll - scrollY * step));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private double maxScroll() {
		double content = selected >= 0 ? detailHeight() : mode == Mode.SUMMARY ? summaryHeight() : view.size() * ROW_H;
		return Math.max(0, content - (viewBottom() - viewTop()));
	}

	/** Scroll bar track x (list only). */
	private int barX() {
		return panelX2() - 3 - BAR_W;
	}

	/** Thumb height and top for the current scroll. */
	private int[] thumb() {
		int track = viewBottom() - viewTop();
		double content = Math.max(1, view.size() * ROW_H);
		int h = (int) Math.max(14, Math.min(track, track * (track / content)));
		double max = maxScroll();
		int top = viewTop() + (int) (max <= 0 ? 0 : (track - h) * (scroll / max));
		return new int[] { h, top };
	}

	private void dragBarTo(double mouseY) {
		int track = viewBottom() - viewTop();
		int h = thumb()[0];
		double f = (mouseY - viewTop() - h / 2.0) / Math.max(1, track - h);
		scroll = Math.max(0, Math.min(1, f)) * maxScroll();
	}

	@Override
	public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
		if (draggingBar) {
			dragBarTo(event.y());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
		draggingBar = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (selected < 0 && maxScroll() > 0) {
			double page = viewBottom() - viewTop() - ROW_H;
			// InputConstants values differ between versions (26.3 uses SDL key codes).
			int k = event.key();
			if (k == com.mojang.blaze3d.platform.InputConstants.KEY_HOME) {
				scroll = 0;
			} else if (k == com.mojang.blaze3d.platform.InputConstants.KEY_END) {
				scroll = maxScroll();
			} else if (k == com.mojang.blaze3d.platform.InputConstants.KEY_PAGEUP) {
				scroll = Math.max(0, scroll - page);
			} else if (k == com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN) {
				scroll = Math.min(maxScroll(), scroll + page);
			} else {
				return super.keyPressed(event);
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
		if (event.button() == 0 && selected < 0 && maxScroll() > 0 && event.x() >= barX() - 2
			&& event.x() <= barX() + BAR_W + 2 && event.y() >= viewTop() && event.y() <= viewBottom()) {
			draggingBar = true;
			dragBarTo(event.y());
			return true;
		}
		if (event.button() == 0 && selected < 0 && event.y() >= viewTop() && event.y() <= viewBottom()
			&& event.x() >= panelX1() && event.x() <= panelX2()) {
			int idx = (int) ((event.y() - viewTop() + scroll) / ROW_H);
			if (idx >= 0 && idx < view.size()) {
				selected = idx;
				scroll = 0;
				rebuildWidgets();
				return true;
			}
		}
		return super.mouseClicked(event, doubled);
	}

	private double detailHeight() {
		if (selected < 0 || selected >= view.size()) {
			return 0;
		}
		SpeedrunStore.RunRecord r = view.get(selected);
		if (SpeedrunStore.isTimeOnly(r)) {
			return 0;
		}
		return 16 + (r.ids.size() + (r.startCrystal != null ? 1 : 0) + (r.farmedMs > 0L ? 1 : 0)
			+ (NucleusMod.CONFIG.runTimesWithTools && r.toolSetMs > 0 ? 1 : 0)) * 11 + 18 + (r.loot.isEmpty() ? 12 : r.loot.size() * 11) + 50;
	}

	// ------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		MenuBackdrop.backdrop(gfx, this.width, this.height, this.minecraft != null && this.minecraft.level != null);
		int accent = selected >= 0 ? 0xFFD34A : mode.accent;
		UiKit.panel(gfx, panelX1(), 30, panelX2(), this.height - 32, accent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(gfx, mouseX, mouseY, partialTick);
		int cx = this.width / 2;
		MenuTitle.shimmer(gfx, this.font, "RUN HISTORY", cx, 10f, 1.6f);
		if (selected >= 0 && selected < view.size()) {
			drawDetail(gfx, view.get(selected), cx);
			return;
		}
		selected = -1;
		drawStats(gfx, cx);
		if (mode == Mode.SUMMARY) {
			drawSummary(gfx, cx, mouseX, mouseY);
			return;
		}
		if (view.isEmpty()) {
			gfx.centeredText(this.font, mode == Mode.PROFIT ? "No runs with bundle loot yet." : "No runs yet.",
				cx, viewTop() + 12, 0xFFAAAAAA);
			gfx.centeredText(this.font, "Finished runs land here.", cx, viewTop() + 24, 0xFF666677);
			return;
		}
		int x1 = panelX1() + 8;
		boolean bar = maxScroll() > 0;
		int x2 = panelX2() - 8 - (bar ? BAR_W + 2 : 0);
		int y = (int) (viewTop() - scroll);
		gfx.enableScissor(panelX1(), viewTop(), panelX2(), viewBottom());
		try {
			// Only the rows in view are drawn, so thousands of runs cost nothing.
			int first = Math.max(0, (int) (scroll / ROW_H) - 1);
			int last = Math.min(view.size() - 1, first + (viewBottom() - viewTop()) / ROW_H + 2);
			for (int i = first; i <= last; i++) {
				int ry = y + i * ROW_H;
				boolean hover = mouseX >= x1 && mouseX <= x2 && mouseY >= ry && mouseY < ry + ROW_H - 3
					&& mouseY >= viewTop() && mouseY <= viewBottom();
				drawRow(gfx, view.get(i), i, x1, ry, x2, hover);
			}
		} finally {
			gfx.disableScissor();
		}
		if (bar) {
			int[] t = thumb();
			int bx = barX();
			gfx.fill(bx, viewTop(), bx + BAR_W, viewBottom(), 0x60000000);
			boolean hot = draggingBar || (mouseX >= bx - 2 && mouseX <= bx + BAR_W + 2 && mouseY >= viewTop()
				&& mouseY <= viewBottom());
			gfx.fill(bx, t[1], bx + BAR_W, t[1] + t[0], 0xFF000000 | (hot ? 0xFFFFFF : mode.accent));
		}
	}

	/** The RNG meter tile's purple. */
	private static final int RNG_PURPLE = 0xD58CFF;

	/** Stat tiles: average profit per run, coins per hour, best, total, average time, RNG meter. */
	private void drawStats(GuiGraphicsExtractor gfx, int cx) {
		long[] st = stats;
		int n = (int) st[3];
		long tool = RunProfit.toolMsPerRun();
		Long perHour = n == 0 ? null : coinsPerHour(st[0], avgMs, tool);
		String[][] tiles = {
			{ "PROFIT / RUN", n == 0 ? "--" : coins(st[0], true) },
			{ "COINS / HOUR", perHour == null ? "--" : coins(perHour, true) },
			{ "BEST RUN", n == 0 ? "--" : coins(st[1], true) },
			{ "TOTAL", n == 0 ? "--" : coins(st[2], true) },
			{ "AVG TIME", SpeedrunStore.fmt(avgMs) },
			null,
		};
		int rngTile = tiles.length - 1;
		int timeTile = rngTile - 1;
		String[] rng = RngMeter.tile(RngMeter.status());
		tiles[rngTile] = new String[] { "RNG METER", rng[0] };
		int x1 = panelX1() + 8;
		int x2 = panelX2() - 8;
		int gap = 4;
		int tw = (x2 - x1 - gap * (tiles.length - 1)) / tiles.length;
		for (int i = 0; i < tiles.length; i++) {
			int tx = x1 + i * (tw + gap);
			int accent = i == rngTile ? RNG_PURPLE : i == timeTile ? 0x5AA9FF : 0xFFD34A;
			gfx.fillGradient(tx, 38, tx + tw, 74, 0xC0202034, 0xC0101020);
			gfx.fill(tx, 38, tx + tw, 39, 0xFF000000 | accent);
			float ls = com.nucleus.client.ui.PixelScale.fit(this.font, tiles[i][0], 1f, tw - 4);
			var lp = gfx.pose();
			lp.pushMatrix();
			try {
				lp.translate(com.nucleus.client.ui.PixelScale.snap(tx + tw / 2f), com.nucleus.client.ui.PixelScale.snap(43f));
				lp.scale(ls, ls);
				gfx.centeredText(this.font, "§7" + tiles[i][0], 0, 0, 0xFFFFFFFF);
			} finally {
				lp.popMatrix();
			}
			int vc = 0xFF000000 | (i == rngTile ? (tiles[i][1].equals("--") ? 0x888888 : RNG_PURPLE)
				: tiles[i][1].startsWith("-") ? RED : i == timeTile ? 0xFFFFFF : GREEN);
			var pose = gfx.pose();
			pose.pushMatrix();
			try {
				float s = com.nucleus.client.ui.PixelScale.fit(this.font, tiles[i][1], 1.4f, tw - 6);
				pose.translate(com.nucleus.client.ui.PixelScale.snap(tx + tw / 2f), com.nucleus.client.ui.PixelScale.snap(56f));
				pose.scale(s, s);
				gfx.centeredText(this.font, tiles[i][1], 0, 0, vc);
			} finally {
				pose.popMatrix();
			}
			// Coins per hour counts one tool set's farming per run: say so.
			String note = null;
			String shortNote = null;
			if (i == 1 && perHour != null && tool > 0) {
				note = "§7incl. " + RunProfit.minSec(tool) + " tools/run";
				shortNote = "§7+" + RunProfit.minSec(tool) + " tools";
			} else if (i == rngTile) {
				note = "§7" + rng[1];
				shortNote = "§7" + rng[2];
			}
			if (note != null) {
				// Whole screen pixels only, or the pixel font's letters run
				// into each other; a shorter text when the full one won't fit.
				float ns = com.nucleus.client.ui.PixelScale.fit(this.font, note, 0.6f, Integer.MAX_VALUE);
				if (this.font.width(note) * ns > tw - 4) {
					note = shortNote;
					ns = com.nucleus.client.ui.PixelScale.fit(this.font, note, 0.6f, tw - 4);
				}
				pose.pushMatrix();
				try {
					pose.translate(com.nucleus.client.ui.PixelScale.snap(tx + tw / 2f), com.nucleus.client.ui.PixelScale.snap(68.5f));
					pose.scale(ns, ns);
					gfx.centeredText(this.font, note, 0, 0, 0xFFFFFFFF);
				} finally {
					pose.popMatrix();
				}
			}
		}
		String count = String.format(Locale.ROOT, "%,d", runCount) + " run" + (runCount == 1 ? "" : "s");
		String line;
		if (totals.runs() == 0) {
			line = "§8" + count + " recorded";
		} else {
			// Loot minus costs is the profit: spelled out so the TOTAL tile adds up.
			line = "§8" + count + (totals.runs() < runCount ? " (" + String.format(Locale.ROOT, "%,d", totals.runs())
				+ " with loot)" : "") + " §8• §7loot §a" + coins(totals.loot(), false) + " §8- §7costs §c"
				+ coins(totals.costs(), false) + " §8= " + (totals.profit() < 0 ? "§c" : "§a")
				+ coins(totals.profit(), true) + " §7profit";
		}
		float ls = com.nucleus.client.ui.PixelScale.fit(this.font, line, 1f, panelX2() - panelX1() - 12);
		var lp = gfx.pose();
		lp.pushMatrix();
		try {
			lp.translate(com.nucleus.client.ui.PixelScale.snap(cx), 78f);
			lp.scale(ls, ls);
			gfx.centeredText(this.font, line, 0, 0, 0xFFFFFFFF);
		} finally {
			lp.popMatrix();
		}
	}

	private void drawRow(GuiGraphicsExtractor gfx, SpeedrunStore.RunRecord r, int i, int x1, int y, int x2,
		boolean hover) {
		int y2 = y + ROW_H - 3;
		Long p = profit(r);
		int accent = p == null ? 0x8888AA : p >= 0 ? GREEN : RED;
		gfx.fillGradient(x1, y, x2, y2, hover ? 0xE0303048 : 0xC0202030, hover ? 0xE01A1A2A : 0xC0121220);
		gfx.fill(x1, y, x1 + 2, y2, 0xFF000000 | accent);
		if (hover) {
			gfx.fill(x1, y, x2, y + 1, 0x80000000 | accent);
		}
		int ty = y + (ROW_H - 3 - 8) / 2;
		// Recent: the run's number (#1 = first ever); sorted lists: the rank.
		int num = mode == Mode.RECENT && i < viewNumbers.size() ? viewNumbers.get(i) : i + 1;
		String tag = "#" + num;
		gfx.text(this.font, tag, x1 + 6, ty, 0xFF8888AA, false);
		int tx = Math.max(x1 + 34, x1 + 10 + this.font.width(tag));
		gfx.text(this.font, SpeedrunStore.fmt(r.shownMs(NucleusMod.CONFIG.runTimesWithTools)), tx, ty, 0xFFFFFFFF, true);
		String when = r.finishedAt > 0 ? ago(r.finishedAt) : "older run";
		gfx.text(this.font, "§8" + when, tx + 52, ty, 0xFFFFFFFF, false);
		String note = runNote(r);
		if (!note.isEmpty()) {
			int nx = tx + 52 + this.font.width(when) + 6;
			int nc = r.incomplete ? 0xFFE0A040 : 0xFF7A7A9A;
			gfx.fill(nx - 2, ty - 1, nx + this.font.width(note) + 2, ty + 9, 0x60000000);
			gfx.text(this.font, note, nx, ty, nc, false);
		}
		boolean old = SpeedrunStore.isTimeOnly(r);
		String right = p == null ? (old ? "§8time only" : "§8no loot seen") : coins(p, true);
		int rw = this.font.width(right);
		gfx.text(this.font, right, x2 - 6 - rw, ty, 0xFF000000 | accent, true);
		if (p != null) {
			String loot = "§8" + r.loot.size() + " loot";
			gfx.text(this.font, loot, x2 - 12 - rw - this.font.width(loot), ty, 0xFFFFFFFF, false);
		}
	}

	static Component toolTimesLabel() {
		return Component.literal(SettingNames.TIMES_WITH_TOOLS + (NucleusMod.CONFIG.runTimesWithTools ? " \u2714" : ""));
	}

	static String ago(long at) {
		long s = Math.max(0, (System.currentTimeMillis() - at) / 1000);
		if (s < 60) {
			return s + "s ago";
		}
		if (s < 3600) {
			return (s / 60) + "m ago";
		}
		if (s < 86400) {
			return (s / 3600) + "h ago";
		}
		return (s / 86400) + "d ago";
	}

	private void drawDetail(GuiGraphicsExtractor gfx, SpeedrunStore.RunRecord r, int cx) {
		Long p = profit(r);
		long value = lootValue(r);
		long cost = RunProfit.cost(r);
		boolean timeOnly = SpeedrunStore.isTimeOnly(r);
		boolean withTools = NucleusMod.CONFIG.runTimesWithTools && r.toolSetMs > 0;
		gfx.centeredText(this.font, "§f" + SpeedrunStore.fmt(r.shownMs(withTools))
			+ (withTools ? " §8(run " + SpeedrunStore.fmt(r.totalMs) + " + tools " + SpeedrunStore.fmt(r.toolSetMs) + ")" : "")
			+ " §8• §7"
			+ (timeOnly ? "older run" : r.ids.size() + " splits")
			+ (r.finishedAt > 0 ? " §8• §7" + ago(r.finishedAt) : ""), cx, 38, 0xFFFFFFFF);
		// Profit banner
		String big = p == null ? (timeOnly ? "TIME ONLY" : "NO LOOT SEEN") : coins(p, true) + " PROFIT";
		int bc = p == null ? 0xFF8888AA : p >= 0 ? 0xFF000000 | GREEN : 0xFF000000 | RED;
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(cx, 54f);
			pose.scale(1.6f, 1.6f);
			gfx.centeredText(this.font, big, 0, 0, bc);
		} finally {
			pose.popMatrix();
		}
		if (p != null) {
			gfx.centeredText(this.font, "§7loot §a" + coins(value, false) + " §8- §7costs §c" + coins(cost, false)
				+ " §8(" + RunProfit.costParts(RunProfit.usedApparatus(r), RunProfit.countsEgg(r), false)
				+ ")", cx, 74, 0xFFFFFFFF);
		}
		String explained = runNoteExplained(r);
		if (!explained.isEmpty()) {
			gfx.centeredText(this.font, UiKit.ellipsize(this.font, explained, panelX2() - panelX1() - 16),
				cx, p != null ? 86 : 74, r.incomplete ? 0xFFE0A040 : 0xFF7A7A9A);
		}
		int x1 = panelX1() + 12;
		int x2 = panelX2() - 12;
		int y = (int) (viewTop() - scroll);
		if (timeOnly) {
			gfx.centeredText(this.font, "§7This run is from before the mod kept full run details,",
				cx, viewTop() + 12, 0xFFFFFFFF);
			gfx.centeredText(this.font, "§7so only its time was saved (no date, splits or loot).",
				cx, viewTop() + 24, 0xFFFFFFFF);
			return;
		}
		gfx.enableScissor(panelX1(), viewTop(), panelX2(), viewBottom());
		try {
			UiKit.header(gfx, this.font, "SPLITS", cx, y, (x2 - x1) / 2, 0x5AA9FF);
			y += 14;
			if (NucleusMod.CONFIG.runTimesWithTools && r.toolSetMs > 0) {
				// Before the timer: farming the tools in the Mines.
				gfx.fill(x1, y + 2, x1 + 3, y + 7, 0xFF8888AA);
				gfx.text(this.font, r.toolsInRun > 0 ? "Tool farming (before the run)" : "Tool farming (one set)", x1 + 8, y, 0xFFB8B8C8, false);
				String t = "§8+" + SpeedrunStore.fmt(r.toolSetMs);
				gfx.text(this.font, t, x2 - this.font.width(t), y, 0xFFFFFF55, false);
				y += 11;
			}
			// On the timer from the start, or listed at the Jade split it was added to.
			boolean farmingAtSplit = r.farmedAtJade && r.ids.contains("jade");
			if (r.farmedMs > 0L && !farmingAtSplit) {
				farmingRow(gfx, r, x1, x2, y);
				y += 11;
			}
			if (r.startCrystal != null) {
				// The pickup that started the timer: 0:00, or after the farming put on it.
				gfx.fill(x1, y + 2, x1 + 3, y + 7, 0xFF000000 | SpeedrunStore.colorOf(r.startCrystal));
				gfx.text(this.font, NucleusMod.SPEEDRUN.displayName(r.startCrystal), x1 + 8, y, 0xFFE8E8F0, false);
				String t = SpeedrunStore.fmt(r.firstMs + (r.farmedAtJade ? 0L : r.farmedMs))
					+ (r.firstMs > 0L ? " §8(+" + SpeedrunStore.fmt(r.firstMs) + " added)" : " §8(start)");
				gfx.text(this.font, t, x2 - this.font.width(t), y, 0xFFFFFF55, false);
				y += 11;
			}
			for (int i = 0; i < r.ids.size(); i++) {
				String id = r.ids.get(i);
				long cum = i < r.splits.size() ? r.splits.get(i) : -1;
				long seg = i < r.segments.size() ? r.segments.get(i) : -1;
				if (farmingAtSplit && id.equals("jade")) {
					farmingRow(gfx, r, x1, x2, y);
					y += 11;
				}
				gfx.fill(x1, y + 2, x1 + 3, y + 7, 0xFF000000 | SpeedrunStore.colorOf(id));
				gfx.text(this.font, NucleusMod.SPEEDRUN.displayName(id), x1 + 8, y, 0xFFE8E8F0, false);
				String t = SpeedrunStore.fmt(cum) + " §8(+" + SpeedrunStore.fmt(seg) + ")";
				gfx.text(this.font, t, x2 - this.font.width(t), y, 0xFFFFFF55, false);
				y += 11;
			}
			y += 6;
			UiKit.header(gfx, this.font, "BUNDLE LOOT", cx, y, (x2 - x1) / 2, 0xFFD34A);
			y += 14;
			if (r.loot.isEmpty()) {
				gfx.centeredText(this.font, "§8No bundle seen for this run.", cx, y, 0xFFFFFFFF);
			}
			for (String loot : r.loot) {
				long v = DropPrices.lineValue(loot);
				gfx.text(this.font, "§7• §f" + UiKit.ellipsize(this.font, loot, x2 - x1 - 80), x1, y, 0xFFFFFFFF,
					false);
				String vs = v > 0 ? "§6" + coins(v, false) : "§8—";
				gfx.text(this.font, vs, x2 - this.font.width(vs), y, 0xFFFFFFFF, false);
				y += 11;
			}
		} finally {
			gfx.disableScissor();
		}
	}

	/** The tool farming time that is part of this run's time. */
	private void farmingRow(GuiGraphicsExtractor gfx, SpeedrunStore.RunRecord r, int x1, int x2, int y) {
		gfx.fill(x1, y + 2, x1 + 3, y + 7, 0xFF8888AA);
		gfx.text(this.font, r.farmedAtJade ? "Tool farming (added at Jade)" : "Tool farming (in the run time)",
			x1 + 8, y, 0xFFB8B8C8, false);
		String t = (r.farmedAtJade ? "§8+" : "") + SpeedrunStore.fmt(r.farmedMs);
		gfx.text(this.font, t, x2 - this.font.width(t), y, 0xFFFFFF55, false);
	}

	// ------------------------------------------------------------ summary page

	/** Chart height: as tall as fits with the weeks table below it, between 36 and 80. */
	private int chartH() {
		int rest = 14 + 18 + 16 + 14 + weeks.size() * 12 + 16;
		return Math.max(36, Math.min(80, viewBottom() - viewTop() - rest));
	}

	private double summaryHeight() {
		return 14 + chartH() + 18 + 16 + 14 + weeks.size() * 12 + 16;
	}

	/** Profit per day for the last 14 days as bars, then the last 4 weeks, then where prices come from. */
	private void drawSummary(GuiGraphicsExtractor gfx, int cx, int mouseX, int mouseY) {
		int x1 = panelX1() + 12;
		int x2 = panelX2() - 12;
		int y = (int) (viewTop() - scroll);
		String tip = null;
		gfx.enableScissor(panelX1(), viewTop(), panelX2(), viewBottom());
		try {
			UiKit.header(gfx, this.font, "PROFIT PER DAY", cx, y, (x2 - x1) / 2, 0xC890FF);
			y += 14;
			long max = 1;
			for (RunSummary.Period d : days) {
				max = Math.max(max, Math.abs(d.profit()));
			}
			boolean anyLoss = days.stream().anyMatch(d -> d.profit() < 0);
			int top = y;
			final int CHART_H = chartH();
			int zero = anyLoss ? top + CHART_H * 2 / 3 : top + CHART_H;
			int up = zero - top;
			int down = top + CHART_H - zero;
			gfx.fill(x1, zero, x2, zero + 1, 0x40FFFFFF);
			int slot = (x2 - x1) / days.size();
			int bw = Math.max(3, slot - 6);
			java.time.format.DateTimeFormatter dayFmt = java.time.format.DateTimeFormatter.ofPattern("d", Locale.ROOT);
			java.time.LocalDate today = java.time.LocalDate.now();
			for (int i = 0; i < days.size(); i++) {
				RunSummary.Period d = days.get(i);
				int bx = x1 + i * slot + (slot - bw) / 2;
				if (d.priced() > 0 && d.profit() != 0) {
					int h = (int) Math.max(1, Math.round(Math.abs(d.profit()) / (double) max
						* (d.profit() > 0 ? up : Math.max(1, down))));
					int col = d.profit() > 0 ? GREEN : RED;
					if (d.profit() > 0) {
						gfx.fillGradient(bx, zero - h, bx + bw, zero, 0xFF000000 | UiKit.lighten(col, 0.15f), 0xFF000000 | UiKit.darken(col, 0.3f));
					} else {
						gfx.fillGradient(bx, zero + 1, bx + bw, zero + 1 + h, 0xFF000000 | UiKit.darken(col, 0.3f), 0xFF000000 | col);
					}
				} else if (d.runs() > 0) {
					gfx.fill(bx, zero - 1, bx + bw, zero, 0xFF8888AA);
				}
				boolean isToday = d.start().equals(today);
				String lbl = isToday ? "today" : dayFmt.format(d.start());
				int lw = this.font.width(lbl);
				var pose = gfx.pose();
				pose.pushMatrix();
				try {
					float sc = isToday ? 0.6f : 0.75f;
					pose.translate(bx + bw / 2f, top + CHART_H + 4);
					pose.scale(sc, sc);
					gfx.text(this.font, lbl, -lw / 2, 0, isToday ? 0xFFFFFFFF : 0xFF8888AA, false);
				} finally {
					pose.popMatrix();
				}
				if (mouseX >= x1 + i * slot && mouseX < x1 + (i + 1) * slot && mouseY >= top && mouseY <= top + CHART_H + 12
					&& mouseY >= viewTop() && mouseY <= viewBottom()) {
					gfx.fill(x1 + i * slot, top, x1 + (i + 1) * slot, top + CHART_H, 0x18FFFFFF);
					tip = d.start().format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH))
						+ "\n" + d.runs() + " run" + (d.runs() == 1 ? "" : "s")
						+ (d.priced() > 0 ? "\nProfit " + coins(d.profit(), true) : "")
						+ (d.avgMs() > 0 ? "\nAverage " + SpeedrunStore.fmt(d.avgMs()) : "");
				}
			}
			y = top + CHART_H + 18;
			long best = days.stream().mapToLong(RunSummary.Period::profit).max().orElse(0);
			gfx.centeredText(this.font, "§8last 14 days • tallest bar " + coins(best, true) + " • hover a day", cx, y,
				0xFFFFFFFF);
			y += 16;
			UiKit.header(gfx, this.font, "WEEKS (MONDAY TO SUNDAY)", cx, y, (x2 - x1) / 2, 0x5AA9FF);
			y += 14;
			java.time.format.DateTimeFormatter wk = java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
			for (int i = weeks.size() - 1; i >= 0; i--) {
				RunSummary.Period w = weeks.get(i);
				String name = i == weeks.size() - 1 ? "This week" : i == weeks.size() - 2 ? "Last week"
					: "Week of " + wk.format(w.start());
				gfx.text(this.font, name, x1, y, 0xFFE8E8F0, false);
				String runs = w.runs() + " run" + (w.runs() == 1 ? "" : "s");
				gfx.text(this.font, "§7" + runs, x1 + 110, y, 0xFFFFFFFF, false);
				String avg = w.avgMs() > 0 ? "avg " + SpeedrunStore.fmt(w.avgMs()) : "";
				gfx.text(this.font, "§8" + avg, x1 + 170, y, 0xFFFFFFFF, false);
				String pr = w.priced() > 0 ? coins(w.profit(), true) : "--";
				int pc = w.priced() == 0 ? 0xFF8888AA : w.profit() < 0 ? 0xFF000000 | RED : 0xFF000000 | GREEN;
				gfx.text(this.font, pr, x2 - this.font.width(pr), y, pc, true);
				y += 12;
			}
			y += 6;
			gfx.centeredText(this.font, "§8" + DropPrices.statusLine(), cx, y, 0xFFFFFFFF);
		} finally {
			gfx.disableScissor();
		}
		if (tip != null) {
			java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
			for (String l : tip.split("\n")) {
				lines.add(Component.literal(l).getVisualOrderText());
			}
			gfx.setTooltipForNextFrame(this.font, lines, mouseX, mouseY);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
