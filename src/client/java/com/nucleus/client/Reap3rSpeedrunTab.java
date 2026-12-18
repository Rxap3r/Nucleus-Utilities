package com.nucleus.client;

import com.nucleus.NucleusLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import com.nucleus.NucleusMod;

/**
 * Speedrun tab of the config menu. One layer of the {@link Reap3rScreen}
 * chain: Reap3rTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- Reap3rScreen (navigation, input, saving).
 */
public abstract class Reap3rSpeedrunTab extends Reap3rTabs {

	protected Reap3rSpeedrunTab(Component title) {
		super(title);
	}

	void buildSpeedrunTab(int cx, int startY) {
		int y = startY;
		int rowH = 22;

		NucleusUi.NToggle timerBox = NucleusUi.NToggle.builder(Component.literal("Speedrun timer"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.speedrunEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.speedrunEnabled = val;
				if (!val) {
					SpeedrunManager.onLeave();
				}
				NucleusMod.CONFIG.save();
			}).build();
		tip(timerBox, "Master switch for the speedrun timer.\nThe Place split can never be turned off.");
		addRenderableWidget(timerBox);
		y += rowH;

		NucleusUi.NToggle lobbySummaryBox = NucleusUi.NToggle.builder(Component.literal("Show summary after lobby leave"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lobbySummary)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lobbySummary = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lobbySummaryBox, "Prints average, fastest and runs/hour\nwhen leaving a lobby with 2+ runs.\nCheck anytime with /reap3r lobbyStats.");
		addRenderableWidget(lobbySummaryBox);
		y += rowH;

		NucleusUi.NToggle autoSplitsBox = NucleusUi.NToggle.builder(Component.literal("Automatic splits"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.autoSplits)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.autoSplits = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(autoSplitsBox, "Splits count in whatever order you do them, and\nthe list below is re-sorted to your last run's\nroute after every run. Off: splits only count in\nthe exact order below.");
		addRenderableWidget(autoSplitsBox);
		y += rowH;

		NucleusUi.NToggle splitsHudBox = NucleusUi.NToggle.builder(Component.literal("Show splits on screen"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showSplitsHud)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showSplitsHud = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(splitsHudBox, "Lists every split under the run timer: its time\nand +/- against your best run (green = ahead).\nMoves with the timer (Move GUI elements).");
		addRenderableWidget(splitsHudBox);
		y += rowH;

		for (String id : new java.util.ArrayList<>(NucleusMod.SPEEDRUN.order)) {
			y = addSplitRow(cx, y, id, true, true);
		}

		// Locked "place all crystals" split: always last, no move buttons,
		// no toggle.
		y = addSplitRow(cx, y, "place", false, false);

		Button skipButton = NucleusUi.NButton.create(Component.literal("Skip split"), btn -> SpeedrunManager.skipSplit())
			.pos(cx - 150, y).size(145, 20).build();
		tip(skipButton, "Skip the current split.");
		addRenderableWidget(skipButton);
		Button resetRunButton = NucleusUi.NButton.create(Component.literal("Reset run"), btn -> {
			SpeedrunManager.resetRun();
			rebuildWidgets();
		}).pos(cx + 5, y).size(145, 20).build();
		tip(resetRunButton, "Cancel the current run.");
		addRenderableWidget(resetRunButton);
		y += rowH;

		Button historyButton = NucleusUi.NButton.create(Component.literal("Run History..."), btn -> RunHistoryScreen.open(this))
			.pos(cx - 150, y).size(145, 20).build();
		tip(historyButton, "Every run you've finished: fastest,\nmost profitable, splits and bundle loot.\nAlso: /reap3r runs");
		addRenderableWidget(historyButton);
		y += rowH + 4;

		finishScrollable(Tab.SPEEDRUNS, cx, y);
	}

	/** Split row: rename box (25 chars) + ON/OFF toggle + optional move arrows. */
	int addSplitRow(int cx, int y, String splitId, boolean movable, boolean toggleable) {
		final String id = splitId;
		EditBox nameBox = new NucleusUi.NEditBox(this.font, cx - 150, y, 168, 18,
			Component.literal("Split name"));
		nameBox.setMaxLength(25);
		nameBox.setValue(NucleusMod.SPEEDRUN.displayName(id));
		nameBox.setResponder(text -> NucleusMod.SPEEDRUN.setSplitName(id, text));
		nameBox.setTextColor(com.nucleus.SpeedrunStore.colorOf(id) | 0xFF000000);
		tip(nameBox, "Rename this split.");
		addRenderableWidget(nameBox);
		Button toggleButton;
		if (toggleable) {
			toggleButton = NucleusUi.NButton.create(toggleLabel(NucleusMod.SPEEDRUN.isEnabled(id)), btn -> {
				boolean next = !NucleusMod.SPEEDRUN.isEnabled(id);
				NucleusMod.SPEEDRUN.setEnabled(id, next);
				btn.setMessage(toggleLabel(next));
			}).pos(cx + 22, y).size(52, 20).build();
			tip(toggleButton, "Include this split in runs.");
		} else {
			toggleButton = NucleusUi.NButton.create(toggleLabel(true), btn -> {
			}).pos(cx + 22, y).size(52, 20).build();
			toggleButton.active = false;
			tip(toggleButton, "The final split is always on —\nwithout it a run could never finish.");
		}
		addRenderableWidget(toggleButton);
		if (movable) {
			Button upButton = NucleusUi.NButton.create(Component.literal("▲"), btn -> {
				NucleusMod.SPEEDRUN.moveUp(id);
				rebuildWidgets();
			}).pos(cx + 78, y).size(24, 20).build();
			tip(upButton, "Move split up.");
			addRenderableWidget(upButton);
			Button downButton = NucleusUi.NButton.create(Component.literal("▼"), btn -> {
				NucleusMod.SPEEDRUN.moveDown(id);
				rebuildWidgets();
			}).pos(cx + 106, y).size(24, 20).build();
			tip(downButton, "Move split down.");
			addRenderableWidget(downButton);
		}
		return y + 22;
	}

}
