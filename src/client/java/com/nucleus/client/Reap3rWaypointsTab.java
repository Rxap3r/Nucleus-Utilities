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
 * Waypoints tab of the config menu. One layer of the {@link Reap3rScreen}
 * chain: Reap3rTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- Reap3rScreen (navigation, input, saving).
 */
public abstract class Reap3rWaypointsTab extends Reap3rSpeedrunTab {
	Button removeLastKeybindButton;
	int moreCustomNoteY = -1;
	// Temple tab widgets
	Button keybindButton;
	// More tab widgets
	Button customKeybindButton;

	protected Reap3rWaypointsTab(Component title) {
		super(title);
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

}
