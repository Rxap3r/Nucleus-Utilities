package com.nucleus.client.settings;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import com.nucleus.NucleusMod;
import com.nucleus.client.ModKeybinds;
import com.nucleus.client.ui.MenuTheme;
import com.nucleus.client.ModChat;
import com.nucleus.client.bal.BalPetDrop;
import com.nucleus.client.divan.DivanDetectorSolver;
import com.nucleus.client.hollows.BadLobbyAlert;
import com.nucleus.client.hollows.NpcMarkers;
import com.nucleus.client.jackpot.SoundPack;
import com.nucleus.client.rngdle.RngdleBestScreen;
import com.nucleus.client.runs.ConfirmResetScreen;
import com.nucleus.client.ui.IntSlider;
import com.nucleus.client.ui.MenuSeason;
import com.nucleus.client.ui.UiKit;

/**
 * Section builders for HUD, Alerts &amp; SAFE MODE, Crystals, Quest NPCs, Themes
 * and Extras. One layer of the {@link SettingsScreen}
 * chain: SettingsTabs (shared helpers) &lt;- Speedrun &lt;- Waypoints &lt;- Features
 * &lt;- Gambling &lt;- Sounds &lt;- SettingsScreen (navigation, input, saving).
 */
public abstract class FeaturesTab extends WaypointsTab {
	/** Misc: where the Themes label sits, and each theme button's colours (for its swatch). */
	int themesLabelY = -1;
	/** Where the run goal's cost line draws (-1 = not on this page). */
	int runGoalCostY = -1;
	final java.util.Map<Button, MenuTheme.Theme> themeSwatches = new java.util.IdentityHashMap<>();
	int soundPacksLabelY = -1;

	protected FeaturesTab(Component title) {
		super(title);
	}

	/** Crystals page, Jade tab: the Divan chest locator, the tool tracker, its alerts and sounds. */
	int buildJadeRows(int cx, int y) {
		int rowH = 22;

		UiKit.NToggle divanChestBox = UiKit.NToggle.builder(Component.literal("Divan chest locator"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanChestEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanChestEnabled = val;
				if (!val) {
					DivanDetectorSolver.clearSpots();
				}
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanChestBox, "Works out where the buried treasure chest is\nfrom the Metal Detector's distance readings\nand marks it.");
		addRenderableWidget(divanChestBox);
		y += rowH;

		UiKit.NToggle divanTextBox = UiKit.NToggle.builder(Component.literal("Chest distance label"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanChestText)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanChestText = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanTextBox, "Shows how far away the marked chest is.");
		addRenderableWidget(divanTextBox);
		y += rowH;

		UiKit.NToggle divanTracerBox = UiKit.NToggle.builder(Component.literal("Line to the chest"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanTracer)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanTracer = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanTracerBox, "Draws a line from your crosshair to the\nmarked chest, so you can find it from afar.");
		addRenderableWidget(divanTracerBox);
		y += rowH;

		UiKit.NToggle divanWallsBox = UiKit.NToggle.builder(Component.literal("Show chest through walls"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanThroughWalls)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanThroughWalls = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanWallsBox, "The chest's box, line and label show\nthrough blocks. Off: they hide behind\nblocks like normal blocks.");
		addRenderableWidget(divanWallsBox);
		y += rowH;

		UiKit.NToggle divanSoundBox = UiKit.NToggle.builder(Component.literal("Sound when the chest is found"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanFoundSound)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanFoundSound = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanSoundBox, "Plays a sound as soon as the locator\nmarks the chest, once per treasure.\nVolume: the slider below.");
		addRenderableWidget(divanSoundBox);
		y += rowH;

		EditBox divanSoundIdBox = new UiKit.NEditBox(this.font, cx - 150, y + 1, 218, 18, Component.literal("Chest found sound"));
		divanSoundIdBox.setMaxLength(80);
		divanSoundIdBox.setValue(NucleusMod.CONFIG.divanFoundSoundId);
		divanSoundIdBox.setHint(Component.literal("minecraft:block.note_block.pling"));
		divanSoundIdBox.setResponder(text -> {
			String v = text.trim();
			NucleusMod.CONFIG.divanFoundSoundId = v.isEmpty() ? "minecraft:block.note_block.pling" : v;
			NucleusMod.CONFIG.save();
		});
		tip(divanSoundIdBox, "Which Minecraft sound plays, by its id,\nfor example minecraft:entity.player.levelup.\nEmpty: the note block pling.");
		addRenderableWidget(divanSoundIdBox);
		Button divanSoundPreview = UiKit.NButton.create(Component.literal("Preview"), btn ->
			com.nucleus.client.runs.ObjectiveSounds.playChestFound(true))
			.pos(cx + 72, y).size(78, 20).build();
		tip(divanSoundPreview, "Hear the chest found sound right now.");
		addRenderableWidget(divanSoundPreview);
		y += rowH;

		UiKit.NToggle divanCustomBox = UiKit.NToggle.builder(Component.literal("Custom sound file"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanFoundCustomEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanFoundCustomEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanCustomBox, "Play your own .wav file as the chest\nfound sound instead of the Minecraft\nsound above.");
		addRenderableWidget(divanCustomBox);
		y += rowH;

		y = soundFileRow(cx, cx - 150, y, 218, cx + 72, 78, rowH, "soundFile_divan",
			() -> NucleusMod.CONFIG.divanFoundCustomPath, v -> NucleusMod.CONFIG.divanFoundCustomPath = v,
			() -> NucleusMod.CONFIG.divanFoundCustomEnabled = true);

		IntSlider divanVolumeSlider = new IntSlider(cx - 150, y, 300, "Chest found volume", 0, 200,
			NucleusMod.CONFIG.divanFoundSoundVolume, "%", v -> NucleusMod.CONFIG.divanFoundSoundVolume = v);
		tip(divanVolumeSlider, "How loud the chest found sound plays,\nonly this sound. 0% silences it.");
		addRenderableWidget(divanVolumeSlider);
		y += rowH;

		UiKit.NToggle divanMuteBox = UiKit.NToggle.builder(Component.literal("Mute metal detector"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.divanMuteDetector)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.divanMuteDetector = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(divanMuteBox, "Silences the Metal Detector's beeping\nwhile you hold it. Only on your side.");
		addRenderableWidget(divanMuteBox);
		y += rowH;

		UiKit.NToggle hideFindsBox = UiKit.NToggle.builder(Component.literal("Hide Metal Detector finds in chat"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideDetectorFinds)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideDetectorFinds = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(hideFindsBox, "Hides the \"You found ... with your Metal\nDetector!\" chat lines. The mod still\nreads them (locator, sounds, stats).");
		addRenderableWidget(hideFindsBox);
		y += rowH;

		UiKit.NToggle scavengerBox = UiKit.NToggle.builder(Component.literal("Tool farming tracker"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.scavengerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.scavengerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(scavengerBox, "HUD for the Mines of Divan: Scavenged tools\nper hour and your average time per full set\nof the four tools.");
		addRenderableWidget(scavengerBox);
		y += rowH;

		Button trackRateButton = UiKit.NButton.create(trackRateLabel(), btn -> {
			boolean next = !NucleusMod.CONFIG.scavengerSetsPerHour;
			NucleusMod.CONFIG.scavengerSetsPerHour = next;
			NucleusMod.CONFIG.save();
			btn.setMessage(trackRateLabel());
		}).pos(cx - 150, y).size(300, 20).build();
		tip(trackRateButton, "What the tracker's rate counts:\nsingle tools or full sets of four, per hour.");
		addRenderableWidget(trackRateButton);
		y += rowH;

		divanChestColorButton = dropdownButton(cx - 150, y, 300, "divanColor",
			divanChestColorLabel(NucleusMod.CONFIG.divanChestColor), "Colour of the treasure chest marker.");
		y += rowH;
		y = dropdownList(cx, y, "divanColor", colorChoices(), String.valueOf(NucleusMod.CONFIG.divanChestColor),
			v -> NucleusMod.CONFIG.divanChestColor = Integer.parseInt(v));

		subLabel(y, "Tool farming time");
		y += 13;
		UiKit.NToggle farmBox = UiKit.NToggle.builder(Component.literal("Count tool farming in coins/hour"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.profitCountsToolFarming)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.profitCountsToolFarming = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(farmBox, "Every run uses one set of Scavenged\ntools, and farming it takes time too.\nOn: coins per hour (Run History, profit\nHUD, /nut runs) adds one set's farming\ntime to every run. That's your\nlast full set of four, or type your own\ntime below. Tools you farm\nduring a run aren't added again: that\ntime is in the run already.");
		addRenderableWidget(farmBox);
		y += rowH;

		EditBox setTimeBox = new UiKit.NEditBox(this.font, cx - 150, y + 1, 168, 18, Component.literal(SettingNames.TOOL_SET_TIME));
		setTimeBox.setMaxLength(10);
		setTimeBox.setValue(NucleusMod.CONFIG.toolSetSeconds > 0 ? minSecTyped(NucleusMod.CONFIG.toolSetSeconds) : "");
		setTimeBox.setHint(Component.literal(measuredSetHint()));
		setTimeBox.setResponder(text -> {
			Integer sec = com.nucleus.client.runs.RunProfit.parseSetSeconds(text);
			setTimeBox.setTextColor(sec == null ? 0xFFFF5555 : 0xFFFFFFFF);
			if (sec != null && sec != NucleusMod.CONFIG.toolSetSeconds) {
				NucleusMod.CONFIG.toolSetSeconds = sec;
				NucleusMod.CONFIG.save();
			}
		});
		tip(setTimeBox, "Your own time to farm one full set\nof the four Scavenged tools, like\n4:30 or 5m. Leave it empty to use\nthe time of your last full set, measured\nin the Mines of Divan.\nUsed for coins per hour and, when on,\nrun times with tool farming. Each new\nrun saves the time set right then.");
		addRenderableWidget(setTimeBox);
		Button measuredButton = UiKit.NButton.create(Component.literal("Use last set"), btn -> {
			setTimeBox.setValue("");
		}).pos(cx + 22, y).size(128, 20).build();
		tip(measuredButton, "Clear your own time and use the time\nof your last full set of four tools.\n" + measuredSetHint());
		addRenderableWidget(measuredButton);
		y += rowH;

		subLabel(y, "Alerts");
		y += 13;
		UiKit.NToggle lowToolsBox = UiKit.NToggle.builder(Component.literal("Low Scavenged tools alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lowToolsAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lowToolsAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lowToolsBox, "Warns when you're about to run out\nof Scavenged tools for the Jade Crystal.");
		addRenderableWidget(lowToolsBox);
		y += rowH;

		subLabel(y, "Run-step sounds");
		y += 13;
		y = addTriggerRow(cx, y, "Keeper tool returned", "tool",
			NucleusMod.CONFIG.soundTool,
			"Sound for each scavenged tool handover.");
		y = addTriggerRow(cx, y, "Divan treasure chest", "chest",
			NucleusMod.CONFIG.soundChest,
			"Sound for opening a Mines of Divan treasure chest.");

		return y;
	}

	/** Crystals page, General tab: chat messages to hide, then the quest NPCs and their boxes. */
	int buildQuestNpcRows(int cx, int y) {
		int rowH = 22;
		subLabel(y, "Chat messages");
		y += 13;
		UiKit.NToggle crystalChatBox = UiKit.NToggle.builder(Component.literal("Hide crystal messages in chat"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideCrystalChat)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideCrystalChat = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(crystalChatBox, "Hides the \"Crystal found\" box, \"You placed\nthe ... Crystal!\" and the line you get when\na crystal isn't found yet or is already\nplaced. Your loot always shows, and the\nmod still reads the lines for the timer.");
		addRenderableWidget(crystalChatBox);
		y += rowH;

		UiKit.NToggle noBreakBox = UiKit.NToggle.builder(Component.literal("Hide \"can't break blocks\" messages"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideNoBreakChat)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideNoBreakChat = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(noBreakBox, "Hides \"A magical force surrounding this area\nprevents you from breaking blocks!\" in chat,\nlike in the Nucleus or at the Jungle Temple.");
		addRenderableWidget(noBreakBox);
		y += rowH + 4;

		subLabel(y, "Quest NPCs");
		y += 13;

		UiKit.NToggle npcTalkBox = UiKit.NToggle.builder(Component.literal("Hide NPC dialogue in chat"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideNpcDialogue)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideNpcDialogue = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(npcTalkBox, "Hides the NPCs' talk in chat while you're in\nthe Crystal Hollows (King Yolkar, the Goblin\nQueen, the Keepers...). The mod still reads\nit for splits and alerts. Other lines stay.");
		addRenderableWidget(npcTalkBox);
		y += rowH;

		UiKit.NToggle mobBox = UiKit.NToggle.builder(Component.literal("Highlight quest NPCs"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.mobHighlightEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.mobHighlightEnabled = val;
				NucleusMod.CONFIG.save();
				// Its other settings only show while it's on.
				scrollMemory.put(sectionKey(), moreScroll);
				rebuildWidgets();
			}).build();
		tip(mobBox, "Boxes around the NPCs you hand items to:\nKing Yolkar, Professor Robot, the Keepers\nand the Door Guardians. Remembered per lobby.");
		addRenderableWidget(mobBox);
		y += rowH;
		if (!NucleusMod.CONFIG.mobHighlightEnabled) {
			return y;
		}

		UiKit.NToggle npcWallsBox = UiKit.NToggle.builder(Component.literal("NPC boxes through walls"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.npcThroughWalls)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.npcThroughWalls = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(npcWallsBox, "The quest NPC boxes show through blocks.\nOff: they hide behind blocks like normal\nblocks.");
		addRenderableWidget(npcWallsBox);
		y += rowH;

		Button mobClearButton = UiKit.NButton.create(Component.literal("Forget NPC spots"), btn -> {
			NpcMarkers.clear();
			ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §7Quest NPC spots forgotten for this lobby."));
		}).pos(cx - 150, y).size(300, 20).build();
		tip(mobClearButton, "Clears the NPC positions remembered\nfor this lobby.");
		addRenderableWidget(mobClearButton);
		y += rowH;

		return y;
	}

	/**
	 * Run settings, "Run costs": what each run takes off the profit, and
	 * whether the robot gets parts or an apparatus. Empty box = the bazaar
	 * price (shown as the hint); a typed price is your own.
	 */
	int buildRunCostRows(int cx, int y) {
		int rowH = 22;
		y = buildPriceModeRows(cx, y);
		subLabel(y, "Run costs (empty: bazaar price)");
		y += 13;
		y = robotRow(cx, y);
		y = costRow(cx, y, "Jungle Key", com.nucleus.client.runs.DropPrices.JUNGLE_KEY,
			com.nucleus.client.runs.DropPrices.costMarketPrice(com.nucleus.client.runs.DropPrices.JUNGLE_KEY));
		y = costRow(cx, y, "Robot parts (all 6)", com.nucleus.client.runs.DropPrices.ROBOT_PARTS_SET,
			com.nucleus.client.runs.DropPrices.robotPartsMarket());
		y = costRow(cx, y, "Precursor Apparatus", com.nucleus.client.runs.DropPrices.APPARATUS,
			com.nucleus.client.runs.DropPrices.costMarketPrice(com.nucleus.client.runs.DropPrices.APPARATUS));

		dropdownButton(cx - 150, y, 300, "goblinEgg", Component.literal(SettingNames.with(SettingNames.EGG,
			NucleusMod.CONFIG.costGoblinEgg ? SettingNames.EGG_BUY : SettingNames.EGG_OWN)),
			"Whether King Yolkar's Goblin Egg is taken off\neach run's profit. New runs remember it; runs\nfrom before this setting follow it.");
		y += rowH;
		y = dropdownList(cx, y, "goblinEgg", java.util.List.of(
			new Choice("false", Component.literal(SettingNames.EGG_OWN), SettingNames.EGG_OWN_TIP),
			new Choice("true", Component.literal(SettingNames.EGG_BUY), SettingNames.EGG_BUY_TIP)),
			String.valueOf(NucleusMod.CONFIG.costGoblinEgg), v -> NucleusMod.CONFIG.costGoblinEgg = Boolean.parseBoolean(v));
		if (NucleusMod.CONFIG.costGoblinEgg) {
			y = costRow(cx, y, "Goblin Egg", com.nucleus.client.runs.DropPrices.GOBLIN_EGG,
				com.nucleus.client.runs.DropPrices.costMarketPrice(com.nucleus.client.runs.DropPrices.GOBLIN_EGG));
		}
		return y;
	}

	/**
	 * Run settings, "Bazaar prices": which bazaar price loot is valued at
	 * and which one run costs are paid at. Auction items and your own
	 * prices don't change.
	 */
	int buildPriceModeRows(int cx, int y) {
		int rowH = 22;
		subLabel(y, "Bazaar prices");
		y += 13;
		boolean instaSell = "instaSell".equals(NucleusMod.CONFIG.lootPriceMode);
		dropdownButton(cx - 150, y, 300, "lootPrice",
			Component.literal(SettingNames.with(SettingNames.LOOT_PRICE,
				instaSell ? SettingNames.SELL_INSTANTLY : SettingNames.SELL_OFFER)),
			"Which bazaar price your loot is worth in\nprofit, coins per hour and the wheel.\nSell offer: what listing it earns (higher).\nSell instantly: what selling it right away\nearns (lower). New runs use it; past runs\nkeep their value.");
		y += rowH;
		y = dropdownList(cx, y, "lootPrice", java.util.List.of(
			new Choice("sellOffer", Component.literal(SettingNames.SELL_OFFER),
				"Loot at the cheapest sell offer: what you\nget when you list it and wait."),
			new Choice("instaSell", Component.literal(SettingNames.SELL_INSTANTLY),
				"Loot at the best buy order: what you get\nwhen you sell it right away.")),
			instaSell ? "instaSell" : "sellOffer", v -> NucleusMod.CONFIG.lootPriceMode = v);

		boolean buyOrder = "buyOrder".equals(NucleusMod.CONFIG.costPriceMode);
		dropdownButton(cx - 150, y, 300, "costPrice",
			Component.literal(SettingNames.with(SettingNames.COST_PRICE,
				buyOrder ? SettingNames.BUY_ORDER : SettingNames.INSTANT_BUY)),
			"Which bazaar price the Jungle Key, robot\nparts, apparatus and Goblin Egg cost.\nInstant-buy: buying right away (higher).\nBuy order: placing an order and waiting\n(lower). Your own prices below still win.\nNew runs use it; past runs keep their cost.");
		y += rowH;
		y = dropdownList(cx, y, "costPrice", java.util.List.of(
			new Choice("instaBuy", Component.literal(SettingNames.INSTANT_BUY),
				"Run costs at the cheapest sell offer:\nwhat you pay to buy right away."),
			new Choice("buyOrder", Component.literal(SettingNames.BUY_ORDER),
				"Run costs at the best buy order: what\nyou pay with an order and some waiting.")),
			buyOrder ? "buyOrder" : "instaBuy", v -> NucleusMod.CONFIG.costPriceMode = v);
		return y;
	}

	/** What Professor Robot gets: the same row in Run settings and on the Sapphire tab. */
	int robotRow(int cx, int y) {
		dropdownButton(cx - 150, y, 300, "robotHandIn",
			Component.literal(SettingNames.robot(NucleusMod.CONFIG.nucleusUsesApparatus)),
			"What you give Professor Robot. Run profit\ntakes that off. Also in Run History.");
		return dropdownList(cx, y + 22, "robotHandIn", java.util.List.of(
			new Choice("false", Component.literal(SettingNames.ROBOT_PARTS), SettingNames.ROBOT_PARTS_TIP),
			new Choice("true", Component.literal(SettingNames.APPARATUS), SettingNames.APPARATUS_TIP)),
			String.valueOf(NucleusMod.CONFIG.nucleusUsesApparatus),
			v -> NucleusMod.CONFIG.nucleusUsesApparatus = Boolean.parseBoolean(v));
	}

	/** One run cost: its name on the left, your own price (or empty) on the right. */
	int costRow(int cx, int y, String name, String id, long market) {
		EditBox box = new UiKit.NEditBox(this.font, cx + 5, y + 1, 145, 18, Component.literal(name + " price"));
		box.setMaxLength(16);
		Long own = com.nucleus.client.runs.DropPrices.customPrice(id);
		box.setValue(own == null ? "" : String.format(java.util.Locale.ROOT, "%,d", own));
		box.setHint(Component.literal(market > 0 ? "bazaar " + com.nucleus.client.runs.RunProfit.coins(market, false)
			: "bazaar (not loaded)").withColor(0x808080));
		box.setResponder(text -> {
			if (text.isBlank()) {
				com.nucleus.client.runs.DropPrices.setCustomPrice(id, null);
			} else {
				Long v = com.nucleus.client.runs.RunProfit.parseCoins(text);
				if (v != null) {
					com.nucleus.client.runs.DropPrices.setCustomPrice(id, v);
				}
			}
			box.setTextColor(text.isBlank() || com.nucleus.client.runs.RunProfit.parseCoins(text) != null
				? 0xFFE0E0E0 : 0xFFFF5555);
		});
		tip(box, "What you paid for " + name + ", e.g. 2.5m or\n750k (a buy order, or bought when it was\ncheaper). Empty: the bazaar price. New runs\nuse it; past runs keep their cost.");
		addRenderableWidget(box);
		boxLabels.add(new BoxLabel(box, name));
		return y + 22;
	}

	/** Run tab, "Run settings": the guide's hotkey, leaving a lobby, then SAFE MODE. */
	int buildAlertsSection(int cx, int y) {
		int rowH = 22;
		catAlertsY = y;
		y += 14;

		subLabel(y, "Run guide");
		y += 13;
		y = keyRow(cx, y, ModKeybinds.OPEN_GUIDE, "Key that opens and closes the checklist and guide.");

		subLabel(y, "When you leave a lobby");
		y += 13;
		y = buildLeaveRows(cx, y);

		subLabel(y, "Warp blocking");
		y += 13;
		UiKit.NToggle safeBox = UiKit.NToggle.builder(Component.literal("SAFE MODE"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.safeMode)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.safeMode = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(safeBox, "Blocks every /warp except /warp nucleus, so a\nstray keybind can't pull you out mid-run.\nToggle with /nut safe.");
		addRenderableWidget(safeBox);
		y += rowH;

		UiKit.NToggle autoSafeBox = UiKit.NToggle.builder(Component.literal("Auto SAFE MODE"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.autoSafeMode)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.autoSafeMode = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(autoSafeBox, "Turns SAFE MODE on by itself once you've\nfinished a few runs in the same lobby.");
		addRenderableWidget(autoSafeBox);
		y += rowH;

		IntSlider safeRunsSlider = new IntSlider(cx - 150, y, 300, "Runs in lobby",
			1, 20, NucleusMod.CONFIG.autoSafeModeRuns, v -> NucleusMod.CONFIG.autoSafeModeRuns = v);
		tip(safeRunsSlider, "How many finished runs in one lobby\nbefore SAFE MODE switches itself on.");
		addRenderableWidget(safeRunsSlider);
		y += rowH;

		y = buildRunCostRows(cx, y);
		return y;
	}

	/** Run tab, "HUD": everything drawn on screen during a run. */
	/** Seconds as "4:30" for the tool-set box. */
	static String minSecTyped(int sec) {
		return (sec / 60) + ":" + String.format("%02d", sec % 60);
	}

	/** The measured tool-set time, as the box's grey hint: your last set, or the average until one is timed. */
	static String measuredSetHint() {
		if (NucleusMod.SPEEDRUN.lastToolSetMs > 0L) {
			return "Last set: " + com.nucleus.client.runs.RunProfit.minSec(NucleusMod.SPEEDRUN.lastToolSetMs);
		}
		int tools = NucleusMod.SPEEDRUN.toolFarmTools;
		if (tools < com.nucleus.client.runs.RunProfit.TOOLS_PER_SET) {
			return "Last set: none yet";
		}
		return "Average: " + com.nucleus.client.runs.RunProfit.minSec(
			NucleusMod.SPEEDRUN.toolFarmToolMs * com.nucleus.client.runs.RunProfit.TOOLS_PER_SET / tools)
			+ " (" + tools + " tools)";
	}

	int buildHudSection(int cx, int y) {
		int rowH = 22;
		catBalY = y;
		y += 14;

		subLabel(y, "Lobby and alerts");
		y += 13;
		UiKit.NToggle lobbyDayBox = UiKit.NToggle.builder(Component.literal("Lobby age HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.lobbyDayEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.lobbyDayEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(lobbyDayBox, "The lobby's day out of 35 and your time in\nit. A red or orange line warns when it's a\nbad lobby: old (day 15+), visited before,\nlocked (day 19: no new players, closes\nunder 4 players) or closing (day 35).");
		addRenderableWidget(lobbyDayBox);
		y += rowH;

		UiKit.NToggle badLobbyBox = UiKit.NToggle.builder(Component.literal("Bad lobby alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.badLobbyAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.badLobbyAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(badLobbyBox, "Warns when you warp into a Hollows lobby you were\nalready in, or one over 14 days old (day "
			+ BadLobbyAlert.OLD_DAY + "+).");
		addRenderableWidget(badLobbyBox);
		y += rowH;

		UiKit.NToggle petAlertBox = UiKit.NToggle.builder(Component.literal("Wrong pet alert"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.petAlertEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.petAlertEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(petAlertBox, "Warns as soon as you're in the Mines of Divan\nor the Nucleus without a Mole out (after 3 s,\nso you can swap). Needs the Pet widget in\nthe tab list (/tab to turn it on).");
		addRenderableWidget(petAlertBox);
		y += rowH;

		subLabel(y, "Profit and RNG meter");
		y += 13;

		UiKit.NToggle profitHudBox = UiKit.NToggle.builder(Component.literal("Profit HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.profitHudEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.profitHudEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(profitHudBox, "In the Crystal Hollows: this session's loot value,\nthe costs already taken off it (Jungle Key + robot\nparts or apparatus, + egg when counted), profit, runs and profit per hour.\nA session starts with the game; /nut profit reset\nstarts a new one. Every drop: /nut session");
		addRenderableWidget(profitHudBox);
		y += rowH;

		UiKit.NToggle rngLineBox = UiKit.NToggle.builder(Component.literal("RNG meter on the profit HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngMeterHudLine)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.rngMeterHudLine = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(rngLineBox, "Adds your RNG meter to the profit\nHUD: drop, % and runs left. Open\nHypixel's RNG Meter menu once to\nsync; then each run adds 1,000 XP.\nAlso: /nut rng");
		addRenderableWidget(rngLineBox);
		y += rowH;

		UiKit.NToggle rngHudBox = UiKit.NToggle.builder(Component.literal("RNG meter HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngHudEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.rngHudEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(rngHudBox, "Its own HUD for the RNG meter in the\nCrystal Hollows: drop, XP, % and runs\nleft. Move it with Move GUI elements.");
		addRenderableWidget(rngHudBox);
		y += rowH;

		UiKit.NToggle rngRemindBox = UiKit.NToggle.builder(Component.literal("Remind me to sync the RNG meter"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngSyncReminder)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.rngSyncReminder = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(rngRemindBox, "The mod counts +XP for each run on its own.\nAfter every 50 runs without opening\nHypixel's RNG Meter menu, chat reminds you\nto open it once so the numbers stay exact.");
		addRenderableWidget(rngRemindBox);
		y += rowH;

		dropdownButton(cx - 150, y, 300, "rngGoal", rngGoalLabel(), "Which drop the RNG meter tracks. Pick one\nto follow your stored XP toward it without\nselecting it in Hypixel's menu; the mod tells\nyou in chat once you have enough.\nSelected drop: follows the menu's choice.");
		y += rowH;
		java.util.List<Choice> goals = new java.util.ArrayList<>();
		for (String id : com.nucleus.client.runs.RngMeter.goalChoices()) {
			if (id.isEmpty()) {
				goals.add(new Choice("", Component.literal("Selected drop"),
					"Follow the drop selected in Hypixel's menu."));
			} else {
				long req = com.nucleus.client.runs.RngMeter.required(id);
				goals.add(new Choice(id, Component.literal(shortDropName(id))
					.append(Component.literal(" " + shortXp(req)).withColor(0x888888)),
					com.nucleus.client.runs.BundleOdds.name(id) + String.format(java.util.Locale.ROOT, ": %,d Nucleus XP", req)));
			}
		}
		y = dropdownList(cx, y, "rngGoal", goals, NucleusMod.CONFIG.rngGoal == null ? "" : NucleusMod.CONFIG.rngGoal,
			v -> NucleusMod.CONFIG.rngGoal = v);

		subLabel(y, "Run goal");
		y += 13;
		UiKit.NToggle goalBox = UiKit.NToggle.builder(Component.literal("Run goal HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.runGoalEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.runGoalEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(goalBox, "A goal for the day, like 10 runs: a small\nHUD in the Crystal Hollows shows how many\nyou've done, with a bar, and chat cheers\nwhen you reach it. Counts from midnight.");
		addRenderableWidget(goalBox);
		y += rowH;

		IntSlider goalSlider = new IntSlider(cx - 150, y, 300, "Runs per day", 1, 50,
			NucleusMod.CONFIG.runGoal, v -> NucleusMod.CONFIG.runGoal = v);
		tip(goalSlider, "How many runs your goal is. The line below\nsays what that many runs cost at today's\nprices; /nut cost 100 works for any number.");
		addRenderableWidget(goalSlider);
		y += rowH;
		runGoalCostY = y;
		y += 18;

		subLabel(y, "All HUDs");
		y += 13;
		UiKit.NToggle hideInMenusBox = UiKit.NToggle.builder(Component.literal("Hide HUDs in menus"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideHudsInMenus)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideHudsInMenus = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(hideInMenusBox, "Hides the mod's HUDs while your inventory,\na chest or any other menu is open, so they\ndon't cover other mods' menu overlays.\nChat keeps them. The wheel still plays.");
		addRenderableWidget(hideInMenusBox);
		y += rowH;

		UiKit.NToggle hideOnTabBox = UiKit.NToggle.builder(Component.literal("Hide HUDs on the player list"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.hideHudsOnTab)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.hideHudsOnTab = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(hideOnTabBox, "Hides the mod's HUDs while you hold the\nplayer list key (Tab), so the list and\nscoreboard aren't covered. The wheel\nstill plays.");
		addRenderableWidget(hideOnTabBox);
		y += rowH;

		IntSlider timerBgSlider = new IntSlider(cx - 150, y, 300, "HUD background", 0, 100,
			NucleusMod.CONFIG.timerBg, "%", v -> NucleusMod.CONFIG.timerBg = v);
		tip(timerBgSlider, "How dark the box behind the HUD text is.");
		addRenderableWidget(timerBgSlider);
		y += rowH;

		return y;
	}

	/** Crystals page, Topaz tab: Bal. */
	int buildTopazRows(int cx, int y) {
		int rowH = 22;
		UiKit.NToggle balTimerBox = UiKit.NToggle.builder(Component.literal("Bal timer"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balTimerEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balTimerEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balTimerBox, "Countdown until Bal can spawn again (a minute\nafter a kill). Also starts when you see him die\nor vanish in Khazad-dum, whoever killed him.\nREADY for 30 s after, then unknown: someone\nelse may have killed him.");
		addRenderableWidget(balTimerBox);
		UiKit.NToggle balDetectorBox = UiKit.NToggle.builder(Component.literal("Bal state"), this.font)
			.pos(cx + 5, y).selected(NucleusMod.CONFIG.balDetectorEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balDetectorEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balDetectorBox, (Component.literal(
			"Adds a line to the Bal HUD: spawning, up or dead,\nread from Bal himself as soon as he loads.\n")
			.append(Component.literal("Off by default: it shows a bit more than the game does.").withColor(0xFF5555))));
		addRenderableWidget(balDetectorBox);
		y += rowH;

		UiKit.NToggle terrorStacksBox = UiKit.NToggle.builder(Component.literal("Terror stacks HUD"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.terrorStacksEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.terrorStacksEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(terrorStacksBox, "Shows your Terror armor's Hydra Strike stacks\nbig on screen. Useful for timing Wither Cloak on Bal.");
		addRenderableWidget(terrorStacksBox);
		y += rowH;

		subLabel(y, "Run-step sounds");
		y += 13;
		y = addTriggerRow(cx, y, "Bal defeated", "bal",
			NucleusMod.CONFIG.soundBal,
			"Sound for the Bal kill.");
		return y;
	}

	/** Crystals page, Amber tab: King Yolkar. */
	int buildAmberRows(int cx, int y) {
		subLabel(y, "Run-step sounds");
		y += 13;
		y = addTriggerRow(cx, y, "King's Scent received", "yolkar",
			NucleusMod.CONFIG.soundYolkar,
			"Sound for the foul stench handover.");
		return y;
	}

	/** Crystals page, Sapphire tab: Professor Robot. */
	int buildSapphireRows(int cx, int y) {
		int rowH = 22;
		y = robotRow(cx, y);

		subLabel(y, "Run-step sounds");
		y += 13;
		y = addTriggerRow(cx, y, "Apparatus delivered", "apparatus",
			NucleusMod.CONFIG.soundApparatus,
			"Sound for giving Robot the apparatus or parts.");
		return y;
	}

	/** Hollows tab, "Crystals": a tab row with the five crystals, then the open crystal's settings. */
	int buildCrystalsSection(int cx, int y) {
		catCrystalsY = y;
		y += 14;
		// General first, then the five crystals; each tab as wide as its name.
		int[] order = { GENERAL, 0, 1, 2, 3, 4 };
		int gap = 2;
		int textSum = 0;
		for (int idx : order) {
			textSum += this.font.width(tabName(idx));
		}
		int spare = 300 - gap * (order.length - 1) - textSum;
		int x = cx - 150;
		for (int k = 0; k < order.length; k++) {
			final int idx = order[k];
			int w = this.font.width(tabName(idx)) + spare / order.length;
			if (k == order.length - 1) {
				w = cx + 150 - x;
			}
			UiKit.NButton b = UiKit.NButton.create(
				Component.literal(tabName(idx)).withColor(tabColor(idx)), btn -> setCrystal(idx))
				.pos(x, y).size(w, 20).accent(tabColor(idx)).build();
			b.selected(idx == crystalTab);
			tip(b, idx == GENERAL ? "Settings for all crystals: chat messages\nand the quest NPCs."
				: CRYSTAL_NAMES[idx] + " Crystal: " + CRYSTAL_AREAS[idx] + ".");
			addRenderableWidget(b);
			x += w + gap;
		}
		y += 26;
		// General's groups carry their own labels; a crystal tab names its area.
		if (crystalTab != GENERAL) {
			subLabel(y, CRYSTAL_AREAS[crystalTab]);
			y += 13;
		}
		return switch (crystalTab) {
			case GENERAL -> buildQuestNpcRows(cx, y);
			case 1 -> buildAmberRows(cx, y);
			case 2 -> buildTempleRows(cx, y);
			case 3 -> buildSapphireRows(cx, y);
			case 4 -> buildTopazRows(cx, y);
			default -> buildJadeRows(cx, y);
		};
	}

	static String tabName(int idx) {
		return idx == GENERAL ? "General" : CRYSTAL_NAMES[idx];
	}

	static int tabColor(int idx) {
		return idx == GENERAL ? GENERAL_COLOR : CRYSTAL_COLORS[idx];
	}

	/** Opens one crystal's tab on the Crystals page. */
	/** A drop's name short enough for a half-width button. */
	static String shortDropName(String id) {
		String n = com.nucleus.client.runs.BundleOdds.name(id);
		if (n.startsWith("Enchanted Book (") && n.endsWith(")")) {
			return n.substring("Enchanted Book (".length(), n.length() - 1) + " Book";
		}
		return n.replace("Dwarven O's Gemstone Grahams", "Gemstone Grahams");
	}

	/** "4k", "450k", "1M", "2.5M". */
	static String shortXp(long xp) {
		if (xp >= 1_000_000) {
			return (xp % 1_000_000 == 0 ? String.valueOf(xp / 1_000_000)
				: String.format(java.util.Locale.ROOT, "%.1f", xp / 1_000_000.0)) + "M";
		}
		return (xp / 1000) + "k";
	}

	static Component rngGoalLabel() {
		String g = NucleusMod.CONFIG.rngGoal;
		String name = g == null || g.isEmpty() ? "Selected drop"
			: com.nucleus.client.runs.BundleOdds.name(g) + " ("
				+ String.format(java.util.Locale.ROOT, "%,d", com.nucleus.client.runs.RngMeter.required(g)) + " XP)";
		return Component.literal("RNG goal: " + name);
	}

	void setCrystal(int idx) {
		if (idx == crystalTab) {
			return;
		}
		scrollMemory.put(sectionKey(), moreScroll);
		crystalTab = idx;
		rebuildWidgets();
	}

	/** The Bal pet pop-up row (in the Jackpot wheel section, with the other drop animations). */
	int buildBalPetRow(int cx, int y) {
		int rowH = 22;
		UiKit.NToggle balPetBox = UiKit.NToggle.builder(Component.literal("Bal pet drop animation"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.balPetAnimEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.balPetAnimEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(balPetBox, "A short pop-up with the rarity\nwhen Bal drops his pet.");
		addRenderableWidget(balPetBox);
		Button balPetTest = UiKit.NButton.create(Component.literal("Test"), btn -> {
			BalPetDrop.reset();
			BalPetDrop.start(Math.random() < 0.5);
			this.onClose();
		}).pos(cx + 5, y).size(145, 20).build();
		tip(balPetTest, "Play the Bal pet pop-up once.");
		addRenderableWidget(balPetTest);
		y += rowH;

		return y;
	}

	/** Look tab, "Extras": master switch, chat, tips, the lucky roll mini-game and the resets. */
	int buildExtrasSection(int cx, int y) {
		int rowH = 22;
		catMiscY = y;
		y += 14;

		UiKit.NToggle reap3rEnabledBox = UiKit.NToggle.builder(Component.literal("Mod enabled"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.reap3rEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.reap3rEnabled = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(reap3rEnabledBox, "Master switch: off turns every feature off.");
		addRenderableWidget(reap3rEnabledBox);
		y += rowH;

		UiKit.NToggle quietBox = UiKit.NToggle.builder(Component.literal("Hide mod chat lines"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.quietChat)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.quietChat = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(quietBox, "Hides the mod's own [NUT] lines in chat.\nOnly you ever see them; nothing is sent.");
		addRenderableWidget(quietBox);
		y += rowH;

		UiKit.NToggle tipsBox = UiKit.NToggle.builder(Component.literal("Show tips"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.showTips)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.showTips = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(tipsBox, "A random tip at the bottom of this menu.");
		addRenderableWidget(tipsBox);
		y += rowH;

		subLabel(y, "Mini-game");
		y += 13;
		UiKit.NToggle rngdleBox = UiKit.NToggle.builder(Component.literal("Lucky roll mini-game"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleEnabled)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.rngdleEnabled = val;
				NucleusMod.CONFIG.save();
				rebuildWidgets();
			}).build();
		tip(rngdleBox, "Every 3 full sets of Scavenged tools rolls a random\nnumber from 0 to 1,000,000. Patterns in it (repeats,\nsequences, palindromes...) earn badges and a rarity,\nfrom Trash to Mythic. Just for fun, like rngdle.com\n(that's why it's called RNGdle).");
		addRenderableWidget(rngdleBox);
		y += rowH;

		IntSlider rngdleVolumeSlider = new IntSlider(cx - 150, y, 300, "Lucky roll volume", 0, 200,
			NucleusMod.CONFIG.rngdleVolume, "%", v -> NucleusMod.CONFIG.rngdleVolume = v);
		tip(rngdleVolumeSlider, "Sounds of the lucky roll mini-game.\n0% silences them.");
		addRenderableWidget(rngdleVolumeSlider);
		y += rowH;

		if (NucleusMod.CONFIG.rngdleEnabled) {
			UiKit.NToggle rngdleDescBox = UiKit.NToggle.builder(Component.literal("Roll: badge descriptions"), this.font)
				.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleShowDescriptions)
				.onValueChange((box, val) -> {
					NucleusMod.CONFIG.rngdleShowDescriptions = val;
					NucleusMod.CONFIG.save();
				}).build();
			tip(rngdleDescBox, "Explains each badge on the roll card\n(why your number earned it).");
			addRenderableWidget(rngdleDescBox);
			y += rowH;

			UiKit.NToggle rngdleShotBox = UiKit.NToggle.builder(Component.literal("Roll: screenshot Mythics"), this.font)
				.pos(cx - 150, y).selected(NucleusMod.CONFIG.rngdleAutoScreenshot)
				.onValueChange((box, val) -> {
					NucleusMod.CONFIG.rngdleAutoScreenshot = val;
					NucleusMod.CONFIG.save();
				}).build();
			tip(rngdleShotBox, "Takes a screenshot automatically when\na roll lands Mythic (the top 1%).");
			addRenderableWidget(rngdleShotBox);
			y += rowH;
		}

		// Best-rolls board, opened from here (only when enabled).
		if (NucleusMod.CONFIG.rngdleEnabled) {
			Button rngdleBestButton = UiKit.NButton.create(Component.literal("Best rolls..."),
				btn -> RngdleBestScreen.open(this))
				.pos(cx - 150, y).size(300, 20).build();
			tip(rngdleBestButton, "Your top 100 lucky rolls,\nwith the badges each one earned.");
			addRenderableWidget(rngdleBestButton);
			y += rowH;
		}

		subLabel(y, "Sounds of the whole mod");
		y += 13;
		UiKit.NToggle bypassBox = UiKit.NToggle.builder(Component.literal("Ignore Minecraft volume sliders"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.bypassMinecraftVolume)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.bypassMinecraftVolume = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(bypassBox, "ON: mod sounds ignore Minecraft's volume sliders\nand use only the mod's own sliders.\nOFF: sounds go through the vanilla mixer\n(Master and category sliders apply).\nCustom .wav files always play directly.");
		addRenderableWidget(bypassBox);
		y += rowH;

		IntSlider achVolumeSlider = new IntSlider(cx - 150, y, 300, "Achievement unlock volume", 0, 200,
			NucleusMod.CONFIG.achievementVolume, "%", v -> NucleusMod.CONFIG.achievementVolume = v);
		tip(achVolumeSlider, "How loud the achievement unlock jingle plays.\nWith the bypass above ON, MC sliders are ignored.\n0% silences it.");
		addRenderableWidget(achVolumeSlider);
		y += rowH;

		EditBox folderBox = new UiKit.NEditBox(this.font, cx - 150, y + 1, 218, 18, Component.literal("Sounds folder"));
		folderBox.setMaxLength(260);
		folderBox.setValue(NucleusMod.CONFIG.soundsFolder);
		folderBox.setHint(Component.literal("Sounds folder (optional)"));
		folderBox.setResponder(text -> {
			NucleusMod.CONFIG.soundsFolder = text.trim();
			NucleusMod.CONFIG.save();
		});
		tip(folderBox, "A folder with your own .wav files. Once set,\nevery \"Custom sound file\" row lets you pick\none of them from a drop-down. Browse... still\npicks any single file. Empty: no folder.");
		addRenderableWidget(folderBox);
		Button folderButton = UiKit.NButton.create(Component.literal("Folder..."), btn ->
			com.nucleus.client.runs.ObjectiveSounds.browseFolderAsync(picked -> {
				NucleusMod.CONFIG.soundsFolder = picked;
				NucleusMod.CONFIG.save();
				folderBox.setValue(picked);
				int n = com.nucleus.client.runs.SoundFolder.list(picked).size();
				ModChat.chat(Minecraft.getInstance(), Component.literal("§b[NUT] §7Sounds folder set: §f" + n
					+ " §7.wav file" + (n == 1 ? "" : "s") + " to pick from."));
			})).pos(cx + 72, y).size(78, 20).build();
		tip(folderButton, "Pick your sounds folder. The picker opens in\nits own window; the game keeps running.");
		addRenderableWidget(folderButton);
		y += rowH;

		y += 4;
		Button resetButton = UiKit.NButton.create(Component.literal("Reset to defaults"), btn ->
			ConfirmResetScreen.open(this)).pos(cx - 155, y).size(150, 20).build();
		tip(resetButton, "Puts every setting back to its default.\nRuns, stats and achievements are kept.");
		addRenderableWidget(resetButton);
		Button resetAchButton = UiKit.NButton.create(Component.literal("Reset achievements"), btn ->
			ConfirmResetScreen.open(this, ConfirmResetScreen.Mode.ACHIEVEMENTS)).pos(cx + 5, y).size(150, 20).build();
		tip(resetAchButton, "Locks every achievement again.");
		addRenderableWidget(resetAchButton);
		y += rowH + 4;

		return y;
	}

	/** Look tab, "Themes": menu themes and holiday effects. */
	int buildThemesSection(int cx, int y) {
		int rowH = 22;
		catThemesY = y;
		y += 14;
		themesLabelY = y;
		y += 13;
		themeSwatches.clear();
		int pct = MenuTheme.achievementPct();
		MenuTheme.Theme active = MenuTheme.current();
		for (MenuTheme.Theme th : MenuTheme.THEMES) {
			final MenuTheme.Theme theme = th;
			boolean open = MenuTheme.unlocked(th);
			String label = th.name() + (th == active ? "  \u2714" : open ? "" : "  \u00a78" + th.unlockPct() + "%");
			UiKit.NButton b = UiKit.NButton.create(Component.literal(label), btn -> {
				MenuTheme.select(theme);
				com.nucleus.client.jackpot.WheelSkin.prepare();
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

		dropdownButton(cx - 150, y, 300, "season", seasonLabel(), seasonTip());
		y += rowH;
		java.util.List<Choice> seasons = new java.util.ArrayList<>();
		for (String m : MenuSeason.modeOrder()) {
			seasons.add(new Choice(m, Component.literal(MenuSeason.modeLabel(m)), MenuSeason.modeDesc(m)));
		}
		y = dropdownList(cx, y, "season", seasons, NucleusMod.CONFIG.seasonMode, v -> NucleusMod.CONFIG.seasonMode = v);
		y += 6;

		UiKit.NToggle wheelFxBox = UiKit.NToggle.builder(Component.literal("Themed wheel background"), this.font)
			.pos(cx - 150, y).selected(NucleusMod.CONFIG.themedWheelFx)
			.onValueChange((box, val) -> {
				NucleusMod.CONFIG.themedWheelFx = val;
				NucleusMod.CONFIG.save();
			}).build();
		tip(wheelFxBox, "Dress the wheel animation in your theme: its colours,\ndrifting light bands, side glows and particles.\nOff: the plain dark backdrop.");
		addRenderableWidget(wheelFxBox);
		y += rowH + 6;

		return y;
	}

	/** Wheel sound packs (same unlock shares as the themes) and the pack's volume. */
	int buildSoundPackRows(int cx, int y) {
		int rowH = 22;
		soundPacksLabelY = y;
		y += 13;
		SoundPack.Pack activePack = SoundPack.current();
		for (SoundPack.Pack pk : SoundPack.PACKS) {
			final SoundPack.Pack pack = pk;
			boolean open = SoundPack.unlocked(pk);
			String label = pk.name() + (pk == activePack ? "  \u2714" : open ? "" : "  \u00a78" + pk.unlockPct() + "%");
			UiKit.NButton b = UiKit.NButton.create(Component.literal(label), btn -> {
				SoundPack.select(pack);
				SoundPack.preview(pack);
				rebuildWidgets();
			}).pos(cx - 150, y).size(274, 20).accent(SoundPack.accent(pk)).build();
			b.selected(pk == activePack);
			b.active = open;
			tip(b, pk.desc() + (open ? "\nClick to use it (plays a short preview)." : "\nUnlocks at " + pk.unlockPct()
				+ "% of achievements (you have " + MenuTheme.achievementPct() + "%)."));
			addRenderableWidget(b);
			// Listen without switching: a quick taste of any open pack.
			UiKit.NButton hear = UiKit.NButton.create(Component.literal("\u25B6"), btn -> SoundPack.preview(pack))
				.pos(cx + 128, y).size(22, 20).accent(SoundPack.accent(pk)).build();
			hear.active = open;
			tip(hear, open ? "Hear " + pk.name() + " without switching to it,\nat the volume the wheel would use."
				: "Unlocks at " + pk.unlockPct() + "% of achievements.");
			addRenderableWidget(hear);
			y += rowH;
		}

		// The pack in use gets its own volume, since some packs are louder than others.
		IntSlider packVolume = new IntSlider(cx - 150, y, 300, activePack.name() + " volume", 0, 200,
			SoundPack.volumePct(activePack), "%", v -> SoundPack.setVolumePct(activePack, v));
		tip(packVolume, "How loud the wheel plays with this pack, on top\nof the Jackpot wheel volume above.\nEach pack remembers its own. Press \u25B6 to hear it.");
		addRenderableWidget(packVolume);
		y += rowH;

		return y;
	}

	static Component trackRateLabel() {
		return Component.literal("Track in: "
			+ (NucleusMod.CONFIG.scavengerSetsPerHour ? "sets of tools" : "tools"));
	}

	static Component seasonLabel() {
		MenuSeason.Mode m = MenuSeason.mode();
		String what = m == MenuSeason.Mode.FIXED ? MenuSeason.fixedSeason().label : m.label;
		return Component.literal("Holiday effects: " + what);
	}

	/** What each mode does, and what shows right now. */
	static String seasonTip() {
		MenuSeason.Season now = MenuSeason.bySetting();
		StringBuilder t = new StringBuilder("Little extras on top of any theme. Click to choose:");
		t.append("\n\u00a77Real date: \u00a78your computer's calendar");
		for (MenuSeason.Season se : MenuSeason.Season.values()) {
			if (se != MenuSeason.Season.NONE) {
				t.append("\n\u00a78   ").append(se.label).append(": ").append(se.desc);
			}
		}
		t.append("\n\u00a77SkyBlock date: \u00a78Spring months eggs, Autumn 20+ Halloween,")
			.append("\n\u00a78   Early Winter/Winter snow, Late Winter Christmas, Late Winter 29+ New Year")
			.append("\n\u00a78   (now ").append(MenuSeason.skyBlockToday()).append(")");
		t.append("\n\u00a77Then each holiday by hand, or Off.");
		t.append("\n\u00a7r").append(now == MenuSeason.Season.NONE ? "Nothing on right now." : "Now: " + now.label);
		return t.toString();
	}

}
