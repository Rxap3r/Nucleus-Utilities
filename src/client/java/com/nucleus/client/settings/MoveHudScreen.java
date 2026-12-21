package com.nucleus.client.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import com.nucleus.NucleusMod;
import com.nucleus.SpeedrunStore;
import com.nucleus.client.bal.BalTimer;
import com.nucleus.client.bal.BalTimerHud;
import com.nucleus.client.ui.HudText;
import com.nucleus.client.bal.TerrorStacks;
import com.nucleus.client.divan.DivanDetectorSolver;
import com.nucleus.client.divan.Scavenger;
import com.nucleus.client.divan.ScavengerHud;
import com.nucleus.client.hollows.AlertHud;
import com.nucleus.client.hollows.LobbyDay;
import com.nucleus.client.hollows.PetAlert;
import com.nucleus.client.runs.ProfitHud;
import com.nucleus.client.runs.SpeedrunHud;
import com.nucleus.client.runs.SpeedrunManager;

/**
 * One move screen for every HUD element (Bal, speedrun, lobby day,
 * scavenger, RNGdle, alerts). Drag a preview to move it, scroll over one to resize
 * it (0.5x-3.0x); the hovered element gets an outline. The gambling
 * animation is intentionally not here.
 */
public class MoveHudScreen extends Screen {
	private static final float MIN_SCALE = 0.5f;
	private static final float MAX_SCALE = 3.0f;
	private static final int PAD = 3;

	private final Screen parent;

	private static final class Entry {
		final String name;
		final String[] lines;
		final int[] colors;
		final float[] lineScales;
		int x;
		int y;
		float scale;
		final Consumer<Entry> commit;

		Entry(String name, String[] lines, int[] colors, float[] lineScales,
			int x, int y, float scale, Consumer<Entry> commit) {
			this.name = name;
			this.lines = lines;
			this.colors = colors;
			this.lineScales = lineScales;
			this.x = x;
			this.y = y;
			this.scale = scale;
			this.commit = commit;
		}

		/** Text size, unscaled (the background adds PAD on every side). */
		float textW(Font font) {
			return HudText.width(font, lines, lineScales);
		}

		float textH() {
			return HudText.contentHeight(lines, lineScales) - 1;
		}

		/** The box as drawn in game, in screen pixels: left, top, right, bottom. */
		float[] rect(Font font) {
			return new float[] { x - PAD * scale, y - PAD * scale, x + (textW(font) + PAD) * scale,
				y + (textH() + PAD) * scale };
		}

		/** Keeps the whole box on screen; it may touch every edge, the bottom included. */
		void clamp(Font font, int screenW, int screenH) {
			x = HudText.clamp(x, textW(font), PAD, scale, screenW);
			y = HudText.clamp(y, textH(), PAD, scale, screenH);
		}
	}

	/** Below the title and the hint line: labels never go higher than this. */
	private static final int LABEL_TOP = 36;
	/** Vanilla hotbar: 182 wide, 22 high; hearts, hunger and XP sit in the 17 pixels above it. */
	private static final int HOTBAR_W = 182;
	private static final int HOTBAR_H = 22;
	private static final int STATUS_H = 17;

	private final List<Entry> entries = new ArrayList<>();
	private Entry grabbed = null;
	private double grabDX = 0;
	private double grabDY = 0;

	public MoveHudScreen(Screen parent) {
		super(Component.literal("Move GUI elements"));
		this.parent = parent;
	}

	public static void open(Screen parent) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new MoveHudScreen(parent)));
	}

	/** In range, then the nearest size that draws on whole screen pixels (what the HUD itself draws). */
	private static float clampScale(float s) {
		return com.nucleus.client.ui.PixelScale.step(s, 0, MIN_SCALE, MAX_SCALE);
	}

	@Override
	protected void init() {
		entries.clear();
		grabbed = null;
		String[] balLines = BalTimerHud.lines();
		int[] balColors = BalTimerHud.colors();
		if (balLines.length == 0) {
			balLines = new String[] { BalTimer.displayString() };
			balColors = new int[] { BalTimer.displayColor() };
		}
		entries.add(new Entry("Bal timer", balLines, balColors, HudText.ones(balLines.length),
			NucleusMod.CONFIG.balTimerX, NucleusMod.CONFIG.balTimerY,
			clampScale(NucleusMod.CONFIG.balTimerScale),
			e -> {
				NucleusMod.CONFIG.balTimerX = e.x;
				NucleusMod.CONFIG.balTimerY = e.y;
				NucleusMod.CONFIG.balTimerScale = e.scale;
			}));
		String[] srLines = speedrunLines();
		int[] srColors = speedrunColors();
		if (NucleusMod.CONFIG.showSplitsHud) {
			// Splits list preview (same rows the HUD draws, as plain lines).
			List<SpeedrunHud.Row> rows = SpeedrunHud.splitRows();
			String[] l2 = java.util.Arrays.copyOf(srLines, srLines.length + rows.size());
			int[] c2 = java.util.Arrays.copyOf(srColors, srColors.length + rows.size());
			for (int i = 0; i < rows.size(); i++) {
				SpeedrunHud.Row r = rows.get(i);
				l2[srLines.length + i] = "  " + r.name() + "   " + r.time() + (r.diff().isEmpty() ? "" : "  " + r.diff());
				c2[srLines.length + i] = r.nameColor();
			}
			srLines = l2;
			srColors = c2;
		}
		entries.add(new Entry("Speedrun timer", srLines, srColors, HudText.ones(srLines.length),
			NucleusMod.SPEEDRUN.speedTimerX, NucleusMod.SPEEDRUN.speedTimerY,
			clampScale(NucleusMod.SPEEDRUN.speedTimerScale),
			e -> {
				NucleusMod.SPEEDRUN.speedTimerX = e.x;
				NucleusMod.SPEEDRUN.speedTimerY = e.y;
				NucleusMod.SPEEDRUN.speedTimerScale = e.scale;
			}));
		String day = LobbyDay.displayDay();
		String lobby = LobbyDay.displayLobby();
		// Outside the Hollows the preview shows a sample old lobby, warning included.
		boolean inHollows = com.nucleus.client.hollows.HollowsDetector.isInCrystalHollows() && !day.isEmpty();
		if (!inHollows) {
			day = "☀ Day 17 / 35 (45%)";
			lobby = "Lobby 1:23:45";
		}
		String warn = !inHollows ? "Old lobby: locks on day " + LobbyDay.LOCK_DAY
			: LobbyDay.warning(LobbyDay.currentDay(), com.nucleus.client.hollows.BadLobbyAlert.visitedBefore());
		String[] dayLines = warn.isEmpty()
			? new String[] { day, lobby }
			: new String[] { day, lobby, warn };
		int[] dayColors = warn.isEmpty()
			? new int[] { 0xFFFFD700, 0xFFAAAAAA }
			: new int[] { 0xFFFFD700, 0xFFAAAAAA, LobbyDay.warningColor(warn) };
		entries.add(new Entry("Lobby day",
			dayLines,
			dayColors,
			HudText.ones(dayLines.length),
			NucleusMod.CONFIG.lobbyDayX, NucleusMod.CONFIG.lobbyDayY,
			clampScale(NucleusMod.CONFIG.lobbyDayScale),
			e -> {
				NucleusMod.CONFIG.lobbyDayX = e.x;
				NucleusMod.CONFIG.lobbyDayY = e.y;
				NucleusMod.CONFIG.lobbyDayScale = e.scale;
			}));
		entries.add(new Entry("Scavenger tracker",
			new String[] {
				"Tools: " + Scavenger.toolEvents() + " (" + String.format("%.1f", Scavenger.toolsPerHour()) + "/h)",
				"Avg full set: " + ScavengerHud.fmtLong(Scavenger.avgSetMs()),
				"Avg find chest: " + ScavengerHud.fmtDecimal(DivanDetectorSolver.avgFindMs())
			},
			new int[] { 0xFFFFFFFF, 0xFF55FF55, 0xFFFFFF55 },
			HudText.ones(3),
			NucleusMod.CONFIG.scavengerX, NucleusMod.CONFIG.scavengerY,
			clampScale(NucleusMod.CONFIG.scavengerScale),
			e -> {
				NucleusMod.CONFIG.scavengerX = e.x;
				NucleusMod.CONFIG.scavengerY = e.y;
				NucleusMod.CONFIG.scavengerScale = e.scale;
			}));
		entries.add(new Entry("Terror stacks",
			new String[] { String.valueOf(TerrorStacks.count()) },
			new int[] { TerrorStacks.color() },
			HudText.ones(1),
			NucleusMod.CONFIG.terrorStacksX, NucleusMod.CONFIG.terrorStacksY,
			clampScale(NucleusMod.CONFIG.terrorStacksScale),
			e -> {
				NucleusMod.CONFIG.terrorStacksX = e.x;
				NucleusMod.CONFIG.terrorStacksY = e.y;
				NucleusMod.CONFIG.terrorStacksScale = e.scale;
			}));
		ProfitHud.Session ps = ProfitHud.session();
		entries.add(new Entry("Profit HUD", ProfitHud.lines(ps), ProfitHud.colors(ps),
			HudText.ones(ProfitHud.lines(ps).length),
			NucleusMod.CONFIG.profitHudX, NucleusMod.CONFIG.profitHudY,
			clampScale(NucleusMod.CONFIG.profitHudScale),
			e -> {
				NucleusMod.CONFIG.profitHudX = e.x;
				NucleusMod.CONFIG.profitHudY = e.y;
				NucleusMod.CONFIG.profitHudScale = e.scale;
			}));
		com.nucleus.client.runs.RngMeter.Status rs = com.nucleus.client.runs.RngMeter.status();
		String[] rmLines = com.nucleus.client.runs.RngMeter.hudLines(rs);
		entries.add(new Entry("RNG meter", rmLines, com.nucleus.client.runs.RngHud.colors(rmLines, rs),
			HudText.ones(rmLines.length),
			NucleusMod.CONFIG.rngHudX, NucleusMod.CONFIG.rngHudY,
			clampScale(NucleusMod.CONFIG.rngHudScale),
			e -> {
				NucleusMod.CONFIG.rngHudX = e.x;
				NucleusMod.CONFIG.rngHudY = e.y;
				NucleusMod.CONFIG.rngHudScale = e.scale;
			}));
		int goal = Math.max(1, NucleusMod.CONFIG.runGoal);
		int goalDone = Math.min(goal, com.nucleus.client.runs.RunGoal.runsToday());
		String[] goalLines = com.nucleus.client.runs.RunGoal.lines(goalDone, goal);
		entries.add(new Entry("Run goal", goalLines, com.nucleus.client.runs.RunGoal.colors(goalDone, goal),
			HudText.ones(goalLines.length),
			NucleusMod.CONFIG.runGoalHudX, NucleusMod.CONFIG.runGoalHudY,
			clampScale(NucleusMod.CONFIG.runGoalHudScale),
			e -> {
				NucleusMod.CONFIG.runGoalHudX = e.x;
				NucleusMod.CONFIG.runGoalHudY = e.y;
				NucleusMod.CONFIG.runGoalHudScale = e.scale;
			}));
		float rngScale = clampScale(NucleusMod.CONFIG.rngdleHudScale);
		String[] rngLines = new String[] {
			"RNGDLE", "482,913", "Rare 12,000 EP", "Top 8%", "- Even +200", "Best today: 482,913 (Rare)"
		};
		int rngX = NucleusMod.CONFIG.rngdleHudX;
		int rngY = NucleusMod.CONFIG.rngdleHudY;
		if (rngX < 0 || rngY < 0) {
			float pw = (HudText.width(this.font, rngLines, HudText.ones(6)) + PAD * 2) * rngScale;
			float ph = (HudText.contentHeight(rngLines, HudText.ones(6)) - 1 + PAD * 2) * rngScale;
			rngX = (int) Math.max(0, this.width / 2f - pw / 2f);
			rngY = (int) Math.max(0, this.height * 0.38f - ph / 2f);
		}
		entries.add(new Entry("RNGdle", rngLines,
			new int[] { 0xFFFFD700, 0xFFFFFFFF, 0xFF5555FF, 0xFFAAAAAA, 0xFFFFFFFF, 0xFF777777 },
			HudText.ones(6), rngX, rngY, rngScale,
			e -> {
				NucleusMod.CONFIG.rngdleHudX = e.x;
				NucleusMod.CONFIG.rngdleHudY = e.y;
				NucleusMod.CONFIG.rngdleHudScale = e.scale;
			}));
		entries.add(alertEntry());
		// Keep everything on screen (window may have shrunk since saving).
		for (Entry e : entries) {
			e.clamp(this.font, this.width, this.height);
		}
		// Top right, so the bottom of the screen is free for elements (Esc also closes).
		addRenderableWidget(Button.builder(Component.literal("Done"), btn -> {
			saveAll();
			Minecraft.getInstance().gui.setScreen(parent);
		}).pos(this.width - 66, 6).size(60, 20).build());
	}

	/** Alerts live at an offset from screen center (stays centered on resize). */
	private Entry alertEntry() {
		String[] lines;
		int[] colors;
		if (PetAlert.alertActive()) {
			String pet = PetAlert.currentPet();
			lines = new String[] { "WRONG PET!", "Equip Mole" + (pet == null ? "" : " (now: " + pet + ")") };
			colors = new int[] { 0xFFFF5555, 0xFFFFAA00 };
		} else {
			lines = new String[] { "WRONG PET!", "Equip Mole (now: Ghoul)" };
			colors = new int[] { 0xFFFF5555, 0xFFFFAA00 };
		}
		float scale = clampScale(NucleusMod.CONFIG.alertScale);
		float boxW = (HudText.width(this.font, lines, AlertHud.LINE_SCALES) + PAD * 2) * scale;
		int x = (int) (this.width / 2f + NucleusMod.CONFIG.alertOffX - boxW / 2f);
		int y = (int) (this.height / 2f + NucleusMod.CONFIG.alertOffY);
		return new Entry("Alerts", lines, colors, AlertHud.LINE_SCALES, x, y, scale,
			e -> {
				float bw = (HudText.width(this.font, e.lines, e.lineScales) + PAD * 2) * e.scale;
				NucleusMod.CONFIG.alertOffX = Math.round(e.x + bw / 2f - this.width / 2f);
				NucleusMod.CONFIG.alertOffY = Math.round(e.y - this.height / 2f);
				NucleusMod.CONFIG.alertScale = e.scale;
			});
	}

	private static String[] speedrunLines() {
		if (SpeedrunManager.state() == SpeedrunManager.State.RUNNING) {
			String head = SpeedrunManager.currentHead();
			return new String[] {
				"Run " + SpeedrunStore.fmt(SpeedrunManager.liveMs())
					+ " (" + SpeedrunManager.splitIdx() + "/" + SpeedrunManager.runOrder().size() + ")",
				"-> " + (head == null ? "..." : NucleusMod.SPEEDRUN.displayName(head))
			};
		}
		if (SpeedrunManager.state() == SpeedrunManager.State.FINISHED) {
			return new String[] { "Run " + SpeedrunStore.fmt(SpeedrunManager.finishedTotalMs())
				+ (SpeedrunManager.finishedIncomplete() != null ? " (incomplete)" : " done!"), "Next: first crystal" };
		}
		return new String[] { "Run --:--.- (0/8)", "-> Give egg" };
	}

	private static int[] speedrunColors() {
		if (SpeedrunManager.state() == SpeedrunManager.State.FINISHED) {
			return new int[] { SpeedrunManager.finishedIncomplete() != null ? 0xFFFFC040 : 0xFF55FF55, 0xFF888888 };
		}
		return new int[] { 0xFFFFFFFF, 0xFF55FFFF };
	}

	private void saveAll() {
		for (Entry e : entries) {
			e.commit.accept(e);
		}
		NucleusMod.CONFIG.save();
		NucleusMod.SPEEDRUN.save();
	}

	private Entry entryAt(double mx, double my) {
		for (int i = entries.size() - 1; i >= 0; i--) {
			Entry e = entries.get(i);
			float[] r = e.rect(this.font);
			if (mx >= r[0] && mx <= r[2] && my >= r[1] && my <= r[3]) {
				return e;
			}
		}
		return null;
	}

	/** Where each HUD's settings are: right-click on it in the editor opens them. */
	static SettingsShortcuts.Shortcut settingsOf(String hud) {
		return switch (hud) {
			case "Bal timer", "Terror stacks" -> new SettingsShortcuts.Shortcut(AchievementsTab.Tab.HOLLOWS, 0, 4);
			case "Scavenger tracker" -> new SettingsShortcuts.Shortcut(AchievementsTab.Tab.HOLLOWS, 0, 0);
			case "Speedrun timer" -> new SettingsShortcuts.Shortcut(AchievementsTab.Tab.RUN, 0);
			case "Alerts" -> new SettingsShortcuts.Shortcut(AchievementsTab.Tab.RUN, 1);
			case "RNGdle" -> new SettingsShortcuts.Shortcut(AchievementsTab.Tab.LOOK, 1);
			default -> new SettingsShortcuts.Shortcut(AchievementsTab.Tab.RUN, 1);
		};
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() == 1 && grabbed == null) {
			Entry hit = entryAt(event.x(), event.y());
			if (hit != null) {
				saveAll();
				SettingsShortcuts.Shortcut sc = settingsOf(hit.name);
				SettingsScreen.open(sc.tab(), sc.section(), sc.crystal());
				return true;
			}
		}
		if (event.button() == 0) {
			Entry hit = entryAt(event.x(), event.y());
			if (hit != null) {
				grabbed = hit;
				grabDX = event.x() - hit.x;
				grabDY = event.y() - hit.y;
				return true;
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (grabbed != null) {
			grabbed.x = (int) Math.round(event.x() - grabDX);
			grabbed.y = (int) Math.round(event.y() - grabDY);
			grabbed.clamp(this.font, this.width, this.height);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (grabbed != null && event.button() == 0) {
			grabbed = null;
			saveAll();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		Entry hit = entryAt(mouseX, mouseY);
		if (hit != null && scrollY != 0) {
			// One sharp step up or down (GUI scale 3: 1.0, 1.33, 1.67...).
			hit.scale = com.nucleus.client.ui.PixelScale.step(hit.scale, (int) Math.signum(scrollY), MIN_SCALE, MAX_SCALE);
			hit.clamp(this.font, this.width, this.height);
			saveAll();
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
		gfx.fill(0, 0, this.width, this.height, 0x80000000);
		super.extractRenderState(gfx, mouseX, mouseY, partialTick);

		gfx.centeredText(this.font, this.title, this.width / 2, 12, 0xFFFFD700);
		gfx.centeredText(this.font, "Drag to move - scroll over an element to resize - right-click for its settings",
			this.width / 2, 24, 0xFFAAAAAA);

		drawHotbarOutline(gfx);

		Entry hovered = entryAt(mouseX, mouseY);
		for (Entry e : entries) {
			float w = e.textW(this.font);
			float h = e.textH();
			float[] r = e.rect(this.font);
			var pose = gfx.pose();
			pose.pushMatrix();
			pose.translate((float) e.x, (float) e.y);
			pose.scale(e.scale, e.scale);
			try {
				gfx.fill(-PAD, -PAD, (int) Math.ceil(w + PAD), (int) Math.ceil(h + PAD), 0x80000000);
				HudText.draw(gfx, this.font, e.lines, e.colors, e.lineScales);
			} finally {
				pose.popMatrix();
			}
			// Hover outline so overlapping elements are easy to tell apart.
			int x1 = Math.round(r[0]);
			int y1 = Math.round(r[1]);
			int x2 = Math.round(r[2]);
			int y2 = Math.round(r[3]);
			if (e == hovered || e == grabbed) {
				int color = e == grabbed ? 0xFFFFD700 : 0xFFFFFFFF;
				gfx.fill(x1 - 1, y1 - 1, x2 + 1, y1, color);
				gfx.fill(x1 - 1, y2, x2 + 1, y2 + 1, color);
				gfx.fill(x1 - 1, y1, x1, y2, color);
				gfx.fill(x2, y1, x2 + 1, y2, color);
			}
			drawLabel(gfx, e, x1, y1, y2);
		}
	}

	/**
	 * Name and size above the element; below it when it sits at the top
	 * (the title lines are there), and inside its top edge if neither fits.
	 */
	private void drawLabel(GuiGraphicsExtractor gfx, Entry e, int left, int top, int bottom) {
		String label = e.name + " · " + String.format(java.util.Locale.ROOT, "%.2f", e.scale).replaceAll("0$", "") + "x";
		int lw = this.font.width(label);
		int ly = top - 11;
		if (ly < LABEL_TOP) {
			ly = bottom + 3 + 9 <= this.height ? bottom + 3 : top + 2;
		}
		int lx = Math.max(1, Math.min(left, this.width - lw - 1));
		gfx.text(this.font, label, lx, ly, e == grabbed ? 0xFFFFFF55 : 0xFFAAAAAA, true);
	}

	/** A light outline of the hotbar and the hearts/XP row above it, so elements can be kept clear of them. */
	private void drawHotbarOutline(GuiGraphicsExtractor gfx) {
		int x1 = this.width / 2 - HOTBAR_W / 2;
		int x2 = x1 + HOTBAR_W;
		int barTop = this.height - HOTBAR_H;
		int statusTop = barTop - STATUS_H;
		gfx.fill(x1, statusTop, x2, barTop, 0x0CFFFFFF);
		gfx.fill(x1, barTop, x2, this.height, 0x18FFFFFF);
		int line = 0x40FFFFFF;
		gfx.fill(x1, statusTop, x2, statusTop + 1, line);
		gfx.fill(x1, statusTop, x1 + 1, this.height, line);
		gfx.fill(x2 - 1, statusTop, x2, this.height, line);
		// Dotted line between the hearts/XP row and the hotbar itself.
		for (int x = x1 + 2; x < x2 - 2; x += 4) {
			gfx.fill(x, barTop, x + 2, barTop + 1, 0x30FFFFFF);
		}
		gfx.centeredText(this.font, "Hotbar", this.width / 2, barTop + 7, 0x60FFFFFF);
		gfx.centeredText(this.font, "Hearts / XP", this.width / 2, statusTop + 4, 0x40FFFFFF);
	}

	@Override
	public void onClose() {
		saveAll();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
