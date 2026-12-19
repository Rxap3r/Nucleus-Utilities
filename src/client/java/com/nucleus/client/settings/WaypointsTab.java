package com.nucleus.client.settings;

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
import com.nucleus.client.ModChat;
import com.nucleus.client.ModKeybinds;
import com.nucleus.client.ui.UiKit;
import com.nucleus.client.waypoints.Waypoints;

/**
 * Section builders for Jungle Temple and Custom waypoints. One layer of the {@link SettingsScreen}
 * chain: SettingsTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- SettingsScreen (navigation, input, saving).
 */
public abstract class WaypointsTab extends SpeedrunTab {
	Button removeLastKeybindButton;
	// Temple tab widgets
	Button keybindButton;
	// More tab widgets
	Button customKeybindButton;

	protected WaypointsTab(Component title) {
		super(title);
	}

	/** Crystals page, Amethyst tab: the Jungle Temple waypoints. */
	int buildTempleRows(int cx, int y) {
		int rowH = 22;

		boolean auto = NucleusMod.CONFIG.templeAutoPlace;
		Button modeButton = UiKit.NButton.create(
			Component.literal("Waypoint mode: " + (auto ? "Automatic" : "Manual")), btn -> {
			boolean next = !NucleusMod.CONFIG.templeAutoPlace;
			NucleusMod.CONFIG.templeAutoPlace = next;
			Waypoints.clearTemple();
			NucleusMod.CONFIG.save();
			rebuildWidgets();
		}).pos(cx - 150, y).size(300, 20).build();
		tip(modeButton, "Automatic finds both Door Guardians and places\nthe waypoints itself. Manual uses the hotkey\n(recommended, rule-safe).\nSwitching clears temple waypoints.");
		addRenderableWidget(modeButton);
		y += rowH;

		if (!auto) {
			// Hotkey row: rebind button + set-now + clear (Manual only)
			keybindButton = UiKit.NButton.create(keybindLabel(), btn -> {
				listeningForCustomKey = false;
				listeningForRemoveLastKey = false;
				listeningForKey = true;
			}).pos(cx - 150, y).size(150, 20).build();
			tip(keybindButton, "Key that captures the temple waypoints.");
			addRenderableWidget(keybindButton);
			Button setNowButton = UiKit.NButton.create(Component.literal("Set now"), btn -> {
				Minecraft client = Minecraft.getInstance();
				if (client.player != null) {
					ModKeybinds.captureFromPlayer(client);
				}
			}).pos(cx + 5, y).size(70, 20).build();
			tip(setNowButton, "Capture the waypoints right now.");
			addRenderableWidget(setNowButton);
			Button clearButton = UiKit.NButton.create(Component.literal("Clear"), btn -> {
				Waypoints.clear();
				ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §fWaypoints cleared."));
			}).pos(cx + 80, y).size(70, 20).build();
			tip(clearButton, "Remove all temple waypoints.");
			addRenderableWidget(clearButton);
			y += rowH;
		}

		UiKit.NToggle linkBox = UiKit.NToggle.builder(Component.literal("Link jungle waypoints"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.templeLinkLines)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.templeLinkLines = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(linkBox, "Draws lines WP1 -> WP2 -> WP3.\nJungle Temple waypoints only, never custom ones.");
		addRenderableWidget(linkBox);
		y += rowH;

		UiKit.NToggle show1Box = UiKit.NToggle.builder(Component.literal("Show Waypoint 1 (+3,+8,+63)"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showWaypoint1)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showWaypoint1 = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(show1Box, "Show or hide waypoint 1.");
		addRenderableWidget(show1Box);
		y += rowH;

		UiKit.NToggle show2Box = UiKit.NToggle.builder(Component.literal("Show Waypoint 2 (+29,-32,+65)"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showWaypoint2)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showWaypoint2 = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(show2Box, "Show or hide waypoint 2.");
		addRenderableWidget(show2Box);
		y += rowH;

		UiKit.NToggle show3Box = UiKit.NToggle.builder(Component.literal("Show Waypoint 3 (+29,-32,+48)"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showWaypoint3)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showWaypoint3 = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(show3Box, "Show or hide waypoint 3.");
		addRenderableWidget(show3Box);
		y += rowH;

		color1Button = dropdownButton(cx - 150, y, 145, "wp1Color",
			colorButtonLabel(1, NucleusMod.CONFIG.waypoint1Color), "Change waypoint 1's color.");
		color2Button = dropdownButton(cx + 5, y, 145, "wp2Color",
			colorButtonLabel(2, NucleusMod.CONFIG.waypoint2Color), "Change waypoint 2's color.");
		y += rowH;
		y = dropdownList(cx, y, "wp1Color", colorChoices(), String.valueOf(NucleusMod.CONFIG.waypoint1Color),
			v -> NucleusMod.CONFIG.waypoint1Color = Integer.parseInt(v));
		y = dropdownList(cx, y, "wp2Color", colorChoices(), String.valueOf(NucleusMod.CONFIG.waypoint2Color),
			v -> NucleusMod.CONFIG.waypoint2Color = Integer.parseInt(v));
		color3Button = dropdownButton(cx - 150, y, 300, "wp3Color",
			colorButtonLabel(3, NucleusMod.CONFIG.waypoint3Color), "Change waypoint 3's color.");
		y += rowH;
		y = dropdownList(cx, y, "wp3Color", colorChoices(), String.valueOf(NucleusMod.CONFIG.waypoint3Color),
			v -> NucleusMod.CONFIG.waypoint3Color = Integer.parseInt(v));

		subLabel(y, "Run-step sounds");
		y += 13;
		y = addTriggerRow(cx, y, "Jungle Key delivered", "key",
			NucleusMod.CONFIG.soundKey,
			"Sound for opening the Jungle Temple door.");

		return y;
	}

	/** Hollows tab, "Waypoints": your own waypoints, then how every waypoint looks. */
	int buildCustomWaypointsSection(int cx, int y) {
		int rowH = 22;
		catWaypointsCustomY = y;
		y += 14;

		subLabel(y, "Place and remove (marks where you stand)");
		y += 13;
		// Full-width rebind so long key names never clip.
		customKeybindButton = UiKit.NButton.create(customKeybindLabel(), btn -> {
			listeningForKey = false;
			listeningForRemoveLastKey = false;
			listeningForCustomKey = true;
		}).pos(cx - 150, y).size(300, 20).build();
		tip(customKeybindButton, "Click, then press a key: that key places a\nwaypoint where you stand, while you play.");
		addRenderableWidget(customKeybindButton);
		y += rowH;
		removeLastKeybindButton = UiKit.NButton.create(removeLastKeybindLabel(), btn -> {
			listeningForKey = false;
			listeningForCustomKey = false;
			listeningForRemoveLastKey = true;
		}).pos(cx - 150, y).size(300, 20).build();
		tip(removeLastKeybindButton, "Click, then press a key: that key removes\nthe waypoint you placed last.");
		addRenderableWidget(removeLastKeybindButton);
		y += rowH;
		Button setCustomButton = UiKit.NButton.create(Component.literal("Place one here"), btn -> {
			Minecraft client = Minecraft.getInstance();
			if (client.player != null) {
				ModKeybinds.captureCustomFromPlayer(client);
			}
		}).pos(cx - 150, y).size(145, 20).build();
		tip(setCustomButton, "Marks the block you stand on, in this\nlobby: a route stop, a vein, a shortcut.\nShows as a box with its distance.");
		addRenderableWidget(setCustomButton);
		Button removeLastButton = UiKit.NButton.create(Component.literal("Remove last waypoint"), btn -> {
			Minecraft client = Minecraft.getInstance();
			ModKeybinds.removeLastCustom(client);
		}).pos(cx + 5, y).size(145, 20).build();
		tip(removeLastButton, "Removes the waypoint you placed last.");
		addRenderableWidget(removeLastButton);
		y += rowH;
		Button removeAllButton = UiKit.NButton.create(Component.literal("Remove all waypoints"), btn -> {
			Waypoints.clearCustom();
			NucleusMod.CONFIG.save();
			ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §fCustom waypoints cleared."));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(removeAllButton, "Remove all custom waypoints.");
		addRenderableWidget(removeAllButton);
		y += rowH + 4;
		subLabel(y, "Show");
		y += 13;
		UiKit.NToggle showCustomBox = UiKit.NToggle.builder(Component.literal("Show custom waypoints"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showCustomWaypoint)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showCustomWaypoint = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(showCustomBox, "Show the waypoints you placed. Off: they\nstay saved but hidden.");
		addRenderableWidget(showCustomBox);
		y += rowH;
		customColorButton = dropdownButton(cx - 150, y, 300, "customColor",
			customColorLabel(NucleusMod.CONFIG.customWaypointColor), "Change the custom waypoint color.");
		y += rowH;
		y = dropdownList(cx, y, "customColor", colorChoices(), String.valueOf(NucleusMod.CONFIG.customWaypointColor),
			v -> NucleusMod.CONFIG.customWaypointColor = Integer.parseInt(v));
		UiKit.NToggle keepWpBox = UiKit.NToggle.builder(Component.literal("Keep waypoints when rejoining"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.keepWaypointsOnRejoin)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.keepWaypointsOnRejoin = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(keepWpBox, "Leaving a Hollows lobby saves its\nwaypoints. Come back to the same lobby\nwithin a day and they're put back.");
		addRenderableWidget(keepWpBox);
		y += rowH + 4;
		subLabel(y, "Share with friends (copy as text)");
		y += 13;
		Button exportButton = UiKit.NButton.create(Component.literal("Export waypoints"), btn -> {
			String data = Waypoints.exportCustom();
			if (data.isEmpty()) {
				ModChat.chat(Minecraft.getInstance(),
					Component.literal("§b[NUT] §7No custom waypoints to export."));
				return;
			}
			try {
				Minecraft.getInstance().keyboardHandler.setClipboard(data);
				ModChat.chat(Minecraft.getInstance(), Component.literal(
					"§b[NUT] §fExported §e" + Waypoints.customCount()
						+ " §fcustom waypoints to clipboard."));
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}).pos(cx - 150, y).size(145, 20).build();
		tip(exportButton, "Copies your waypoints as text, to\npaste in chat or Discord for a friend.");
		addRenderableWidget(exportButton);
		Button importButton = UiKit.NButton.create(Component.literal("Import waypoints"), btn -> {
			String data = null;
			try {
				data = Minecraft.getInstance().keyboardHandler.getClipboard();
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
			int n = Waypoints.importCustom(data);
			if (n <= 0) {
				ModChat.chat(Minecraft.getInstance(),
					Component.literal("§b[NUT] §7Clipboard has no waypoint data."));
			} else {
				ModChat.chat(Minecraft.getInstance(), Component.literal(
					"§b[NUT] §fImported §e" + n + " §fcustom waypoints."));
			}
		}).pos(cx + 5, y).size(145, 20).build();
		tip(importButton, "Adds the waypoints a friend shared: copy\ntheir text first, then press this.");
		addRenderableWidget(importButton);
		y += rowH;
		y += 4;
		subLabel(y, "Look of all waypoints (temple and custom)");
		y += 13;
		UiKit.NToggle throughWallsBox = UiKit.NToggle.builder(Component.literal("Waypoints visible through walls"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.waypointsThroughWalls)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.waypointsThroughWalls = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(throughWallsBox, "See waypoints through blocks.");
		addRenderableWidget(throughWallsBox);
		y += rowH;

		UiKit.NToggle dimFarBox = UiKit.NToggle.builder(Component.literal("Dim waypoints out of etherwarp range"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.waypointDimBeyondEtherwarp)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.waypointDimBeyondEtherwarp = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(dimFarBox, "Waypoints further than 61 blocks\nrender darker.");
		addRenderableWidget(dimFarBox);
		y += rowH;

		y += 16; // extra room for the Outline thickness label above the field

		UiKit.NToggle textBox = UiKit.NToggle.builder(Component.literal("Waypoint text labels"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.waypointText)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.waypointText = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(textBox, "Show distance labels on waypoints.");
		addRenderableWidget(textBox);

		outlineBox = new UiKit.NEditBox(this.font, cx + 5, y, 145, 18, Component.literal("Outline width"));
		outlineBox.setMaxLength(4);
		outlineBox.setValue(String.valueOf(NucleusMod.CONFIG.waypointOutlineWidth));
		outlineBox.setHint(Component.literal("e.g. 3.0"));
		tip(outlineBox, "Thickness of the waypoint boxes.");
		addRenderableWidget(outlineBox);
		y += rowH;

		return y;
	}

	Component customKeybindLabel() {
		if (listeningForCustomKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Place hotkey: ").append(ModKeybinds.customBoundKeyLabel());
	}

	Component keybindLabel() {
		if (listeningForKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Hotkey: ").append(ModKeybinds.boundKeyLabel());
	}

	Component removeLastKeybindLabel() {
		if (listeningForRemoveLastKey) {
			return Component.literal("> press a key <");
		}
		return Component.literal("Remove-last hotkey: ").append(ModKeybinds.removeLastBoundKeyLabel());
	}

}
