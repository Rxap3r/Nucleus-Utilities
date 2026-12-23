package com.nucleus.client.settings;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import com.nucleus.NucleusConfig;
import com.nucleus.NucleusMod;
import com.nucleus.client.runs.CostOfRuns;
import com.nucleus.client.runs.DropPrices;
import com.nucleus.client.runs.RunProfit;
import com.nucleus.client.ui.MenuBackdrop;
import com.nucleus.client.ui.MenuTitle;
import com.nucleus.client.ui.UiKit;

/**
 * Quick setup ({@code /nut setup}, or the button at the bottom of the
 * settings): how you do your runs, one row per question, every choice
 * visible at once. The same settings as on the full pages, so a change here
 * shows there too; each click is saved right away.
 */
public class QuickSetupScreen extends Screen {
	private static final int ACCENT = 0x62E06A;
	private static final int ROWS = 6;

	/** Where Done goes back to, or null for the game. */
	private final Screen parent;
	private int rowStep;
	private int rowsTop;

	public QuickSetupScreen(Screen parent) {
		super(Component.literal("Quick setup"));
		this.parent = parent;
		DropPrices.refreshIfStale();
	}

	public static void open(Screen parent) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new QuickSetupScreen(parent)));
	}

	// ------------------------------------------------------------ layout

	private int panelX1() {
		return Math.max(6, this.width / 2 - 205);
	}

	private int panelX2() {
		return Math.min(this.width - 6, this.width / 2 + 205);
	}

	private int choicesX() {
		return panelX1() + 104;
	}

	private int panelBottom() {
		return rowsTop + ROWS * rowStep + 18;
	}

	private int rowY(int row) {
		return rowsTop + row * rowStep;
	}

	@Override
	protected void init() {
		// Six rows and the cost line between the title and the bottom buttons,
		// a little airier on tall screens and centred there.
		int room = this.height - 44 - 40;
		rowStep = Math.max(23, Math.min(30, (room - 26) / ROWS));
		rowsTop = 48 + Math.max(0, (room - 26 - ROWS * rowStep) / 2);

		NucleusConfig c = NucleusMod.CONFIG;
		choices(0, c.runToolTime, v -> c.runToolTime = v,
			new Pick("before", SettingNames.BEFOREHAND, SettingNames.BEFOREHAND_TIP),
			new Pick("during", SettingNames.DURING_RUN, SettingNames.DURING_RUN_TIP));
		addSetTimeBox();
		choices(2, String.valueOf(c.nucleusUsesApparatus), v -> c.nucleusUsesApparatus = Boolean.parseBoolean(v),
			new Pick("false", SettingNames.ROBOT_PARTS, SettingNames.ROBOT_PARTS_TIP),
			new Pick("true", SettingNames.APPARATUS, SettingNames.APPARATUS_TIP));
		choices(3, String.valueOf(c.costGoblinEgg), v -> c.costGoblinEgg = Boolean.parseBoolean(v),
			new Pick("false", SettingNames.EGG_OWN, SettingNames.EGG_OWN_TIP),
			new Pick("true", SettingNames.EGG_BUY, SettingNames.EGG_BUY_TIP));
		choices(4, c.costPriceMode, v -> c.costPriceMode = v,
			new Pick("instaBuy", SettingNames.INSTANT_BUY, "Run costs at the price for buying\nright away (higher)."),
			new Pick("buyOrder", SettingNames.BUY_ORDER, "Run costs at the price for placing an\norder and waiting (lower)."));
		choices(5, c.lootPriceMode, v -> c.lootPriceMode = v,
			new Pick("sellOffer", SettingNames.SELL_OFFER, "Loot at the price for listing it\nand waiting (higher)."),
			new Pick("instaSell", SettingNames.SELL_INSTANTLY, "Loot at the price for selling it\nright away (lower)."));

		int cx = this.width / 2;
		int by = this.height - 30;
		UiKit.NButton all = UiKit.NButton.create(Component.literal("All settings..."), b -> SettingsScreen.open())
			.pos(cx - 155, by).size(150, 20).build();
		all.setTooltip(Tooltip.create(Component.literal("Open the full settings.")));
		addRenderableWidget(all);
		addRenderableWidget(UiKit.NButton.create(Component.literal("Done"), b -> onClose())
			.pos(cx + 5, by).size(150, 20).build());
	}

	private record Pick(String value, String label, String tip) {
	}

	/** One row's choices next to each other, the current one lit up. */
	private void choices(int row, String current, java.util.function.Consumer<String> set, Pick... picks) {
		int gap = 4;
		int x1 = choicesX();
		int room = panelX2() - 10 - x1;
		for (int i = 0; i < picks.length; i++) {
			Pick p = picks[i];
			int left = x1 + i * (room + gap) / picks.length;
			int right = x1 + (i + 1) * (room + gap) / picks.length - gap;
			boolean picked = p.value().equals(current);
			// The tick tells the current choice from one that's only hovered.
			Component label = picked ? Component.literal(p.label()).append(Component.literal(" \u2714").withColor(ACCENT))
				: Component.literal(p.label());
			UiKit.NButton b = UiKit.NButton.create(label, btn -> {
				set.accept(p.value());
				NucleusMod.CONFIG.save();
				rebuildWidgets();
			}).pos(left, rowY(row)).size(right - left, 20).accent(ACCENT).build();
			b.selected(picked);
			b.setTooltip(Tooltip.create(Component.literal(p.tip())));
			addRenderableWidget(b);
		}
	}

	/** Your own time per tool set (the same setting as on the Jade tab). */
	private void addSetTimeBox() {
		int x = choicesX();
		EditBox box = new UiKit.NEditBox(this.font, x, rowY(1) + 1, panelX2() - 10 - x, 18,
			Component.literal(SettingNames.TOOL_SET_TIME));
		box.setMaxLength(10);
		int own = NucleusMod.CONFIG.toolSetSeconds;
		box.setValue(own > 0 ? FeaturesTab.minSecTyped(own) : "");
		box.setHint(Component.literal(FeaturesTab.measuredSetHint()));
		box.setResponder(text -> {
			Integer sec = RunProfit.parseSetSeconds(text);
			box.setTextColor(sec == null ? 0xFFFF5555 : 0xFFFFFFFF);
			if (sec != null && sec != NucleusMod.CONFIG.toolSetSeconds) {
				NucleusMod.CONFIG.toolSetSeconds = sec;
				NucleusMod.CONFIG.save();
			}
		});
		box.setTooltip(Tooltip.create(Component.literal(
			"How long you need to farm all four tools,\nlike 4:30 or 5m. Empty: your measured average.")));
		addRenderableWidget(box);
	}

	// ------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		MenuBackdrop.backdrop(gfx, this.width, this.height, this.minecraft != null && this.minecraft.level != null);
		UiKit.panel(gfx, panelX1(), rowsTop - 8, panelX2(), panelBottom(), ACCENT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(gfx, mouseX, mouseY, partialTick);
		MenuTitle.shimmer(gfx, this.font, "QUICK SETUP", this.width / 2f, 8f, 1.6f);
		gfx.centeredText(this.font, "§7How do you do your runs?", this.width / 2, 27, 0xFFFFFFFF);
		label(gfx, 0, SettingNames.TOOL_FARMING);
		label(gfx, 1, SettingNames.TOOL_SET_TIME);
		label(gfx, 2, SettingNames.ROBOT);
		label(gfx, 3, SettingNames.EGG);
		label(gfx, 4, SettingNames.COST_PRICE);
		label(gfx, 5, SettingNames.LOOT_PRICE);
		long cost = CostOfRuns.costPerRun();
		String line = cost <= 0 ? "§7Cost of a run: prices not loaded yet"
			: "§7One run costs you §6" + RunProfit.coins(cost, false) + " §8("
				+ RunProfit.costParts(NucleusMod.CONFIG.nucleusUsesApparatus, NucleusMod.CONFIG.costGoblinEgg, false) + ")";
		gfx.centeredText(this.font, line, this.width / 2, panelBottom() - 14, 0xFFFFFFFF);
	}

	private void label(GuiGraphicsExtractor gfx, int row, String text) {
		gfx.text(this.font, text, panelX1() + 10, rowY(row) + 6, UiKit.TEXT, true);
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
