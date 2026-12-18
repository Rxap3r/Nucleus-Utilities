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
 * Widget builders for each config menu tab (Speedrun, Waypoints,
 * Features, Gambling, Sounds, Achievements). Middle layer of
 * {@link Reap3rScreen}; the shell above handles navigation,
 * scrolling, input and saving.
 */
public abstract class Reap3rTabs extends Reap3rAchievementsTab {
	protected Reap3rTabs(Component title) {
		super(title);
	}

	int catTempleY = -1;
	int catWaypointsCustomY = -1;
	Button color1Button;
	Button color2Button;
	Button color3Button;
	Button customColorButton;
	// More tab widgets
	Button customKeybindButton;
	Button divanChestColorButton;
	// Temple tab widgets
	Button keybindButton;
	boolean listeningForCustomKey = false;
	boolean listeningForKey = false;
	boolean listeningForRemoveLastKey = false;
	int moreCustomNoteY = -1;
	EditBox outlineBox;
	Button removeLastKeybindButton;
	int catAlertsY = -1;
	int catBalY = -1;
	int catGamblingY = -1;
	int catMiscY = -1;
	int catMobsY = -1;
	int catPlaybackY = -1;
	int catSafeY = -1;
	int catThemesY = -1;
	int catTriggersY = -1;
	int currentSection = 0;
	EditBox customPathBox;
	boolean listeningForQuickSpinKey = false;
	final java.util.Map<AbstractWidget, Integer> moreBaseY = new java.util.HashMap<>();
	int moreMaxScroll = 0;
	// Scroll state for the long tabs: content widgets keep base Y positions
	// and are shifted by moreScroll. They are drawn zoomed (see contentZoom)
	// inside a scissored viewport, so a row half past the edge is clipped
	// at the edge instead of vanishing. Offsets persist per tab.
	int moreScroll = 0;
	EditBox oddsFlawlessBox;
	EditBox oddsFragmentBox;
	EditBox oddsJaderaldBox;
	EditBox oddsMixtureBox;
	EditBox oddsPearlBox;
	Button quickSpinKeyButton;

	/** Scroll offset per section (key = sectionKey()). */
	final java.util.Map<Integer, Integer> scrollMemory = new java.util.HashMap<>();
	int sectionEnd = Integer.MAX_VALUE;
	int sectionShift = 0;

	/** Base-Y range of the shown section inside its tab, and how far it was lifted to the top. */
	int sectionStart = Integer.MIN_VALUE;
	EditBox soundIdBox;
	int soundPacksLabelY = -1;
	final java.util.Map<Button, NucleusTheme.Theme> themeSwatches = new java.util.IdentityHashMap<>();

	/** Misc: where the Themes label sits, and each theme button's colours (for its swatch). */
	int themesLabelY = -1;

	/**
	 * Hover hints, drawn by the screen itself (see drawTips) rather than
	 * vanilla's widget tooltips, which would land in the wrong place for
	 * zoomed content.
	 */
	final java.util.Map<AbstractWidget, Component> tips = new java.util.IdentityHashMap<>();

	static final int[] PALETTE = {
		0xFF55FFFF, // Aqua
		0xFF55FF55, // Green
		0xFFFFAA00, // Orange
		0xFFFF5555, // Red
		0xFFFFFF55, // Yellow
		0xFFFF55FF, // Pink
		0xFF5555FF, // Blue
		0xFFAA55FF, // Purple
		0xFFFFFFFF, // White
		0xFF00AAAA // Teal
	};

	static final String[] PALETTE_NAMES = {
		"Aqua", "Green", "Orange", "Red", "Yellow", "Pink", "Blue", "Purple", "White", "Teal"
	};

	/** Bottom row on every tab: unified mover next to Done. */
	void addDoneRow(int cx, int y) {
		Button moveButton = NucleusUi.NButton.create(Component.literal("Move GUI elements"), btn -> MoveHudScreen.open(this))
			.pos(cx - 155, y).size(150, 20).build();
		tip(moveButton, "Move and resize every HUD element.");
		addRenderableWidget(moveButton);
		addRenderableWidget(NucleusUi.NButton.create(Component.literal("Done"), btn -> saveAndClose())
			.pos(cx + 5, y).size(150, 20).build());
	}

	void buildAchievementsTab(int cx, int startY) {
		// Filter chips, section headers and cards are drawn in
		// extractRenderState (scissored viewport) and hit-tested in
		// mouseClicked off the same layout, so they can never drift apart.
		addDoneRow(cx, this.height - 40);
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

	static Component toggleLabel(boolean on) {
		return on ? Component.literal("ON").withColor(0x55FF55)
			: Component.literal("OFF").withColor(0xFF5555);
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

	void buildWaypointsTab(int cx, int startY) {
		int y = startY;
		int rowH = 22;

		// --- Jungle Temple ---
		catTempleY = y;
		y += 14;

		boolean auto = NucleusMod.CONFIG.templeAutoPlace;
		Button modeButton = NucleusUi.NButton.create(
			Component.literal("Waypoint mode: " + (auto ? "Automatic" : "Manual")), btn -> {
			boolean next = !NucleusMod.CONFIG.templeAutoPlace;
			NucleusMod.CONFIG.templeAutoPlace = next;
			Reap3rWaypoints.clearTemple();
			NucleusMod.CONFIG.save();
			rebuildWidgets();
		}).pos(cx - 150, y).size(300, 20).build();
		tip(modeButton, "Automatic finds both Door Guardians and places\nthe waypoints itself. Manual uses the hotkey\n(recommended, rule-safe).\nSwitching clears temple waypoints.");
		addRenderableWidget(modeButton);
		y += rowH;

		if (!auto) {
			// Hotkey row: rebind button + set-now + clear (Manual only)
			keybindButton = NucleusUi.NButton.create(keybindLabel(), btn -> {
				listeningForCustomKey = false;
				listeningForRemoveLastKey = false;
				listeningForKey = true;
			}).pos(cx - 150, y).size(150, 20).build();
			tip(keybindButton, "Key that captures the temple waypoints.");
			addRenderableWidget(keybindButton);
			Button setNowButton = NucleusUi.NButton.create(Component.literal("Set now"), btn -> {
				Minecraft client = Minecraft.getInstance();
				if (client.player != null) {
					Reap3rKeybinds.captureFromPlayer(client);
				}
			}).pos(cx + 5, y).size(70, 20).build();
			tip(setNowButton, "Capture the waypoints right now.");
			addRenderableWidget(setNowButton);
			Button clearButton = NucleusUi.NButton.create(Component.literal("Clear"), btn -> {
				Reap3rWaypoints.clear();
				Reap3rChat.chat(Minecraft.getInstance(), Component.literal("§b[RNU] §fWaypoints cleared."));
			}).pos(cx + 80, y).size(70, 20).build();
			tip(clearButton, "Remove all temple waypoints.");
			addRenderableWidget(clearButton);
			y += rowH;
		}

		NucleusUi.NToggle throughWallsBox = NucleusUi.NToggle.builder(Component.literal("Waypoints visible through walls"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.waypointsThroughWalls)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.waypointsThroughWalls = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(throughWallsBox, "See waypoints through blocks.");
		addRenderableWidget(throughWallsBox);
		y += rowH;

		NucleusUi.NToggle dimFarBox = NucleusUi.NToggle.builder(Component.literal("Dim waypoints out of etherwarp range"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.waypointDimBeyondEtherwarp)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.waypointDimBeyondEtherwarp = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(dimFarBox, "Waypoints further than 61 blocks\nrender darker.");
		addRenderableWidget(dimFarBox);
		y += rowH;

		y += 16; // extra room for the Outline thickness label above the field

		NucleusUi.NToggle textBox = NucleusUi.NToggle.builder(Component.literal("Waypoint text labels"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.waypointText)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.waypointText = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(textBox, "Show distance labels on waypoints.");
		addRenderableWidget(textBox);

		outlineBox = new NucleusUi.NEditBox(this.font, cx + 5, y, 145, 18, Component.literal("Outline width"));
		outlineBox.setMaxLength(4);
		outlineBox.setValue(String.valueOf(NucleusMod.CONFIG.waypointOutlineWidth));
		outlineBox.setHint(Component.literal("e.g. 3.0"));
		tip(outlineBox, "Thickness of the waypoint boxes.");
		addRenderableWidget(outlineBox);
		y += rowH;

		NucleusUi.NToggle linkBox = NucleusUi.NToggle.builder(Component.literal("Link jungle waypoints"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.templeLinkLines)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.templeLinkLines = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(linkBox, "Draws lines WP1 -> WP2 -> WP3.\nJungle Temple waypoints only, never custom ones.");
		addRenderableWidget(linkBox);
		y += rowH;

		NucleusUi.NToggle show1Box = NucleusUi.NToggle.builder(Component.literal("Show Waypoint 1 (+3,+8,+63)"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showWaypoint1)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showWaypoint1 = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(show1Box, "Show or hide waypoint 1.");
		addRenderableWidget(show1Box);
		y += rowH;

		NucleusUi.NToggle show2Box = NucleusUi.NToggle.builder(Component.literal("Show Waypoint 2 (+29,-32,+65)"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showWaypoint2)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showWaypoint2 = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(show2Box, "Show or hide waypoint 2.");
		addRenderableWidget(show2Box);
		y += rowH;

		NucleusUi.NToggle show3Box = NucleusUi.NToggle.builder(Component.literal("Show Waypoint 3 (+29,-32,+48)"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showWaypoint3)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showWaypoint3 = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(show3Box, "Show or hide waypoint 3.");
		addRenderableWidget(show3Box);
		y += rowH;

		color1Button = NucleusUi.NButton.create(colorButtonLabel(1, NucleusMod.CONFIG.waypoint1Color), btn -> cycleColor(1))
			.pos(cx - 150, y).size(145, 20).build();
		tip(color1Button, "Change waypoint 1's color.");
		addRenderableWidget(color1Button);
		color2Button = NucleusUi.NButton.create(colorButtonLabel(2, NucleusMod.CONFIG.waypoint2Color), btn -> cycleColor(2))
			.pos(cx + 5, y).size(145, 20).build();
		tip(color2Button, "Change waypoint 2's color.");
		addRenderableWidget(color2Button);
		y += rowH;

		color3Button = NucleusUi.NButton.create(colorButtonLabel(3, NucleusMod.CONFIG.waypoint3Color), btn -> cycleColor(3))
			.pos(cx - 150, y).size(300, 20).build();
		tip(color3Button, "Change waypoint 3's color.");
		addRenderableWidget(color3Button);
		y += rowH;

		// --- Custom waypoints (same line settings as above) ---
		catWaypointsCustomY = y;
		y += 14;

		// Full-width rebind so long key names never clip.
		customKeybindButton = NucleusUi.NButton.create(customKeybindLabel(), btn -> {
			listeningForKey = false;
			listeningForRemoveLastKey = false;
			listeningForCustomKey = true;
		}).pos(cx - 150, y).size(300, 20).build();
		tip(customKeybindButton, "Key that drops a waypoint at your feet.");
		addRenderableWidget(customKeybindButton);
		y += rowH;

		Button setCustomButton = NucleusUi.NButton.create(Component.literal("Set custom waypoint"), btn -> {
			Minecraft client = Minecraft.getInstance();
			if (client.player != null) {
				Reap3rKeybinds.captureCustomFromPlayer(client);
			}
		}).pos(cx - 150, y).size(145, 20).build();
		tip(setCustomButton, "Drop a waypoint where you stand.");
		addRenderableWidget(setCustomButton);

		NucleusUi.NToggle showCustomBox = NucleusUi.NToggle.builder(Component.literal("Show custom waypoints"), this.font)
			.pos(cx + 5, y).selected(NucleusMod.CONFIG.showCustomWaypoint)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showCustomWaypoint = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(showCustomBox, "Show your custom waypoints.");
		addRenderableWidget(showCustomBox);
		y += rowH;

		removeLastKeybindButton = NucleusUi.NButton.create(removeLastKeybindLabel(), btn -> {
			listeningForKey = false;
			listeningForCustomKey = false;
			listeningForRemoveLastKey = true;
		}).pos(cx - 150, y).size(300, 20).build();
		tip(removeLastKeybindButton, "Key that removes the newest waypoint.");
		addRenderableWidget(removeLastKeybindButton);
		y += rowH;

		Button removeLastButton = NucleusUi.NButton.create(Component.literal("Remove last waypoint"), btn -> {
			Minecraft client = Minecraft.getInstance();
			Reap3rKeybinds.removeLastCustom(client);
		}).pos(cx - 150, y).size(145, 20).build();
		tip(removeLastButton, "Remove the newest waypoint.");
		addRenderableWidget(removeLastButton);
		Button removeAllButton = NucleusUi.NButton.create(Component.literal("Remove all waypoints"), btn -> {
			Reap3rWaypoints.clearCustom();
			NucleusMod.CONFIG.save();
			Reap3rChat.chat(Minecraft.getInstance(), Component.literal("§b[RNU] §fCustom waypoints cleared."));
		}).pos(cx + 5, y).size(145, 20).build();
		tip(removeAllButton, "Remove all custom waypoints.");
		addRenderableWidget(removeAllButton);
		y += rowH;

		customColorButton = NucleusUi.NButton.create(customColorLabel(NucleusMod.CONFIG.customWaypointColor),
			btn -> cycleCustomColor())
			.pos(cx - 150, y).size(300, 20).build();
		tip(customColorButton, "Change the custom waypoint color.");
		addRenderableWidget(customColorButton);
		y += rowH;

		// Footnote for this section, drawn right above the next header.
		moreCustomNoteY = y;
		y += 14;

		Button exportButton = NucleusUi.NButton.create(Component.literal("Export waypoints"), btn -> {
			String data = Reap3rWaypoints.exportCustom();
			if (data.isEmpty()) {
				Reap3rChat.chat(Minecraft.getInstance(),
					Component.literal("§b[RNU] §7No custom waypoints to export."));
				return;
			}
			try {
				Minecraft.getInstance().keyboardHandler.setClipboard(data);
				Reap3rChat.chat(Minecraft.getInstance(), Component.literal(
					"§b[RNU] §fExported §e" + Reap3rWaypoints.customCount()
						+ " §fcustom waypoints to clipboard."));
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}).pos(cx - 150, y).size(145, 20).build();
		tip(exportButton, "Copies your current waypoint data to clipboard.");
		addRenderableWidget(exportButton);
		Button importButton = NucleusUi.NButton.create(Component.literal("Import waypoints"), btn -> {
			String data = null;
			try {
				data = Minecraft.getInstance().keyboardHandler.getClipboard();
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
			int n = Reap3rWaypoints.importCustom(data);
			if (n <= 0) {
				Reap3rChat.chat(Minecraft.getInstance(),
					Component.literal("§b[RNU] §7Clipboard has no waypoint data."));
			} else {
				Reap3rChat.chat(Minecraft.getInstance(), Component.literal(
					"§b[RNU] §fImported §e" + n + " §fcustom waypoints."));
			}
		}).pos(cx + 5, y).size(145, 20).build();
		tip(importButton, "Imports waypoints from your clipboard.");
		addRenderableWidget(importButton);
		y += rowH;

		NucleusUi.NToggle keepWpBox = NucleusUi.NToggle.builder(Component.literal("Keep waypoints when rejoining"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.keepWaypointsOnRejoin)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.keepWaypointsOnRejoin = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(keepWpBox, "Leaving a Hollows lobby saves its waypoints. Come\nback to the same lobby within a day (same server,\nmatching day clock) and they're put back.");
		addRenderableWidget(keepWpBox);
		y += rowH + 4;

		finishScrollable(Tab.WAYPOINTS, cx, y);
	}

	void buildFeaturesTab(int cx, int startY) {
		int y = startY;
		int rowH = 22;

		// --- Mines of Divan (tool solver + tools tracker) ---
		catMinesY = y;
		y += 14;

		NucleusUi.NToggle divanChestBox = NucleusUi.NToggle.builder(Component.literal("Divan chest locator"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanChestEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanChestEnabled = val;
				if (!val) {
					DivanDetectorSolver.clearSpots();
				}
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanChestBox, "Does math to find the position\nof MoD treasure chests!\nNo tracer, hides behind blocks (rule-safe).");
		addRenderableWidget(divanChestBox);
		y += rowH;

		NucleusUi.NToggle divanTextBox = NucleusUi.NToggle.builder(Component.literal("Chest distance text"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanChestText)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanChestText = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanTextBox, "Show distance labels on chests.");
		addRenderableWidget(divanTextBox);
		y += rowH;

		NucleusUi.NToggle divanMuteBox = NucleusUi.NToggle.builder(Component.literal("Mute metal detector"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanMuteDetector)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanMuteDetector = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanMuteBox, "Silences the detector harp ding\nwhile the detector is held.");
		addRenderableWidget(divanMuteBox);
		y += rowH;

		NucleusUi.NToggle scavengerBox = NucleusUi.NToggle.builder(Component.literal("Scavenger tracker"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.scavengerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.scavengerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(scavengerBox, "Tracks your mines of divan's tool farming performence");
		addRenderableWidget(scavengerBox);
		y += rowH;

		Button trackRateButton = NucleusUi.NButton.create(trackRateLabel(), btn -> {
			boolean next = !NucleusMod.CONFIG.scavengerSetsPerHour;
			NucleusMod.CONFIG.scavengerSetsPerHour = next;
			NucleusMod.CONFIG.save();
			btn.setMessage(trackRateLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(trackRateButton, "Tracker rate line counts tools or full sets per hour.");
		addRenderableWidget(trackRateButton);
		y += rowH;

		NucleusUi.NToggle rngdleBox = NucleusUi.NToggle.builder(Component.literal("RNGdle"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.rngdleEnabled = val;
				NucleusMod.CONFIG.save();
				rebuildWidgets();
			}).build();
		tip(rngdleBox, "Get a dopamine rush every 3 sets of tools\nto make tool grinding actually enjoyable!");
		addRenderableWidget(rngdleBox);
		y += rowH;

		if (NucleusMod.CONFIG.rngdleEnabled) {
			NucleusUi.NToggle rngdleDescBox = NucleusUi.NToggle.builder(Component.literal("RNGdle badge descriptions"), this.font)
				.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleShowDescriptions)
				.onValueChange((box, val) -> {
					NucleusMod.CONFIG.rngdleShowDescriptions = val;
					NucleusMod.CONFIG.save();
				}).build();
			tip(rngdleDescBox, "Shows a short description under\neach badge on the RNGdle card.");
			addRenderableWidget(rngdleDescBox);
			y += rowH;

			NucleusUi.NToggle rngdleShotBox = NucleusUi.NToggle.builder(Component.literal("RNGdle screenshot mythics"), this.font)
				.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleAutoScreenshot)
				.onValueChange((box, val) -> {
					NucleusMod.CONFIG.rngdleAutoScreenshot = val;
					NucleusMod.CONFIG.save();
				}).build();
			tip(rngdleShotBox, "Saves a screenshot on top 1%\n(Mythic) RNGdle rolls.");
			addRenderableWidget(rngdleShotBox);
			y += rowH;
		}

		// Best-rolls board, opened from here (only when enabled).
		if (NucleusMod.CONFIG.rngdleEnabled) {
			Button rngdleBestButton = NucleusUi.NButton.create(Component.literal("View best rolls"),
				btn -> RngdleBestScreen.open(this))
				.pos(cx - 150, y).size(300, 20).build();
			tip(rngdleBestButton, "Top 100 RNGdle rolls with\nbadge breakdowns.");
			addRenderableWidget(rngdleBestButton);
			y += rowH;
		}

		divanChestColorButton = NucleusUi.NButton.create(divanChestColorLabel(NucleusMod.CONFIG.divanChestColor),
			btn -> cycleDivanChestColor())
			.pos(cx - 150, y).size(300, 20).build();
		tip(divanChestColorButton, "Change the chest box color.");
		addRenderableWidget(divanChestColorButton);
		y += rowH;

		// --- Alerts ---
		catAlertsY = y;
		y += 14;

		NucleusUi.NToggle petAlertBox = NucleusUi.NToggle.builder(Component.literal("Wrong pet alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.petAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.petAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(petAlertBox, "Warns you when you're using the wrong pet, *Requires the Pet tab widget to work!");
		addRenderableWidget(petAlertBox);
		y += rowH;

		NucleusUi.NToggle lowToolsBox = NucleusUi.NToggle.builder(Component.literal("Low tools alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lowToolsAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lowToolsAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lowToolsBox, "Warns when you're low or out\nof scavenged tools.");
		addRenderableWidget(lowToolsBox);
		y += rowH;

		NucleusUi.NToggle badLobbyBox = NucleusUi.NToggle.builder(Component.literal("Bad lobby alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.badLobbyAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.badLobbyAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(badLobbyBox, "Warns when you warp into a Hollows lobby you were\nalready in, or one over 14 days old (day "
			+ BadLobbyAlert.OLD_DAY + "+).");
		addRenderableWidget(badLobbyBox);
		y += rowH;

		// --- Mob highlights ---
		catMobsY = y;
		y += 14;

		NucleusUi.NToggle mobBox = NucleusUi.NToggle.builder(Component.literal("Highlight NPC's"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.mobHighlightEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.mobHighlightEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(mobBox, "Highlights NPC's u give stuff to in Nucleus Runs.\nBoxes hide behind blocks (rule-safe).");
		addRenderableWidget(mobBox);
		y += rowH;

		Button mobClearButton = NucleusUi.NButton.create(Component.literal("Clear markers"), btn -> {
			MobMarkers.clear();
			Reap3rChat.chat(Minecraft.getInstance(), Component.literal("§b[RNU] §7Mob markers cleared."));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(mobClearButton, "Forget every recorded mob spot.");
		addRenderableWidget(mobClearButton);
		y += rowH;

		// --- Trackers and texts ---
		catBalY = y;
		y += 14;

		NucleusUi.NToggle lobbyDayBox = NucleusUi.NToggle.builder(Component.literal("Lobby day display"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lobbyDayEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lobbyDayEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lobbyDayBox, "Show the lobby day and time.");
		addRenderableWidget(lobbyDayBox);
		y += rowH;

		NucleusUi.NToggle balTimerBox = NucleusUi.NToggle.builder(Component.literal("Bal timer"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balTimerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balTimerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balTimerBox, "Countdown to the next Bal respawn.");
		addRenderableWidget(balTimerBox);
		NucleusUi.NToggle balDetectorBox = NucleusUi.NToggle.builder(Component.literal("Bal Detector"), this.font)
			.pos(cx + 5, y).selected(NucleusMod.CONFIG.balDetectorEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balDetectorEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balDetectorBox, (Component.literal(
			"A Bal detector that shows you extra information about the state of Bal. ")
			.append(Component.literal("WARNING : This could maybe be seen as an unfair advantage.").withColor(0xFF5555))));
		addRenderableWidget(balDetectorBox);
		y += rowH;

		NucleusUi.NToggle balPetBox = NucleusUi.NToggle.builder(Component.literal("Bal pet drop animation"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balPetAnimEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balPetAnimEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balPetBox, "Quick pop showing the rarity\nwhen you get a Bal pet drop.");
		addRenderableWidget(balPetBox);
		Button balPetTest = NucleusUi.NButton.create(Component.literal("Test"), btn -> {
			BalPetDrop.reset();
			BalPetDrop.start(Math.random() < 0.5);
			this.onClose();
		}).pos(cx + 5, y).size(145, 20).build();
		tip(balPetTest, "Preview the Bal pet drop animation.");
		addRenderableWidget(balPetTest);
		y += rowH;

		NucleusUi.NToggle terrorStacksBox = NucleusUi.NToggle.builder(Component.literal("Terror stacks overlay"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.terrorStacksEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.terrorStacksEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(terrorStacksBox, "Shows your Terror (Hydra Strike)\narmor stacks from the action bar.");
		addRenderableWidget(terrorStacksBox);
		y += rowH;

		IntSlider timerBgSlider = new IntSlider(cx - 150, y, 300, "Timer background", 0, 100,
			NucleusMod.CONFIG.timerBg, "%", v -> NucleusMod.CONFIG.timerBg = v);
		tip(timerBgSlider, "Background shade behind timer text.");
		addRenderableWidget(timerBgSlider);
		y += rowH;

		// --- Safe mode ---
		catSafeY = y;
		y += 14;

		NucleusUi.NToggle safeBox = NucleusUi.NToggle.builder(Component.literal("Safe mode"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.safeMode)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.safeMode = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(safeBox, "Blocks every /warp except /warp nucleus|cn.\nToggle with /reap3r safe.");
		addRenderableWidget(safeBox);
		y += rowH;

		NucleusUi.NToggle autoSafeBox = NucleusUi.NToggle.builder(Component.literal("Auto safe mode"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.autoSafeMode)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.autoSafeMode = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(autoSafeBox, "Turns safe mode on automatically after N\nfinished runs in the same lobby.");
		addRenderableWidget(autoSafeBox);
		y += rowH;

		IntSlider safeRunsSlider = new IntSlider(cx - 150, y, 300, "Runs in lobby",
			1, 20, NucleusMod.CONFIG.autoSafeModeRuns, v -> NucleusMod.CONFIG.autoSafeModeRuns = v);
		tip(safeRunsSlider, "Finished runs in one lobby before safe\nmode switches itself on.");
		addRenderableWidget(safeRunsSlider);
		y += rowH;

		// --- Misc ---
		catMiscY = y;
		y += 14;

		NucleusUi.NToggle reap3rEnabledBox = NucleusUi.NToggle.builder(Component.literal("Mod enabled"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.reap3rEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.reap3rEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(reap3rEnabledBox, "Master switch for the whole mod.");
		addRenderableWidget(reap3rEnabledBox);
		y += rowH;

		NucleusUi.NToggle quietBox = NucleusUi.NToggle.builder(Component.literal("Don't send chat messages"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.quietChat)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.quietChat = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(quietBox, "Stops the mod sending chat messages.");
		addRenderableWidget(quietBox);
		y += rowH;

		NucleusUi.NToggle tipsBox = NucleusUi.NToggle.builder(Component.literal("Show tips"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showTips)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showTips = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(tipsBox, "A random tip under this menu each time you open it.");
		addRenderableWidget(tipsBox);
		y += rowH;

		Button resetButton = NucleusUi.NButton.create(Component.literal("Reset to defaults"), btn ->
			ConfirmResetScreen.open(this)).pos(cx - 155, y).size(150, 20).build();
		tip(resetButton, "Restore default settings.");
		addRenderableWidget(resetButton);
		Button resetAchButton = NucleusUi.NButton.create(Component.literal("Reset achievements"), btn ->
			ConfirmResetScreen.open(this, ConfirmResetScreen.Mode.ACHIEVEMENTS)).pos(cx + 5, y).size(150, 20).build();
		tip(resetAchButton, "Lock every achievement again.");
		addRenderableWidget(resetAchButton);
		y += rowH + 4;

		// --- Themes (its own sidebar tab): unlocked by the share of achievements you have ---
		catThemesY = y;
		y += 14;
		themesLabelY = y;
		y += 13;
		themeSwatches.clear();
		int pct = NucleusTheme.achievementPct();
		NucleusTheme.Theme active = NucleusTheme.current();
		for (NucleusTheme.Theme th : NucleusTheme.THEMES) {
			final NucleusTheme.Theme theme = th;
			boolean open = NucleusTheme.unlocked(th);
			String label = th.name() + (th == active ? "  \u2714" : open ? "" : "  \u00a78" + th.unlockPct() + "%");
			NucleusUi.NButton b = NucleusUi.NButton.create(Component.literal(label), btn -> {
				NucleusTheme.select(theme);
				rebuildWidgets();
			}).pos(cx - 150, y).size(300, 20).accent(th.title()[0]).build();
			b.selected(th == active);
			b.active = open;
			tip(b, th.desc() + (open ? "" : "\nUnlocks at " + th.unlockPct() + "% of achievements (you have " + pct + "%)."));
			addRenderableWidget(b);
			themeSwatches.put(b, th);
			y += rowH;
		}
		y += 4;

		NucleusUi.NToggle seasonBox = NucleusUi.NToggle.builder(Component.literal("Seasonal effects"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.seasonalEffects)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.seasonalEffects = val;
				NucleusMod.CONFIG.save();
			}).build();
		NucleusSeason.Season today = NucleusSeason.today();
		StringBuilder seasonTip = new StringBuilder("Little extras on top of any theme, by date:");
		for (NucleusSeason.Season se : NucleusSeason.Season.values()) {
			if (se != NucleusSeason.Season.NONE) {
				seasonTip.append("\n").append(se == today ? "\u00a7a\u25b6 " : "\u00a77  ").append(se.label)
					.append(": \u00a78").append(se.desc);
			}
		}
		seasonTip.append("\n\u00a7r").append(today == NucleusSeason.Season.NONE ? "Nothing on right now."
			: "Now: " + today.label);
		tip(seasonBox, seasonTip.toString());
		addRenderableWidget(seasonBox);
		y += rowH + 6;

		NucleusUi.NToggle wheelFxBox = NucleusUi.NToggle.builder(Component.literal("Themed gambling visuals"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.themedWheelFx)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.themedWheelFx = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(wheelFxBox, "Dress the wheel animation in your theme: its colours,\ndrifting light bands, side glows and particles.\nOff: the plain dark backdrop.");
		addRenderableWidget(wheelFxBox);
		y += rowH + 6;

		// --- Gambling sound packs: same unlock shares as the themes ---
		soundPacksLabelY = y;
		y += 13;
		NucleusSoundPack.Pack activePack = NucleusSoundPack.current();
		for (NucleusSoundPack.Pack pk : NucleusSoundPack.PACKS) {
			final NucleusSoundPack.Pack pack = pk;
			boolean open = NucleusSoundPack.unlocked(pk);
			String label = pk.name() + (pk == activePack ? "  \u2714" : open ? "" : "  \u00a78" + pk.unlockPct() + "%");
			NucleusUi.NButton b = NucleusUi.NButton.create(Component.literal(label), btn -> {
				NucleusSoundPack.select(pack);
				NucleusSoundPack.preview(pack);
				rebuildWidgets();
			}).pos(cx - 150, y).size(300, 20).accent(NucleusSoundPack.accent(pk)).build();
			b.selected(pk == activePack);
			b.active = open;
			tip(b, pk.desc() + (open ? "\nClick to use it (plays a short preview)." : "\nUnlocks at " + pk.unlockPct()
				+ "% of achievements (you have " + NucleusTheme.achievementPct() + "%)."));
			addRenderableWidget(b);
			y += rowH;
		}

		finishScrollable(Tab.FEATURES, cx, y);
	}

	void buildGamblingTab(int cx, int startY) {
		int y = startY;
		int rowH = 22;

		// --- Gambling ---
		catGamblingY = y;
		y += 14;

		NucleusUi.NToggle gamblingBox = NucleusUi.NToggle.builder(Component.literal("Gambling animation"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.jackpotEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.jackpotEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(gamblingBox, "Play the wheel animation on rare drops.");
		addRenderableWidget(gamblingBox);
		y += rowH;

		quickSpinKeyButton = NucleusUi.NButton.create(quickSpinKeyLabel(), btn -> {
			listeningForKey = false;
			listeningForCustomKey = false;
			listeningForRemoveLastKey = false;
			listeningForQuickSpinKey = true;
			btn.setMessage(quickSpinKeyLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(quickSpinKeyButton, "Press while the wheel is spinning to jump it\nto its last second. Esc cancels rebinding.");
		addRenderableWidget(quickSpinKeyButton);
		y += rowH;

		IntSlider speedEarlySlider = new IntSlider(cx - 150, y, 300, "First part speed",
			50, 200, NucleusMod.CONFIG.jackpotSpeedEarlyPct, "%", v -> NucleusMod.CONFIG.jackpotSpeedEarlyPct = v);
		tip(speedEarlySlider, "Speed of the feature text, spin-power\nand luck stages. Higher is faster.\n100% is normal speed.");
		addRenderableWidget(speedEarlySlider);
		y += rowH;

		IntSlider speedWheelSlider = new IntSlider(cx - 150, y, 300, "Second part speed",
			50, 200, NucleusMod.CONFIG.jackpotSpeedWheelPct, "%", v -> NucleusMod.CONFIG.jackpotSpeedWheelPct = v);
		tip(speedWheelSlider, "Speed of the wheel spin.\nHigher is faster.\n100% is normal speed.");
		addRenderableWidget(speedWheelSlider);
		y += rowH;

		IntSlider speedCelebSlider = new IntSlider(cx - 150, y, 300, "Third part speed",
			50, 200, NucleusMod.CONFIG.jackpotSpeedCelebPct, "%", v -> NucleusMod.CONFIG.jackpotSpeedCelebPct = v);
		tip(speedCelebSlider, "Speed of the celebration screen.\nHigher is faster.\n100% is normal speed.");
		addRenderableWidget(speedCelebSlider);
		y += rowH;

		Button previewButton = NucleusUi.NButton.create(Component.literal(
				"Preview drop: " + JackpotAnimation.previewLabel(NucleusMod.CONFIG.jackpotPreview)), btn -> {
			String next = JackpotAnimation.nextPreview(NucleusMod.CONFIG.jackpotPreview);
			NucleusMod.CONFIG.jackpotPreview = next;
			NucleusMod.CONFIG.save();
			btn.setMessage(Component.literal(
				"Preview drop: " + JackpotAnimation.previewLabel(next)));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(previewButton, "Which drop the test animation shows.\nRandom gambles like the real thing.");
		addRenderableWidget(previewButton);
		y += rowH;

		Button testButton = NucleusUi.NButton.create(Component.literal("Test animation"), btn -> {
			// Out of the config first so the stage has the full screen.
			Minecraft.getInstance().gui.setScreen(null);
			JackpotAnimation.DropType shown =
				JackpotAnimation.startPreview(NucleusMod.CONFIG.jackpotPreview);
			Reap3rChat.chat(Minecraft.getInstance(), Component.literal(
				"§b[RNU] §7Spinning the wheel (" + shown.displayName + ")..."));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(testButton, "Preview the jackpot animation.");
		addRenderableWidget(testButton);
		y += rowH;

		y += 16; // room for the odds labels above the fields (label sits 12px above box)
		oddsJaderaldBox = oddsBox(cx - 150, y, NucleusMod.CONFIG.jackpotOddsJaderald, "Jaderald 1-in-N odds.");
		oddsFragmentBox = oddsBox(cx + 5, y, NucleusMod.CONFIG.jackpotOddsFragment, "Divan Fragment 1-in-N odds.");
		y += rowH;
		y += 16; // labels for the second row sit clear of the first boxes
		oddsMixtureBox = oddsBox(cx - 150, y, NucleusMod.CONFIG.jackpotOddsMixture, "Gemstone Mixture 1-in-N odds.");
		oddsFlawlessBox = oddsBox(cx + 5, y, NucleusMod.CONFIG.jackpotOddsFlawless, "Flawless Gemstone 1-in-N odds.");
		y += rowH;
		y += 16;
		oddsPearlBox = oddsBox(cx - 150, y, NucleusMod.CONFIG.jackpotOddsPearl,
			"Precious Pearl 1-in-N odds.\n1 = every pearl spins the wheel (the default).");
		y += rowH;

		IntSlider zoomSlider = new IntSlider(cx - 150, y, 300, "Zoom level",
			0, 100, NucleusMod.CONFIG.jackpotZoomPct, "%", v -> NucleusMod.CONFIG.jackpotZoomPct = v);
		tip(zoomSlider, "How hard the camera pushes in at the landing.\n0% turns the zoom off.");
		addRenderableWidget(zoomSlider);
		y += rowH;

		NucleusUi.NToggle hideBundleBox = NucleusUi.NToggle.builder(Component.literal("Hide bundle"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideBundle)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideBundle = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(hideBundleBox, "Black 3D box over the Nucleus while\nthe wheel spins, gone at the reveal.");
		addRenderableWidget(hideBundleBox);
		y += rowH + 4;

		finishScrollable(Tab.GAMBLING, cx, y);
	}

	/** Numeric 1-in-N field for one consolation lottery. */
	EditBox oddsBox(int x, int y, int initial, String tipText) {
		EditBox box = new NucleusUi.NEditBox(this.font, x, y, 145, 18, Component.literal("1 in N"));
		box.setMaxLength(7);
		box.setValue(String.valueOf(initial));
		box.setHint(Component.literal("e.g. 13"));
		tip(box, tipText);
		addRenderableWidget(box);
		return box;
	}

	void buildSoundsTab(int cx, int startY) {
		int y = startY;
		int rowH = 22;

		// --- Playback ---
		catPlaybackY = y;
		y += 14;

		Button soundToggleButton = NucleusUi.NButton.create(soundToggleLabel(), btn -> {
			boolean next = !NucleusMod.CONFIG.objectiveSoundOn;
			NucleusMod.CONFIG.objectiveSoundOn = next;
			NucleusMod.CONFIG.save();
			btn.setMessage(soundToggleLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(soundToggleButton, "Plays a sound whenever you complete an objective\nof the Nucleus Run. Example: give Professor Robot\nthe Precursor Apparatus or collect a crystal.");
		addRenderableWidget(soundToggleButton);
		y += rowH;

		IntSlider volumeSlider = new IntSlider(cx - 150, y, 300, "Sound volume", 0, 200,
			NucleusMod.CONFIG.objectiveSoundVolume, "%", v -> NucleusMod.CONFIG.objectiveSoundVolume = v);
		tip(volumeSlider, "How loud the objective sound plays.\nWith the bypass below ON, MC sliders are ignored.");
		addRenderableWidget(volumeSlider);
		y += rowH;

		NucleusUi.NToggle bypassBox = NucleusUi.NToggle.builder(Component.literal("Overwrite Minecraft sound menu"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.bypassMinecraftVolume)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.bypassMinecraftVolume = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(bypassBox, "ON: mod sounds ignore Minecraft's volume sliders\nand use only the mod's own sliders.\nOFF: sounds go through the vanilla mixer\n(Master and category sliders apply).\nCustom .wav files always play directly.");
		addRenderableWidget(bypassBox);
		y += rowH;

		IntSlider gamblingVolumeSlider = new IntSlider(cx - 150, y, 300, "Gambling animation volume", 0, 200,
			NucleusMod.CONFIG.jackpotVolume, "%", v -> NucleusMod.CONFIG.jackpotVolume = v);
		tip(gamblingVolumeSlider, "How loud the gambling animation sounds play.\nWith the bypass above ON, MC sliders are ignored.");
		addRenderableWidget(gamblingVolumeSlider);
		y += rowH;

		IntSlider rngdleVolumeSlider = new IntSlider(cx - 150, y, 300, "RNGdle dopamine volume", 0, 200,
			NucleusMod.CONFIG.rngdleVolume, "%", v -> NucleusMod.CONFIG.rngdleVolume = v);
		tip(rngdleVolumeSlider, "Reveal ticks and fanfare for the RNGdle full-set game.\n0% silences them.");
		addRenderableWidget(rngdleVolumeSlider);
		y += rowH;

		IntSlider achVolumeSlider = new IntSlider(cx - 150, y, 300, "Achievement unlock volume", 0, 200,
			NucleusMod.CONFIG.achievementVolume, "%", v -> NucleusMod.CONFIG.achievementVolume = v);
		tip(achVolumeSlider, "How loud the achievement unlock jingle plays.\nWith the bypass above ON, MC sliders are ignored.\n0% silences it.");
		addRenderableWidget(achVolumeSlider);
		y += rowH + 10; // room for the sound label above the field

		soundIdBox = new NucleusUi.NEditBox(this.font, cx - 150, y, 300, 18, Component.literal("Minecraft sound"));
		soundIdBox.setMaxLength(80);
		soundIdBox.setValue(NucleusMod.CONFIG.objectiveSoundId);
		soundIdBox.setHint(Component.literal("minecraft:block.bone_block.place"));
		tip(soundIdBox, "Any Minecraft sound, as its id.");
		addRenderableWidget(soundIdBox);
		y += rowH;

		NucleusUi.NToggle customBox = NucleusUi.NToggle.builder(Component.literal("Custom sound file"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.customSoundEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.customSoundEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(customBox, "Play a .wav file instead of a Minecraft sound.");
		addRenderableWidget(customBox);
		Button previewButton = NucleusUi.NButton.create(Component.literal("Preview"), btn ->
			ObjectiveSounds.preview()).pos(cx + 5, y).size(145, 20).build();
		tip(previewButton, "Hear the selected sound right now.");
		addRenderableWidget(previewButton);
		y += rowH;

		customPathBox = new NucleusUi.NEditBox(this.font, cx - 150, y, 145, 18, Component.literal("Sound file"));
		customPathBox.setMaxLength(260);
		customPathBox.setValue(NucleusMod.CONFIG.customSoundPath);
		customPathBox.setHint(Component.literal("C:\\...\\sound.wav"));
		tip(customPathBox, "Path to your .wav file.");
		addRenderableWidget(customPathBox);
		Button browseButton = NucleusUi.NButton.create(Component.literal("Browse..."), btn -> {
			String picked = ObjectiveSounds.browseWav();
			if (picked != null) {
				customPathBox.setValue(picked);
				NucleusMod.CONFIG.customSoundPath = picked;
				NucleusMod.CONFIG.customSoundEnabled = true;
				NucleusMod.CONFIG.save();
				Reap3rChat.chat(Minecraft.getInstance(), Component.literal(
					"§b[RNU] §7Custom sound set. Press Preview to hear it."));
			}
		}).pos(cx + 5, y).size(145, 20).build();
		tip(browseButton, "Pick a .wav file from your computer.");
		addRenderableWidget(browseButton);
		y += rowH;

		// --- Triggers (each one gateable, like the Speedruns tab) ---
		catTriggersY = y;
		y += 14;

		y = addTriggerRow(cx, y, "King Yolkar's stench", "yolkar",
			NucleusMod.CONFIG.soundYolkar,
			"Sound for the foul stench handover.");
		y = addTriggerRow(cx, y, "Apparatus delivered", "apparatus",
			NucleusMod.CONFIG.soundApparatus,
			"Sound for giving Robot the apparatus or parts.");
		y = addTriggerRow(cx, y, "Keeper tool returned", "tool",
			NucleusMod.CONFIG.soundTool,
			"Sound for each scavenged tool handover.");
		y = addTriggerRow(cx, y, "Jungle Key delivered", "key",
			NucleusMod.CONFIG.soundKey,
			"Sound for opening the Jungle Temple door.");
		y = addTriggerRow(cx, y, "Bal defeated", "bal",
			NucleusMod.CONFIG.soundBal,
			"Sound for the Bal kill.");
		y = addTriggerRow(cx, y, "Crystal obtained", "crystal",
			NucleusMod.CONFIG.soundCrystal,
			"Sound for picking up any of the 5 crystals.");
		y = addTriggerRow(cx, y, "Crystal placed", "place",
			NucleusMod.CONFIG.soundPlace,
			"Sound for each crystal placed in the Nucleus.");
		y = addTriggerRow(cx, y, "Divan treasure chest", "chest",
			NucleusMod.CONFIG.soundChest,
			"Sound for opening a Mines of Divan treasure chest.");

		finishScrollable(Tab.SOUNDS, cx, y);
	}

	/** One trigger row: a plain checkbox, one per sound element. */
	int addTriggerRow(int cx, int y, String label, String id,
		boolean initial, String tipText) {
		NucleusUi.NToggle box = NucleusUi.NToggle.builder(Component.literal(label), this.font)
			.pos(cx - 150, y).selected(initial)
			.onValueChange((b, val) -> {
				writeTrigger(id, val);
				NucleusMod.CONFIG.save();
			}).build();
		tip(box, tipText);
		addRenderableWidget(box);
		return y + 22;
	}

	static void writeTrigger(String id, boolean value) {
		switch (id) {
			case "yolkar" -> NucleusMod.CONFIG.soundYolkar = value;
			case "crystal" -> NucleusMod.CONFIG.soundCrystal = value;
			case "apparatus" -> NucleusMod.CONFIG.soundApparatus = value;
			case "tool" -> NucleusMod.CONFIG.soundTool = value;
			case "key" -> NucleusMod.CONFIG.soundKey = value;
			case "bal" -> NucleusMod.CONFIG.soundBal = value;
			case "place" -> NucleusMod.CONFIG.soundPlace = value;
			default -> NucleusMod.CONFIG.soundChest = value;
		}
	}
	static Component colorButtonLabel(int index, int color) {
		String name = colorName(color);
		int rgb = color & 0xFFFFFF;
		return Component.literal("Waypoint " + index + ": ")
			.append(Component.literal(name).withColor(rgb));
	}

	static Component customColorLabel(int color) {
		String name = colorName(color);
		int rgb = color & 0xFFFFFF;
		return Component.literal("Custom color: ")
			.append(Component.literal(name).withColor(rgb));
	}

	Component customKeybindLabel() {
		if (listeningForCustomKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Set waypoint hotkey: ").append(Reap3rKeybinds.customBoundKeyLabel());
	}

	void cycleColor(int index) {
		if (index == 1) {
			NucleusMod.CONFIG.waypoint1Color = nextColor(NucleusMod.CONFIG.waypoint1Color);
		} else if (index == 2) {
			NucleusMod.CONFIG.waypoint2Color = nextColor(NucleusMod.CONFIG.waypoint2Color);
		} else {
			NucleusMod.CONFIG.waypoint3Color = nextColor(NucleusMod.CONFIG.waypoint3Color);
		}
		NucleusMod.CONFIG.save();
		refreshColorButtons();
	}

	void cycleCustomColor() {
		NucleusMod.CONFIG.customWaypointColor = nextColor(NucleusMod.CONFIG.customWaypointColor);
		NucleusMod.CONFIG.save();
		refreshColorButtons();
	}

	void cycleDivanChestColor() {
		NucleusMod.CONFIG.divanChestColor = nextColor(NucleusMod.CONFIG.divanChestColor);
		NucleusMod.CONFIG.save();
		refreshColorButtons();
	}

	static Component divanChestColorLabel(int color) {
		String name = colorName(color);
		int rgb = color & 0xFFFFFF;
		return Component.literal("Chest color: ")
			.append(Component.literal(name).withColor(rgb));
	}

	/**
	 * Snapshot scrollable content (tab bar sits above contentTop, Done stays
	 * pinned below the viewport). Restores this tab's last scroll offset.
	 */
	void finishScrollable(Tab tab, int cx, int y) {
		int contentTop = CONTENT_TOP;
		// Each sidebar tab is one section of this tab: drop the widgets of
		// the other sections and lift this one to the top (its header is
		// the sidebar tab itself, so the in-page header is skipped).
		int[] hdrs = sectionHeaders(tab);
		sectionStart = Integer.MIN_VALUE;
		sectionEnd = Integer.MAX_VALUE;
		sectionShift = 0;
		if (hdrs.length > 0) {
			int idx = Math.max(0, Math.min(hdrs.length - 1, currentSection));
			currentSection = idx;
			sectionStart = hdrs[idx];
			sectionEnd = idx + 1 < hdrs.length ? hdrs[idx + 1] : Integer.MAX_VALUE;
			sectionShift = sectionStart + 14 - (contentTop + 4);
			for (var child : new java.util.ArrayList<>(this.children())) {
				if (child instanceof AbstractWidget aw && aw.getY() >= contentTop && aw.getX() >= contentX1
					&& (aw.getY() < sectionStart || aw.getY() >= sectionEnd)) {
					aw.visible = false;
					removeWidget(aw);
				}
			}
			if (sectionEnd != Integer.MAX_VALUE) {
				y = sectionEnd;
			}
		}
		moreScroll = scrollMemory.getOrDefault(sectionKey(), 0);
		int viewportBottom = moreViewportBottom();
		int contentBottom = y - sectionShift;
		for (var child : new java.util.ArrayList<>(this.children())) {
			// Only the content column scrolls: the sidebar tabs sit left of
			// the panel (and the top tab row above it) and never move.
			if (child instanceof AbstractWidget aw && aw.getY() >= contentTop && aw.getX() >= contentX1) {
				int base = aw.getY() - sectionShift;
				moreBaseY.put(aw, base);
				contentBottom = Math.max(contentBottom, base + aw.getHeight());
			}
		}
		moreMaxScroll = Math.max(0, contentBottom - viewportBottom);
		moreScroll = Math.min(Math.max(0, moreScroll), moreMaxScroll);

		addDoneRow(cx, this.height - 40);
		applyMoreScroll();
	}

	Component keybindLabel() {
		if (listeningForKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Hotkey: ").append(Reap3rKeybinds.boundKeyLabel());
	}

	Component removeLastKeybindLabel() {
		if (listeningForRemoveLastKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Remove last waypoint hotkey: ").append(Reap3rKeybinds.removeLastBoundKeyLabel());
	}

	void saveAndClose() {
		try {
			if (outlineBox != null) {
				float w = Float.parseFloat(outlineBox.getValue().trim());
				if (w >= 0.5f && w <= 10.0f) {
					NucleusMod.CONFIG.waypointOutlineWidth = w;
				}
			}
		} catch (NumberFormatException ignored) {
		}
		try {
			if (oddsJaderaldBox != null) {
				NucleusMod.CONFIG.jackpotOddsJaderald = parseOdds(oddsJaderaldBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsJaderald);
			}
			if (oddsFragmentBox != null) {
				NucleusMod.CONFIG.jackpotOddsFragment = parseOdds(oddsFragmentBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsFragment);
			}
			if (oddsMixtureBox != null) {
				NucleusMod.CONFIG.jackpotOddsMixture = parseOdds(oddsMixtureBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsMixture);
			}
			if (oddsFlawlessBox != null) {
				NucleusMod.CONFIG.jackpotOddsFlawless = parseOdds(oddsFlawlessBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsFlawless);
			}
			if (oddsPearlBox != null) {
				NucleusMod.CONFIG.jackpotOddsPearl = parseOdds(oddsPearlBox.getValue(),
					NucleusMod.CONFIG.jackpotOddsPearl);
			}
		} catch (NumberFormatException ignored) {
		}
		if (soundIdBox != null) {
			String id = soundIdBox.getValue().trim();
			if (!id.isEmpty() && id.length() <= 80) {
				NucleusMod.CONFIG.objectiveSoundId = id;
			}
		}
		if (customPathBox != null) {
			String path = customPathBox.getValue().trim();
			if (path.length() <= 260) {
				NucleusMod.CONFIG.customSoundPath = path;
			}
		}
		NucleusMod.CONFIG.save();
		Minecraft.getInstance().gui.setScreen(null);
	}

	/** Short hover hint for a config widget. */
	void tip(AbstractWidget w, String text) {
		tip(w, Component.literal(text));
	}

	void tip(AbstractWidget w, Component text) {
		if (w != null && text != null) {
			tips.put(w, text);
		}
	}

	static Component trackRateLabel() {
		return Component.literal("Track in: "
			+ (NucleusMod.CONFIG.scavengerSetsPerHour ? "sets of tools" : "tools"));
	}

	int catMinesY = -1;

	void applyMoreScroll() {
		int viewportBottom = moreViewportBottom();
		for (var entry : moreBaseY.entrySet()) {
			AbstractWidget w = entry.getKey();
			int y = entry.getValue() - moreScroll;
			w.setY(y);
			// Anything touching the viewport stays live; the scissor clips
			// the part that hangs over the edge.
			w.visible = y + w.getHeight() > CONTENT_TOP && y < viewportBottom;
		}
	}

	static String colorName(int argb) {
		for (int i = 0; i < PALETTE.length; i++) {
			if (PALETTE[i] == argb) {
				return PALETTE_NAMES[i];
			}
		}
		return "Custom";
	}

	/** Viewport bottom in content (virtual) space: the zoom shows less content per screen. */
	int moreViewportBottom() {
		return CONTENT_TOP + (int) Math.floor((screenViewportBottom() - CONTENT_TOP) / zoomNow());
	}

	static int nextColor(int current) {
		for (int i = 0; i < PALETTE.length; i++) {
			if (PALETTE[i] == current) {
				return PALETTE[(i + 1) % PALETTE.length];
			}
		}
		return PALETTE[0];
	}

	Component quickSpinKeyLabel() {
		if (listeningForQuickSpinKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Quick-spin hotkey: ").append(Reap3rKeybinds.quickSpinBoundKeyLabel());
	}

	void refreshColorButtons() {
		if (color1Button != null) {
			color1Button.setMessage(colorButtonLabel(1, NucleusMod.CONFIG.waypoint1Color));
		}
		if (color2Button != null) {
			color2Button.setMessage(colorButtonLabel(2, NucleusMod.CONFIG.waypoint2Color));
		}
		if (color3Button != null) {
			color3Button.setMessage(colorButtonLabel(3, NucleusMod.CONFIG.waypoint3Color));
		}
		if (customColorButton != null) {
			customColorButton.setMessage(customColorLabel(NucleusMod.CONFIG.customWaypointColor));
		}
		if (divanChestColorButton != null) {
			divanChestColorButton.setMessage(divanChestColorLabel(NucleusMod.CONFIG.divanChestColor));
		}
	}

	/** Section header Ys of a tab, in sidebar order (filled while the tab builds). */
	int[] sectionHeaders(Tab tab) {
		return switch (tab) {
			case FEATURES -> new int[] { catMinesY, catAlertsY, catMobsY, catBalY, catSafeY, catMiscY, catThemesY };
			case WAYPOINTS -> new int[] { catTempleY, catWaypointsCustomY };
			case GAMBLING -> new int[] { catGamblingY };
			case SOUNDS -> new int[] { catPlaybackY, catTriggersY };
			default -> new int[0];
		};
	}

	int sectionKey() {
		return currentTab.ordinal() * 32 + currentSection;
	}

	static Component soundToggleLabel() {
		boolean on = NucleusMod.CONFIG.objectiveSoundOn;
		return Component.literal("Play sound on objective completion: ")
			.append(toggleLabel(on));
	}

	/** Parses a 1-in-N odds field, falling back on bad input. */
	static int parseOdds(String raw, int fallback) {
		try {
			int v = Integer.parseInt(raw.trim());
			if (v >= 1 && v <= 1000000) {
				return v;
			}
		} catch (NumberFormatException ignored) {
		}
		return fallback;
	}

	/** Screen-space bottom of the scrolling viewport. */
	int screenViewportBottom() {
		return this.height - 48;
	}

	float zoomNow() {
		return zoomed() ? contentZoom : 1f;
	}

	boolean zoomed() {
		return scrollable(currentTab);
	}

	static boolean scrollable(Tab tab) {
		return tab == Tab.FEATURES || tab == Tab.WAYPOINTS || tab == Tab.GAMBLING || tab == Tab.SOUNDS
			|| tab == Tab.SPEEDRUNS;
	}

}
