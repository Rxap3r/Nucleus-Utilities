package com.nucleus.client.runs;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTitle;
import com.nucleus.client.ui.UiKit;

import static com.nucleus.client.runs.RunProfit.coins;

/**
 * Every drop page ({@code /nut session}): each item the bundles dropped,
 * added up for this session (same runs as the profit HUD) or all time:
 * how many, in what share of runs, coins each and in total. Click an item
 * to set your own price for it. The luck view compares the drops with the
 * bundle's official odds over the same runs ({@link BundleOdds}).
 */
public class DropsScreen extends Screen {
	static final int ROW_H = 12;
	static final int BAR_W = 5;

	private final Screen parent;
	static boolean allTime = false;
	/** Luck view: got vs expected from the official odds, instead of coins. */
	static boolean luckView = false;
	/** Rolls-per-bundle choices for the luck view, in hundredths (0 = Auto). */
	static final int[] ROLL_CHOICES = { 0, 1700, 1800, 1900, 2000, 2065 };
	private DropTotals.Result result = new DropTotals.Result(0, List.of(), 0);
	private List<BundleOdds.Row> luckRows = List.of();
	private double rolls = BundleOdds.DEFAULT_ROLLS;
	private double measuredRolls = -1;
	private double expectedValue = 0;
	private int selected = -1;
	private String selectedId = null;
	private double scroll = 0;
	private UiKit.NEditBox priceBox;

	public DropsScreen(Screen parent) {
		super(Component.literal("Drops"));
		this.parent = parent;
	}

	public static void open(Screen parent) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new DropsScreen(parent)));
	}

	private int panelX1() {
		return Math.max(6, this.width / 2 - 200);
	}

	private int panelX2() {
		return Math.min(this.width - 6, this.width / 2 + 200);
	}

	private int viewTop() {
		return 86;
	}

	private int viewBottom() {
		return this.height - 48;
	}

	@Override
	protected void init() {
		List<SpeedrunStore.RunRecord> all = NucleusMod.SPEEDRUN.runHistory;
		result = DropTotals.of(allTime ? all : DropTotals.since(all, ProfitHud.sessionStart()));
		// Rolls are measured over every bundle, not just this session: more data.
		measuredRolls = BundleOdds.measuredRolls(all);
		rolls = BundleOdds.rollsToUse(NucleusMod.CONFIG.bundleRolls, measuredRolls);
		luckRows = BundleOdds.rows(result, rolls);
		expectedValue = result.runs() * BundleOdds.expectedBundleValue(rolls, DropPrices::unitPrice);
		selected = -1;
		for (int i = 0; i < result.rows().size(); i++) {
			if (result.rows().get(i).id().equals(selectedId)) {
				selected = i;
			}
		}
		if (selected < 0) {
			selectedId = null;
		}
		scroll = Math.min(scroll, maxScroll());
		int cx = this.width / 2;
		int bw = 100;
		UiKit.NButton session = UiKit.NButton.create(Component.literal("This session"), btn -> {
			allTime = false;
			scroll = 0;
			rebuildWidgets();
		}).pos(cx - bw - bw / 2 - 4, 36).size(bw, 20).accent(0x62E06A).icon(new ItemStack(Items.CLOCK)).build();
		session.selected(!allTime);
		session.setTooltip(Tooltip.create(Component.literal(
			"Runs since the game started (or since\n/nut profit reset): the same runs as\nthe profit HUD.")));
		addRenderableWidget(session);
		UiKit.NButton ever = UiKit.NButton.create(Component.literal("All time"), btn -> {
			allTime = true;
			scroll = 0;
			rebuildWidgets();
		}).pos(cx - bw / 2, 36).size(bw, 20).accent(0xFFD34A).icon(new ItemStack(Items.CHEST)).build();
		ever.selected(allTime);
		ever.setTooltip(Tooltip.create(Component.literal("Every run in Run History.")));
		addRenderableWidget(ever);
		UiKit.NButton luck = UiKit.NButton.create(Component.literal("Luck"), btn -> {
			luckView = !luckView;
			selectedId = null;
			scroll = 0;
			rebuildWidgets();
		}).pos(cx + bw / 2 + 4, 36).size(bw, 20).accent(0xC77DFF).icon(new ItemStack(Items.RABBIT_FOOT)).build();
		luck.selected(luckView);
		luck.setTooltip(Tooltip.create(Component.literal(
			"Your drops against the bundle's official\nodds over the same runs: how many you\ngot, how many were expected, and how\nlucky that is. Click again for coins.")));
		addRenderableWidget(luck);

		if (luckView) {
			priceBox = null;
			UiKit.NButton rollsBtn = UiKit.NButton.create(rollsLabel(), btn -> {
				int cur = 0;
				for (int i = 0; i < ROLL_CHOICES.length; i++) {
					if (ROLL_CHOICES[i] == NucleusMod.CONFIG.bundleRolls) {
						cur = i;
					}
				}
				NucleusMod.CONFIG.bundleRolls = ROLL_CHOICES[(cur + 1) % ROLL_CHOICES.length];
				NucleusMod.CONFIG.save();
				rebuildWidgets();
			}).pos(panelX1() + 8, this.height - 28).size(190, 20).accent(0xC77DFF).build();
			rollsBtn.setTooltip(Tooltip.create(Component.literal(
				"Random rolls per bundle: 17 on average\nwithout perks. Miner's Blessing, High\nRoller and the Mole add about 1 each;\n20.65 is the most (box attributes).\nAuto works it out from your own bundles\n(after " + BundleOdds.MIN_BUNDLES_TO_MEASURE + " runs; "
				+ (int) BundleOdds.DEFAULT_ROLLS + " until then).")));
			addRenderableWidget(rollsBtn);
		} else if (selected >= 0) {
			DropTotals.Row row = result.rows().get(selected);
			int x = panelX1() + 8;
			priceBox = new UiKit.NEditBox(this.font, x, this.height - 27, 90, 18, Component.literal("Your price"));
			priceBox.setMaxLength(16);
			Long own = DropPrices.customPrice(row.id());
			priceBox.setValue(own != null ? String.valueOf(own) : "");
			priceBox.setHint(Component.literal(coins(DropPrices.marketPrice(row.id()) > 0
				? DropPrices.marketPrice(row.id()) : row.unit(), false)));
			priceBox.setTooltip(Tooltip.create(Component.literal(
				"Coins for one " + row.name() + ".\nType 2500000, 2.5m or 750k.")));
			addRenderableWidget(priceBox);
			setInitialFocus(priceBox);
			UiKit.NButton set = UiKit.NButton.create(Component.literal("Set"), btn -> applyPrice())
				.pos(x + 94, this.height - 28).size(40, 20).accent(0x62E06A).build();
			set.setTooltip(Tooltip.create(Component.literal(
				"Use your price for this item everywhere:\nprofit HUD, Run History (old runs too)\nand the wheel's coin counter.")));
			addRenderableWidget(set);
			UiKit.NButton market = UiKit.NButton.create(Component.literal("Market price"), btn -> {
				DropPrices.setCustomPrice(row.id(), null);
				rebuildWidgets();
			}).pos(x + 138, this.height - 28).size(80, 20).accent(0xB8B8C8).build();
			market.active = own != null;
			market.setTooltip(Tooltip.create(Component.literal("Forget your price and use the\nbazaar / auction price again.")));
			addRenderableWidget(market);
		} else {
			priceBox = null;
		}
		addRenderableWidget(UiKit.NButton.create(Component.literal("Back"), btn -> {
			Minecraft.getInstance().gui.setScreen(parent);
		}).pos(panelX2() - 108, this.height - 28).size(100, 20).accent(0xB8B8C8).build());
	}

	private void applyPrice() {
		if (selected < 0 || priceBox == null) {
			return;
		}
		Long v = RunProfit.parseCoins(priceBox.getValue());
		if (v == null) {
			priceBox.setTextColor(0xFFFF5A5A);
			return;
		}
		DropPrices.setCustomPrice(result.rows().get(selected).id(), v);
		rebuildWidgets();
	}

	private Component rollsLabel() {
		int set = NucleusMod.CONFIG.bundleRolls;
		String v = set > 0 ? rollText(set / 100.0)
			: "Auto (" + (measuredRolls > 0 ? rollText(measuredRolls) : "not enough runs, " + rollText(rolls)) + ")";
		return Component.literal("Rolls per bundle: " + v);
	}

	private static String rollText(double r) {
		return Math.abs(r - Math.round(r)) < 0.005 ? String.valueOf(Math.round(r))
			: String.format(Locale.ROOT, "%.2f", r).replaceAll("0$", "");
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		int k = event.key();
		if (priceBox != null && priceBox.isFocused() && (k == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN
			|| k == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER)) {
			applyPrice();
			return true;
		}
		if (priceBox != null) {
			priceBox.setTextColor(0xFFE0E0E0);
		}
		return super.keyPressed(event);
	}

	private int rowCount() {
		return luckView ? luckRows.size() : result.rows().size();
	}

	private double maxScroll() {
		return Math.max(0, rowCount() * ROW_H - (viewBottom() - viewTop()));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (maxScroll() > 0 && mouseY >= viewTop() && mouseY <= viewBottom()) {
			scroll = Math.min(maxScroll(), Math.max(0, scroll - scrollY * ROW_H * 3));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
		if (super.mouseClicked(event, doubled)) {
			return true;
		}
		if (!luckView && event.button() == 0 && event.y() >= viewTop() && event.y() <= viewBottom()
			&& event.x() >= panelX1() && event.x() <= panelX2()) {
			int idx = (int) ((event.y() - viewTop() + scroll) / ROW_H);
			if (idx >= 0 && idx < result.rows().size()) {
				String id = result.rows().get(idx).id();
				selectedId = id.equals(selectedId) ? null : id;
				rebuildWidgets();
				return true;
			}
		}
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		MenuBackdrop.backdrop(gfx, this.width, this.height, this.minecraft != null && this.minecraft.level != null);
		UiKit.panel(gfx, panelX1(), 30, panelX2(), this.height - 32, luckView ? 0xC77DFF : allTime ? 0xFFD34A : 0x62E06A);
	}

	/** Column right edges (rate, each, total) and the left of the count column. */
	private int[] cols() {
		int x2 = panelX2() - 12 - BAR_W;
		return new int[] { x2 - 150, x2 - 104, x2 - 52, x2 };
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(gfx, mouseX, mouseY, partialTick);
		int cx = this.width / 2;
		MenuTitle.shimmer(gfx, this.font, luckView ? "LUCK" : "DROPS", cx, 10f, 1.6f);
		if (luckView) {
			renderLuck(gfx, mouseX, mouseY);
			return;
		}
		int runs = result.runs();
		String info = runs == 0
			? (allTime ? "No runs with bundle loot yet." : "No runs with bundle loot this session yet.")
			: String.format(Locale.ROOT, "%,d", runs) + " run" + (runs == 1 ? "" : "s") + " §8• §7drops worth §a"
				+ coins(result.totalValue(), false) + (allTime ? "" : " §8• §7since " + since());
		gfx.centeredText(this.font, "§7" + info, cx, 61, 0xFFFFFFFF);
		int x1 = panelX1() + 12;
		int[] c = cols();
		int hy = 74;
		gfx.text(this.font, "§8ITEM", x1, hy, 0xFFFFFFFF, false);
		rightText(gfx, "§8AMOUNT", c[0], hy);
		rightText(gfx, "§8RATE", c[1], hy);
		rightText(gfx, "§8EACH", c[2], hy);
		rightText(gfx, "§8TOTAL", c[3], hy);
		gfx.fill(x1, hy + 10, c[3], hy + 11, 0x30FFFFFF);
		String headTip = null;
		if (mouseY >= hy - 2 && mouseY <= hy + 9) {
			if (mouseX >= c[0] - 40 && mouseX <= c[0]) {
				headTip = "How many dropped in total.";
			} else if (mouseX >= c[1] - 30 && mouseX <= c[1]) {
				headTip = "Drop rate: the share of runs\nit dropped in at least once.";
			} else if (mouseX >= c[2] - 30 && mouseX <= c[2]) {
				headTip = "Coins for one. Yellow: your own price.";
			} else if (mouseX >= c[3] - 30 && mouseX <= c[3]) {
				headTip = "Amount times price.";
			}
		}
		gfx.enableScissor(panelX1(), viewTop(), panelX2(), viewBottom());
		try {
			List<DropTotals.Row> rows = result.rows();
			int first = Math.max(0, (int) (scroll / ROW_H) - 1);
			int last = Math.min(rows.size() - 1, first + (viewBottom() - viewTop()) / ROW_H + 2);
			for (int i = first; i <= last; i++) {
				DropTotals.Row r = rows.get(i);
				int y = (int) (viewTop() + i * ROW_H - scroll);
				boolean hover = mouseX >= panelX1() + 8 && mouseX <= panelX2() - 8 && mouseY >= y && mouseY < y + ROW_H
					&& mouseY >= viewTop() && mouseY <= viewBottom();
				if (i == selected) {
					gfx.fill(panelX1() + 8, y - 1, panelX2() - 8, y + ROW_H - 1, 0x40FFD34A);
				} else if (hover) {
					gfx.fill(panelX1() + 8, y - 1, panelX2() - 8, y + ROW_H - 1, 0x20FFFFFF);
				}
				boolean own = DropPrices.customPrice(r.id()) != null;
				gfx.text(this.font, UiKit.ellipsize(this.font, r.name(), c[0] - x1 - 44), x1, y + 1, 0xFFE8E8F0, false);
				rightText(gfx, "§f" + String.format(Locale.ROOT, "%,d", r.count()), c[0], y + 1);
				rightText(gfx, "§7" + Math.round(r.rate(runs) * 100) + "%", c[1], y + 1);
				rightText(gfx, (own ? "§e" : "§7") + (r.unit() > 0 ? coins(r.unit(), false) : "—"), c[2], y + 1);
				rightText(gfx, r.total() > 0 ? "§6" + coins(r.total(), false) : "§8—", c[3], y + 1);
			}
		} finally {
			gfx.disableScissor();
		}
		if (maxScroll() > 0) {
			int bx = panelX2() - 8 - BAR_W;
			int track = viewBottom() - viewTop();
			double content = rowCount() * ROW_H;
			int h = (int) Math.max(14, track * (track / content));
			int top = viewTop() + (int) ((track - h) * (scroll / maxScroll()));
			gfx.fill(bx, viewTop(), bx + BAR_W, viewBottom(), 0x60000000);
			gfx.fill(bx, top, bx + BAR_W, top + h, 0xFF000000 | (allTime ? 0xFFD34A : 0x62E06A));
		}
		String foot = selected >= 0
			? "§7Your price for §f" + result.rows().get(selected).name() + "§7 (coins each), then Set or Enter"
			: "§8" + DropPrices.statusLine() + " • click an item to set your own price";
		float fs = com.nucleus.client.ui.PixelScale.fit(this.font, foot, 1f, panelX2() - panelX1() - 16);
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(com.nucleus.client.ui.PixelScale.snap(cx), this.height - 43f);
			pose.scale(fs, fs);
			gfx.centeredText(this.font, foot, 0, 0, 0xFFFFFFFF);
		} finally {
			pose.popMatrix();
		}
		if (headTip != null) {
			tipLines(gfx, headTip, mouseX, mouseY);
		}
	}

	/** Luck view: got vs expected per item, rarest first, and luck on bundle value. */
	private void renderLuck(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
		int cx = this.width / 2;
		int runs = result.runs();
		String info;
		if (runs == 0) {
			info = allTime ? "No runs with bundle loot yet." : "No runs with bundle loot this session yet.";
		} else {
			info = String.format(Locale.ROOT, "%,d", runs) + " run" + (runs == 1 ? "" : "s");
			if (expectedValue > 0) {
				double pct = result.totalValue() / expectedValue * 100;
				info += " §8• §7bundle value §" + luckColor(pct / 100) + Math.round(pct) + "%§7 of average";
			}
		}
		gfx.centeredText(this.font, "§7" + info, cx, 61, 0xFFFFFFFF);
		if (runs > 0 && expectedValue > 0 && mouseY >= 59 && mouseY <= 70
			&& Math.abs(mouseX - cx) <= this.font.width(info) / 2) {
			tipLines(gfx, "What your bundles were worth (" + coins(result.totalValue(), false) + ")\nagainst what the same number of\naverage bundles is worth ("
				+ coins(Math.round(expectedValue), false) + "),\nat today's prices. Rare drops swing it a lot.", mouseX, mouseY);
		}
		int x1 = panelX1() + 12;
		int x2 = panelX2() - 12 - BAR_W;
		int[] c = { x2 - 182, x2 - 120, x2 - 72, x2 };
		int hy = 74;
		gfx.text(this.font, "§8ITEM", x1, hy, 0xFFFFFFFF, false);
		rightText(gfx, "§8GOT", c[0], hy);
		rightText(gfx, "§8EXPECTED", c[1], hy);
		rightText(gfx, "§8LUCK", c[2], hy);
		rightText(gfx, "§8ODDS", c[3], hy);
		gfx.fill(x1, hy + 10, c[3], hy + 11, 0x30FFFFFF);
		String tip = null;
		if (mouseY >= hy - 2 && mouseY <= hy + 9) {
			if (mouseX >= c[0] - 30 && mouseX <= c[0]) {
				tip = "How many you got (in rolls: a stack\nof 20 Bob-ombs is one roll).";
			} else if (mouseX >= c[1] - 50 && mouseX <= c[1]) {
				tip = "How many the official odds give\nover the same number of runs.";
			} else if (mouseX >= c[2] - 30 && mouseX <= c[2]) {
				tip = "Got divided by expected. Above 1x:\nluckier than average. Shown once\nyou got one or at least one was due.";
			} else if (mouseX >= c[3] - 50 && mouseX <= c[3]) {
				tip = "One in how many runs drops it,\nat " + rollText(rolls) + " rolls per bundle.";
			}
		}
		gfx.enableScissor(panelX1(), viewTop(), panelX2(), viewBottom());
		try {
			int first = Math.max(0, (int) (scroll / ROW_H) - 1);
			int last = Math.min(luckRows.size() - 1, first + (viewBottom() - viewTop()) / ROW_H + 2);
			for (int i = first; i <= last; i++) {
				BundleOdds.Row r = luckRows.get(i);
				int y = (int) (viewTop() + i * ROW_H - scroll);
				boolean hover = mouseX >= panelX1() + 8 && mouseX <= panelX2() - 8 && mouseY >= y && mouseY < y + ROW_H
					&& mouseY >= viewTop() && mouseY <= viewBottom();
				if (hover) {
					gfx.fill(panelX1() + 8, y - 1, panelX2() - 8, y + ROW_H - 1, 0x20FFFFFF);
				}
				double luck = r.luck();
				gfx.text(this.font, UiKit.ellipsize(this.font, BundleOdds.name(r.id()), c[0] - x1 - 30), x1, y + 1,
					r.got() > 0 ? 0xFFE8E8F0 : 0xFF8A8A96, false);
				rightText(gfx, (r.got() > 0 ? "§f" : "§8") + String.format(Locale.ROOT, "%,d", r.got()), c[0], y + 1);
				rightText(gfx, "§7" + expectedText(r.expected()), c[1], y + 1);
				rightText(gfx, luck < 0 ? "§8—" : "§" + luckColor(luck) + luckText(luck), c[2], y + 1);
				rightText(gfx, "§7" + oddsText(r.runsPerDrop()), c[3], y + 1);
				if (hover && tip == null) {
					tip = BundleOdds.name(r.id()) + "\nGot " + r.got() + ", expected " + expectedText(r.expected()) + " in "
						+ String.format(Locale.ROOT, "%,d", runs) + " run" + (runs == 1 ? "" : "s") + ".\n"
						+ (luck < 0 ? "Too early to say: not one was due yet." : luckText(luck) + " the average.");
				}
			}
		} finally {
			gfx.disableScissor();
		}
		if (maxScroll() > 0) {
			int bx = panelX2() - 8 - BAR_W;
			int track = viewBottom() - viewTop();
			double content = rowCount() * ROW_H;
			int h = (int) Math.max(14, track * (track / content));
			int top = viewTop() + (int) ((track - h) * (scroll / maxScroll()));
			gfx.fill(bx, viewTop(), bx + BAR_W, viewBottom(), 0x60000000);
			gfx.fill(bx, top, bx + BAR_W, top + h, 0xFFC77DFF);
		}
		String foot = "§8Odds: SkyBlock wiki. Flawed gems, Treasurite and the free Fine gems have no row: chat adds their stacks up.";
		float fs = com.nucleus.client.ui.PixelScale.fit(this.font, foot, 1f, panelX2() - panelX1() - 16);
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(com.nucleus.client.ui.PixelScale.snap(cx), this.height - 43f);
			pose.scale(fs, fs);
			gfx.centeredText(this.font, foot, 0, 0, 0xFFFFFFFF);
		} finally {
			pose.popMatrix();
		}
		if (tip != null) {
			tipLines(gfx, tip, mouseX, mouseY);
		}
	}

	/** Colour code: green when clearly lucky, red when clearly unlucky. */
	static char luckColor(double luck) {
		return luck >= 1.15 ? 'a' : luck <= 0.85 ? 'c' : 'f';
	}

	static String luckText(double luck) {
		return String.format(Locale.ROOT, luck < 10 ? "%.2fx" : "%.0fx", luck);
	}

	static String expectedText(double e) {
		if (e < 0.1) {
			return String.format(Locale.ROOT, "%.3f", e);
		}
		if (e < 10) {
			return String.format(Locale.ROOT, "%.1f", e);
		}
		return String.format(Locale.ROOT, "%,d", Math.round(e));
	}

	static String oddsText(double runsPerDrop) {
		if (runsPerDrop <= 0) {
			return "—";
		}
		if (runsPerDrop < 1.05) {
			return "every run";
		}
		return runsPerDrop < 10 ? String.format(Locale.ROOT, "1 in %.1f", runsPerDrop)
			: String.format(Locale.ROOT, "1 in %,d", Math.round(runsPerDrop));
	}

	private void tipLines(GuiGraphicsExtractor gfx, String tip, int mouseX, int mouseY) {
		java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
		for (String l : tip.split("\n")) {
			lines.add(Component.literal(l).getVisualOrderText());
		}
		gfx.setTooltipForNextFrame(this.font, lines, mouseX, mouseY);
	}

	private void rightText(GuiGraphicsExtractor gfx, String s, int right, int y) {
		gfx.text(this.font, s, right - this.font.width(s), y, 0xFFFFFFFF, false);
	}

	private static String since() {
		return java.time.Instant.ofEpochMilli(ProfitHud.sessionStart()).atZone(java.time.ZoneId.systemDefault())
			.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
