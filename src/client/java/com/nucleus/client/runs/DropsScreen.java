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
 * to set your own price for it.
 */
public class DropsScreen extends Screen {
	static final int ROW_H = 12;
	static final int BAR_W = 5;

	private final Screen parent;
	static boolean allTime = false;
	private DropTotals.Result result = new DropTotals.Result(0, List.of(), 0);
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
		}).pos(cx - bw - 2, 36).size(bw, 20).accent(0x62E06A).icon(new ItemStack(Items.CLOCK)).build();
		session.selected(!allTime);
		session.setTooltip(Tooltip.create(Component.literal(
			"Runs since the game started (or since\n/nut profit reset): the same runs as\nthe profit HUD.")));
		addRenderableWidget(session);
		UiKit.NButton ever = UiKit.NButton.create(Component.literal("All time"), btn -> {
			allTime = true;
			scroll = 0;
			rebuildWidgets();
		}).pos(cx + 2, 36).size(bw, 20).accent(0xFFD34A).icon(new ItemStack(Items.CHEST)).build();
		ever.selected(allTime);
		ever.setTooltip(Tooltip.create(Component.literal("Every run in Run History.")));
		addRenderableWidget(ever);

		if (selected >= 0) {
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

	private double maxScroll() {
		return Math.max(0, result.rows().size() * ROW_H - (viewBottom() - viewTop()));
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
		if (event.button() == 0 && event.y() >= viewTop() && event.y() <= viewBottom()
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
		UiKit.panel(gfx, panelX1(), 30, panelX2(), this.height - 32, allTime ? 0xFFD34A : 0x62E06A);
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
		MenuTitle.shimmer(gfx, this.font, "DROPS", cx, 10f, 1.6f);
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
			double content = result.rows().size() * ROW_H;
			int h = (int) Math.max(14, track * (track / content));
			int top = viewTop() + (int) ((track - h) * (scroll / maxScroll()));
			gfx.fill(bx, viewTop(), bx + BAR_W, viewBottom(), 0x60000000);
			gfx.fill(bx, top, bx + BAR_W, top + h, 0xFF000000 | (allTime ? 0xFFD34A : 0x62E06A));
		}
		String foot = selected >= 0
			? "§7Your price for §f" + result.rows().get(selected).name() + "§7 (coins each), then Set or Enter"
			: "§8" + DropPrices.statusLine() + " • click an item to set your own price";
		float fs = Math.min(1f, (panelX2() - panelX1() - 16) / (float) Math.max(1, this.font.width(foot)));
		var pose = gfx.pose();
		pose.pushMatrix();
		try {
			pose.translate(cx, this.height - 43f);
			pose.scale(fs, fs);
			gfx.centeredText(this.font, foot, 0, 0, 0xFFFFFFFF);
		} finally {
			pose.popMatrix();
		}
		if (headTip != null) {
			tipLines(gfx, headTip, mouseX, mouseY);
		}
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
