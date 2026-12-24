package com.nucleus.client.settings;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import com.nucleus.NucleusMod;
import com.nucleus.client.ModKeybinds;
import com.nucleus.client.runs.SpeedrunManager;
import com.nucleus.client.ui.UiKit;
import com.nucleus.client.runs.RunHistoryScreen;

/**
 * Section builder for the Run timer. One layer of the {@link SettingsScreen}
 * chain: SettingsTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- SettingsScreen (navigation, input, saving).
 */
public abstract class SpeedrunTab extends SettingsTabs {

	protected SpeedrunTab(Component title) {
		super(title);
	}

	/** Run tab, "Run timer". */
	int buildRunTimerSection(int cx, int y) {
		int rowH = 22;
		catRunY = y;
		y += 14;

		UiKit.NToggle timerBox = UiKit.NToggle.builder(Component.literal("Run timer"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.speedrunEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.speedrunEnabled = val;
				if (!val) {
					SpeedrunManager.stopTimer();
				}
				NucleusMod.CONFIG.save();
			}).build();
		tip(timerBox, "Times every Nucleus run from your first crystal\npickup to the 5th placement, with a split per step\n(egg and crystals). Switch splits on or off\nbelow; the final \"Place\" split always stays on.");
		addRenderableWidget(timerBox);
		y += rowH;
		y = keyRow(cx, y, ModKeybinds.START_TIMER, "Key that starts (or restarts) the run timer.");

		UiKit.NToggle autoSplitsBox = UiKit.NToggle.builder(Component.literal("Automatic splits"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.autoSplits)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.autoSplits = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(autoSplitsBox, "Splits count in whatever order you do them, and\nthe list below is re-sorted to your last run's\nroute after every run. Off: splits only count in\nthe exact order below.");
		addRenderableWidget(autoSplitsBox);
		y += rowH;

		UiKit.NToggle splitsHudBox = UiKit.NToggle.builder(Component.literal("Show splits on screen"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showSplitsHud)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showSplitsHud = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(splitsHudBox, "Lists every split under the run timer: its time\nand +/- against your best run (green = ahead).\nMoves with the timer (Move GUI elements).");
		addRenderableWidget(splitsHudBox);
		y += rowH;

		UiKit.NToggle firstBox = UiKit.NToggle.builder(Component.literal("Add time for the first crystal"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.firstCrystalTime)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.firstCrystalTime = val;
				NucleusMod.CONFIG.save();
				if (NucleusMod.SPEEDRUN.useFirstTimes(val)) {
					NucleusMod.SPEEDRUN.save();
				}
			}).build();
		tip(firstBox, "The timer starts when you pick up your first\ncrystal. This adds what that crystal usually\ntakes you, once 3 runs had it later on.\nUntil then: Amethyst and Sapphire 0:25, Amber\nand Topaz 0:30, Jade 0:20 plus your tools.\nRuns with and without it have their own bests.");
		addRenderableWidget(firstBox);
		y += rowH;

		UiKit.NToggle withToolsBox = UiKit.NToggle.builder(Component.literal(SettingNames.TIMES_WITH_TOOLS), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.runTimesWithTools)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.runTimesWithTools = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(withToolsBox, "Run History and the finish line show each run\nwith one tool set's farming time added (Time\nper tool set in the Mines of Divan settings,\nor your measured average). Each run keeps the\nset time it was saved with, so a slower set\nlater doesn't change older runs. Tools farmed\nduring a run aren't added again. The timer and\nbest times stay the run alone. Also a button\nin Run History.");
		addRenderableWidget(withToolsBox);
		y += rowH;

		boolean before = "before".equals(NucleusMod.CONFIG.runToolTime);
		dropdownButton(cx - 150, y, 300, "runToolTime", Component.literal(SettingNames.with(SettingNames.TOOL_FARMING,
			before ? SettingNames.BEFOREHAND : SettingNames.DURING_RUN)),
			"When you farm the Scavenged tools for a run.\nBeforehand: your Time per tool set (Mines of\nDivan settings, or your measured average) is\nadded to the timer at the Jade Crystal.\nRuns with that time are marked in Run History\nand have their own best time.");
		y += rowH;
		y = dropdownList(cx, y, "runToolTime", java.util.List.of(
			new Choice("before", Component.literal(SettingNames.BEFOREHAND), SettingNames.BEFOREHAND_TIP),
			new Choice("during", Component.literal(SettingNames.DURING_RUN), SettingNames.DURING_RUN_TIP)),
			NucleusMod.CONFIG.runToolTime, v -> NucleusMod.CONFIG.runToolTime = v);

		subLabel(y + 3, "Splits");
		y += 16;
		for (String id : new java.util.ArrayList<>(NucleusMod.SPEEDRUN.order)) {
			y = addSplitRow(cx, y, id, true, true);
		}

		// Locked "place all crystals" split: always last, no move buttons,
		// no toggle.
		y = addSplitRow(cx, y, "place", false, false);

		Button skipButton = UiKit.NButton.create(Component.literal("Skip split"), btn -> SpeedrunManager.skipSplit())
			.pos(cx - 150, y).size(145, 20).build();
		tip(skipButton, "Skip the split you're on, for example\nif the mod missed it.");
		addRenderableWidget(skipButton);
		Button resetRunButton = UiKit.NButton.create(Component.literal("Reset run"), btn -> {
			SpeedrunManager.resetRun();
			rebuildWidgets();
		}).pos(cx + 5, y).size(145, 20).build();
		tip(resetRunButton, "Cancel the current run. It won't be saved.");
		addRenderableWidget(resetRunButton);
		y += rowH;

		Button historyButton = UiKit.NButton.create(Component.literal("Run History..."), btn -> RunHistoryScreen.open(this))
			.pos(cx - 150, y).size(145, 20).build();
		tip(historyButton, "Every run you've finished: fastest,\nmost profitable, splits and bundle loot.\nAlso: /nut runs");
		addRenderableWidget(historyButton);
		y += rowH + 4;

		return y;
	}

	/** Leaving the Hollows rule and the lobby summary (Run settings page). */
	int buildLeaveRows(int cx, int y) {
		int rowH = 22;
		dropdownButton(cx - 150, y, 300, "leaveRule", leaveLabel(), "What happens to a run when you leave the Crystal\nHollows (warp out, lobby change, disconnect).");
		y += rowH;
		y = dropdownList(cx, y, "leaveRule", java.util.List.of(
			new Choice("1", Component.literal("Keep timing for 1 min"),
				"The clock runs on; the run ends if you're\nnot back within 1 minute."),
			new Choice("2", Component.literal("Pause for 1 min"),
				"The clock stops while you're away; the run\nends if you're not back within 1 minute."),
			new Choice("0", Component.literal("End the run"), "It ends right away, not saved.")),
			String.valueOf(NucleusMod.CONFIG.runLeaveRule), v -> NucleusMod.CONFIG.runLeaveRule = Integer.parseInt(v));

		UiKit.NToggle lobbySummaryBox = UiKit.NToggle.builder(Component.literal("Lobby summary on leave"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lobbySummary)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lobbySummary = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lobbySummaryBox, "Prints average, fastest and runs/hour\nwhen leaving a lobby with 2+ runs.\nCheck anytime with /nut lobby.");
		addRenderableWidget(lobbySummaryBox);
		y += rowH;

		return y;
	}

	static Component leaveLabel() {
		return Component.literal("Leaving the Hollows: " + switch (NucleusMod.CONFIG.runLeaveRule) {
			case 0 -> "end the run";
			case 2 -> "pause for 1 min";
			default -> "keep timing for 1 min";
		});
	}

	/** Split row: rename box (25 chars) + ON/OFF toggle + optional move arrows. */
	int addSplitRow(int cx, int y, String splitId, boolean movable, boolean toggleable) {
		final String id = splitId;
		EditBox nameBox = new UiKit.NEditBox(this.font, cx - 150, y, 168, 18,
			Component.literal("Split name"));
		nameBox.setMaxLength(25);
		nameBox.setValue(NucleusMod.SPEEDRUN.displayName(id));
		nameBox.setResponder(text -> NucleusMod.SPEEDRUN.setSplitName(id, text));
		nameBox.setTextColor(com.nucleus.SpeedrunStore.colorOf(id) | 0xFF000000);
		tip(nameBox, "Name of this split (shown in the HUD\nand Run History).");
		addRenderableWidget(nameBox);
		Button toggleButton;
		if (toggleable) {
			toggleButton = UiKit.NButton.create(toggleLabel(NucleusMod.SPEEDRUN.isEnabled(id)), btn -> {
				boolean next = !NucleusMod.SPEEDRUN.isEnabled(id);
				NucleusMod.SPEEDRUN.setEnabled(id, next);
				btn.setMessage(toggleLabel(next));
			}).pos(cx + 22, y).size(52, 20).build();
			tip(toggleButton, "Include this split in runs.");
		} else {
			toggleButton = UiKit.NButton.create(toggleLabel(true), btn -> {
			}).pos(cx + 22, y).size(52, 20).build();
			toggleButton.active = false;
			tip(toggleButton, "The final split is always on —\nwithout it a run could never finish.");
		}
		addRenderableWidget(toggleButton);
		if (movable) {
			Button upButton = UiKit.NButton.create(Component.literal("▲"), btn -> {
				NucleusMod.SPEEDRUN.moveUp(id);
				rebuildWidgets();
			}).pos(cx + 78, y).size(24, 20).build();
			tip(upButton, "Move split up.");
			addRenderableWidget(upButton);
			Button downButton = UiKit.NButton.create(Component.literal("▼"), btn -> {
				NucleusMod.SPEEDRUN.moveDown(id);
				rebuildWidgets();
			}).pos(cx + 106, y).size(24, 20).build();
			tip(downButton, "Move split down.");
			addRenderableWidget(downButton);
		}
		return y + 22;
	}

}
